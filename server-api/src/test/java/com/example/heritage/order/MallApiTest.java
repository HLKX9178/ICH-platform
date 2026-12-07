package com.example.heritage.order;

import com.example.heritage.order.entity.Order;
import com.example.heritage.order.repository.OrderRepository;
import com.example.heritage.order.task.OrderTimeoutTask;
import com.example.heritage.support.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 商城测试：商品可见性、购物车、下单扣库存、支付、取消回补、发货收货、超时回收、越权。
 *
 * <p>每个用例自带卖家与买家：商品与订单都会改状态，
 * 复用种子数据会让第二轮跑出"库存已经被上一轮买走"的假失败。</p>
 */
@DisplayName("商城")
class MallApiTest extends ApiTestSupport {

    private static final AtomicInteger SEQ = new AtomicInteger();

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderTimeoutTask orderTimeoutTask;

    private String runId;
    private String adminToken;

    @BeforeEach
    void setUp() {
        runId = String.valueOf(System.currentTimeMillis() % 1000000);
        adminToken = loginToken("admin", "Admin@123456");
    }

    @Test
    @DisplayName("前台商品只含已通过且已上架的：待审与未上架都不出现")
    void shouldOnlyExposeApprovedAndOnShelf() {
        List<Map<String, Object>> records = recordsOf(get("/public/products?size=100", null));

        assertThat(records).isNotEmpty();
        assertThat(records).allSatisfy(record -> {
            assertThat(record.get("auditStatus")).isEqualTo("PASSED");
            assertThat(record.get("onShelf")).isEqualTo(true);
        });
        assertThat(records).noneMatch(record -> "乱针绣·水巷 钥匙扣".equals(record.get("name")));
        assertThat(records).noneMatch(record -> "苏绣·云纹 手帕".equals(record.get("name")));
    }

    @Test
    @DisplayName("商品详情带图集与工艺寓意；未上架商品返回 404")
    void shouldReturnProductDetail() {
        long productId = publicProductId("苏绣·缠枝莲团扇");
        Map<String, Object> detail = dataOf(get("/public/products/" + productId, null));

        assertThat(detail.get("name")).isEqualTo("苏绣·缠枝莲团扇");
        assertThat((String) detail.get("craft")).isNotBlank();
        assertThat((String) detail.get("meaning")).contains("缠枝莲");
        assertThat((List<?>) detail.get("images")).hasSize(2);
        assertThat(detail.get("inheritor")).isNotNull();

        long offShelfId = adminProductId("云纹");
        ResponseEntity<Map> offShelf = get("/public/products/" + offShelfId, null);
        assertThat(offShelf.getStatusCode().value()).isEqualTo(404);
        assertThat(offShelf.getBody().get("code")).isEqualTo(40401);
    }

    @Test
    @DisplayName("加入购物车重复累加数量；超过库存被拒绝")
    void shouldAccumulateCartQuantity() {
        Buyer buyer = newBuyer();
        Seller seller = newSeller("购物车商品" + runId, "100.00", 5);

        long cartId = addToCart(buyer.token, seller.productId, 2);
        addToCart(buyer.token, seller.productId, 2);

        List<Map<String, Object>> cart = dataList(get("/user/cart", buyer.token));
        assertThat(cart).hasSize(1);
        assertThat(cart.get(0).get("quantity")).isEqualTo(4);
        assertThat(cart.get(0).get("valid")).isEqualTo(true);
        assertThat(((Number) cart.get(0).get("subtotal")).doubleValue()).isEqualTo(400.00);

        ResponseEntity<Map> tooMany = post("/user/cart", buyer.token,
                Map.of("productId", seller.productId, "quantity", 2));
        assertThat(tooMany.getStatusCode().value()).isEqualTo(409);
        assertThat(tooMany.getBody().get("code")).isEqualTo(40903);

        assertThat(cartId).isPositive();
    }

