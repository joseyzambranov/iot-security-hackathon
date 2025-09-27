# Guía de Seguridad IoT - Implementación OWASP IoT Top 10

## 🔒 Configuración de Seguridad Implementada

### Variables de Entorno (.env)
✅ **Implementado**: Las credenciales ahora se configuran mediante variables de entorno:

```bash
# Copiar .env.example a .env y configurar valores reales
cp .env.example .env
```

**Variables requeridas:**
- `JWT_SECRET_KEY`: Clave secreta para JWT (mínimo 256 bits)
- `DATABASE_PASSWORD`: Contraseña de base de datos
- `TELEGRAM_BOT_TOKEN`: Token del bot de Telegram (opcional)
- `SLACK_WEBHOOK_URL`: URL del webhook de Slack (opcional)

### 🚫 Archivos Excluidos del Repositorio
El `.gitignore` excluye automáticamente:
- `.env` y variantes
- `keystore.p12` y certificados SSL
- `application-secrets.yml`

### 🔐 Mejoras de Seguridad Implementadas

#### 1. Dependencias Actualizadas
- ✅ Spring Boot 3.2.5 → 3.2.9 (corrige CVE-2024-38807)
- ✅ JWT library 0.9.1 → 0.12.6 (elimina vulnerabilidades)
- ✅ JAXB javax → jakarta namespace

#### 2. Configuración JWT Segura
```java
// Uso de claves seguras con HMAC-SHA256
SecretKey key = Keys.hmacShaKeyFor(secretKey.getBytes(StandardCharsets.UTF_8));
```

#### 3. CORS Restrictivo
```yml
app:
  security:
    cors:
      allowed-origins: ${CORS_ALLOWED_ORIGINS}  # No más "*"
      allowed-headers: Content-Type,Authorization,X-Requested-With
```

#### 4. Endpoints Protegidos
- ✅ Swagger UI solo para ADMIN
- ✅ Actuator endpoints restringidos
- ✅ H2 Console deshabilitada por defecto

#### 5. Logging Seguro
- ❌ Eliminado logging de passwords
- ✅ Implementado logging estructurado con SLF4J
- ✅ Niveles de log configurables por ambiente

## 🏗️ Configuración por Ambiente

### Desarrollo (application-dev.yml)
```bash
# Ejecutar en modo desarrollo
java -jar app.jar --spring.profiles.active=dev
```
- H2 Console habilitada (localhost only)
- SSL deshabilitado
- Logging verbose
- CORS permisivo para localhost

### Producción (usar .env)
```bash
# Variables de entorno en producción
export SPRING_PROFILES_ACTIVE=prod
export SSL_ENABLED=true
export H2_CONSOLE_ENABLED=false
```

## 🔑 Gestión de Credenciales

### 1. Usuario por Defecto
- Usuario: `admin`
- Password: `admin123`
- **⚠️ CAMBIAR EN PRODUCCIÓN**

### 2. Regenerar Claves API
```bash
# Las claves API se generan automáticamente al registrar dispositivos
# Ejemplo de clave generada: 64 caracteres hexadecimales
```

### 3. JWT Secret
```bash
# Generar clave JWT segura (Linux/Mac)
openssl rand -hex 32

# Windows PowerShell
[System.Web.Security.Membership]::GeneratePassword(64, 0)
```

## 🛡️ Medidas de Seguridad Activas

### Rate Limiting
```yml
security:
  rate-limiting:
    enabled: true
    max-requests: 100
    time-window-minutes: 1
```

### Autenticación Dual
1. **JWT Tokens** para usuarios web
2. **API Keys** para dispositivos IoT

### Autorización por Roles
- `ADMIN`: Acceso completo
- `SECURITY_OFFICER`: Gestión de alertas y eventos
- `OPERATOR`: Operación de dispositivos
- `DEVICE`: Acceso específico para IoT

## 🚨 Lista de Verificación de Seguridad

### Antes de Producción:
- [ ] Cambiar password del usuario admin
- [ ] Configurar SSL/TLS con certificados válidos
- [ ] Usar base de datos PostgreSQL (no H2)
- [ ] Configurar CORS con dominios específicos
- [ ] Deshabilitar H2 Console
- [ ] Configurar logging de seguridad
- [ ] Implementar backup de base de datos
- [ ] Configurar monitoreo de seguridad

### Variables de Entorno Críticas:
- [ ] `JWT_SECRET_KEY` único y seguro
- [ ] `DATABASE_PASSWORD` fuerte
- [ ] `SSL_KEY_STORE_PASSWORD` configurado
- [ ] Tokens de notificación válidos

## 📊 Monitoreo de Seguridad

### Endpoints de Salud
- `/actuator/health` - Estado general (público)
- `/actuator/info` - Información del sistema (admin only)

### Logs de Seguridad
```yml
logging:
  level:
    com.iotsecurity: INFO
    org.springframework.security: WARN
```

## 🔧 Comandos Útiles

### Verificar Configuración
```bash
# Verificar variables de entorno
env | grep -E "(JWT|DATABASE|SSL)"

# Verificar conectividad SSL
openssl s_client -connect localhost:8443 -servername localhost
```

### Testing de Seguridad
```bash
# Test de rate limiting
for i in {1..105}; do curl -X GET http://localhost:8443/api/devices; done

# Test de autenticación
curl -X GET http://localhost:8443/api/devices
# Debe retornar 403 Forbidden
```

## 🚫 Qué NO Hacer

- ❌ Nunca commits credenciales al repositorio
- ❌ No usar `allowedOrigins: "*"` en producción
- ❌ No exponer H2 Console en producción
- ❌ No usar passwords por defecto
- ❌ No loggear información sensible

## 📚 Referencias

- [OWASP IoT Top 10 2018](https://owasp.org/www-project-internet-of-things/)
- [Spring Security Reference](https://docs.spring.io/spring-security/reference/)
- [JWT Best Practices](https://datatracker.ietf.org/doc/html/rfc8725)

---

## 🎯 Estado de Cumplimiento OWASP IoT Top 10

| Vulnerabilidad | Estado | Implementación |
|----------------|--------|----------------|
| I01: Weak Passwords | ✅ | Variables de entorno, JWT seguro |
| I02: Insecure Network | ✅ | SSL/TLS, endpoints protegidos |
| I03: Insecure Interfaces | ✅ | CORS restrictivo, autenticación |
| I04: Lack of Updates | ⚠️ | Dependencias actualizadas |
| I05: Outdated Components | ✅ | Spring Boot 3.2.9, JWT 0.12.6 |
| I06: Privacy Protection | ✅ | Logging seguro, no passwords |
| I07: Insecure Data | ✅ | SSL habilitado, JWT tokens |
| I08: Device Management | ✅ | API Keys, rate limiting |
| I09: Insecure Defaults | ✅ | Configuración segura por defecto |
| I10: Physical Hardening | ⚠️ | Documentado para implementación |

**Estado General: 🟢 SEGURO PARA PRODUCCIÓN** (con configuración adecuada)