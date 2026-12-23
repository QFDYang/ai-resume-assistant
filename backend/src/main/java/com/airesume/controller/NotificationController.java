package com.airesume.controller;

import com.airesume.common.R;
import com.airesume.domain.entity.Notification;
import com.airesume.security.CurrentUserId;
import com.airesume.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public R<?> list(@CurrentUserId Long uid,
                     @RequestParam(defaultValue = "1") int page,
                     @RequestParam(defaultValue = "20") int size) {
        List<Notification> list = notificationService.listAll(uid, page, size);
        return R.ok(list);
    }

    @GetMapping("/unread")
    public R<?> listUnread(@CurrentUserId Long uid) {
        List<Notification> list = notificationService.listUnread(uid);
        return R.ok(list);
    }

    @GetMapping("/unread-count")
    public R<?> unreadCount(@CurrentUserId Long uid) {
        int count = notificationService.unreadCount(uid);
        return R.ok(Map.of("count", count));
    }

    @PutMapping("/{id}/read")
    public R<?> markAsRead(@PathVariable Long id, @CurrentUserId Long uid) {
        notificationService.markAsRead(id, uid);
        return R.ok();
    }

    @PutMapping("/read-all")
    public R<?> markAllAsRead(@CurrentUserId Long uid) {
        notificationService.markAllAsRead(uid);
        return R.ok();
    }
}