    @Test
    @DisplayName("商品被下架后购物车条目标记为不可结算，而不是消失")
    void shouldMarkCartItemInvalidAfterOffShelf() {
        Buyer buyer = newBuyer();
        Seller seller = newSeller("下架商品" + runId, "88.00", 10);
        addToCart(buyer.token, seller.productId, 1);

        post("/inheritor/products/" + seller.productId + "/shelf", seller.token, Map.of("onShelf", false));

        List<Map<String, Object>> cart = dataList(get("/user/cart", buyer.token));
        assertThat(cart).hasSize(1);
        assertThat(cart.get(0).get("valid")).isEqualTo(false);
        assertThat((String) cart.get(0).get("invalidReason")).contains("下架");
    }

    @Test
    @DisplayName("下单扣库存、清购物车，订单为待支付；库存不足则下单失败")
    void shouldCreateOrderAndDecreaseStock() {
        Buyer buyer = newBuyer();
        Seller seller = newSeller("下单商品" + runId, "199.50", 3);
        long cartId = addToCart(buyer.token, seller.productId, 2);

        ResponseEntity<Map> created = post("/user/orders", buyer.token, Map.of(
                "addressId", buyer.addressId,
                "cartItemIds", List.of(cartId),
                "remark", "请包装"));
        assertThat(created.getStatusCode().value()).isEqualTo(200);

        Map<String, Object> order = dataOf(created);
        assertThat(order.get("status")).isEqualTo("PENDING_PAYMENT");
        assertThat(((Number) order.get("totalAmount")).doubleValue()).isEqualTo(399.00);
        assertThat(order.get("itemCount")).isEqualTo(2);
        assertThat(((List<?>) order.get("items"))).hasSize(1);
        assertThat(order.get("receiverName")).isEqualTo("测试买家");

        assertThat(stockOf(seller.productId, seller.token)).isEqualTo(1);
        assertThat(dataList(get("/user/cart", buyer.token))).isEmpty();

        Seller tight = newSeller("库存不足商品" + runId, "10.00", 1);
        long tightCart = addToCart(buyer.token, tight.productId, 1);
        // 先占掉库存：另一个买家买走
        Buyer other = newBuyer();
        long otherCart = addToCart(other.token, tight.productId, 1);
        post("/user/orders", other.token, Map.of("addressId", other.addressId,
                "cartItemIds", List.of(otherCart)));

        ResponseEntity<Map> failed = post("/user/orders", buyer.token, Map.of(
                "addressId", buyer.addressId, "cartItemIds", List.of(tightCart)));
        assertThat(failed.getStatusCode().value()).isEqualTo(409);
        assertThat(failed.getBody().get("code")).isEqualTo(40903);
    }

    @Test
    @DisplayName("跨传承人的商品不能放进同一个订单")
    void shouldRejectMixedSellers() {
        Buyer buyer = newBuyer();
        Seller first = newSeller("跨店甲" + runId, "50.00", 5);
        Seller second = newSeller("跨店乙" + runId, "60.00", 5);
        long cartA = addToCart(buyer.token, first.productId, 1);
        long cartB = addToCart(buyer.token, second.productId, 1);

        ResponseEntity<Map> response = post("/user/orders", buyer.token, Map.of(
                "addressId", buyer.addressId, "cartItemIds", List.of(cartA, cartB)));

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat((String) response.getBody().get("message")).contains("分开下单");
    }

