package com.vxchange.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public class ProductDtos {

    public record SaveReq(
            @NotBlank(message = "请填写商品标题") @Size(max = 60, message = "标题最多 60 字")
            String title,
            @NotBlank(message = "请选择游戏") String game,
            @NotBlank(message = "请填写区服") String server,
            @NotBlank(message = "请选择交易方式") String type,
            Double price,
            Double rentDay,
            String level,
            String rankName,
            Integer heroes,
            Integer skins,
            String bindInfo,
            String banInfo,
            @NotBlank(message = "请填写账号描述") String description,
            List<String> images
    ) {
    }

    public record RejectReq(@NotBlank(message = "请填写驳回理由") String reason) {
    }

    public record ProductVO(
            Long id, String productNo, Long sellerId, String sellerName, Double sellerRating,
            Integer sellerDeals, String title, String game, String server, String type,
            Double price, Double rentDay, Double depositRate, String level, String rankName,
            Integer heroes, Integer skins, String bindInfo, String banInfo, String description,
            String status, String rejectReason, Integer viewCount, Integer tradeCount,
            List<String> images, Long createdAt, Long publishedAt, Long reviewCount, Double avgStar
    ) {
    }

    public record SellerBrief(Long id, String nickname, String avatar, Double rating,
                              Integer dealCount, Integer sellCount, Long joinedAt) {
    }

    public record ProductDetail(ProductVO product, SellerBrief seller,
                                List<ReviewDtos.ReviewVO> reviews) {
    }

    public record MarketQuery(String keyword, String game, String server, String type,
                              Double minPrice, Double maxPrice, String sort,
                              Integer page, Integer size) {
    }

    public record AuditItem(ProductVO product, String sellerName, List<String> auditHistory) {
    }

    public record StatsVO(long onSale, long totalOrders, double gmv, double fee,
                          double disputeRate, long pendingProducts, double pendingWithdraw,
                          long todayOrders, double todayGmv, long activeUsers,
                          double pooledAmount, List<DailyPoint> daily) {
    }

    public record DailyPoint(String label, double gmv, long orders) {
    }

    public record ConfigReq(java.util.Map<String, String> values) {
    }

    public record NoticeReq(@NotNull(message = "请填写标题") String title,
                            @NotNull(message = "请填写内容") String content) {
    }
}
