package com.foodrescue.notification.controller;

import com.foodrescue.common.response.ApiResponse;
import com.foodrescue.common.response.PageResponse;
import com.foodrescue.notification.dto.NotificationDtos.NotificationResponse;
import com.foodrescue.notification.dto.NotificationDtos.UnreadCount;
import com.foodrescue.notification.service.NotificationService;
import com.foodrescue.security.context.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public ApiResponse<PageResponse<NotificationResponse>> list(@RequestParam(defaultValue = "0") int page,
                                                                @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(notificationService.list(CurrentUser.id(), page, size));
    }

    @GetMapping("/unread-count")
    public ApiResponse<UnreadCount> unreadCount() {
        return ApiResponse.ok(new UnreadCount(notificationService.unreadCount(CurrentUser.id())));
    }

    @PatchMapping("/{id}/read")
    public ApiResponse<NotificationResponse> markRead(@PathVariable Long id) {
        return ApiResponse.ok(notificationService.markRead(CurrentUser.id(), id));
    }

    @PatchMapping("/read-all")
    public ApiResponse<UnreadCount> markAllRead() {
        notificationService.markAllRead(CurrentUser.id());
        return ApiResponse.ok(new UnreadCount(0));
    }
}