    @Test
    @DisplayName("支付后不能重复支付；取消只能针对待支付，取消会回补库存")
    void shouldPayOnceAndRestoreStockOnCancel() {
        Buyer buyer = newBuyer();
        Seller seller = newSeller("支付商品" + runId, "120.00", 4);
        long orderId = createOrder(buyer, seller, 3);
        assertThat(stockOf(seller.productId, seller.token)).isEqualTo(1);

        ResponseEntity<Map> paid = post("/user/orders/" + orderId + "/pay", buyer.token, null);
        assertThat(paid.getStatusCode().value()).isEqualTo(200);
        assertThat(dataOf(paid).get("status")).isEqualTo("PAID");
        assertThat(dataOf(paid).get("paidAt")).isNotNull();

        ResponseEntity<Map> payAgain = post("/user/orders/" + orderId + "/pay", buyer.token, null);
        assertThat(payAgain.getStatusCode().value()).isEqualTo(409);

        ResponseEntity<Map> cancelPaid = post("/user/orders/" + orderId + "/cancel", buyer.token, null);
        assertThat(cancelPaid.getStatusCode().value()).isEqualTo(409);

        // 另起一单用来验证取消回补
        Buyer other = newBuyer();
        long otherOrder = createOrder(other, seller, 1);
        assertThat(stockOf(seller.productId, seller.token)).isEqualTo(0);
        ResponseEntity<Map> cancelled = post("/user/orders/" + otherOrder + "/cancel", other.token, null);
        assertThat(cancelled.getStatusCode().value()).isEqualTo(200);
        assertThat(dataOf(cancelled).get("cancelReason")).isEqualTo("用户取消");
        assertThat(stockOf(seller.productId, seller.token)).isEqualTo(1);
    }

    @Test
    @DisplayName("发货只能由卖家对已支付订单执行；确认收货只能对已发货订单")
    void shouldShipAndConfirm() {
        Buyer buyer = newBuyer();
        Seller seller = newSeller("发货商品" + runId, "66.00", 5);
        long orderId = createOrder(buyer, seller, 1);

        ResponseEntity<Map> shipUnpaid = post("/inheritor/orders/" + orderId + "/ship", seller.token,
                Map.of("trackingNo", "SF0001"));
        assertThat(shipUnpaid.getStatusCode().value()).isEqualTo(409);

        post("/user/orders/" + orderId + "/pay", buyer.token, null);

        Seller stranger = newSeller("旁观卖家" + runId, "10.00", 1);
        ResponseEntity<Map> shipByStranger = post("/inheritor/orders/" + orderId + "/ship", stranger.token,
                Map.of("trackingNo", "SF0002"));
        assertThat(shipByStranger.getStatusCode().value()).isEqualTo(403);
        assertThat(shipByStranger.getBody().get("code")).isEqualTo(40302);

        ResponseEntity<Map> shipped = post("/inheritor/orders/" + orderId + "/ship", seller.token,
                Map.of("trackingNo", "SF0003"));
        assertThat(shipped.getStatusCode().value()).isEqualTo(200);
        assertThat(dataOf(shipped).get("status")).isEqualTo("SHIPPED");
        assertThat(dataOf(shipped).get("trackingNo")).isEqualTo("SF0003");

        ResponseEntity<Map> confirmed = post("/user/orders/" + orderId + "/confirm", buyer.token, null);
        assertThat(confirmed.getStatusCode().value()).isEqualTo(200);
        assertThat(dataOf(confirmed).get("status")).isEqualTo("COMPLETED");
        assertThat(dataOf(confirmed).get("completedAt")).isNotNull();
    }

    @Test
    @DisplayName("超时未支付由定时任务取消，并回补库存")
    void shouldCancelExpiredOrderByTask() {
        Buyer buyer = newBuyer();
        Seller seller = newSeller("超时商品" + runId, "99.00", 2);
        long orderId = createOrder(buyer, seller, 2);
        assertThat(stockOf(seller.productId, seller.token)).isEqualTo(0);

        // 把支付截止时间拨到过去，模拟"已经超时"
        Order order = orderRepository.findById(orderId).orElseThrow();
        order.setExpireAt(Instant.now().minusSeconds(60));
        orderRepository.save(order);

        orderTimeoutTask.sweepExpiredOrders();

        Map<String, Object> detail = dataOf(get("/user/orders/" + orderId, buyer.token));
        assertThat(detail.get("status")).isEqualTo("CANCELLED");
        assertThat(detail.get("cancelReason")).isEqualTo("超时未支付");
        assertThat(stockOf(seller.productId, seller.token)).isEqualTo(2);
    }

