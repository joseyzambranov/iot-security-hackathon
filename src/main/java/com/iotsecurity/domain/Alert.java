package com.iotsecurity.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "alerts")
public class Alert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Alert title is required")
    @Column(nullable = false)
    private String title;

    @NotBlank(message = "Alert description is required")
    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @NotNull(message = "Alert severity is required")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AlertSeverity severity;

    @NotNull(message = "Alert type is required")
    @Enumerated(EnumType.STRING)
    @Column(name = "alert_type", nullable = false)
    private AlertType alertType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id")
    private Device device;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "access_event_id")
    private AccessEvent accessEvent;

    @NotNull(message = "Alert status is required")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AlertStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to_user_id")
    private User assignedToUser;

    @Column(name = "resolved_by_user_id")
    private Long resolvedByUserId;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "resolution_notes", columnDefinition = "TEXT")
    private String resolutionNotes;

    @Column(name = "notification_sent", nullable = false)
    private Boolean notificationSent = false;

    @Column(name = "telegram_sent", nullable = false)
    private Boolean telegramSent = false;

    @Column(name = "slack_sent", nullable = false)
    private Boolean slackSent = false;

    @Column(name = "risk_score")
    private Double riskScore;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public enum AlertSeverity {
        LOW,
        MEDIUM,
        HIGH,
        CRITICAL
    }

    public enum AlertType {
        UNAUTHORIZED_ACCESS,
        DEVICE_OFFLINE,
        ANOMALY_DETECTED,
        SECURITY_BREACH,
        RATE_LIMIT_EXCEEDED,
        INVALID_CREDENTIALS,
        SUSPICIOUS_ACTIVITY,
        FIRMWARE_OUTDATED,
        CONFIGURATION_CHANGE,
        SYSTEM_ERROR
    }

    public enum AlertStatus {
        OPEN,
        IN_PROGRESS,
        RESOLVED,
        CLOSED,
        FALSE_POSITIVE
    }

    public Alert() {}

    public Alert(String title, String description, AlertSeverity severity, AlertType alertType) {
        this.title = title;
        this.description = description;
        this.severity = severity;
        this.alertType = alertType;
        this.status = AlertStatus.OPEN;
        this.notificationSent = false;
        this.telegramSent = false;
        this.slackSent = false;
    }

    public Alert(String title, String description, AlertSeverity severity, AlertType alertType, Device device) {
        this(title, description, severity, alertType);
        this.device = device;
    }

    public Alert(String title, String description, AlertSeverity severity, AlertType alertType, AccessEvent accessEvent) {
        this(title, description, severity, alertType);
        this.accessEvent = accessEvent;
        this.device = accessEvent.getDevice();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public AlertSeverity getSeverity() {
        return severity;
    }

    public void setSeverity(AlertSeverity severity) {
        this.severity = severity;
    }

    public AlertType getAlertType() {
        return alertType;
    }

    public void setAlertType(AlertType alertType) {
        this.alertType = alertType;
    }

    public Device getDevice() {
        return device;
    }

    public void setDevice(Device device) {
        this.device = device;
    }

    public AccessEvent getAccessEvent() {
        return accessEvent;
    }

    public void setAccessEvent(AccessEvent accessEvent) {
        this.accessEvent = accessEvent;
    }

    public AlertStatus getStatus() {
        return status;
    }

    public void setStatus(AlertStatus status) {
        this.status = status;
    }

    public User getAssignedToUser() {
        return assignedToUser;
    }

    public void setAssignedToUser(User assignedToUser) {
        this.assignedToUser = assignedToUser;
    }

    public Long getResolvedByUserId() {
        return resolvedByUserId;
    }

    public void setResolvedByUserId(Long resolvedByUserId) {
        this.resolvedByUserId = resolvedByUserId;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(LocalDateTime resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    public String getResolutionNotes() {
        return resolutionNotes;
    }

    public void setResolutionNotes(String resolutionNotes) {
        this.resolutionNotes = resolutionNotes;
    }

    public Boolean getNotificationSent() {
        return notificationSent;
    }

    public void setNotificationSent(Boolean notificationSent) {
        this.notificationSent = notificationSent;
    }

    public Boolean getTelegramSent() {
        return telegramSent;
    }

    public void setTelegramSent(Boolean telegramSent) {
        this.telegramSent = telegramSent;
    }

    public Boolean getSlackSent() {
        return slackSent;
    }

    public void setSlackSent(Boolean slackSent) {
        this.slackSent = slackSent;
    }

    public Double getRiskScore() {
        return riskScore;
    }

    public void setRiskScore(Double riskScore) {
        this.riskScore = riskScore;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public void resolve(Long userId, String notes) {
        this.status = AlertStatus.RESOLVED;
        this.resolvedByUserId = userId;
        this.resolvedAt = LocalDateTime.now();
        this.resolutionNotes = notes;
    }

    public void assignTo(User user) {
        this.assignedToUser = user;
        this.status = AlertStatus.IN_PROGRESS;
    }

    public void markAsfalsePositive(Long userId, String notes) {
        this.status = AlertStatus.FALSE_POSITIVE;
        this.resolvedByUserId = userId;
        this.resolvedAt = LocalDateTime.now();
        this.resolutionNotes = notes;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Alert alert = (Alert) o;
        return Objects.equals(id, alert.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Alert{" +
                "id=" + id +
                ", title='" + title + '\'' +
                ", severity=" + severity +
                ", alertType=" + alertType +
                ", status=" + status +
                ", device=" + (device != null ? device.getName() : "null") +
                ", createdAt=" + createdAt +
                '}';
    }
}