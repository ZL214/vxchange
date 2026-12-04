package com.vxchange.controller;

import com.vxchange.common.ApiResponse;
import com.vxchange.common.St;
import com.vxchange.common.UserContext;
import com.vxchange.dto.DisputeDtos;
import com.vxchange.dto.ProductDtos;
import com.vxchange.entity.AdminLog;
import com.vxchange.entity.Notice;
import com.vxchange.entity.Review;
import com.vxchange.entity.Withdrawal;
import com.vxchange.service.AdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    /* ---------- 看板 ---------- */

    @GetMapping("/stats")
    public ApiResponse<ProductDtos.StatsVO> stats() {
        UserContext.requireAdmin();
        return ApiResponse.ok(adminService.dashboard());
    }

    /* ---------- 商品审核 ---------- */

    @GetMapping("/products")
    public ApiResponse<List<ProductDtos.AuditItem>> products(@RequestParam(required = false) String status) {
        UserContext.requireAdmin();
        return ApiResponse.ok(adminService.productService().auditQueue(status));
    }

    @PostMapping("/products/{id}/approve")
    public ApiResponse<Void> approve(@PathVariable Long id) {
        UserContext.requireAdmin();
        adminService.productService().approve(id, UserContext.requireUserId());
        return ApiResponse.ok();
    }

    @PostMapping("/products/{id}/reject")
    public ApiResponse<Void> reject(@PathVariable Long id, @Valid @RequestBody ProductDtos.RejectReq req) {
        UserContext.requireAdmin();
        adminService.productService().reject(id, UserContext.requireUserId(), req.reason());
        return ApiResponse.ok();
    }

    @PostMapping("/products/{id}/off")
    public ApiResponse<Void> offShelf(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        UserContext.requireAdmin();
        adminService.productService().adminOffShelf(id, UserContext.requireUserId(),
                body == null ? null : body.get("reason"));
        return ApiResponse.ok();
    }

    /* ---------- 纠纷裁决 ---------- */

    @GetMapping("/disputes")
    public ApiResponse<List<DisputeDtos.DisputeVO>> disputes(@RequestParam(required = false) String state) {
        UserContext.requireAdmin();
        return ApiResponse.ok(adminService.disputeService().listForAdmin(state));
    }

    @GetMapping("/disputes/{id}")
    public ApiResponse<DisputeDtos.DisputeVO> dispute(@PathVariable Long id) {
        UserContext.requireAdmin();
        return ApiResponse.ok(adminService.disputeService().detail(id, UserContext.requireUserId()));
    }

    @PostMapping("/disputes/{id}/judge")
    public ApiResponse<Void> judge(@PathVariable Long id, @Valid @RequestBody DisputeDtos.JudgeReq req) {
        UserContext.requireAdmin();
        adminService.disputeService().judge(UserContext.requireUserId(), id, req);
        return ApiResponse.ok();
    }

    /* ---------- 提现审核 ---------- */

    @GetMapping("/withdrawals")
    public ApiResponse<List<Withdrawal>> withdrawals(@RequestParam(required = false) String status) {
        UserContext.requireAdmin();
        return ApiResponse.ok(adminService.withdrawService().adminList(status));
    }

    @PostMapping("/withdrawals/{id}/approve")
    public ApiResponse<Void> approveWithdraw(@PathVariable Long id) {
        UserContext.requireAdmin();
        adminService.withdrawService().approve(UserContext.requireUserId(), id);
        return ApiResponse.ok();
    }

    @PostMapping("/withdrawals/{id}/reject")
    public ApiResponse<Void> rejectWithdraw(@PathVariable Long id,
                                            @RequestBody(required = false) Map<String, String> body) {
        UserContext.requireAdmin();
        adminService.withdrawService().reject(UserContext.requireUserId(), id,
                body == null ? null : body.get("note"));
        return ApiResponse.ok();
    }

    /* ---------- 用户管理 ---------- */

    @GetMapping("/users")
    public ApiResponse<List<Map<String, Object>>> users(@RequestParam(required = false) String keyword) {
        UserContext.requireAdmin();
        return ApiResponse.ok(adminService.users(keyword));
    }

    @PostMapping("/users/{id}/warn")
    public ApiResponse<Void> warn(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        UserContext.requireAdmin();
        adminService.setUserStatus(UserContext.requireUserId(), id, St.USER_WARNING,
                body == null ? "平台警告" : body.get("reason"));
        return ApiResponse.ok();
    }

    @PostMapping("/users/{id}/ban")
    public ApiResponse<Void> ban(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        UserContext.requireAdmin();
        adminService.setUserStatus(UserContext.requireUserId(), id, St.USER_BANNED,
                body == null ? "账号封禁" : body.get("reason"));
        return ApiResponse.ok();
    }

    @PostMapping("/users/{id}/unban")
    public ApiResponse<Void> unban(@PathVariable Long id) {
        UserContext.requireAdmin();
        adminService.setUserStatus(UserContext.requireUserId(), id, St.USER_NORMAL, "账号解封");
        return ApiResponse.ok();
    }

    /* ---------- 订单 / 评价 ---------- */

    @GetMapping("/orders")
    public ApiResponse<List<AdminService.OrderDtosOrders>> orders(@RequestParam(required = false) String status) {
        UserContext.requireAdmin();
        return ApiResponse.ok(adminService.orders(status));
    }

    @GetMapping("/reviews")
    public ApiResponse<List<Review>> reviews() {
        UserContext.requireAdmin();
        return ApiResponse.ok(adminService.reviews());
    }

    /* ---------- 平台配置 ---------- */

    @GetMapping("/config")
    public ApiResponse<Map<String, String>> config() {
        UserContext.requireAdmin();
        return ApiResponse.ok(adminService.configs());
    }

    @PutMapping("/config")
    public ApiResponse<Void> updateConfig(@RequestBody ProductDtos.ConfigReq req) {
        UserContext.requireAdmin();
        adminService.updateConfigs(UserContext.requireUserId(), req.values());
        return ApiResponse.ok();
    }

    @GetMapping("/notices")
    public ApiResponse<List<Notice>> notices() {
        UserContext.requireAdmin();
        return ApiResponse.ok(adminService.notices());
    }

    @PostMapping("/notices")
    public ApiResponse<Void> addNotice(@Valid @RequestBody ProductDtos.NoticeReq req) {
        UserContext.requireAdmin();
        adminService.addNotice(UserContext.requireUserId(), req.title(), req.content());
        return ApiResponse.ok();
    }

    @DeleteMapping("/notices/{id}")
    public ApiResponse<Void> removeNotice(@PathVariable Long id) {
        UserContext.requireAdmin();
        adminService.removeNotice(UserContext.requireUserId(), id);
        return ApiResponse.ok();
    }

    @GetMapping("/logs")
    public ApiResponse<List<AdminLog>> logs() {
        UserContext.requireAdmin();
        return ApiResponse.ok(adminService.logs());
    }
}
