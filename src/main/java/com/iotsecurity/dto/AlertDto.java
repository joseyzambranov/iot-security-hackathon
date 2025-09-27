package com.iotsecurity.dto;

import com.iotsecurity.domain.Alert;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

@Schema(description = "Alert Data Transfer Object")
public class AlertDto {

    @Schema(description = "Alert ID", example = "1")
    private Long id;

    @NotBlank(message = "Alert title is required")
    @Schema(description = "Alert title", example = "Unauthorized Access Attempt")
    private String title;

    @NotBlank(message = "Alert description is required")
    @Schema(description = "Alert description", example = "Device attempted access with invalid credentials")
    private String description;

    @NotNull(message = "Alert severity is required")
    @Schema(description = "Alert severity level", example = "HIGH")
    private Alert.AlertSeverity severity;

    @NotNull(message = "Alert type is required")
    @Schema(description = "Type of alert", example = "UNAUTHORIZED_ACCESS")
    private Alert.AlertType alertType;

    @Schema(description = "Device ID associated with alert", example = "1")
    private Long deviceId;

    @Schema(description = "Device name", example = "Door Sensor 1")
    private String deviceName;

    @Schema(description = "Access event ID", example = "123")
    private Long accessEventId;

    @NotNull(message = "Alert status is required")
    @Schema(description = "Alert status", example = "OPEN")
    private Alert.AlertStatus status;

    @Schema(description = "Assigned user ID", example = "2")
    private Long assignedToUserId;

    @Schema(description = "Assigned user name", example = "John Doe")
    private String assignedToUserName;

    @Schema(description = "User who resolved the alert", example = "2")
    private Long resolvedByUserId;

    @Schema(description = "Resolution timestamp", example = "2024-01-15T11:00:00")
    private LocalDateTime resolvedAt;

    @Schema(description = "Resolution notes", example = "False positive - maintenance access")
    private String resolutionNotes;

    @Schema(description = "Notification sent status", example = "true")
    private Boolean notificationSent;

    @Schema(description = "Telegram notification sent", example = "true")
    private Boolean telegramSent;

    @Schema(description = "Slack notification sent", example = "false")
    private Boolean slackSent;

    @Schema(description = "Risk score (0.0 to 1.0)", example = "0.8")
    private Double riskScore;

    @Schema(description = "Alert creation timestamp", example = "2024-01-15T10:30:00")
    private LocalDateTime createdAt;

    @Schema(description = "Alert last update timestamp", example = "2024-01-15T10:35:00")
    private LocalDateTime updatedAt;

    public AlertDto() {}

    public AlertDto(Alert alert) {
        this.id = alert.getId();
        this.title = alert.getTitle();
        this.description = alert.getDescription();
        this.severity = alert.getSeverity();
        this.alertType = alert.getAlertType();

        if (alert.getDevice() != null) {
            this.deviceId = alert.getDevice().getId();
            this.deviceName = alert.getDevice().getName();
        }

        if (alert.getAccessEvent() != null) {
            this.accessEventId = alert.getAccessEvent().getId();
        }

        this.status = alert.getStatus();

        if (alert.getAssignedToUser() != null) {
            this.assignedToUserId = alert.getAssignedToUser().getId();
            this.assignedToUserName = alert.getAssignedToUser().getFullName();
        }

        this.resolvedByUserId = alert.getResolvedByUserId();
        this.resolvedAt = alert.getResolvedAt();
        this.resolutionNotes = alert.getResolutionNotes();
        this.notificationSent = alert.getNotificationSent();
        this.telegramSent = alert.getTelegramSent();
        this.slackSent = alert.getSlackSent();
        this.riskScore = alert.getRiskScore();
        this.createdAt = alert.getCreatedAt();
        this.updatedAt = alert.getUpdatedAt();
    }

    // Getters and Setters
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

    public Alert.AlertSeverity getSeverity() {
        return severity;
    }

    public void setSeverity(Alert.AlertSeverity severity) {
        this.severity = severity;
    }

    public Alert.AlertType getAlertType() {
        return alertType;
    }

    public void setAlertType(Alert.AlertType alertType) {
        this.alertType = alertType;
    }

    public Long getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(Long deviceId) {
        this.deviceId = deviceId;
    }

    public String getDeviceName() {
        return deviceName;
    }

    public void setDeviceName(String deviceName) {
        this.deviceName = deviceName;
    }

    public Long getAccessEventId() {
        return accessEventId;
    }

    public void setAccessEventId(Long accessEventId) {
        this.accessEventId = accessEventId;
    }

    public Alert.AlertStatus getStatus() {
        return status;
    }

    public void setStatus(Alert.AlertStatus status) {
        this.status = status;
    }

    public Long getAssignedToUserId() {
        return assignedToUserId;
    }

    public void setAssignedToUserId(Long assignedToUserId) {
        this.assignedToUserId = assignedToUserId;
    }

    public String getAssignedToUserName() {
        return assignedToUserName;
    }

    public void setAssignedToUserName(String assignedToUserName) {
        this.assignedToUserName = assignedToUserName;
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
}