package com.harshith.notification.api;

import com.harshith.notification.model.Notification;
import com.harshith.notification.repository.NotificationRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationRepository notificationRepo;

    public NotificationController(NotificationRepository notificationRepo) {
        this.notificationRepo = notificationRepo;
    }

    @GetMapping("/{recipientId}")
    public List<Notification> getNotifications(@PathVariable String recipientId) {
        return notificationRepo.findByRecipientIdOrderBySentAtDesc(recipientId);
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "ok", "consumer", "active"));
    }
}
