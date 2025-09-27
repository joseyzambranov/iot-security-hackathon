package com.iotsecurity.dto;

import com.iotsecurity.domain.Device;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

@Schema(description = "Device Data Transfer Object")
public class DeviceDto {

    @Schema(description = "Device ID", example = "1")
    private Long id;

    @NotBlank(message = "Device name is required")
    @Schema(description = "Device name", example = "Door Sensor 1")
    private String name;

    @NotBlank(message = "Device type is required")
    @Schema(description = "Device type", example = "ACCESS_CONTROL")
    private String type;

    @Schema(description = "Device API key (hidden in responses)", example = "***")
    private String apiKey;

    @NotBlank(message = "Location is required")
    @Schema(description = "Device location", example = "Main Entrance")
    private String location;

    @NotNull(message = "Device status is required")
    @Schema(description = "Device status", example = "ONLINE")
    private Device.DeviceStatus status;

    @Schema(description = "Firmware version", example = "1.2.3")
    private String firmwareVersion;

    @Schema(description = "Last seen timestamp", example = "2024-01-15T10:30:00")
    private LocalDateTime lastSeen;

    @Schema(description = "Whether device is whitelisted", example = "true")
    private Boolean isWhitelisted;

    @Schema(description = "Device creation timestamp", example = "2024-01-01T00:00:00")
    private LocalDateTime createdAt;

    @Schema(description = "Device last update timestamp", example = "2024-01-15T10:30:00")
    private LocalDateTime updatedAt;

    public DeviceDto() {}

    public DeviceDto(Device device) {
        this(device, false);
    }

    public DeviceDto(Device device, boolean includeApiKey) {
        this.id = device.getId();
        this.name = device.getName();
        this.type = device.getType();
        this.apiKey = includeApiKey ? device.getApiKey() : "***";
        this.location = device.getLocation();
        this.status = device.getStatus();
        this.firmwareVersion = device.getFirmwareVersion();
        this.lastSeen = device.getLastSeen();
        this.isWhitelisted = device.getIsWhitelisted();
        this.createdAt = device.getCreatedAt();
        this.updatedAt = device.getUpdatedAt();
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public Device.DeviceStatus getStatus() {
        return status;
    }

    public void setStatus(Device.DeviceStatus status) {
        this.status = status;
    }

    public String getFirmwareVersion() {
        return firmwareVersion;
    }

    public void setFirmwareVersion(String firmwareVersion) {
        this.firmwareVersion = firmwareVersion;
    }

    public LocalDateTime getLastSeen() {
        return lastSeen;
    }

    public void setLastSeen(LocalDateTime lastSeen) {
        this.lastSeen = lastSeen;
    }

    public Boolean getIsWhitelisted() {
        return isWhitelisted;
    }

    public void setIsWhitelisted(Boolean isWhitelisted) {
        this.isWhitelisted = isWhitelisted;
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