# 接口文档 · 文创商城（mall）

> 本文档由后端在模块完成时产出，示例响应均为真实运行结果（响应中的 `traceId` 每次不同，属正常）。
> 对应测试集：`server-api/http/05-mall.http`
> 前端按本文档开发，字段以"响应示例"为准。

## 1. 模块职责

负责**商品 → 购物车 → 订单 → 发货 → 收货**这条交易闭环，以及商品审核与上下架。

边界：

- 只管交易与商品本身；**审核流**在本文档内（商品审核比项目审核简单，不需要独立队列模块）
- 不管用户账号、不管非遗项目资料（见 `account`、`heritage`、`lineage-work` 文档）
- **不做退款、不做优惠券、不做运费**（本期明确范围外）
- **不做真实支付**：`/pay` 只是把订单从「待支付」改成「已支付」，用于演示完整链路

三条贯穿全模块的规则：

1. **价格只由后端算**：下单时按商品当前价重算并写入订单明细，前端传的任何金额一律忽略
2. **一个订单只含一位传承人的商品**：跨传承人必须分开下单，否则"发货"没有唯一责任方
3. **防超卖靠数据库条件更新**：`update product set stock = stock - ? where id = ? and stock >= ?`，影响行数为 0 即库存不足

## 2. 接口清单

共 22 条路径、31 个接口。

| 方法 | 路径 | 权限 | 说明 | 对应页面 |
|------|------|------|------|----------|
| GET | `/public/products` | 公开 | 商品分页（门类、传承人、项目、关键字、排序） | 商城列表、传承人主页作品/商品区 |
| GET | `/public/products/{id}` | 公开 | 商品详情（图集、工艺、寓意、须知） | 商品详情页 |
| GET | `/inheritor/products` | INHERITOR | 我的商品分页（含待审/驳回/下架） | 传承人工作台 · 商品管理 |
| GET | `/inheritor/products/{id}` | INHERITOR | 我的商品详情 | 商品编辑页 |
| POST | `/inheritor/products` | INHERITOR | 新增商品（初始待审、未上架） | 商品新增页 |
| POST | `/inheritor/products/{id}` | INHERITOR | 修改商品（关键字段变更会重审并下架） | 商品编辑页 |
| POST | `/inheritor/products/{id}/delete` | INHERITOR | 删除商品（有订单则拒绝） | 商品管理 · 删除 |
| POST | `/inheritor/products/{id}/images/save` | INHERITOR | 整组保存图集 | 商品编辑 · 图集 |
| POST | `/inheritor/products/{id}/shelf` | INHERITOR | 上架 / 下架 | 商品管理 · 开关 |
| GET | `/admin/products` | ADMIN | 商品审核队列 | 后台 · 商品审核 |
| GET | `/admin/products/{id}` | ADMIN | 商品详情（审核视角） | 后台 · 审核详情 |
| POST | `/admin/products/{id}/audit` | ADMIN | 通过 / 驳回 | 后台 · 审核操作 |
| GET | `/user/addresses` | 登录 | 我的地址列表（默认地址排第一） | 下单页 · 选择地址；个人中心 |
| POST | `/user/addresses` | 登录 | 新增地址（第一条自动默认） | 地址表单 |
| POST | `/user/addresses/{id}` | 登录 | 修改地址 | 地址表单 |
| POST | `/user/addresses/{id}/delete` | 登录 | 删除地址 | 地址列表 |
| POST | `/user/addresses/{id}/default` | 登录 | 设为默认地址 | 地址列表 |
| GET | `/user/cart` | 登录 | 我的购物车（含实时价、库存、可结算标记） | 购物车页 |
| POST | `/user/cart` | 登录 | 加入购物车（同商品累加） | 商品详情 · 加购 |
| POST | `/user/cart/{id}` | 登录 | 修改数量 | 购物车 · 数量步进 |
| POST | `/user/cart/{id}/delete` | 登录 | 移出购物车 | 购物车 · 删除 |
| POST | `/user/orders` | 登录 | 创建订单（扣库存） | 下单页 · 提交 |
| GET | `/user/orders` | 登录 | 我的订单分页 | 个人中心 · 我的订单 |
| GET | `/user/orders/{id}` | 登录 | 我的订单详情 | 订单详情页 |
| POST | `/user/orders/{id}/pay` | 登录 | 模拟支付 | 订单详情 · 去支付 |
| POST | `/user/orders/{id}/cancel` | 登录 | 取消订单（回补库存） | 订单详情 · 取消 |
| POST | `/user/orders/{id}/confirm` | 登录 | 确认收货 | 订单详情 · 确认收货 |
| GET | `/inheritor/orders` | INHERITOR | 卖出的订单分页 | 工作台 · 订单管理 |
| GET | `/inheritor/orders/{id}` | INHERITOR | 卖家视角订单详情（含收货信息） | 工作台 · 打包发货 |
| POST | `/inheritor/orders/{id}/ship` | INHERITOR | 发货（仅已支付） | 工作台 · 发货 |
| GET | `/admin/orders` | ADMIN | 全平台订单分页（可按订单号搜） | 后台 · 订单列表 |
| GET | `/admin/orders/{id}` | ADMIN | 订单详情 | 后台 · 订单详情 |

