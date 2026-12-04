package com.vxchange.controller;

import com.vxchange.common.ApiResponse;
import com.vxchange.common.UserContext;
import com.vxchange.dto.DisputeDtos;
import com.vxchange.service.DisputeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/disputes")
@RequiredArgsConstructor
public class DisputeController {

    private final DisputeService disputeService;

    @PostMapping
    public ApiResponse<Long> create(@RequestParam Long orderId,
                                    @Valid @RequestBody DisputeDtos.CreateReq req) {
        return ApiResponse.ok(disputeService.create(UserContext.requireUserId(), orderId, req));
    }

    @GetMapping("/my")
    public ApiResponse<List<DisputeDtos.DisputeVO>> my() {
        return ApiResponse.ok(disputeService.listByBuyer(UserContext.requireUserId()));
    }

    @GetMapping("/seller")
    public ApiResponse<List<DisputeDtos.DisputeVO>> seller() {
        return ApiResponse.ok(disputeService.listBySeller(UserContext.requireUserId()));
    }

    @GetMapping("/{id}")
    public ApiResponse<DisputeDtos.DisputeVO> detail(@PathVariable Long id) {
        return ApiResponse.ok(disputeService.detail(id, UserContext.requireUserId()));
    }

    @PostMapping("/{id}/reply")
    public ApiResponse<Void> reply(@PathVariable Long id, @Valid @RequestBody DisputeDtos.ReplyReq req) {
        disputeService.reply(UserContext.requireUserId(), id, req.content());
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/evidence")
    public ApiResponse<Void> evidence(@PathVariable Long id, @RequestBody Map<String, List<String>> body) {
        disputeService.addEvidence(UserContext.requireUserId(), id, body.getOrDefault("images", List.of()));
        return ApiResponse.ok();
    }
}
