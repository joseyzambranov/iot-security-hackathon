package com.iotsecurity.infrastructure.security;

import com.iotsecurity.domain.Device;
import com.iotsecurity.infrastructure.persistence.DeviceRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Component
public class ApiKeyAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(ApiKeyAuthenticationFilter.class);
    private static final String API_KEY_HEADER = "X-API-Key";
    private static final int HTTP_TOO_MANY_REQUESTS = 429;

    private final DeviceRepository deviceRepository;
    private final RateLimitingService rateLimitingService;

    @Autowired
    public ApiKeyAuthenticationFilter(
            DeviceRepository deviceRepository,
            RateLimitingService rateLimitingService
    ) {
        this.deviceRepository = deviceRepository;
        this.rateLimitingService = rateLimitingService;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        // Skip API key authentication for login endpoint
        String requestPath = request.getRequestURI();
        if (requestPath.startsWith("/api/auth/")) {
            filterChain.doFilter(request, response);
            return;
        }

        final String apiKey = request.getHeader(API_KEY_HEADER);

        if (apiKey == null || apiKey.trim().isEmpty()) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            // Rate limiting check
            String clientIp = getClientIpAddress(request);
            if (!rateLimitingService.isAllowed(clientIp)) {
                logger.warn("Rate limit exceeded for IP: {}", clientIp);
                response.setStatus(HTTP_TOO_MANY_REQUESTS);
                response.getWriter().write("{\"error\":\"Rate limit exceeded\"}");
                response.setContentType("application/json");
                return;
            }

            // Validate API Key
            Optional<Device> deviceOpt = deviceRepository.findByApiKey(apiKey);

            if (deviceOpt.isEmpty()) {
                logger.warn("Invalid API key attempted from IP: {}", clientIp);
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.getWriter().write("{\"error\":\"Invalid API key\"}");
                response.setContentType("application/json");
                return;
            }

            Device device = deviceOpt.get();

            // Check if device is whitelisted
            if (!device.getIsWhitelisted()) {
                logger.warn("Non-whitelisted device attempted access: {} from IP: {}", device.getName(), clientIp);
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.getWriter().write("{\"error\":\"Device not authorized\"}");
                response.setContentType("application/json");
                return;
            }

            // Check device status
            if (device.getStatus() == Device.DeviceStatus.UNAUTHORIZED) {
                logger.warn("Unauthorized device attempted access: {} from IP: {}", device.getName(), clientIp);
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.getWriter().write("{\"error\":\"Device unauthorized\"}");
                response.setContentType("application/json");
                return;
            }

            // Update last seen
            device.setLastSeen(LocalDateTime.now());
            if (device.getStatus() == Device.DeviceStatus.OFFLINE) {
                device.setStatus(Device.DeviceStatus.ONLINE);
            }
            deviceRepository.save(device);

            // Create authentication token for the device
            UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                    device.getName(),
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_DEVICE"))
            );

            authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

            // Add device info to request attributes
            request.setAttribute("authenticatedDevice", device);
            request.setAttribute("deviceId", device.getId());
            request.setAttribute("deviceName", device.getName());

            SecurityContextHolder.getContext().setAuthentication(authToken);

            logger.debug("API key authentication successful for device: {} from IP: {}", device.getName(), clientIp);

            filterChain.doFilter(request, response);

        } catch (Exception exception) {
            logger.error("API key authentication error: {}", exception.getMessage());
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("{\"error\":\"Authentication error\"}");
            response.setContentType("application/json");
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