## 3. 请求与响应示例

### 3.1 商品分页（公开）

```http
GET {{baseUrl}}/public/products?size=3&keyword=%E8%8B%8F%E7%BB%A3
```

> 中文关键字**必须客户端 URL 编码**，否则 Tomcat 在进入应用前就返回 HTML 错误页（不是我们的 `Result`）。

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "records": [
      {
        "id": 1,
        "name": "苏绣·缠枝莲团扇",
        "cover": "/files/demo/product-fan.jpg",
        "summary": "双面绣团扇，缠枝莲纹样，含收藏盒",
        "price": 268.00,
        "stock": 12,
        "sales": 0,
        "category": "CRAFT",
        "categoryLabel": "手工艺品",
        "projectId": 1,
        "projectName": "苏绣",
        "inheritorId": 1,
        "inheritorName": "陈守拙",
        "auditStatus": "PASSED",
        "onShelf": true,
        "createdAt": "2026-12-07T18:48:55+08:00"
      }
    ],
    "total": 1,
    "page": 1,
    "size": 3
  },
  "traceId": "25ecd153185b"
}
```

支持的查询参数：

| 参数 | 类型 | 说明 |
|------|------|------|
| `projectId` | long | 按非遗项目筛选（项目详情页的商品区用） |
| `inheritorId` | long | 按传承人筛选（传承人主页用） |
| `category` | enum | `CRAFT`/`STATIONERY`/`ACCESSORY`/`CLOTHING`/`FOOD`/`OTHER` |
| `keyword` | string | 匹配名称与摘要，**需 URL 编码** |
| `sort` | enum | `NEWEST`（默认）/ `SALES` / `PRICE_ASC` / `PRICE_DESC`；大小写不敏感，非法值按 `NEWEST` 处理 |
| `page` / `size` | int | `size ≤ 100` |

### 3.2 商品详情（公开）

```http
GET {{baseUrl}}/public/products/1
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 1,
    "name": "苏绣·缠枝莲团扇",
    "cover": "/files/demo/product-fan.jpg",
    "summary": "双面绣团扇，缠枝莲纹样，含收藏盒",
    "description": "<p>直径 24cm，真丝双面绣，配竹制扇柄与锦盒。</p>",
    "craft": "以平针打底、套针过渡，花瓣边缘用接针压边，共 12 色线",
    "meaning": "缠枝莲寓意\"连绵不断\"，常用于祝福家业绵长",
    "notice": "手工制品存在轻微色差；下单后 7 天内发货，不支持无理由退货",
    "price": 268.00,
    "stock": 12,
    "sales": 0,
    "category": "CRAFT",
    "categoryLabel": "手工艺品",
    "projectId": 1,
    "projectName": "苏绣",
    "inheritor": { "id": 1, "realName": "陈守拙", "styleSchool": "苏绣·平针" },
    "images": [
      { "id": 1, "url": "/files/demo/product-fan-1.jpg", "caption": "正面·缠枝莲", "sortOrder": 0 },
      { "id": 2, "url": "/files/demo/product-fan-2.jpg", "caption": "背面·同纹异色", "sortOrder": 1 }
    ],
    "auditStatus": "PASSED",
    "reviewedAt": "2026-12-07T18:48:55+08:00",
    "onShelf": true,
    "createdAt": "2026-12-07T18:48:55+08:00",
    "updatedAt": "2026-12-07T18:48:55+08:00"
  },
  "traceId": "0f2f02ab6c5b"
}
```

未通过审核、或已下架、或不存在，**统一 404**：

```json
{ "code": 40401, "message": "商品不存在或已下架", "traceId": "1709dbca784b" }
```

### 3.3 新增商品（传承人）

```http
POST {{baseUrl}}/inheritor/products
Authorization: Bearer {{inheritorToken}}
Content-Type: application/json

