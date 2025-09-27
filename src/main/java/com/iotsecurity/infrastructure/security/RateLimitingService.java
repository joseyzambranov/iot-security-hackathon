package com.iotsecurity.infrastructure.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class RateLimitingService {

    private static final Logger logger = LoggerFactory.getLogger(RateLimitingService.class);

    private final ConcurrentMap<String, ClientRequestInfo> clientRequests = new ConcurrentHashMap<>();

    @Value("${security.rate-limiting.max-requests:100}")
    private int maxRequests;

    @Value("${security.rate-limiting.time-window-minutes:1}")
    private int timeWindowMinutes;

    @Value("${security.rate-limiting.enabled:true}")
    private boolean rateLimitingEnabled;

    public boolean isAllowed(String clientId) {
        if (!rateLimitingEnabled) {
            return true;
        }

        LocalDateTime now = LocalDateTime.now();

        ClientRequestInfo requestInfo = clientRequests.computeIfAbsent(clientId,
            k -> new ClientRequestInfo(now, 0));

        synchronized (requestInfo) {
            // Reset counter if time window has passed
            if (ChronoUnit.MINUTES.between(requestInfo.getWindowStart(), now) >= timeWindowMinutes) {
                requestInfo.setWindowStart(now);
                requestInfo.setRequestCount(0);
            }

            requestInfo.incrementRequestCount();

            boolean allowed = requestInfo.getRequestCount() <= maxRequests;

            if (!allowed) {
                logger.warn("Rate limit exceeded for client: {}. Requests: {}/{} in {} minutes",
                    clientId, requestInfo.getRequestCount(), maxRequests, timeWindowMinutes);
            } else {
                logger.debug("Rate limit check passed for client: {}. Requests: {}/{}",
                    clientId, requestInfo.getRequestCount(), maxRequests);
            }

            return allowed;
        }
    }

    public void resetClient(String clientId) {
        clientRequests.remove(clientId);
        logger.info("Rate limit reset for client: {}", clientId);
    }

    public ClientRequestInfo getClientInfo(String clientId) {
        return clientRequests.get(clientId);
    }

    public void cleanupExpiredEntries() {
        LocalDateTime cutoff = LocalDateTime.now().minus(timeWindowMinutes * 2L, ChronoUnit.MINUTES);

        clientRequests.entrySet().removeIf(entry -> {
            boolean expired = entry.getValue().getWindowStart().isBefore(cutoff);
            if (expired) {
                logger.debug("Cleaned up expired rate limit entry for client: {}", entry.getKey());
            }
            return expired;
        });
    }

    public static class ClientRequestInfo {
        private LocalDateTime windowStart;
        private int requestCount;

        public ClientRequestInfo(LocalDateTime windowStart, int requestCount) {
            this.windowStart = windowStart;
            this.requestCount = requestCount;
        }

        public LocalDateTime getWindowStart() {
            return windowStart;
        }

        public void setWindowStart(LocalDateTime windowStart) {
            this.windowStart = windowStart;
        }

        public int getRequestCount() {
            return requestCount;
        }

        public void setRequestCount(int requestCount) {
            this.requestCount = requestCount;
        }

        public void incrementRequestCount() {
            this.requestCount++;
        }
    }
}