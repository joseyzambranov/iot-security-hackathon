package com.iotsecurity.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "access_events")
public class AccessEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id", nullable = false)
    private Device device;

    @NotNull(message = "Event type is required")
    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private EventType eventType;

    @NotBlank(message = "Event data is required")
    @Column(name = "event_data", nullable = false, columnDefinition = "TEXT")
    private String eventData;

    @NotNull(message = "Access result is required")
    @Enumerated(EnumType.STRING)
    @Column(name = "access_result", nullable = false)
    private AccessResult accessResult;

    @Column(name = "ip_address")
    private String ipAddress;

    @Column(name = "user_agent")
    private String userAgent;

    @Column(name = "risk_score")
    private Double riskScore;

    @Column(name = "anomaly_detected", nullable = false)
    private Boolean anomalyDetected = false;

    @Column(name = "processing_time_ms")
    private Long processingTimeMs;

    @CreationTimestamp
    @Column(name = "timestamp", nullable = false, updatable = false)
    private LocalDateTime timestamp;

    public enum EventType {
        ENTRY_ATTEMPT,
        EXIT_ATTEMPT,
        SENSOR_DATA,
        HEARTBEAT,
        CONFIGURATION_CHANGE,
        FIRMWARE_UPDATE,
        AUTHENTICATION_REQUEST
    }

    public enum AccessResult {
        GRANTED,
        DENIED,
        PENDING,
        ERROR,
        TIMEOUT
    }

    public AccessEvent() {}

    public AccessEvent(Device device, EventType eventType, String eventData, AccessResult accessResult) {
        this.device = device;
        this.eventType = eventType;
        this.eventData = eventData;
        this.accessResult = accessResult;
        this.anomalyDetected = false;
    }

    public AccessEvent(Device device, EventType eventType, String eventData, AccessResult accessResult, String ipAddress) {
        this(device, eventType, eventData, accessResult);
        this.ipAddress = ipAddress;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Device getDevice() {
        return device;
    }

    public void setDevice(Device device) {
        this.device = device;
    }

    public EventType getEventType() {
        return eventType;
    }

    public void setEventType(EventType eventType) {
        this.eventType = eventType;
    }

    public String getEventData() {
        return eventData;
    }

    public void setEventData(String eventData) {
        this.eventData = eventData;
    }

    public AccessResult getAccessResult() {
        return accessResult;
    }

    public void setAccessResult(AccessResult accessResult) {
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AccessEvent that = (AccessEvent) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "AccessEvent{" +
                "id=" + id +
                ", device=" + (device != null ? device.getName() : "null") +
                ", eventType=" + eventType +
                ", accessResult=" + accessResult +
                ", anomalyDetected=" + anomalyDetected +
                ", timestamp=" + timestamp +
                '}';
    }
}