{
  "name": "双面绣·兰 屏风",
  "category": "CRAFT",
  "price": 1280.00,
  "stock": 5,
  "craft": "双面绣，正反异色",
  "meaning": "空谷幽兰",
  "notice": "榉木框，避免暴晒"
}
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 6,
    "name": "双面绣·兰 屏风",
    "craft": "双面绣，正反异色",
    "meaning": "空谷幽兰",
    "notice": "榉木框，避免暴晒",
    "price": 1280.00,
    "stock": 5,
    "sales": 0,
    "category": "CRAFT",
    "categoryLabel": "手工艺品",
    "inheritor": { "id": 1, "realName": "陈守拙", "styleSchool": "苏绣·平针" },
    "images": [],
    "auditStatus": "PENDING",
    "onShelf": false,
    "createdAt": "2026-12-07T18:49:50+08:00",
    "updatedAt": "2026-12-07T18:49:50+08:00"
  },
  "traceId": "4698dff42b34"
}
```

未审核就想上架：

```json
{ "code": 40901, "message": "审核通过后才能上架", "traceId": "1c8582bf6a47" }
```

`POST /inheritor/products` 与 `POST /inheritor/products/{id}` 入参相同，字段：

| 字段 | 必填 | 约束 |
|------|------|------|
| `name` | 是 | ≤ 100 字 |
| `price` | 是 | `0 ≤ price ≤ 99999999.99`，最多两位小数 |
| `stock` | 是 | `≥ 0` |
| `projectId` | 否 | 关联非遗项目，可空（个人创作） |
| `category` | 否 | `CRAFT`/`STATIONERY`/`ACCESSORY`/`CLOTHING`/`FOOD`/`OTHER`，空则返回 `null` 标签 |
| `cover` | 否 | ≤ 255 字符，建议相对路径 `/files/...` |
| `summary` | 否 | ≤ 500 字，列表卡片显示 |
| `description` | 否 | 富文本，≤ 20000 字 |
| `craft` / `meaning` / `notice` | 否 | 各 ≤ 1000 字 |

### 3.4 商品审核（管理员）

```http
POST {{baseUrl}}/admin/products/6/audit
Authorization: Bearer {{adminToken}}
Content-Type: application/json

{ "auditStatus": "PASSED", "reviewComment": "工艺描述完整" }
```

> 字段是 `auditStatus`（枚举），不是布尔的 `pass`。驳回时 `reviewComment` 必填。

```json
{
  "code": 0,
  "message": "ok",
  "data": { "id": 6, "auditStatus": "PASSED", "reviewComment": "工艺描述完整", "onShelf": false },
  "traceId": "..."
}
```

驳回不写理由：

```json
{ "code": 40001, "message": "驳回时必须填写审核意见", "traceId": "ad690098c407" }
```

### 3.5 加入购物车 / 购物车列表

```http
POST {{baseUrl}}/user/cart
Authorization: Bearer {{accessToken}}
Content-Type: application/json

