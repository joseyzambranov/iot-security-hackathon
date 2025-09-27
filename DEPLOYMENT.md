# 🚀 IoT Security Hackathon - Deployment Guide

## 📋 Environment Variables Setup

### Development
```bash
# Copy example files
cp .env.example .env

# Edit .env with your values
# Edit application-secrets.yml with your secrets
```

### Production Deployment

#### Option 1: Environment Variables
```bash
export DATABASE_URL="jdbc:postgresql://localhost:5432/iotsecurity_prod"
export DATABASE_USERNAME="iot_user"
export DATABASE_PASSWORD="secure_password"
export JWT_SECRET_KEY="your_256_bit_secret"
export TELEGRAM_BOT_TOKEN="your_telegram_token"
export SLACK_WEBHOOK_URL="your_slack_webhook"

java -jar iot-security-hackathon.jar --spring.profiles.active=prod
```

#### Option 2: External Configuration
```bash
java -jar iot-security-hackathon.jar \
  --spring.config.location=classpath:/application.yml,/path/to/secrets/application-secrets.yml \
  --spring.profiles.active=prod
```

#### Option 3: Docker with Environment File
```bash
# In docker-compose.yml
version: '3.8'
services:
  iot-security:
    image: iot-security-hackathon:latest
    env_file:
      - .env.production
    ports:
      - "8443:8443"
```

## 🔐 Security Checklist

- [ ] Never commit `.env` files
- [ ] Never commit `application-secrets.yml`
- [ ] Use strong JWT secret (minimum 256 bits)
- [ ] Use HTTPS in production
- [ ] Configure proper database credentials
- [ ] Set up monitoring and logging
- [ ] Configure firewall rules
- [ ] Use proper SSL certificates

## 📦 Build & Deploy

```bash
# Build
mvn clean package -DskipTests

# Run with production profile
java -jar target/iot-security-hackathon.jar --spring.profiles.active=prod
```

## 🔧 Required Environment Variables

| Variable | Description | Required | Example |
|----------|-------------|----------|---------|
| `DATABASE_URL` | Production database URL | Yes | `jdbc:postgresql://...` |
| `DATABASE_USERNAME` | Database username | Yes | `iot_user` |
| `DATABASE_PASSWORD` | Database password | Yes | `secure_password` |
| `JWT_SECRET_KEY` | JWT signing key | Yes | `256-bit-hex-string` |
| `TELEGRAM_BOT_TOKEN` | Telegram bot token | No | `bot123456:ABC...` |
| `TELEGRAM_CHAT_ID` | Telegram chat ID | No | `-1001234567890` |
| `SLACK_WEBHOOK_URL` | Slack webhook URL | No | `https://hooks.slack.com/...` |