package com.vxchange.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public class ReviewDtos {

    public record CreateReq(
            @NotNull(message = "请选择评分") @Min(value = 1, message = "评分至少 1 星")
            @Max(value = 5, message = "评分最多 5 星") Integer star,
            String content,
            List<String> tags,
            List<String> images,
            Boolean anonymous
    ) {
    }

    public record ReplyReq(@NotNull(message = "请填写回复内容") String content) {
    }

    public record ReviewVO(
            Long id, Long orderId, Long productId, String productTitle,
            Long buyerId, String buyerName, String buyerAvatar,
            Integer star, String content, List<String> tags, List<String> images,
            String reply, Long replyAt, Boolean anonymous, Long createdAt
    ) {
    }
}