{ "productId": 1, "quantity": 2 }
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 1,
    "productId": 1,
    "productName": "苏绣·缠枝莲团扇",
    "productCover": "/files/demo/product-fan.jpg",
    "price": 268.00,
    "stock": 12,
    "quantity": 2,
    "subtotal": 536.00,
    "inheritorId": 1,
    "inheritorName": "陈守拙",
    "auditStatus": "PASSED",
    "onShelf": true,
    "valid": true
  },
  "traceId": "16fac33d9726"
}
```

同一商品重复加入会**累加数量**（实测 4 + 2 = 6）。超过库存直接在加购阶段拦：

```json
{ "code": 40903, "message": "库存不足，当前仅剩 3 件", "traceId": "3d967e022239" }
```

购物车列表 `GET /user/cart` 是一个数组，不是分页：

```json
{
  "code": 0,
  "message": "ok",
  "data": [
    {
      "id": 2, "productId": 2, "productName": "双面绣·猫 摆件",
      "productCover": "/files/demo/product-cat.jpg",
      "price": 1980.00, "stock": 3, "quantity": 1, "subtotal": 1980.00,
      "inheritorId": 1, "inheritorName": "陈守拙",
      "auditStatus": "PASSED", "onShelf": true, "valid": true
    },
    {
      "id": 1, "productId": 1, "productName": "苏绣·缠枝莲团扇",
      "productCover": "/files/demo/product-fan.jpg",
      "price": 268.00, "stock": 12, "quantity": 2, "subtotal": 536.00,
      "inheritorId": 1, "inheritorName": "陈守拙",
      "auditStatus": "PASSED", "onShelf": true, "valid": true
    }
  ],
  "traceId": "e7349b5bef6d"
}
```

`valid` 为 `false` 表示商品已下架/被驳回/库存不足，**前端不要让它被勾选结算**，但仍要显示（否则用户不知道东西为什么消失）。

数量越界：

```json
{ "code": 40001, "message": "单次最多 99 件", "traceId": "a516325ae7ee" }
```

### 3.6 收货地址

```http
GET {{baseUrl}}/user/addresses
Authorization: Bearer {{accessToken}}
```

```json
{
  "code": 0,
  "message": "ok",
  "data": [
    {
      "id": 1,
      "receiverName": "演示用户",
      "phone": "13800000000",
      "regionCode": "330100",
      "regionText": "浙江省 杭州市 西湖区",
      "detail": "文三路 100 号 3 幢 501",
      "isDefault": true
    }
  ],
  "traceId": "96b0f4367365"
}
```

> `phone` 返回原值，**不做脱敏**：卖家要靠它联系买家、打印面单，脱敏会让交易链路断掉。
> 演示数据里的号码是 `13800000000` 这类假号码，不要当成真实用户信息处理。

新增地址 `POST /user/addresses`：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 3, "receiverName": "张三", "phone": "13912345678",
    "regionCode": "320500", "regionText": "江苏省 苏州市 姑苏区",
    "detail": "平江路 88 号 2 幢", "isDefault": false
  },
  "traceId": "4114414aff18"
}
```

> 新增返回的 `phone` 就是提交的值，列表也是原值——两处一致，无需区分。

### 3.7 创建订单（核心）

```http
POST {{baseUrl}}/user/orders
Authorization: Bearer {{accessToken}}
Content-Type: application/json

{ "addressId": 1, "cartItemIds": [1], "remark": "请用礼盒包装" }
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 1,
    "orderNo": "ORD20261207184947792303",
    "status": "PENDING_PAYMENT",
    "statusLabel": "待支付",
    "totalAmount": 536.00,
    "itemCount": 2,
    "inheritor": { "id": 1, "realName": "陈守拙", "styleSchool": "苏绣·平针" },
    "receiverName": "演示用户",
    "receiverPhone": "13800000000",
    "regionText": "浙江省 杭州市 西湖区",
    "receiverAddress": "文三路 100 号 3 幢 501",
    "remark": "请用礼盒包装",
    "items": [
      {
        "id": 1, "productId": 1, "productName": "苏绣·缠枝莲团扇",
        "productCover": "/files/demo/product-fan.jpg",
        "price": 268.00, "quantity": 2, "subtotal": 536.00
      }
    ],
    "expireAt": "2026-12-07T19:19:47+08:00",
    "createdAt": "2026-12-07T18:49:47+08:00"
  },
  "traceId": "9163659335f5"
}
```

关键点：

