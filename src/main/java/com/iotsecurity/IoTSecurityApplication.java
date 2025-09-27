package com.iotsecurity;

import com.iotsecurity.config.DotenvConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class IoTSecurityApplication {

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(IoTSecurityApplication.class);
        app.addInitializers(new DotenvConfig());
        app.run(args);
    }
}