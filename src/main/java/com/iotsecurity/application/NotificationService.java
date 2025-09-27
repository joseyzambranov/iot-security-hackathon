package com.iotsecurity.application;

import com.iotsecurity.domain.Alert;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.format.DateTimeFormatter;

@Service
public class NotificationService {

    private static final Logger logger = LoggerFactory.getLogger(NotificationService.class);

    private final WebClient webClient;

    @Value("${notification.telegram.enabled:true}")
    private boolean telegramEnabled;

    @Value("${notification.telegram.bot-token:}")
    private String telegramBotToken;

    @Value("${notification.telegram.chat-id:}")
    private String telegramChatId;

    @Value("${notification.slack.enabled:true}")
    private boolean slackEnabled;

    @Value("${notification.slack.webhook-url:}")
    private String slackWebhookUrl;

    public NotificationService(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    public boolean sendTelegramAlert(Alert alert) {
        if (!telegramEnabled || telegramBotToken.isEmpty() || telegramChatId.isEmpty()) {
            logger.warn("Telegram notifications not configured properly");
            return false;
        }

        try {
            String message = formatTelegramMessage(alert);
            String url = String.format("https://api.telegram.org/bot%s/sendMessage", telegramBotToken);

            TelegramMessage telegramMessage = new TelegramMessage();
            telegramMessage.chat_id = telegramChatId;
            telegramMessage.text = message;
            telegramMessage.parse_mode = "Markdown";

            String response = webClient.post()
                    .uri(url)
                    .bodyValue(telegramMessage)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            logger.info("Telegram notification sent for alert: {}", alert.getId());
            return true;

        } catch (Exception e) {
            logger.error("Failed to send Telegram notification for alert {}: {}", alert.getId(), e.getMessage());
            return false;
        }
    }

    public boolean sendSlackAlert(Alert alert) {
        if (!slackEnabled || slackWebhookUrl.isEmpty()) {
            logger.warn("Slack notifications not configured properly");
            return false;
        }

        try {
            String message = formatSlackMessage(alert);

            SlackMessage slackMessage = new SlackMessage();
            slackMessage.text = message;
            slackMessage.username = "IoT Security Bot";
            slackMessage.icon_emoji = ":warning:";

            String response = webClient.post()
                    .uri(slackWebhookUrl)
                    .bodyValue(slackMessage)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            logger.info("Slack notification sent for alert: {}", alert.getId());
            return true;

        } catch (Exception e) {
            logger.error("Failed to send Slack notification for alert {}: {}", alert.getId(), e.getMessage());
            return false;
        }
    }

    public void sendTestNotification(String channel, String message) {
        switch (channel.toLowerCase()) {
            case "telegram" -> {
                if (telegramEnabled) {
                    sendTestTelegramMessage(message);
                } else {
                    logger.warn("Telegram notifications are disabled");
                }
            }
            case "slack" -> {
                if (slackEnabled) {
                    sendTestSlackMessage(message);
                } else {
                    logger.warn("Slack notifications are disabled");
                }
            }
            default -> logger.warn("Unknown notification channel: {}", channel);
        }
    }

    private String formatTelegramMessage(Alert alert) {
        StringBuilder message = new StringBuilder();

        // Emoji based on severity
        String emoji = switch (alert.getSeverity()) {
            case CRITICAL -> "🚨";
            case HIGH -> "⚠️";
            case MEDIUM -> "🔶";
            case LOW -> "ℹ️";
        };

        message.append(emoji).append(" *Security Alert*\n\n");
        message.append("*Title:* ").append(alert.getTitle()).append("\n");
        message.append("*Severity:* ").append(alert.getSeverity().name()).append("\n");
        message.append("*Type:* ").append(alert.getAlertType().name().replace("_", " ")).append("\n");

        if (alert.getDevice() != null) {
            message.append("*Device:* ").append(alert.getDevice().getName()).append("\n");
            message.append("*Location:* ").append(alert.getDevice().getLocation()).append("\n");
        }

        message.append("*Description:* ").append(alert.getDescription()).append("\n");

        if (alert.getRiskScore() != null) {
            message.append("*Risk Score:* ").append(String.format("%.2f", alert.getRiskScore())).append("\n");
        }

        message.append("*Time:* ").append(alert.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))).append("\n");
        message.append("*Alert ID:* ").append(alert.getId());

        return message.toString();
    }

    private String formatSlackMessage(Alert alert) {
        StringBuilder message = new StringBuilder();

        String emoji = switch (alert.getSeverity()) {
            case CRITICAL -> ":rotating_light:";
            case HIGH -> ":warning:";
            case MEDIUM -> ":large_orange_diamond:";
            case LOW -> ":information_source:";
        };

        message.append(emoji).append(" **Security Alert**\n");
        message.append("**Title:** ").append(alert.getTitle()).append("\n");
        message.append("**Severity:** ").append(alert.getSeverity().name()).append("\n");
        message.append("**Type:** ").append(alert.getAlertType().name().replace("_", " ")).append("\n");

        if (alert.getDevice() != null) {
            message.append("**Device:** ").append(alert.getDevice().getName()).append("\n");
            message.append("**Location:** ").append(alert.getDevice().getLocation()).append("\n");
        }

        message.append("**Description:** ").append(alert.getDescription()).append("\n");

        if (alert.getRiskScore() != null) {
            message.append("**Risk Score:** ").append(String.format("%.2f", alert.getRiskScore())).append("\n");
        }

        message.append("**Time:** ").append(alert.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))).append("\n");
        message.append("**Alert ID:** ").append(alert.getId());

        return message.toString();
    }

    private void sendTestTelegramMessage(String message) {
        try {
            String url = String.format("https://api.telegram.org/bot%s/sendMessage", telegramBotToken);

            TelegramMessage telegramMessage = new TelegramMessage();
            telegramMessage.chat_id = telegramChatId;
            telegramMessage.text = "🧪 Test Message\n\n" + message;

            webClient.post()
                    .uri(url)
                    .bodyValue(telegramMessage)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            logger.info("Test Telegram message sent successfully");

        } catch (Exception e) {
            logger.error("Failed to send test Telegram message: {}", e.getMessage());
        }
    }

    private void sendTestSlackMessage(String message) {
        try {
            SlackMessage slackMessage = new SlackMessage();
            slackMessage.text = ":test_tube: Test Message\n\n" + message;
            slackMessage.username = "IoT Security Bot";
            slackMessage.icon_emoji = ":robot_face:";

            webClient.post()
                    .uri(slackWebhookUrl)
                    .bodyValue(slackMessage)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            logger.info("Test Slack message sent successfully");

        } catch (Exception e) {
            logger.error("Failed to send test Slack message: {}", e.getMessage());
        }
    }

    // DTOs for external API calls
    public static class TelegramMessage {
        public String chat_id;
        public String text;
        public String parse_mode;
    }

    public static class SlackMessage {
        public String text;
        public String username;
        public String icon_emoji;
    }
}