- `itemCount` 是**件数**（2 件），不是条目数（1 条）
- `expireAt` 是支付截止时间，前端据此做倒计时
- 收货信息是**下单时的快照**：之后改地址不会影响已下单的订单
- `receiverAddress` = `regionText` + `detail`，已拼好，前端直接显示

跨传承人：

```json
{ "code": 40001, "message": "不同传承人的商品请分开下单", "traceId": "697b84175e3b" }
```

下单时库存已被别人抢走：

```json
{ "code": 40903, "message": "商品「限量刺绣 试样」库存不足，仅剩 0 件", "traceId": "1350bf33e946" }
```

参数缺失：

```json
{ "code": 40001, "message": "请选择收货地址", "traceId": "2224770fab17" }
{ "code": 40001, "message": "请选择要结算的商品", "traceId": "159d57ad067f" }
```

### 3.8 支付 / 取消 / 确认收货

```http
POST {{baseUrl}}/user/orders/1/pay
Authorization: Bearer {{accessToken}}
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 1, "orderNo": "ORD20261207184947792303",
    "status": "PAID", "statusLabel": "已支付",
    "totalAmount": 536.00, "itemCount": 2,
    "paidAt": "2026-12-07T18:49:49+08:00",
    "expireAt": "2026-12-07T19:19:47+08:00",
    "createdAt": "2026-12-07T18:49:47+08:00"
  },
  "traceId": "..."
}
```

重复支付（**幂等性的边界**：不报 500，报 409 并说明当前状态）：

```json
{ "code": 40901, "message": "订单当前状态（已支付）不能支付", "traceId": "2438c6b33920" }
```

已超时被自动取消后再支付：

```json
{ "code": 40901, "message": "订单当前状态（已取消）不能支付", "traceId": "a596fc4fdcf7" }
```

取消成功后 `status` 变 `CANCELLED`、`cancelReason` 为 `"用户取消"`（超时自动取消时是 `"超时未支付"`），库存自动回补（实测 2 → 3）。

删除有订单记录的商品：

```json
{ "code": 40901, "message": "该商品已有订单记录，请改为下架", "traceId": "35d2bbfd04e4" }
```

### 3.9 发货（传承人）

```http
POST {{baseUrl}}/inheritor/orders/1/ship
Authorization: Bearer {{inheritorToken}}
Content-Type: application/json

{ "trackingNo": "SF1234567890" }
```

> 字段名是 `trackingNo`（运单号），可为空——线下发货后补是常见场景。

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 5, "orderNo": "ORD20261207185432379019",
    "status": "SHIPPED", "statusLabel": "已发货",
    "totalAmount": 268.00, "itemCount": 1,
    "inheritor": { "id": 1, "realName": "陈守拙", "styleSchool": "苏绣·平针" },
    "receiverName": "演示用户", "receiverPhone": "13800000000",
    "regionText": "浙江省 杭州市 西湖区",
    "receiverAddress": "文三路 100 号 3 幢 501",
    "items": [
      { "id": 5, "productId": 1, "productName": "苏绣·缠枝莲团扇",
        "productCover": "/files/demo/product-fan.jpg",
        "price": 268.00, "quantity": 1, "subtotal": 268.00 }
    ],
    "expireAt": "2026-12-07T19:24:32+08:00",
    "paidAt": "2026-12-07T18:54:32+08:00",
    "shippedAt": "2026-12-07T18:54:32+08:00",
    "trackingNo": "SF1234567890",
    "createdAt": "2026-12-07T18:54:32+08:00"
  },
  "traceId": "547f6f43739f"
}
```

状态不对时：

```json
{ "code": 40901, "message": "只有已支付的订单可以发货", "traceId": "8bc9d156c83e" }
{ "code": 40901, "message": "只有已发货的订单可以确认收货", "traceId": "49e397c6882e" }
```

### 3.10 订单列表（三种视角）

用户 `GET /user/orders?size=3`：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "records": [
      {
        "id": 3, "orderNo": "ORD20261207185025205247",
        "status": "PAID", "statusLabel": "已支付",
        "totalAmount": 99.00, "itemCount": 1,
        "inheritorId": 1, "inheritorName": "陈守拙",
        "firstProductName": "限量刺绣 试样",
        "createdAt": "2026-12-07T18:50:25+08:00",
        "expireAt": "2026-12-07T18:48:27+08:00"
      }
    ],
    "total": 4, "page": 1, "size": 3
  },
  "traceId": "..."
}
```

