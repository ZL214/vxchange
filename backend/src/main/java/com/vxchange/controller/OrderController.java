package com.vxchange.controller;

import com.vxchange.common.ApiResponse;
import com.vxchange.common.UserContext;
import com.vxchange.dto.OrderDtos;
import com.vxchange.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    /** 下单前算钱 */
    @GetMapping("/preview")
    public ApiResponse<OrderDtos.PricePreview> preview(@RequestParam Long productId,
                                                       @RequestParam(defaultValue = "SALE") String mode,
                                                       @RequestParam(required = false) Integer days) {
        return ApiResponse.ok(orderService.preview(productId, mode, days));
    }

    @PostMapping
    public ApiResponse<Long> create(@Valid @RequestBody OrderDtos.CreateReq req) {
        return ApiResponse.ok(orderService.create(UserContext.requireUserId(), req));
    }

    @PostMapping("/{id}/pay")
    public ApiResponse<Void> pay(@PathVariable Long id) {
        orderService.pay(UserContext.requireUserId(), id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/cancel")
    public ApiResponse<Void> cancel(@PathVariable Long id,
                                    @RequestBody(required = false) OrderDtos.CancelReq req) {
        orderService.cancel(UserContext.requireUserId(), id, req == null ? null : req.reason());
        return ApiResponse.ok();
    }

    @GetMapping("/buyer")
    public ApiResponse<List<OrderDtos.OrderVO>> buyerOrders(@RequestParam(required = false) String status) {
        return ApiResponse.ok(orderService.buyerOrders(UserContext.requireUserId(), status));
    }

    @GetMapping("/seller")
    public ApiResponse<List<OrderDtos.OrderVO>> sellerOrders(@RequestParam(required = false) String status) {
        return ApiResponse.ok(orderService.sellerOrders(UserContext.requireUserId(), status));
    }

    @GetMapping("/{id}")
    public ApiResponse<OrderDtos.OrderDetail> detail(@PathVariable Long id) {
        return ApiResponse.ok(orderService.detail(id, UserContext.requireUserId()));
    }

    @GetMapping("/{id}/account")
    public ApiResponse<OrderDtos.AccountInfo> account(@PathVariable Long id) {
        return ApiResponse.ok(orderService.account(id, UserContext.requireUserId()));
    }

    @PostMapping("/{id}/deliver")
    public ApiResponse<Void> deliver(@PathVariable Long id, @Valid @RequestBody OrderDtos.DeliverReq req) {
        orderService.deliver(UserContext.requireUserId(), id, req);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/extend")
    public ApiResponse<Void> extend(@PathVariable Long id) {
        orderService.extendDeliver(UserContext.requireUserId(), id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/confirm")
    public ApiResponse<Void> confirm(@PathVariable Long id) {
        orderService.confirmAccept(UserContext.requireUserId(), id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/finish-rent")
    public ApiResponse<Void> finishRent(@PathVariable Long id) {
        orderService.finishRent(UserContext.requireUserId(), id);
        return ApiResponse.ok();
    }

    /** 订单状态中文映射，前端直接用 */
    @GetMapping("/statuses")
    public ApiResponse<Map<String, String>> statuses() {
        return ApiResponse.ok(Map.of(
                "TO_PAY", "待付款",
                "TO_DELIVER", "待卖家交付",
                "TO_ACCEPT", "待买家验收",
                "RENTING", "租赁中",
                "COMPLETED", "已完成",
                "DISPUTE", "纠纷处理中",
                "CANCELLED", "已取消",
                "REFUNDED", "已退款"
        ));
    }
}
