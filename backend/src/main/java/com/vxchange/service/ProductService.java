package com.vxchange.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.vxchange.common.BizException;
import com.vxchange.common.BizId;
import com.vxchange.common.MoneyUtil;
import com.vxchange.common.St;
import com.vxchange.dto.ProductDtos;
import com.vxchange.dto.ReviewDtos;
import com.vxchange.entity.*;
import com.vxchange.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("MM-dd HH:mm")
            .withZone(ZoneId.systemDefault());

    private final ProductMapper productMapper;
    private final ProductImageMapper imageMapper;
    private final ProductAuditLogMapper auditMapper;
    private final UserMapper userMapper;
    private final OrderMapper orderMapper;
    private final ReviewMapper reviewMapper;
    private final SysConfigService configService;
    private final NotifyService notifyService;

    /* ==================== 卖家：发布 / 编辑 ==================== */

    @Transactional
    public Long save(Long sellerId, Long productId, ProductDtos.SaveReq req) {
        validatePrice(req.type(), req.price(), req.rentDay());
        long now = System.currentTimeMillis();
        Product product;
        boolean criticalChanged = true;

        if (productId == null) {
            product = new Product();
            product.setProductNo(BizId.productNo());
            product.setSellerId(sellerId);
            product.setStatus(St.PROD_PENDING);
            product.setViewCount(0);
            product.setTradeCount(0);
            product.setCreatedAt(now);
            product.setDepositRate(configService.getDouble(SysConfigService.DEPOSIT_RATE) / 100);
            apply(product, req);
            product.setUpdatedAt(now);
            productMapper.insert(product);
            audit(product.getId(), "SUBMIT", sellerId, null, "提交发布申请");
        } else {
            product = requireOwner(productId, sellerId);
            if (St.PROD_TRADING.equals(product.getStatus())) {
                throw new BizException("商品正在交易中，暂时不能修改");
            }
            criticalChanged = criticalChanged(product, req);
            apply(product, req);
            product.setUpdatedAt(now);
            if (criticalChanged) {
                product.setStatus(St.PROD_PENDING);
                product.setRejectReason(null);
                product.setPublishedAt(null);
            }
            productMapper.updateById(product);
            audit(product.getId(), "EDIT", sellerId, null,
                    criticalChanged ? "修改关键信息，重新进入审核" : "仅修改描述，无需重新审核");
        }

        imageMapper.delete(new LambdaQueryWrapper<ProductImage>().eq(ProductImage::getProductId, product.getId()));
        if (req.images() != null) {
            int sort = 0;
            for (String url : req.images()) {
                if (url == null || url.isBlank()) {
                    continue;
                }
                ProductImage image = new ProductImage();
                image.setProductId(product.getId());
                image.setUrl(url);
                image.setSort(sort++);
                imageMapper.insert(image);
            }
        }

        if (productId == null) {
            notifyService.push(sellerId, "发布成功，等待审核",
                    "《" + product.getTitle() + "》已提交，管理员审核通过后即可在市场上展示。", "/seller/products");
        }
        return product.getId();
    }

    private void validatePrice(String type, Double price, Double rentDay) {
        if (St.MODE_SALE.equals(type) || "BOTH".equals(type)) {
            if (price == null || price <= 0) {
                throw new BizException("请填写有效的出售价格");
            }
        }
        if (St.MODE_RENT.equals(type) || "BOTH".equals(type)) {
            if (rentDay == null || rentDay <= 0) {
                throw new BizException("请填写有效的日租金");
            }
        }
    }

    private void apply(Product product, ProductDtos.SaveReq req) {
        product.setTitle(req.title().trim());
        product.setGame(req.game());
        product.setServer(req.server());
        product.setType(req.type());
        product.setPrice("RENT".equals(req.type()) ? null : req.price());
        product.setRentDay("SALE".equals(req.type()) ? null : req.rentDay());
        product.setLevel(req.level());
        product.setRankName(req.rankName());
        product.setHeroes(req.heroes() == null ? 0 : req.heroes());
        product.setSkins(req.skins() == null ? 0 : req.skins());
        product.setBindInfo(req.bindInfo());
        product.setBanInfo(req.banInfo());
        product.setDescription(req.description());
    }

    /** 价格、游戏、区服、类型、账号资料变化都要重新审核 */
    private boolean criticalChanged(Product old, ProductDtos.SaveReq req) {
        return !Objects.equals(old.getTitle(), req.title())
                || !Objects.equals(old.getGame(), req.game())
                || !Objects.equals(old.getServer(), req.server())
                || !Objects.equals(old.getType(), req.type())
                || !Objects.equals(old.getPrice(), req.price())
                || !Objects.equals(old.getRentDay(), req.rentDay())
                || !Objects.equals(old.getLevel(), req.level())
                || !Objects.equals(old.getRankName(), req.rankName())
                || !Objects.equals(old.getBindInfo(), req.bindInfo())
                || !Objects.equals(old.getBanInfo(), req.banInfo());
    }

    private Product requireOwner(Long productId, Long sellerId) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new BizException(404, "商品不存在");
        }
        if (!product.getSellerId().equals(sellerId)) {
            throw new BizException(403, "只能操作自己发布的商品");
        }
        if (St.PROD_SOLD.equals(product.getStatus())) {
            throw new BizException("该账号已售出，不能再修改");
        }
        return product;
    }

    private void audit(Long productId, String action, Long operatorId, String reason, String detail) {
        ProductAuditLog log = new ProductAuditLog();
        log.setProductId(productId);
        log.setAction(action);
        log.setOperatorId(operatorId);
        log.setReason(reason);
        log.setDetail(detail);
        log.setCreatedAt(System.currentTimeMillis());
        auditMapper.insert(log);
    }

    /* ==================== 卖家：上下架 ==================== */

    public void offShelf(Long productId, Long sellerId) {
        Product product = requireOwner(productId, sellerId);
        if (St.PROD_TRADING.equals(product.getStatus())) {
            throw new BizException("交易中不能下架");
        }
        product.setStatus(St.PROD_OFF_SHELF);
        product.setUpdatedAt(System.currentTimeMillis());
        productMapper.updateById(product);
        audit(productId, "OFF_SHELF", sellerId, null, "卖家主动下架");
    }

    public void onShelf(Long productId, Long sellerId) {
        Product product = requireOwner(productId, sellerId);
        if (!St.PROD_OFF_SHELF.equals(product.getStatus()) && !St.PROD_PAUSED.equals(product.getStatus())) {
            throw new BizException("当前状态不能直接上架");
        }
        product.setStatus(St.PROD_ON_SALE);
        product.setPublishedAt(System.currentTimeMillis());
        product.setUpdatedAt(System.currentTimeMillis());
        productMapper.updateById(product);
        audit(productId, "ON_SHELF", sellerId, null, "卖家重新上架");
    }

    /* ==================== 查询 ==================== */

    public List<ProductDtos.ProductVO> myProducts(Long sellerId, String status) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<Product>()
                .eq(Product::getSellerId, sellerId)
                .orderByDesc(Product::getUpdatedAt);
        if (status != null && !status.isBlank() && !"ALL".equals(status)) {
            wrapper.eq(Product::getStatus, status);
        }
        List<Product> list = productMapper.selectList(wrapper);
        return toVOs(list);
    }

    public Page<ProductDtos.ProductVO> market(ProductDtos.MarketQuery query) {
        int current = query.page() == null || query.page() < 1 ? 1 : query.page();
        int size = query.size() == null || query.size() < 1 ? 12 : Math.min(query.size(), 60);

        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<Product>()
                .eq(Product::getStatus, St.PROD_ON_SALE);
        if (query.keyword() != null && !query.keyword().isBlank()) {
            String kw = query.keyword().trim();
            wrapper.and(w -> w.like(Product::getTitle, kw)
                    .or().like(Product::getServer, kw)
                    .or().like(Product::getDescription, kw));
        }
        if (query.game() != null && !query.game().isBlank() && !"全部".equals(query.game())) {
            wrapper.eq(Product::getGame, query.game());
        }
        if (query.server() != null && !query.server().isBlank()) {
            wrapper.like(Product::getServer, query.server());
        }
        if (query.type() != null && !query.type().isBlank() && !"ALL".equals(query.type())) {
            wrapper.in(Product::getType, query.type(), "BOTH");
        }
        if (query.minPrice() != null) {
            wrapper.ge(Product::getPrice, query.minPrice());
        }
        if (query.maxPrice() != null) {
            wrapper.le(Product::getPrice, query.maxPrice());
        }
        String sort = query.sort() == null ? "latest" : query.sort();
        switch (sort) {
            case "priceAsc" -> wrapper.orderByAsc(Product::getPrice);
            case "priceDesc" -> wrapper.orderByDesc(Product::getPrice);
            default -> wrapper.orderByDesc(Product::getPublishedAt);
        }

        Page<Product> page = productMapper.selectPage(Page.of(current, size), wrapper);
        Page<ProductDtos.ProductVO> result = Page.of(current, size, page.getTotal());
        result.setRecords(toVOs(page.getRecords()));
        return result;
    }

    /** 商品管理视角：只有卖家本人或管理员可以查看（含待审核、驳回原因） */
    public ProductDtos.ProductDetail manageDetail(Long productId, Long userId) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new BizException(404, "商品不存在");
        }
        User user = userMapper.selectById(userId);
        boolean admin = user != null && St.ROLE_ADMIN.equals(user.getRole());
        if (!admin && !product.getSellerId().equals(userId)) {
            throw new BizException(403, "只能查看自己的商品");
        }
        return detail(productId, userId);
    }

    public ProductDtos.ProductDetail detail(Long productId, Long viewerId) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new BizException(404, "商品不存在或已下架");
        }
        if (St.PROD_PENDING.equals(product.getStatus()) || St.PROD_DRAFT.equals(product.getStatus())) {
            if (viewerId == null || (!viewerId.equals(product.getSellerId()) && !isAdmin(viewerId))) {
                throw new BizException(403, "该商品还在审核中");
            }
        }
        if (viewerId != null && !viewerId.equals(product.getSellerId())) {
            Product update = new Product();
            update.setId(productId);
            update.setViewCount((product.getViewCount() == null ? 0 : product.getViewCount()) + 1);
            productMapper.updateById(update);
            product.setViewCount(update.getViewCount());
        }

        User seller = userMapper.selectById(product.getSellerId());
        List<Review> reviews = reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                .eq(Review::getSellerId, product.getSellerId())
                .orderByDesc(Review::getCreatedAt)
                .last("limit 10"));
        Double avg = reviews.stream().mapToInt(Review::getStar).average().orElse(5.0);

        ProductDtos.SellerBrief sellerBrief = new ProductDtos.SellerBrief(
                seller.getId(), seller.getNickname(), seller.getAvatar(), seller.getRating(),
                seller.getDealCount(),
                productMapper.selectCount(new LambdaQueryWrapper<Product>()
                        .eq(Product::getSellerId, seller.getId())
                        .eq(Product::getStatus, St.PROD_SOLD)).intValue(),
                seller.getCreatedAt()
        );
        return new ProductDtos.ProductDetail(toVO(product, seller), sellerBrief, toReviewVOs(reviews));
    }

    private boolean isAdmin(Long userId) {
        User user = userMapper.selectById(userId);
        return user != null && St.ROLE_ADMIN.equals(user.getRole());
    }

    public List<ProductDtos.ProductVO> hotProducts(int limit) {
        List<Product> list = productMapper.selectList(new LambdaQueryWrapper<Product>()
                .eq(Product::getStatus, St.PROD_ON_SALE)
                .orderByDesc(Product::getTradeCount)
                .last("limit " + limit));
        return toVOs(list);
    }

    /* ==================== 管理员审核 ==================== */

    public List<ProductDtos.AuditItem> auditQueue(String status) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<Product>()
                .orderByAsc(Product::getUpdatedAt);
        if (status == null || status.isBlank()) {
            wrapper.eq(Product::getStatus, St.PROD_PENDING);
        } else {
            wrapper.eq(Product::getStatus, status);
        }
        List<Product> products = productMapper.selectList(wrapper);
        List<ProductDtos.AuditItem> items = new ArrayList<>();
        for (Product product : products) {
            List<ProductAuditLog> logs = auditMapper.selectList(new LambdaQueryWrapper<ProductAuditLog>()
                    .eq(ProductAuditLog::getProductId, product.getId())
                    .orderByAsc(ProductAuditLog::getCreatedAt));
            List<String> history = logs.stream()
                    .map(l -> FMT.format(Instant.ofEpochMilli(l.getCreatedAt())) + " · "
                            + actionName(l.getAction())
                            + (l.getReason() == null ? "" : " · " + l.getReason()))
                    .toList();
            User seller = userMapper.selectById(product.getSellerId());
            items.add(new ProductDtos.AuditItem(toVO(product, seller),
                    seller == null ? "未知" : seller.getNickname(), history));
        }
        return items;
    }

    private String actionName(String action) {
        return switch (action) {
            case "SUBMIT" -> "提交审核";
            case "APPROVE" -> "审核通过";
            case "REJECT" -> "审核驳回";
            case "EDIT" -> "修改信息";
            case "ON_SHELF" -> "上架";
            case "OFF_SHELF" -> "下架";
            default -> action;
        };
    }

    @Transactional
    public void approve(Long productId, Long adminId) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new BizException(404, "商品不存在");
        }
        if (!St.PROD_PENDING.equals(product.getStatus()) && !St.PROD_REJECTED.equals(product.getStatus())) {
            throw new BizException("该商品当前不在待审核状态");
        }
        product.setStatus(St.PROD_ON_SALE);
        product.setRejectReason(null);
        product.setPublishedAt(System.currentTimeMillis());
        product.setUpdatedAt(System.currentTimeMillis());
        productMapper.updateById(product);
        audit(productId, "APPROVE", adminId, null, "审核通过");
        notifyService.push(product.getSellerId(), "商品审核通过",
                "《" + product.getTitle() + "》已上架，买家现在可以看到它了。", "/seller/products");
    }

    @Transactional
    public void reject(Long productId, Long adminId, String reason) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new BizException(404, "商品不存在");
        }
        product.setStatus(St.PROD_REJECTED);
        product.setRejectReason(reason);
        product.setUpdatedAt(System.currentTimeMillis());
        productMapper.updateById(product);
        audit(productId, "REJECT", adminId, reason, "审核驳回");
        notifyService.push(product.getSellerId(), "商品审核未通过",
                "《" + product.getTitle() + "》被驳回：" + reason + "，修改后可重新提交。", "/seller/products");
    }

    @Transactional
    public void adminOffShelf(Long productId, Long adminId, String reason) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new BizException(404, "商品不存在");
        }
        product.setStatus(St.PROD_OFF_SHELF);
        product.setUpdatedAt(System.currentTimeMillis());
        productMapper.updateById(product);
        audit(productId, "OFF_SHELF", adminId, reason, "管理员强制下架");
        notifyService.push(product.getSellerId(), "商品被下架",
                "《" + product.getTitle() + "》已被平台下架：" + (reason == null ? "违反平台规则" : reason), "/seller/products");
    }

    /* ==================== 转换 ==================== */

    public List<ProductDtos.ProductVO> toVOs(List<Product> products) {
        if (products.isEmpty()) {
            return List.of();
        }
        Set<Long> sellerIds = products.stream().map(Product::getSellerId).collect(Collectors.toSet());
        Map<Long, User> sellers = userMapper.selectBatchIds(sellerIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));
        return products.stream().map(p -> toVO(p, sellers.get(p.getSellerId()))).toList();
    }

    public ProductDtos.ProductVO toVO(Product product, User seller) {
        List<String> images = imageMapper.selectList(new LambdaQueryWrapper<ProductImage>()
                        .eq(ProductImage::getProductId, product.getId())
                        .orderByAsc(ProductImage::getSort))
                .stream().map(ProductImage::getUrl).toList();
        long reviewCount = reviewMapper.selectCount(new LambdaQueryWrapper<Review>()
                .eq(Review::getProductId, product.getId()));
        return new ProductDtos.ProductVO(
                product.getId(), product.getProductNo(), product.getSellerId(),
                seller == null ? "未知卖家" : seller.getNickname(),
                seller == null ? 5.0 : seller.getRating(),
                seller == null ? 0 : seller.getDealCount(),
                product.getTitle(), product.getGame(), product.getServer(), product.getType(),
                product.getPrice(), product.getRentDay(), product.getDepositRate(),
                product.getLevel(), product.getRankName(), product.getHeroes(), product.getSkins(),
                product.getBindInfo(), product.getBanInfo(), product.getDescription(),
                product.getStatus(), product.getRejectReason(), product.getViewCount(),
                product.getTradeCount(), images, product.getCreatedAt(), product.getPublishedAt(),
                reviewCount, seller == null ? 5.0 : seller.getRating()
        );
    }

    private List<ReviewDtos.ReviewVO> toReviewVOs(List<Review> reviews) {
        if (reviews.isEmpty()) {
            return List.of();
        }
        Map<Long, User> buyers = userMapper.selectBatchIds(
                        reviews.stream().map(Review::getBuyerId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(User::getId, u -> u));
        return reviews.stream().map(r -> {
            User buyer = buyers.get(r.getBuyerId());
            boolean anonymous = r.getAnonymous() != null && r.getAnonymous() == 1;
            return new ReviewDtos.ReviewVO(r.getId(), r.getOrderId(), r.getProductId(), null,
                    r.getBuyerId(), anonymous ? "匿名用户" : (buyer == null ? "买家" : buyer.getNickname()),
                    anonymous ? null : (buyer == null ? null : buyer.getAvatar()),
                    r.getStar(), r.getContent(), split(r.getTags()), split(r.getImages()),
                    r.getReply(), r.getReplyAt(), anonymous, r.getCreatedAt());
        }).toList();
    }

    private List<String> split(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        return Arrays.stream(text.split(",")).filter(s -> !s.isBlank()).toList();
    }

    /** 计算押金：日租金 × 天数 × 押金比例 */
    public double calcDeposit(double rentDay, int days) {
        double rate = configService.getDouble(SysConfigService.DEPOSIT_RATE) / 100;
        return MoneyUtil.multiply(MoneyUtil.multiply(rentDay, (double) days), rate);
    }
}