> 列表只有**首件商品**的名称与封面，且 `firstProductCover` 可能缺失（该商品没传封面）。要看全部明细请调详情接口。

后台 `GET /admin/orders?size=3` 结构相同，另外支持 `orderNo` 关键字模糊搜索。

### 3.11 后台商品详情（审核视角）

```http
GET {{baseUrl}}/admin/products/8
Authorization: Bearer {{adminToken}}
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 8, "name": "苏绣·竹 摆件（待驳）",
    "craft": "乱针绣", "meaning": "竹报平安", "notice": "避免受潮",
    "price": 680.00, "stock": 2, "sales": 0,
    "category": "CRAFT", "categoryLabel": "手工艺品",
    "inheritor": { "id": 1, "realName": "陈守拙", "styleSchool": "苏绣·平针" },
    "images": [],
    "auditStatus": "REJECTED",
    "reviewComment": "封面缺失，请补图后重新提交",
    "reviewedAt": "2026-12-07T18:51:51+08:00",
    "onShelf": false,
    "createdAt": "2026-12-07T18:51:51+08:00",
    "updatedAt": "2026-12-07T18:51:51+08:00"
  },
  "traceId": "97c269b5682f"
}
```

## 4. 错误码

| code | HTTP | 触发条件 | 前端处理建议 |
|------|------|----------|--------------|
| 40001 | 400 | 参数校验失败（缺地址、空条目、数量越界、驳回未填意见、价格为负） | 直接展示 `message`，定位到对应表单项 |
| 40101 | 401 | 未登录 / access 过期 | 先静默刷新，失败再跳登录 |
| 40301 | 403 | 角色不足（普通用户打后台、非传承人打工作台） | 隐藏入口；出现时提示"没有权限" |
| 40302 | 403 | 资源不属于当前账号（他人订单、他人商品） | 提示"只能操作自己的订单/商品"，并返回列表 |
| 40401 | 404 | 商品/订单/地址不存在，或商品未过审、已下架 | 详情页显示"内容不存在或已下架" |
| 40901 | 409 | 状态冲突（未过审就上架、重复支付、未支付就发货、未发货就收货、删有订单的商品） | 提示 `message` 并**刷新当前数据**，不要重试同一请求 |
| 40903 | 409 | 库存不足（加购即校验，或下单时被抢） | 提示剩余件数，引导改数量或下架该条 |

## 5. 状态与规则

### 商品状态机

```
新增 ──→ PENDING ──通过──→ PASSED ──上架──→ 售卖中（onShelf=true）
            │                  ↑                │
            └──驳回──→ REJECTED ┘（修改后回到 PENDING，需重新审核）
                                                   └──下架──→ onShelf=false

改「名称 / 封面 / 详情 / 价格」→ 任何状态都退回 PENDING 并自动下架
只改「库存」→ 不触发重审，状态不变
```

前台只返回 `auditStatus=PASSED && onShelf=true` 的商品；其余一律 404。

### 订单状态机

```
                    ┌── 取消（回补库存） ──→ CANCELLED
PENDING_PAYMENT ────┤
    │  30 分钟未支付 → 系统自动取消（cancel_reason=超时未支付）
    └── 支付 ──→ PAID ── 发货 ──→ SHIPPED ── 确认收货 ──→ COMPLETED
```

**没有退款路径**：`PAID` 之后只能往前走。

### 归属与权限

- 所有 `/user/**` 接口只认当前登录者，路径里**没有账号 ID 参数**，不存在"忘校验"的可能
- `/inheritor/**` 的资源按 `inheritor_profile.id` 归属校验：他人商品或订单 → `403 / 40302`
- `/admin/**` 只允许 `ADMIN`
- 越权实测：第二用户查他人订单 → `403 只能查看自己的订单`；另一传承人给别人的订单发货 → `403 只能操作自己的订单`

### 边界值

