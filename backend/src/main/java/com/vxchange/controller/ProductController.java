package com.vxchange.controller;

import com.vxchange.common.ApiResponse;
import com.vxchange.common.St;
import com.vxchange.common.UserContext;
import com.vxchange.dto.ProductDtos;
import com.vxchange.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 卖家侧商品接口（都需要登录）。
 */
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @PostMapping
    public ApiResponse<Long> create(@Valid @RequestBody ProductDtos.SaveReq req) {
        return ApiResponse.ok(productService.save(UserContext.requireUserId(), null, req));
    }

    @PutMapping("/{id}")
    public ApiResponse<Long> update(@PathVariable Long id, @Valid @RequestBody ProductDtos.SaveReq req) {
        return ApiResponse.ok(productService.save(UserContext.requireUserId(), id, req));
    }

    @GetMapping("/my")
    public ApiResponse<List<ProductDtos.ProductVO>> my(@RequestParam(required = false) String status) {
        return ApiResponse.ok(productService.myProducts(UserContext.requireUserId(), status));
    }

    @PutMapping("/{id}/off")
    public ApiResponse<Void> offShelf(@PathVariable Long id) {
        productService.offShelf(id, UserContext.requireUserId());
        return ApiResponse.ok();
    }

    @PutMapping("/{id}/on")
    public ApiResponse<Void> onShelf(@PathVariable Long id) {
        productService.onShelf(id, UserContext.requireUserId());
        return ApiResponse.ok();
    }

    /** 卖家/管理员预览商品（含待审核） */
    @GetMapping("/{id}/manage")
    public ApiResponse<ProductDtos.ProductDetail> manageDetail(@PathVariable Long id) {
        return ApiResponse.ok(productService.manageDetail(id, UserContext.requireUserId()));
    }

    /** 商品状态常量给前端用 */
    @GetMapping("/statuses")
    public ApiResponse<List<String>> statuses() {
        return ApiResponse.ok(List.of(St.PROD_DRAFT, St.PROD_PENDING, St.PROD_ON_SALE,
                St.PROD_REJECTED, St.PROD_PAUSED, St.PROD_TRADING, St.PROD_SOLD, St.PROD_OFF_SHELF));
    }
}