    @Test
    @DisplayName("订单与地址都只能本人访问")
    void shouldProtectOrderAndAddressOwnership() {
        Buyer buyer = newBuyer();
        Buyer other = newBuyer();
        Seller seller = newSeller("越权商品" + runId, "30.00", 3);
        long orderId = createOrder(buyer, seller, 1);

        ResponseEntity<Map> peek = get("/user/orders/" + orderId, other.token);
        assertThat(peek.getStatusCode().value()).isEqualTo(403);
        assertThat(peek.getBody().get("code")).isEqualTo(40302);

        ResponseEntity<Map> stealAddress = post("/user/addresses/" + buyer.addressId, other.token,
                Map.of("receiverName", "改别人的", "phone", "13900000000",
                        "regionText", "某省 某市", "detail", "某路 1 号"));
        assertThat(stealAddress.getStatusCode().value()).isEqualTo(404);

        ResponseEntity<Map> noRole = get("/inheritor/orders", buyer.token);
        assertThat(noRole.getStatusCode().value()).isEqualTo(403);
        assertThat(noRole.getBody().get("code")).isEqualTo(40301);
    }

    @Test
    @DisplayName("第一条地址自动设为默认；设新默认时旧默认被清掉")
    void shouldKeepSingleDefaultAddress() {
        Buyer buyer = newBuyer();
        assertThat(dataList(get("/user/addresses", buyer.token)).get(0).get("isDefault")).isEqualTo(true);

        ResponseEntity<Map> second = post("/user/addresses", buyer.token, Map.of(
                "receiverName", "第二个地址", "phone", "13700000000",
                "regionText", "江苏省 苏州市 姑苏区", "detail", "平江路 8 号", "isDefault", true));
        assertThat(second.getStatusCode().value()).isEqualTo(200);
        long secondId = longOf(dataOf(second), "id");

        List<Map<String, Object>> addresses = dataList(get("/user/addresses", buyer.token));
        long defaults = addresses.stream().filter(item -> Boolean.TRUE.equals(item.get("isDefault"))).count();
        assertThat(defaults).isEqualTo(1);
        // JSON 里的小整数会反序列化成 Integer，直接 isEqualTo(long) 会因为装箱类型不同而失败，
        // 必须统一走 longOf 转换后再比较
        assertThat(longOf(addresses.stream()
                .filter(item -> Boolean.TRUE.equals(item.get("isDefault")))
                .findFirst().orElseThrow(), "id")).isEqualTo(secondId);
    }

    @Test
    @DisplayName("商品关键内容变更后退回待审并下架；只改库存不触发重审")
    void shouldReauditOnlyWhenContentChanged() {
        Seller seller = newSeller("改稿商品" + runId, "45.00", 10);
        assertThat(publicProductNameExists("改稿商品" + runId)).isTrue();

        // 只改库存：不应退回待审
        post("/inheritor/products/" + seller.productId, seller.token, productBody(
                "改稿商品" + runId, "45.00", 8, null));
        Map<String, Object> afterStock = dataOf(get("/inheritor/products/" + seller.productId, seller.token));
        assertThat(afterStock.get("auditStatus")).isEqualTo("PASSED");
        assertThat(afterStock.get("onShelf")).isEqualTo(true);

        // 改价格：退回待审并下架
        post("/inheritor/products/" + seller.productId, seller.token, productBody(
                "改稿商品" + runId, "55.00", 8, null));
        Map<String, Object> afterPrice = dataOf(get("/inheritor/products/" + seller.productId, seller.token));
        assertThat(afterPrice.get("auditStatus")).isEqualTo("PENDING");
        assertThat(afterPrice.get("onShelf")).isEqualTo(false);
    }

    // ---------------------------------------------------------------

    private record Buyer(String token, long addressId) {
    }

    private record Seller(long id, String token, long productId) {
    }

