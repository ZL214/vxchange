package com.vxchange.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public class OrderDtos {

    public record CreateReq(
            @NotNull(message = "请选择商品") Long productId,
            @NotBlank(message = "请选择交易方式") String mode,
            // 整号出售时没有租期，这里不做最小值校验，由服务层按交易方式判断
            Integer days
    ) {
    }

    public record PricePreview(double rent, double deposit, double total, double fee,
                               double sellerIncome, double depositRate) {
    }

    public record DeliverReq(
            @NotBlank(message = "请填写账号") String accountUser,
            @NotBlank(message = "请填写密码") String accountPwd,
            String note
    ) {
    }

    public record OrderVO(
            Long id, String orderNo, Long productId, String productImage,
            Long buyerId, String buyerName, Long sellerId, String sellerName,
            String mode, String titleSnapshot, String gameSnapshot, String serverSnapshot,
            Integer days, Double rentAmount, Double depositAmount, Double totalAmount,
            Double feeRate, Double feeAmount, Double sellerIncome, String status,
            Long payAt, Long deliverDeadline, Long deliverAt, Long acceptDeadline, Long rentEndAt,
            Long settledAt, Long afterSaleUntil, Integer extendUsed, Boolean reviewed,
            String cancelReason, Double refundAmount, String refundReason, Long refundAt,
            Long createdAt, String disputeNo, String disputeState, Boolean canReview,
            Boolean canApplyAfterSale
    ) {
    }

    public record TimelineItem(String text, Boolean happened, Long createdAt) {
    }

    public record AccountInfo(String accountUser, String accountPwd, String note,
                              Boolean visible, String tip) {
    }

    public record OrderDetail(OrderVO order, AccountInfo account,
                              List<TimelineItem> timeline,
                              DisputeDtos.DisputeVO dispute) {
    }

    public record CancelReq(String reason) {
    }
}
