package com.iotsecurity.infrastructure.web;

import com.iotsecurity.application.EventService;
import com.iotsecurity.domain.AccessEvent;
import com.iotsecurity.domain.Device;
import com.iotsecurity.dto.AccessEventDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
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

import java.util.Map;

@RestController
@RequestMapping("/api/devices/events")
@Tag(name = "Device Events", description = "IoT Device Event Management API")
@SecurityRequirement(name = "apiKey")
public class EventController {

    private static final Logger logger = LoggerFactory.getLogger(EventController.class);

    private final EventService eventService;

    @Autowired
    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping("/access")
    @Operation(
            summary = "Submit access event",
            description = "Submit a new access event from an IoT device. Requires valid API key authentication."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Event processed successfully",
                    content = @Content(schema = @Schema(implementation = AccessEventDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid event data"),
            @ApiResponse(responseCode = "401", description = "Invalid or missing API key"),
            @ApiResponse(responseCode = "403", description = "Device not authorized"),
            @ApiResponse(responseCode = "429", description = "Rate limit exceeded")
    })
    @PreAuthorize("hasRole('DEVICE')")
    public ResponseEntity<AccessEventDto> submitAccessEvent(
            @Valid @RequestBody AccessEventDto eventDto,
            HttpServletRequest request) {

        try {
            Device device = (Device) request.getAttribute("authenticatedDevice");
            String clientIp = getClientIpAddress(request);

            AccessEventDto processedEvent = eventService.processAccessEvent(eventDto, device, clientIp);

            logger.info("Access event processed successfully for device: {} (ID: {})",
                    device.getName(), device.getId());

            return ResponseEntity.status(HttpStatus.CREATED).body(processedEvent);

        } catch (Exception e) {
            logger.error("Error processing access event: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/heartbeat")
    @Operation(
            summary = "Send device heartbeat",
            description = "Send a heartbeat signal to indicate device is alive and operational."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Heartbeat received"),
            @ApiResponse(responseCode = "401", description = "Invalid or missing API key"),
            @ApiResponse(responseCode = "403", description = "Device not authorized")
    })
    @PreAuthorize("hasRole('DEVICE')")
    public ResponseEntity<Map<String, Object>> sendHeartbeat(
            @RequestBody(required = false) Map<String, Object> metadata,
            HttpServletRequest request) {

        try {
            Device device = (Device) request.getAttribute("authenticatedDevice");

            Map<String, Object> response = eventService.processHeartbeat(device, metadata);

            logger.debug("Heartbeat received from device: {} (ID: {})", device.getName(), device.getId());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error processing heartbeat: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping
    @Operation(
            summary = "Get access events",
            description = "Retrieve paginated list of access events. Requires admin or security officer role."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Events retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_OFFICER', 'OPERATOR')")
    public ResponseEntity<Page<AccessEventDto>> getAccessEvents(
            @Parameter(description = "Pagination parameters") Pageable pageable,
            @Parameter(description = "Filter by device ID") @RequestParam(required = false) Long deviceId,
            @Parameter(description = "Filter by event type") @RequestParam(required = false) AccessEvent.EventType eventType,
            @Parameter(description = "Filter by access result") @RequestParam(required = false) AccessEvent.AccessResult accessResult,
            @Parameter(description = "Show only anomalies") @RequestParam(required = false, defaultValue = "false") Boolean anomaliesOnly) {

        try {
            Page<AccessEventDto> events = eventService.getAccessEvents(
                    pageable, deviceId, eventType, accessResult, anomaliesOnly);

            return ResponseEntity.ok(events);

        } catch (Exception e) {
            logger.error("Error retrieving access events: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/{eventId}")
    @Operation(
            summary = "Get access event by ID",
            description = "Retrieve a specific access event by its ID."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Event found",
                    content = @Content(schema = @Schema(implementation = AccessEventDto.class))),
            @ApiResponse(responseCode = "404", description = "Event not found"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_OFFICER', 'OPERATOR')")
    public ResponseEntity<AccessEventDto> getAccessEvent(
            @Parameter(description = "Event ID") @PathVariable Long eventId) {

        try {
            AccessEventDto event = eventService.getAccessEventById(eventId);
            return ResponseEntity.ok(event);

        } catch (RuntimeException e) {
            logger.warn("Access event not found: {}", eventId);
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            logger.error("Error retrieving access event {}: {}", eventId, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    private String getClientIpAddress(HttpServletRequest request) {
        String xForwardedForHeader = request.getHeader("X-Forwarded-For");
        if (xForwardedForHeader == null) {
            return request.getRemoteAddr();
        } else {
            return xForwardedForHeader.split(",")[0].trim();
        }
    }
}