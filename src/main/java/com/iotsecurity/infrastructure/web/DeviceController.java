package com.iotsecurity.infrastructure.web;

import com.iotsecurity.application.DeviceService;
import com.iotsecurity.domain.Device;
import com.iotsecurity.dto.DeviceDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/devices")
@Tag(name = "Device Management", description = "IoT Device Management API")
@SecurityRequirement(name = "bearerAuth")
public class DeviceController {

    private static final Logger logger = LoggerFactory.getLogger(DeviceController.class);

    private final DeviceService deviceService;

    @Autowired
    public DeviceController(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    @GetMapping
    @Operation(
            summary = "Get all devices",
            description = "Retrieve paginated list of all registered devices."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Devices retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_OFFICER', 'OPERATOR', 'VIEWER')")
    public ResponseEntity<Page<DeviceDto>> getAllDevices(
            @Parameter(description = "Pagination parameters") Pageable pageable,
            @Parameter(description = "Filter by device status") @RequestParam(required = false) Device.DeviceStatus status,
            @Parameter(description = "Filter by device type") @RequestParam(required = false) String type,
            @Parameter(description = "Filter by location") @RequestParam(required = false) String location,
            @Parameter(description = "Filter by whitelist status") @RequestParam(required = false) Boolean whitelisted) {

        try {
            Page<DeviceDto> devices = deviceService.getAllDevices(pageable, status, type, location, whitelisted);
            return ResponseEntity.ok(devices);

        } catch (Exception e) {
            logger.error("Error retrieving devices: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/{deviceId}")
    @Operation(
            summary = "Get device by ID",
            description = "Retrieve a specific device by its ID."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Device found",
                    content = @Content(schema = @Schema(implementation = DeviceDto.class))),
            @ApiResponse(responseCode = "404", description = "Device not found"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_OFFICER', 'OPERATOR', 'VIEWER')")
    public ResponseEntity<DeviceDto> getDevice(
            @Parameter(description = "Device ID") @PathVariable Long deviceId) {

        try {
            DeviceDto device = deviceService.getDeviceById(deviceId);
            return ResponseEntity.ok(device);

        } catch (RuntimeException e) {
            logger.warn("Device not found: {}", deviceId);
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            logger.error("Error retrieving device {}: {}", deviceId, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping
    @Operation(
            summary = "Register new device",
            description = "Register a new IoT device in the system. Requires admin or security officer role."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Device created successfully",
                    content = @Content(schema = @Schema(implementation = DeviceDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid device data"),
            @ApiResponse(responseCode = "409", description = "Device already exists"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_OFFICER')")
    public ResponseEntity<DeviceDto> registerDevice(@Valid @RequestBody DeviceDto deviceDto) {

        try {
            DeviceDto createdDevice = deviceService.createDevice(deviceDto);

            logger.info("New device registered: {} (ID: {})", createdDevice.getName(), createdDevice.getId());

            return ResponseEntity.status(HttpStatus.CREATED).body(createdDevice);

        } catch (IllegalArgumentException e) {
            logger.warn("Device registration failed - duplicate: {}", deviceDto.getName());
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        } catch (Exception e) {
            logger.error("Error registering device: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PutMapping("/{deviceId}")
    @Operation(
            summary = "Update device",
            description = "Update an existing device configuration."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Device updated successfully",
                    content = @Content(schema = @Schema(implementation = DeviceDto.class))),
            @ApiResponse(responseCode = "404", description = "Device not found"),
            @ApiResponse(responseCode = "400", description = "Invalid device data"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_OFFICER', 'OPERATOR')")
    public ResponseEntity<DeviceDto> updateDevice(
            @Parameter(description = "Device ID") @PathVariable Long deviceId,
            @Valid @RequestBody DeviceDto deviceDto) {

        try {
            DeviceDto updatedDevice = deviceService.updateDevice(deviceId, deviceDto);

            logger.info("Device updated: {} (ID: {})", updatedDevice.getName(), deviceId);

            return ResponseEntity.ok(updatedDevice);

        } catch (RuntimeException e) {
            logger.warn("Device update failed - not found: {}", deviceId);
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            logger.error("Error updating device {}: {}", deviceId, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @DeleteMapping("/{deviceId}")
    @Operation(
            summary = "Delete device",
            description = "Remove a device from the system. Requires admin role."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Device deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Device not found"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions")
    })
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteDevice(
            @Parameter(description = "Device ID") @PathVariable Long deviceId) {

        try {
            deviceService.deleteDevice(deviceId);

            logger.info("Device deleted: ID {}", deviceId);

            return ResponseEntity.noContent().build();

        } catch (RuntimeException e) {
            logger.warn("Device deletion failed - not found: {}", deviceId);
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            logger.error("Error deleting device {}: {}", deviceId, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PutMapping("/{deviceId}/whitelist")
    @Operation(
            summary = "Update device whitelist status",
            description = "Add or remove a device from the whitelist."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Whitelist status updated"),
            @ApiResponse(responseCode = "404", description = "Device not found"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_OFFICER')")
    public ResponseEntity<DeviceDto> updateWhitelistStatus(
            @Parameter(description = "Device ID") @PathVariable Long deviceId,
            @Parameter(description = "Whitelist status") @RequestParam Boolean whitelisted) {

        try {
            DeviceDto updatedDevice = deviceService.updateWhitelistStatus(deviceId, whitelisted);

            logger.info("Device {} whitelist status updated to: {}", deviceId, whitelisted);

            return ResponseEntity.ok(updatedDevice);

        } catch (RuntimeException e) {
            logger.warn("Device whitelist update failed - not found: {}", deviceId);
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            logger.error("Error updating whitelist for device {}: {}", deviceId, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/{deviceId}/regenerate-api-key")
    @Operation(
            summary = "Regenerate device API key",
            description = "Generate a new API key for the device. Requires admin role."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "API key regenerated"),
            @ApiResponse(responseCode = "404", description = "Device not found"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions")
    })
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> regenerateApiKey(
            @Parameter(description = "Device ID") @PathVariable Long deviceId) {

        try {
            String newApiKey = deviceService.regenerateApiKey(deviceId);

            logger.info("API key regenerated for device: {}", deviceId);

            return ResponseEntity.ok(Map.of("apiKey", newApiKey));

        } catch (RuntimeException e) {
            logger.warn("API key regeneration failed - device not found: {}", deviceId);
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            logger.error("Error regenerating API key for device {}: {}", deviceId, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/statistics")
    @Operation(
            summary = "Get device statistics",
            description = "Retrieve statistics about registered devices."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Statistics retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_OFFICER', 'OPERATOR', 'VIEWER')")
    public ResponseEntity<Map<String, Object>> getDeviceStatistics() {

        try {
            Map<String, Object> statistics = deviceService.getDeviceStatistics();
            return ResponseEntity.ok(statistics);

        } catch (Exception e) {
            logger.error("Error retrieving device statistics: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/types")
    @Operation(
            summary = "Get device types",
            description = "Retrieve list of all available device types."
    )
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_OFFICER', 'OPERATOR', 'VIEWER')")
    public ResponseEntity<List<String>> getDeviceTypes() {

        try {
            List<String> types = deviceService.getDeviceTypes();
            return ResponseEntity.ok(types);

        } catch (Exception e) {
            logger.error("Error retrieving device types: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}