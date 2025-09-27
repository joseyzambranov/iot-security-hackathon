package com.iotsecurity.config;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.util.Map;
import java.util.stream.Collectors;

/**
 * Loads environment variables from .env file
 * This follows Node.js .env pattern for Spring Boot
 */
public class DotenvConfig implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    @Override
    public void initialize(ConfigurableApplicationContext applicationContext) {
        try {
            // Load .env file if it exists
            Dotenv dotenv = Dotenv.configure()
                    .ignoreIfMissing() // Don't fail if .env doesn't exist
                    .load();

            // Convert to Map for Spring
            Map<String, Object> envVars = dotenv.entries()
                    .stream()
                    .collect(Collectors.toMap(
                            entry -> entry.getKey(),
                            entry -> entry.getValue()
                    ));

            // Add to Spring environment
            ConfigurableEnvironment environment = applicationContext.getEnvironment();
            environment.getPropertySources().addFirst(
                    new MapPropertySource("dotenv", envVars)
            );

            System.out.println("✅ Loaded " + envVars.size() + " environment variables from .env file");

        } catch (Exception e) {
            System.out.println("⚠️  Could not load .env file: " + e.getMessage());
            // Continue without .env - will use system environment variables
        }
    }
}