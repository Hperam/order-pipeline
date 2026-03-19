package com.harshith.notification.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "notifications")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String recipientId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationType type;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationChannel channel = NotificationChannel.EMAIL;

    @Column(nullable = false)
    private String status = "SENT";

    @Column(nullable = false)
    private LocalDateTime sentAt = LocalDateTime.now();

    public Notification() {}

    public Notification(String recipientId, NotificationType type, String message, NotificationChannel channel) {
        this.recipientId = recipientId;
        this.type = type;
        this.message = message;
        this.channel = channel;
    }

    public UUID getId() { return id; }
    public String getRecipientId() { return recipientId; }
    public NotificationType getType() { return type; }
    public String getMessage() { return message; }
    public NotificationChannel getChannel() { return channel; }
    public String getStatus() { return status; }
    public LocalDateTime getSentAt() { return sentAt; }
}
