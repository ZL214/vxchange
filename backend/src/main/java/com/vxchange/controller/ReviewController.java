package com.vxchange.controller;

import com.vxchange.common.ApiResponse;
import com.vxchange.common.UserContext;
import com.vxchange.dto.ReviewDtos;
import com.vxchange.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @PostMapping("/orders/{orderId}")
    public ApiResponse<Void> create(@PathVariable Long orderId, @Valid @RequestBody ReviewDtos.CreateReq req) {
        reviewService.create(UserContext.requireUserId(), orderId, req);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/reply")
    public ApiResponse<Void> reply(@PathVariable Long id, @Valid @RequestBody ReviewDtos.ReplyReq req) {
        reviewService.reply(UserContext.requireUserId(), id, req.content());
        return ApiResponse.ok();
    }

    @GetMapping("/product/{productId}")
    public ApiResponse<List<ReviewDtos.ReviewVO>> byProduct(@PathVariable Long productId) {
        return ApiResponse.ok(reviewService.listByProduct(productId));
    }

    @GetMapping("/seller/{sellerId}")
    public ApiResponse<List<ReviewDtos.ReviewVO>> bySeller(@PathVariable Long sellerId) {
        return ApiResponse.ok(reviewService.listBySeller(sellerId));
    }
}