    private Buyer newBuyer() {
        String username = "buyer" + runId + SEQ.incrementAndGet();
        post("/auth/register", null, Map.of(
                "username", username, "password", "Buyer@123456", "nickname", "测试买家"));
        String token = loginToken(username, "Buyer@123456");
        ResponseEntity<Map> address = post("/user/addresses", token, Map.of(
                "receiverName", "测试买家", "phone", "13800000000",
                "regionText", "浙江省 杭州市 西湖区", "detail", "测试路 " + SEQ.incrementAndGet() + " 号"));
        return new Buyer(token, longOf(dataOf(address), "id"));
    }

    /** 建一个通过审核并已上架的商品，卖家是新注册并审核通过的传承人 */
    private Seller newSeller(String name, String price, int stock) {
        String username = "seller" + runId + SEQ.incrementAndGet();
        post("/auth/register/inheritor", null, Map.of(
                "username", username, "password", "Seller@123456",
                "realName", "卖家" + SEQ.incrementAndGet()));
        String token = loginToken(username, "Seller@123456");
        long profileId = longOf(dataOf(get("/inheritor/profile", token)), "id");
        post("/admin/inheritors/" + profileId + "/audit", adminToken, Map.of("auditStatus", "PASSED"));

        ResponseEntity<Map> created = post("/inheritor/products", token,
                productBody(name, price, stock, null));
        assertThat(created.getStatusCode().value()).isEqualTo(200);
        long productId = longOf(dataOf(created), "id");

        post("/admin/products/" + productId + "/audit", adminToken, Map.of("auditStatus", "PASSED"));
        post("/inheritor/products/" + productId + "/shelf", token, Map.of("onShelf", true));
        return new Seller(profileId, token, productId);
    }

    private Map<String, Object> productBody(String name, String price, int stock, Long projectId) {
        Map<String, Object> body = new java.util.HashMap<>();
        body.put("name", name);
        body.put("price", new BigDecimal(price));
        body.put("stock", stock);
        body.put("cover", "/files/demo/test-product.jpg");
        body.put("category", "CRAFT");
        if (projectId != null) {
            body.put("projectId", projectId);
        }
        return body;
    }

    private long addToCart(String token, long productId, int quantity) {
        ResponseEntity<Map> added = post("/user/cart", token,
                Map.of("productId", productId, "quantity", quantity));
        assertThat(added.getStatusCode().value()).isEqualTo(200);
        return longOf(dataOf(added), "id");
    }

    private long createOrder(Buyer buyer, Seller seller, int quantity) {
        long cartId = addToCart(buyer.token, seller.productId, quantity);
        ResponseEntity<Map> created = post("/user/orders", buyer.token, Map.of(
                "addressId", buyer.addressId, "cartItemIds", List.of(cartId)));
        assertThat(created.getStatusCode().value()).isEqualTo(200);
        return longOf(dataOf(created), "id");
    }

    private int stockOf(long productId, String sellerToken) {
        return ((Number) dataOf(get("/inheritor/products/" + productId, sellerToken)).get("stock")).intValue();
    }

    private long publicProductId(String name) {
        // 用关键字缩小范围：商品会随测试轮次累积，只按 size=100 翻页迟早翻不到种子数据
        return recordsOf(get("/public/products?size=50&keyword=" + name, null)).stream()
                .filter(item -> name.equals(item.get("name")))
                .map(item -> longOf(item, "id"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("未找到上架商品：" + name));
    }

    private long adminProductId(String keyword) {
        return recordsOf(get("/admin/products?size=50&keyword=" + keyword, adminToken)).stream()
                .filter(item -> String.valueOf(item.get("name")).contains(keyword))
                .map(item -> longOf(item, "id"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("未找到商品：" + keyword));
    }

    private boolean publicProductNameExists(String name) {
        return recordsOf(get("/public/products?size=100", null)).stream()
                .anyMatch(item -> name.equals(item.get("name")));
    }
}