| 项 | 规则 |
|----|------|
| 分页 `size` | 上限 100，超出静默截断并记 warn |
| 购物车数量 | 1–99；加购时不得超过当前库存 |
| 单次结算条目 | 最多 50 条 |
| 金额 | `numeric(10,2)`，后端计算，两位小数 |
| 支付窗口 | 默认 30 分钟（`ORDER_TIMEOUT_MINUTES` 可配，演示可设 1） |
| 超时扫描 | 每 60 秒一次（`ORDER_SWEEP_INTERVAL_MS`），逐单独立事务 |
| 删除商品 | 存在订单明细时禁止删除，只能下架 |

### 三条容易被误解的规则

1. **"库存不足"有两个时机**：加购时（40903，`当前仅剩 N 件`）和下单时（40903，`商品「X」库存不足，仅剩 N 件`）。前端两处都要处理。
2. **下架商品仍在购物车里**，只是 `valid=false`；下单时会被拒。
3. **删除默认地址不会自动补一个新的默认地址**（实测确认）。前端在无默认地址时应引导用户先选地址，不能默认取第一条。

## 6. 前端实现建议

### 需要缓存的字典

- `category` 枚举 + `categoryLabel`：后端已在列表与详情里给出 `categoryLabel`，**不需要前端再维护一份中文映射**
- `OrderStatus` / `AuditStatus` 的 `statusLabel` 同理，直接显示

### 列表与搜索

- 商品列表建议滚动加载或页码分页（`size` 用 12/24）
- `keyword` 搜索防抖 300ms，且**必须 `encodeURIComponent`**
- 商品卡片字段够用：`cover` `name` `summary` `price` `stock` `inheritorName` `categoryLabel`
- `stock === 0` 建议显示"已售罄"并禁用加购，但**不要隐藏商品**（预售/补货场景仍要能被搜到）

### 字段处理

- 后端已格式化、前端直接显示：`categoryLabel` `statusLabel` `createdAt`/`paidAt`/`shippedAt`/`completedAt`（已带 `+08:00`）`receiverAddress`
- `price` / `totalAmount` / `subtotal` 是 JSON number，展示时统一 `toFixed(2)`，**不要用它做累加后再回传**
- `phone` 全链路返回原值，可直接用于展单与联系；展示时是否打码由前端按场景决定（如个人中心打码、面单不打码）
- `expireAt` 用于倒计时：用服务端时间与本地时间差做偏移，避免用户改系统时间把倒计时改乱

### 交互分支

- **加购**：成功后更新购物车角标；`40903` 时提示剩余件数并把数量选择器上限改成剩余库存
- **购物车**：`valid=false` 的行置灰、不可勾选，并给"移除"按钮
- **下单**：只提交 `cartItemIds`，金额与件数一律用后端返回的；提交按钮防重复点击（后端虽幂等，但会多建订单）
- **支付倒计时归零**：不要立即把订单标成已取消，先调一次详情接口确认真实状态（扫描任务有最长 60 秒延迟）
- **发货**：运单号可空，但建议表单提示"可后补"
- **审核**：驳回时前端必须做 `reviewComment` 非空校验，否则白跑一次 400

### 空态 / 加载态 / 错误态

- 购物车空态：引导去商城，不要只显示"暂无数据"
- 订单空态按状态分文案（"还没有待支付的订单" / "还没有买到的非遗好物"）
- 商品详情 `40401`：显示"该商品已下架或不存在"，并给"看看同类商品"入口（用 `category` 反查）
- 提交类操作失败后**必须刷新数据**：409 类错误的本质是"你看到的状态已经过期"

### 答辩演示脚本（按此顺序不会踩空）

1. 前台商品列表 → 详情（看工艺与寓意）
2. 加购 2 件 → 购物车改数量
3. 下单（记下 `orderNo` 与 `expireAt`）→ 库存减 2
4. 支付 → 传承人工作台发货 → 用户确认收货
5. 另下一单不支付，等 30 分钟（或把 `ORDER_TIMEOUT_MINUTES` 调成 1）演示自动取消与库存回补
6. 传承人新建商品 → 后台驳回 → 改价重提 → 通过 → 上架 → 前台可见
