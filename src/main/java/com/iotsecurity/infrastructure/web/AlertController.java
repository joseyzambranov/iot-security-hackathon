package com.iotsecurity.infrastructure.web;

import com.iotsecurity.application.AlertService;
import com.iotsecurity.domain.Alert;
import com.iotsecurity.dto.AlertDto;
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
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/alerts")
@Tag(name = "Alert Management", description = "Security Alert Management API")
@SecurityRequirement(name = "bearerAuth")
public class AlertController {

    private static final Logger logger = LoggerFactory.getLogger(AlertController.class);

    private final AlertService alertService;

    @Autowired
    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping
    @Operation(
            summary = "Get all alerts",
            description = "Retrieve paginated list of security alerts with optional filtering."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Alerts retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_OFFICER')")
    public ResponseEntity<Page<AlertDto>> getAllAlerts(
            @Parameter(description = "Pagination parameters") Pageable pageable,
            @Parameter(description = "Filter by alert status") @RequestParam(required = false) Alert.AlertStatus status,
            @Parameter(description = "Filter by alert severity") @RequestParam(required = false) Alert.AlertSeverity severity,
            @Parameter(description = "Filter by alert type") @RequestParam(required = false) Alert.AlertType alertType,
            @Parameter(description = "Filter by device ID") @RequestParam(required = false) Long deviceId,
            @Parameter(description = "Show only unassigned alerts") @RequestParam(required = false, defaultValue = "false") Boolean unassignedOnly) {

        try {
            Page<AlertDto> alerts = alertService.getAllAlerts(pageable, status, severity, alertType, deviceId, unassignedOnly);
            return ResponseEntity.ok(alerts);

        } catch (Exception e) {
            logger.error("Error retrieving alerts: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/{alertId}")
    @Operation(
            summary = "Get alert by ID",
            description = "Retrieve a specific alert by its ID."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Alert found",
                    content = @Content(schema = @Schema(implementation = AlertDto.class))),
            @ApiResponse(responseCode = "404", description = "Alert not found"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_OFFICER')")
    public ResponseEntity<AlertDto> getAlert(
            @Parameter(description = "Alert ID") @PathVariable Long alertId) {

        try {
            AlertDto alert = alertService.getAlertById(alertId);
            return ResponseEntity.ok(alert);

        } catch (RuntimeException e) {
            logger.warn("Alert not found: {}", alertId);
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            logger.error("Error retrieving alert {}: {}", alertId, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping
    @Operation(
            summary = "Create manual alert",
            description = "Create a new security alert manually."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Alert created successfully",
                    content = @Content(schema = @Schema(implementation = AlertDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid alert data"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_OFFICER')")
    public ResponseEntity<AlertDto> createAlert(
            @Valid @RequestBody AlertDto alertDto,
            Authentication authentication) {

        try {
            AlertDto createdAlert = alertService.createAlert(alertDto, authentication.getName());

            logger.info("Manual alert created: {} (ID: {}) by user: {}",
                    createdAlert.getTitle(), createdAlert.getId(), authentication.getName());

            return ResponseEntity.status(HttpStatus.CREATED).body(createdAlert);

        } catch (Exception e) {
            logger.error("Error creating alert: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PutMapping("/{alertId}/assign")
    @Operation(
            summary = "Assign alert to user",
            description = "Assign an alert to a specific user for investigation."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Alert assigned successfully"),
            @ApiResponse(responseCode = "404", description = "Alert or user not found"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_OFFICER')")
    public ResponseEntity<AlertDto> assignAlert(
            @Parameter(description = "Alert ID") @PathVariable Long alertId,
            @Parameter(description = "User ID to assign to") @RequestParam Long userId,
            Authentication authentication) {

        try {
            AlertDto updatedAlert = alertService.assignAlert(alertId, userId, authentication.getName());

            logger.info("Alert {} assigned to user {} by {}",
                    alertId, userId, authentication.getName());

            return ResponseEntity.ok(updatedAlert);

        } catch (RuntimeException e) {
            logger.warn("Alert assignment failed - not found: alert {} or user {}", alertId, userId);
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            logger.error("Error assigning alert {}: {}", alertId, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PutMapping("/{alertId}/resolve")
    @Operation(
            summary = "Resolve alert",
            description = "Mark an alert as resolved with resolution notes."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Alert resolved successfully"),
            @ApiResponse(responseCode = "404", description = "Alert not found"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_OFFICER')")
    public ResponseEntity<AlertDto> resolveAlert(
            @Parameter(description = "Alert ID") @PathVariable Long alertId,
            @Parameter(description = "Resolution notes") @RequestBody Map<String, String> resolutionData,
            Authentication authentication) {

        try {
            String notes = resolutionData.get("notes");
            AlertDto resolvedAlert = alertService.resolveAlert(alertId, authentication.getName(), notes);

            logger.info("Alert {} resolved by user: {}", alertId, authentication.getName());

            return ResponseEntity.ok(resolvedAlert);

        } catch (RuntimeException e) {
            logger.warn("Alert resolution failed - not found: {}", alertId);
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            logger.error("Error resolving alert {}: {}", alertId, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PutMapping("/{alertId}/false-positive")
    @Operation(
            summary = "Mark alert as false positive",
            description = "Mark an alert as a false positive with explanation."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Alert marked as false positive"),
            @ApiResponse(responseCode = "404", description = "Alert not found"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_OFFICER')")
    public ResponseEntity<AlertDto> markAsFalsePositive(
            @Parameter(description = "Alert ID") @PathVariable Long alertId,
            @Parameter(description = "Explanation notes") @RequestBody Map<String, String> explanationData,
            Authentication authentication) {

        try {
            String notes = explanationData.get("notes");
            AlertDto updatedAlert = alertService.markAsFalsePositive(alertId, authentication.getName(), notes);

            logger.info("Alert {} marked as false positive by user: {}", alertId, authentication.getName());

            return ResponseEntity.ok(updatedAlert);

        } catch (RuntimeException e) {
            logger.warn("Alert false positive marking failed - not found: {}", alertId);
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            logger.error("Error marking alert {} as false positive: {}", alertId, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/{alertId}/resend-notification")
    @Operation(
            summary = "Resend alert notification",
            description = "Resend notification for an alert via configured channels."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Notification sent successfully"),
            @ApiResponse(responseCode = "404", description = "Alert not found"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_OFFICER')")
    public ResponseEntity<Map<String, Object>> resendNotification(
            @Parameter(description = "Alert ID") @PathVariable Long alertId,
            @Parameter(description = "Notification channels") @RequestParam(required = false, defaultValue = "telegram,slack") String channels) {

        try {
            Map<String, Object> result = alertService.resendNotification(alertId, channels);

            logger.info("Notification resent for alert: {}", alertId);

            return ResponseEntity.ok(result);

        } catch (RuntimeException e) {
            logger.warn("Notification resend failed - alert not found: {}", alertId);
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            logger.error("Error resending notification for alert {}: {}", alertId, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/statistics")
    @Operation(
            summary = "Get alert statistics",
            description = "Retrieve statistics about security alerts."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Statistics retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_OFFICER')")
    public ResponseEntity<Map<String, Object>> getAlertStatistics() {

        try {
            Map<String, Object> statistics = alertService.getAlertStatistics();
            return ResponseEntity.ok(statistics);

        } catch (Exception e) {
            logger.error("Error retrieving alert statistics: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/dashboard")
    @Operation(
            summary = "Get alert dashboard data",
            description = "Retrieve dashboard data for real-time alert monitoring."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Dashboard data retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_OFFICER')")
    public ResponseEntity<Map<String, Object>> getAlertDashboard() {

        try {
            Map<String, Object> dashboardData = alertService.getAlertDashboard();
            return ResponseEntity.ok(dashboardData);

        } catch (Exception e) {
            logger.error("Error retrieving alert dashboard: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}