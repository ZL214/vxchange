package com.vxchange.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public class DisputeDtos {

    public record CreateReq(
            @NotBlank(message = "请选择申诉原因") String reason,
            @NotBlank(message = "请描述遇到的问题") String description,
            List<String> images
    ) {
    }

    public record ReplyReq(@NotBlank(message = "请填写答辩内容") String content) {
    }

    public record JudgeReq(
            @NotBlank(message = "请选择裁决结果") String verdict,
            Double refundAmount,
            String note
    ) {
    }

    public record EvidenceVO(Long id, Long uploaderId, String uploaderName,
                             String type, String url, String content, Long createdAt) {
    }

    public record DisputeVO(
            Long id, String disputeNo, Long orderId, String orderNo,
            Long buyerId, String buyerName, Long sellerId, String sellerName,
            String reason, String description, String state, Long replyDeadline,
            String sellerReply, Long replyAt, String verdict, Double refundAmount,
            String adminNote, Long createdAt, Long judgedAt,
            List<EvidenceVO> evidences, OrderDtos.OrderVO order
    ) {
    }
}
