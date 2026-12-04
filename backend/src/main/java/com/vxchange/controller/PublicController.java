package com.vxchange.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.vxchange.common.ApiResponse;
import com.vxchange.common.St;
import com.vxchange.dto.ProductDtos;
import com.vxchange.entity.Notice;
import com.vxchange.entity.Order;
import com.vxchange.entity.Product;
import com.vxchange.entity.Review;
import com.vxchange.mapper.OrderMapper;
import com.vxchange.mapper.ProductMapper;
import com.vxchange.mapper.ReviewMapper;
import com.vxchange.service.ProductService;
import com.vxchange.service.SysConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 游客可访问的公开接口：市场、详情、首页统计、公告。
 */
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicController {

    private final ProductService productService;
    private final ProductMapper productMapper;
    private final OrderMapper orderMapper;
    private final ReviewMapper reviewMapper;
    private final com.vxchange.mapper.NoticeMapper noticeMapper;
    private final SysConfigService configService;

    @GetMapping("/products")
    public ApiResponse<Page<ProductDtos.ProductVO>> market(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String game,
            @RequestParam(required = false) String server,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false, defaultValue = "latest") String sort,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "12") Integer size) {
        return ApiResponse.ok(productService.market(new ProductDtos.MarketQuery(
                keyword, game, server, type, minPrice, maxPrice, sort, page, size)));
    }

    @GetMapping("/products/{id}")
    public ApiResponse<ProductDtos.ProductDetail> detail(@PathVariable Long id) {
        return ApiResponse.ok(productService.detail(id, null));
    }

    @GetMapping("/hot")
    public ApiResponse<List<ProductDtos.ProductVO>> hot(@RequestParam(defaultValue = "6") int limit) {
        return ApiResponse.ok(productService.hotProducts(limit));
    }

    @GetMapping("/home")
    public ApiResponse<Map<String, Object>> home() {
        Map<String, Object> data = new LinkedHashMap<>();
        long onSale = productMapper.selectCount(new LambdaQueryWrapper<Product>()
                .eq(Product::getStatus, St.PROD_ON_SALE));
        long sold = orderMapper.selectCount(new LambdaQueryWrapper<Order>()
                .in(Order::getStatus, St.ORDER_COMPLETED, St.ORDER_REFUNDED, St.ORDER_DISPUTE));
        long disputes = orderMapper.selectCount(new LambdaQueryWrapper<Order>()
                .eq(Order::getStatus, St.ORDER_DISPUTE));
        double disputeRate = sold == 0 ? 0 : Math.round(disputes * 1000.0 / sold) / 10.0;
        long reviews = reviewMapper.selectCount(null);
        data.put("onSale", onSale);
        data.put("sold", sold);
        data.put("disputeRate", disputeRate);
        data.put("reviews", reviews);
        data.put("acceptHours", configService.getInt(SysConfigService.ACCEPT_HOURS));
        data.put("afterSaleDays", configService.getInt(SysConfigService.AFTER_SALE_DAYS));
        return ApiResponse.ok(data);
    }

    @GetMapping("/config")
    public ApiResponse<Map<String, String>> config() {
        Map<String, String> all = configService.all();
        return ApiResponse.ok(all);
    }

    @GetMapping("/notices")
    public ApiResponse<List<Notice>> notices() {
        return ApiResponse.ok(noticeMapper.selectList(new LambdaQueryWrapper<Notice>()
                .eq(Notice::getActive, 1)
                .orderByDesc(Notice::getCreatedAt)
                .last("limit 5")));
    }
}
