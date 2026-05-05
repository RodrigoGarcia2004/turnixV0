# 🏥 Turnix · Sistema integrado de salud (Spring Boot)

Plataforma de telemedicina migrada desde Java sockets puros a **Spring Boot 3** con autenticación JWT, WebSocket STOMP, JPA y videollamada WebRTC peer‑to‑peer.

## ✨ Funcionalidades

- 🔐 **Login / registro** con contraseñas hasheadas en BCrypt y JWT.
- 🎫 **Cola de turnos en tiempo real** vía WebSocket STOMP.
- 💬 **Chat privado** médico ⇄ paciente con persistencia en BD.
- 📷 **Imágenes en chat** y **foto de perfil** guardadas como `LONGBLOB` en MySQL.
- 📞 **Videollamada WebRTC** peer‑to‑peer (señalización STOMP, STUN público de Google).
- ⭐ **Valoración del médico** al finalizar consulta.
- 🐳 **Docker‑ready** + `Dockerfile` multi‑stage.

## 🧰 Stack

| Capa | Tecnología |
|------|------------|
| Backend | Spring Boot 3.2 · Java 17 · Spring Security · Spring Data JPA · Spring WebSocket (STOMP) |
| Auth | JWT (jjwt 0.12) + BCrypt |
| BD | MySQL 8 (producción) · H2 (modo dev opcional) |
| Frontend | HTML + CSS + JS vanilla · SockJS + Stomp.js · WebRTC API |
| Build | Maven |

## 🚀 Ejecutar en local (con XAMPP)

1. **Levanta XAMPP** y arranca MySQL.
2. **Crea la base de datos** (opcional — si no, se crea sola gracias a `createDatabaseIfNotExist=true`):
   ```sql
   CREATE DATABASE IF NOT EXISTS turnix CHARACTER SET utf8mb4;
   ```
3. **Compila y arranca**:
   ```bash
   cd turnix
   mvn spring-boot:run
   ```
4. Abre `http://localhost:8080`

> Hibernate creará las tablas automáticamente la primera vez (`ddl-auto=update`).

### Usuarios de prueba (auto-creados al arrancar)

| Rol | Usuario | Contraseña |
|-----|---------|-----------|
| Médico | `medico1` | `1234` |
| Admin | `admin` | `admin123` |
| Paciente | `user1` | `1234` |

## 🛠️ Sin XAMPP (modo dev con H2 en memoria)

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

## ☁️ Despliegue en producción

### Opción A · Railway (recomendado, super fácil)

1. Crea cuenta en [railway.app](https://railway.app).
2. New Project → **Provision MySQL**.
3. New Service → **Deploy from GitHub** (sube primero este código a GitHub con el botón “Save to GitHub” de Emergent).
4. En las **Variables** del servicio, añade:
   ```
   SPRING_DATASOURCE_URL=jdbc:mysql://${{MySQL.MYSQLHOST}}:${{MySQL.MYSQLPORT}}/${{MySQL.MYSQLDATABASE}}?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
   SPRING_DATASOURCE_USERNAME=${{MySQL.MYSQLUSER}}
   SPRING_DATASOURCE_PASSWORD=${{MySQL.MYSQLPASSWORD}}
   JWT_SECRET=<un-secreto-largo>
   ```
5. Railway detecta el `Dockerfile` y despliega.

### Opción B · Aiven (MySQL gratis 1 mes, app en cualquier hosting Java)

1. [aiven.io](https://aiven.io) → New service → **MySQL Free**.
2. Copia la URL JDBC, usuario y password al `.env`.
3. Despliega la app en Render / Fly.io / tu VPS con `docker run -p 8080:8080 ...`.

### Migrar tu BD de XAMPP a la nube

Desde XAMPP:
```bash
mysqldump -u root -p turnix > turnix_dump.sql
```
En tu BD remota:
```bash
mysql -h <host> -u <user> -p <database> < turnix_dump.sql
```

> ⚠️ **Importante**: las contraseñas existentes en tu XAMPP están en texto plano y NO funcionarán con la nueva versión (BCrypt). Lo más sencillo es **dejar que se cree la BD vacía** y registrar los usuarios desde la web. Si necesitas conservar usuarios, dame el dump y te paso un script de migración con BCrypt.

## 📁 Estructura

```
turnix/
├── pom.xml
├── Dockerfile
├── .env.example
└── src/main/
    ├── java/com/turnix/
    │   ├── TurnixApplication.java
    │   ├── config/      (SecurityConfig, WebSocketConfig, DataSeeder)
    │   ├── controller/  (Auth, Perfil, Turno, Chat, WebRTC, Home)
    │   ├── dto/
    │   ├── model/       (Usuario, Turno, Mensaje)
    │   ├── repository/
    │   ├── security/    (JwtUtil, JwtAuthFilter)
    │   └── service/
    └── resources/
        ├── application.properties
        ├── application-h2.properties
        └── static/
            ├── acceso.html
            ├── paciente.html
            ├── medico.html
            ├── css/turnix.css
            └── js/turnix.js
```

## 🔌 API REST

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| POST | `/api/auth/register` | Registro de paciente |
| POST | `/api/auth/login` | Login (devuelve JWT) |
| GET | `/api/perfil/me` | Perfil del usuario actual |
| PUT | `/api/perfil/me` | Cambiar nombre / contraseña |
| POST | `/api/perfil/foto` | Subir foto (multipart) |
| GET | `/api/perfil/foto/{id}` | Descargar foto (público) |
| GET | `/api/turnos` | Cola de espera |
| POST | `/api/turnos/pedir` | Pedir turno (paciente) |
| POST | `/api/turnos/llamar-siguiente` | Llamar siguiente (médico) |
| POST | `/api/turnos/{id}/finalizar` | Finalizar consulta |
| POST | `/api/turnos/valorar` | Enviar valoración (estrellas + comentario) |
| GET | `/api/turnos/historial` | Historial de consultas COMPLETADO del usuario |
| GET | `/api/turnos/{id}/mensajes` | Mensajes de un turno (incluye SISTEMA) |
| GET | `/api/turnos/valoraciones` | Valoraciones recibidas por el médico (con comentarios) |
| POST | `/api/chat/enviar` | Enviar mensaje |
| POST | `/api/chat/imagen` | Enviar imagen (multipart) |
| GET | `/api/chat/imagen/{id}` | Descargar imagen del chat |

## 🛰️ WebSocket STOMP

Endpoint: `/ws` (SockJS) — header CONNECT: `Authorization: Bearer <jwt>`

| Topic | Quién recibe | Contenido |
|-------|--------------|-----------|
| `/topic/cola` | Todos los conectados | Lista de turnos en espera |
| `/user/queue/llamada` | Paciente concreto | El médico le ha llamado |
| `/user/queue/sistema` | Paciente | `CONSULTA_FINALIZADA` |
| `/user/queue/chat` | Destinatario del mensaje | Mensaje recibido |
| `/user/queue/chat-self` | Eco al emisor | Sincroniza pestañas |
| `/user/queue/valoracion` | Médico valorado | Nueva media de estrellas |
| `/user/queue/webrtc` | Paciente o médico | Señalización offer/answer/ICE/BYE |
| send `/app/webrtc` | — | Cliente envía señal WebRTC |

## 📝 Licencia

Uso académico / personal · Proyecto Turnix 2026.
