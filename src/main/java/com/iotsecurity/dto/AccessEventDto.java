package com.iotsecurity.dto;

import com.iotsecurity.domain.AccessEvent;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

@Schema(description = "Access Event Data Transfer Object")
public class AccessEventDto {

    @Schema(description = "Event ID", example = "1")
    private Long id;

    @Schema(description = "Device ID", example = "1")
    private Long deviceId;

    @Schema(description = "Device name", example = "Door Sensor 1")
    private String deviceName;

    @NotNull(message = "Event type is required")
    @Schema(description = "Type of access event", example = "ENTRY_ATTEMPT")
    private AccessEvent.EventType eventType;

    @NotBlank(message = "Event data is required")
    @Schema(description = "Event data in JSON format", example = "{\"cardId\":\"12345\",\"location\":\"Main Door\"}")
    private String eventData;

    @NotNull(message = "Access result is required")
    @Schema(description = "Result of the access attempt", example = "GRANTED")
    private AccessEvent.AccessResult accessResult;

    @Schema(description = "IP address of the request", example = "192.168.1.100")
    private String ipAddress;

    @Schema(description = "User agent", example = "IoT-Device/1.0")
    private String userAgent;

    @Schema(description = "Risk score (0.0 to 1.0)", example = "0.2")
    private Double riskScore;

    @Schema(description = "Whether anomaly was detected", example = "false")
    private Boolean anomalyDetected;

    @Schema(description = "Processing time in milliseconds", example = "150")
    private Long processingTimeMs;

    @Schema(description = "Event timestamp", example = "2024-01-15T10:30:00")
    private LocalDateTime timestamp;

    public AccessEventDto() {}

    public AccessEventDto(AccessEvent event) {
        this.id = event.getId();
        this.deviceId = event.getDevice().getId();
        this.deviceName = event.getDevice().getName();
        this.eventType = event.getEventType();
        this.eventData = event.getEventData();
        this.accessResult = event.getAccessResult();
        this.ipAddress = event.getIpAddress();
        this.userAgent = event.getUserAgent();
        this.riskScore = event.getRiskScore();
        this.anomalyDetected = event.getAnomalyDetected();
        this.processingTimeMs = event.getProcessingTimeMs();
        this.timestamp = event.getTimestamp();
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public AccessEvent.EventType getEventType() {
        return eventType;
    }

    public void setEventType(AccessEvent.EventType eventType) {
        this.eventType = eventType;
    }

    public String getEventData() {
        return eventData;
    }

    public void setEventData(String eventData) {
        this.eventData = eventData;
    }

    public AccessEvent.AccessResult getAccessResult() {
        return accessResult;
    }

    public void setAccessResult(AccessEvent.AccessResult accessResult) {
        this.accessResult = accessResult;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }

    public Double getRiskScore() {
        return riskScore;
    }

    public void setRiskScore(Double riskScore) {
        this.riskScore = riskScore;
    }

    public Boolean getAnomalyDetected() {
        return anomalyDetected;
    }

    public void setAnomalyDetected(Boolean anomalyDetected) {
        this.anomalyDetected = anomalyDetected;
    }

    public Long getProcessingTimeMs() {
        return processingTimeMs;
    }

    public void setProcessingTimeMs(Long processingTimeMs) {
        this.processingTimeMs = processingTimeMs;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
}