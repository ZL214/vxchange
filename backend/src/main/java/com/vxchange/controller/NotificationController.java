package com.vxchange.controller;

import com.vxchange.common.ApiResponse;
import com.vxchange.common.UserContext;
import com.vxchange.entity.Notification;
import com.vxchange.service.NotifyService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotifyService notifyService;

    @GetMapping
    public ApiResponse<List<Notification>> list(@RequestParam(defaultValue = "false") boolean unread) {
        return ApiResponse.ok(notifyService.list(UserContext.requireUserId(), unread));
    }

    @GetMapping("/unread-count")
    public ApiResponse<Map<String, Long>> unreadCount() {
        return ApiResponse.ok(Map.of("count", notifyService.unreadCount(UserContext.requireUserId())));
    }

    @PutMapping("/{id}/read")
    public ApiResponse<Void> read(@PathVariable Long id) {
        notifyService.markRead(UserContext.requireUserId(), id);
        return ApiResponse.ok();
    }

    @PutMapping("/read-all")
    public ApiResponse<Void> readAll() {
        notifyService.markAllRead(UserContext.requireUserId());
        return ApiResponse.ok();
    }
}
