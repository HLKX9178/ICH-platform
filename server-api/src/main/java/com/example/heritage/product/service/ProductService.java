package com.example.heritage.product.service;

import com.example.heritage.account.entity.InheritorProfile;
import com.example.heritage.account.repository.InheritorProfileRepository;
import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.page.PageRequests;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.heritage.entity.HeritageProject;
import com.example.heritage.heritage.repository.HeritageProjectRepository;
import com.example.heritage.heritage.vo.InheritorBriefVO;
import com.example.heritage.order.repository.OrderItemRepository;
import com.example.heritage.product.dto.ProductAuditDTO;
import com.example.heritage.product.dto.ProductImageSaveDTO;
import com.example.heritage.product.dto.ProductSaveDTO;
import com.example.heritage.product.dto.ProductShelfDTO;
import com.example.heritage.product.entity.Product;
import com.example.heritage.product.entity.ProductImage;
import com.example.heritage.product.enums.ProductCategory;
import com.example.heritage.product.repository.ProductImageRepository;
import com.example.heritage.product.repository.ProductRepository;
import com.example.heritage.product.vo.ProductDetailVO;
import com.example.heritage.product.vo.ProductImageVO;
import com.example.heritage.product.vo.ProductListVO;
import com.example.heritage.security.SecurityUtils;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 商品：前台浏览、传承人维护、后台审核。
 *
 * <p>前台条件写死在 Service：{@code auditStatus = PASSED} 且 {@code onShelf = true}。
 * 两个条件缺一不可——只判审核会让下架商品继续被搜到，只判上架会让未审商品直接卖。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;
    private final InheritorProfileRepository inheritorProfileRepository;
    private final HeritageProjectRepository projectRepository;
    private final OrderItemRepository orderItemRepository;

    // ---------------------------------------------------------------
    // 前台
    // ---------------------------------------------------------------

    @Transactional(readOnly = true)
    public PageResult<ProductListVO> publicPage(Long projectId, Long inheritorId, ProductCategory category,
                                                String keyword, String sort, int page, int size) {
        Specification<Product> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("auditStatus"), AuditStatus.PASSED));
            predicates.add(cb.equal(root.get("onShelf"), true));
            if (projectId != null) {
                predicates.add(cb.equal(root.get("projectId"), projectId));
            }
            if (inheritorId != null) {
                predicates.add(cb.equal(root.get("inheritorId"), inheritorId));
            }
            if (category != null) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (StringUtils.hasText(keyword)) {
                predicates.add(cb.like(cb.lower(root.get("name")),
                        "%" + keyword.trim().toLowerCase() + "%"));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return pageOf(spec, page, size, resolveSort(sort));
    }

    @Transactional(readOnly = true)
    public ProductDetailVO publicDetail(Long id) {
        Product product = productRepository.findById(id)
                .filter(item -> item.getAuditStatus() == AuditStatus.PASSED && Boolean.TRUE.equals(item.getOnShelf()))
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "商品不存在或已下架"));
        return assemble(product);
    }

    // ---------------------------------------------------------------
    // 传承人工作台
    // ---------------------------------------------------------------

    @Transactional(readOnly = true)
    public PageResult<ProductListVO> mine(AuditStatus auditStatus, int page, int size) {
        InheritorProfile profile = myProfile();
        Specification<Product> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("inheritorId"), profile.getId()));
            if (auditStatus != null) {
                predicates.add(cb.equal(root.get("auditStatus"), auditStatus));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return pageOf(spec, page, size, Sort.by(Sort.Direction.DESC, "id"));
    }

    @Transactional(readOnly = true)
    public ProductDetailVO myDetail(Long id) {
        return assemble(requireOwnProduct(id, myProfile()));
    }

    @Transactional
    public ProductDetailVO create(ProductSaveDTO dto) {
        InheritorProfile profile = myProfile();
        if (profile.getAuditStatus() != AuditStatus.PASSED) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "档案通过审核后才能上架商品");
        }
        requireProjectExists(dto.projectId());

        Product product = new Product();
        product.setInheritorId(profile.getId());
        apply(product, dto);
        product.setAuditStatus(AuditStatus.PENDING);
        product.setOnShelf(false);
        productRepository.save(product);

        log.info("新增商品 id={} name={} 作者={}", product.getId(), product.getName(), profile.getRealName());
        return assemble(product);
    }

    /**
     * 修改商品。
     *
     * <p>只有"会被审核的内容"变了才退回待审核：标题、封面、详情、价格。
     * 改库存不该触发重审——库存每天都在变，若每次都要等审核，商品等于下架了。</p>
     *
     * <p>退回待审核时同时强制下架：否则会出现"待审核但仍在售"的矛盾状态，
     * 而审核的对象正是被改掉的那部分内容。</p>
     *
     * @return 详情，其中 {@code auditStatus} 可能已变为 PENDING
     */
    @Transactional
    public ProductDetailVO update(Long id, ProductSaveDTO dto) {
        Product product = requireOwnProduct(id, myProfile());
        requireProjectExists(dto.projectId());

        boolean needReaudit = contentChanged(product, dto);
        apply(product, dto);

        if (needReaudit && product.getAuditStatus() != AuditStatus.PENDING) {
            product.setAuditStatus(AuditStatus.PENDING);
            product.setOnShelf(false);
            product.setReviewerId(null);
            product.setReviewedAt(null);
            product.setReviewComment(null);
            log.info("商品 {} 关键内容变更，退回待审核并下架", id);
        }
        return assemble(product);
    }

    /**
     * 删除商品。
     *
     * <p>已产生订单的商品不允许删除：订单明细是快照，删了商品不影响历史订单展示，
     * 但传承人端会失去"这件东西曾经卖过"的记录。要停售请用下架。</p>
     */
    @Transactional
    public void delete(Long id) {
        Product product = requireOwnProduct(id, myProfile());
        if (orderItemRepository.existsByProductId(id)) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "该商品已有订单记录，请改为下架");
        }
        productRepository.delete(product);
        log.info("删除商品 id={} name={}", id, product.getName());
    }

    @Transactional
    public List<ProductImageVO> saveImages(Long id, ProductImageSaveDTO dto) {
        requireOwnProduct(id, myProfile());
        productImageRepository.deleteByProductId(id);

        List<ProductImageSaveDTO.Item> items = dto.items() == null ? List.of() : dto.items();
        List<ProductImage> entities = new ArrayList<>();
        for (int index = 0; index < items.size(); index++) {
            ProductImageSaveDTO.Item item = items.get(index);
            ProductImage image = new ProductImage();
            image.setProductId(id);
            image.setUrl(item.url().trim());
            image.setCaption(item.caption());
            image.setSortOrder(item.sortOrder() != null ? item.sortOrder() : index);
            entities.add(image);
        }
        productImageRepository.saveAll(entities);
        return entities.stream().map(ProductImageVO::from).toList();
    }

    /**
     * 上架 / 下架。
     *
     * <p>上架要求审核通过；库存为 0 也允许上架（可预售/可预定），
     * 但前台会显示"暂时售罄"，下单会被库存校验拒绝。</p>
     */
    @Transactional
    public void shelf(Long id, ProductShelfDTO dto) {
        Product product = requireOwnProduct(id, myProfile());
        if (Boolean.TRUE.equals(dto.onShelf()) && product.getAuditStatus() != AuditStatus.PASSED) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "审核通过后才能上架");
        }
        product.setOnShelf(dto.onShelf());
        log.info("商品 {} 上架状态变更为 {}", id, dto.onShelf());
    }

    // ---------------------------------------------------------------
    // 后台
    // ---------------------------------------------------------------

    @Transactional(readOnly = true)
    public PageResult<ProductListVO> adminPage(AuditStatus auditStatus, String keyword, int page, int size) {
        Specification<Product> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (auditStatus != null) {
                predicates.add(cb.equal(root.get("auditStatus"), auditStatus));
            }
            if (StringUtils.hasText(keyword)) {
                predicates.add(cb.like(cb.lower(root.get("name")),
                        "%" + keyword.trim().toLowerCase() + "%"));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return pageOf(spec, page, size, Sort.by(Sort.Direction.DESC, "id"));
    }

    @Transactional(readOnly = true)
    public ProductDetailVO adminDetail(Long id) {
        return assemble(requireProduct(id));
    }

    /**
     * 审核商品。
     *
     * <p>驳回时强制下架：被驳回还在货架上是最糟糕的组合，用户点进去就是"已下架"。</p>
     */
    @Transactional
    public ProductDetailVO audit(Long id, ProductAuditDTO dto) {
        if (dto.auditStatus() == AuditStatus.PENDING) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "审核结论只能是 PASSED 或 REJECTED");
        }
        if (dto.auditStatus() == AuditStatus.REJECTED && !StringUtils.hasText(dto.reviewComment())) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "驳回时必须填写审核意见");
        }

        Product product = requireProduct(id);
        product.setAuditStatus(dto.auditStatus());
        product.setReviewerId(SecurityUtils.currentAccountId());
        product.setReviewedAt(Instant.now());
        product.setReviewComment(dto.reviewComment());
        if (dto.auditStatus() == AuditStatus.REJECTED) {
            product.setOnShelf(false);
        }
        log.info("商品审核 id={} 结论={} 审核人={}", id, dto.auditStatus(), product.getReviewerId());
        return assemble(product);
    }

    // ---------------------------------------------------------------
    // 内部
    // ---------------------------------------------------------------

    private InheritorProfile myProfile() {
        return inheritorProfileRepository.findByAccountId(SecurityUtils.currentAccountId())
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "尚未提交传承人入驻申请"));
    }

    private Product requireOwnProduct(Long id, InheritorProfile profile) {
        Product product = requireProduct(id);
        if (!Objects.equals(product.getInheritorId(), profile.getId())) {
            throw BizException.of(ErrorCode.NOT_OWNER, "只能操作自己的商品");
        }
        return product;
    }

    private Product requireProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "商品不存在"));
    }

    private void requireProjectExists(Long projectId) {
        if (projectId != null && !projectRepository.existsById(projectId)) {
            throw BizException.of(ErrorCode.NOT_FOUND, "所属项目不存在");
        }
    }

    /** 判断"会被审核的那部分"是否变化：标题、封面、详情、价格 */
    private boolean contentChanged(Product product, ProductSaveDTO dto) {
        return !Objects.equals(product.getName(), dto.name().trim())
                || !Objects.equals(product.getCover(), dto.cover())
                || !Objects.equals(product.getDescription(), dto.description())
                || !samePrice(product.getPrice(), dto.price());
    }

    private boolean samePrice(BigDecimal left, BigDecimal right) {
        return left != null && right != null && left.compareTo(right) == 0;
    }

    private void apply(Product product, ProductSaveDTO dto) {
        product.setProjectId(dto.projectId());
        product.setName(dto.name().trim());
        product.setCategory(dto.category());
        product.setCover(dto.cover());
        product.setSummary(dto.summary());
        product.setDescription(dto.description());
        product.setCraft(dto.craft());
        product.setMeaning(dto.meaning());
        product.setNotice(dto.notice());
        // 统一保留两位小数，避免 268 与 268.00 在响应里来回变化
        product.setPrice(dto.price().setScale(2, java.math.RoundingMode.HALF_UP));
        product.setStock(dto.stock());
    }

    private Sort resolveSort(String sort) {
        String key = sort == null ? "NEWEST" : sort.trim().toUpperCase();
        return switch (key) {
            case "SALES" -> Sort.by(Sort.Order.desc("sales"), Sort.Order.desc("id"));
            case "PRICE_ASC" -> Sort.by(Sort.Order.asc("price"), Sort.Order.desc("id"));
            case "PRICE_DESC" -> Sort.by(Sort.Order.desc("price"), Sort.Order.desc("id"));
            // 非法值不报错：排序是展示细节，前端传错不该让用户看到 400
            default -> Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
        };
    }

    private PageResult<ProductListVO> pageOf(Specification<Product> spec, int page, int size, Sort sort) {
        Page<Product> result = productRepository.findAll(spec, PageRequests.of(page, size, sort));
        List<Product> products = result.getContent();

        Map<Long, String> projectNames = loadProjectNames(products.stream()
                .map(Product::getProjectId).filter(Objects::nonNull).distinct().toList());
        Map<Long, String> inheritorNames = loadInheritorNames(products.stream()
                .map(Product::getInheritorId).distinct().toList());

        List<ProductListVO> records = products.stream()
                .map(product -> ProductListVO.of(product,
                        product.getProjectId() == null ? null : projectNames.get(product.getProjectId()),
                        inheritorNames.get(product.getInheritorId())))
                .toList();
        return PageResult.of(records, result.getTotalElements(), result.getNumber() + 1, result.getSize());
    }

    private ProductDetailVO assemble(Product product) {
        String projectName = product.getProjectId() == null ? null
                : projectRepository.findById(product.getProjectId())
                .map(HeritageProject::getName).orElse(null);

        InheritorBriefVO inheritor = inheritorProfileRepository.findById(product.getInheritorId())
                .map(InheritorBriefVO::from).orElse(null);

        List<ProductImageVO> images = productImageRepository
                .findByProductIdOrderBySortOrderAscIdAsc(product.getId())
                .stream().map(ProductImageVO::from).toList();

        return ProductDetailVO.of(product, projectName, inheritor, images);
    }

    private Map<Long, String> loadProjectNames(Collection<Long> projectIds) {
        Map<Long, String> names = new HashMap<>();
        if (projectIds.isEmpty()) {
            return names;
        }
        for (HeritageProject project : projectRepository.findAllById(projectIds)) {
            names.put(project.getId(), project.getName());
        }
        return names;
    }

    private Map<Long, String> loadInheritorNames(Collection<Long> inheritorIds) {
        if (inheritorIds.isEmpty()) {
            return new HashMap<>();
        }
        return inheritorProfileRepository.findAllById(inheritorIds).stream()
                .collect(Collectors.toMap(InheritorProfile::getId, InheritorProfile::getRealName,
                        (left, right) -> left));
    }
}
