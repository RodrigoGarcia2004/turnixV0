# Turnix · PRD

## Problem statement (original del usuario)
El usuario tenía un proyecto Java + sockets puros + 3 HTML estáticos + MySQL en XAMPP llamado "Entrega_3.1_Turnix". Pidió:
1. Migrarlo TODO a Spring Boot manteniendo la misma funcionalidad.
2. Recomendación de BD para producción → MySQL en Railway/Aiven.
3. Videollamada con WebRTC + WebSocket (STOMP).
4. Foto de perfil guardada como BLOB en BD, persistente entre sesiones.
5. Imágenes en chat.
6. Valoración del médico al finalizar consulta.
7. Posibilidad de desplegar en URL pública (Docker‑ready).

## Stack final
- Spring Boot 3.2 · Java 17 · Maven
- Spring Security + JWT (jjwt 0.12) + BCrypt
- Spring Data JPA + MySQL (prod) / H2 (dev)
- Spring WebSocket + STOMP + SockJS
- WebRTC peer‑to‑peer con STUN público (Google)
- Frontend vanilla HTML/CSS/JS

## Estructura
```
/app/turnix/
├── pom.xml, Dockerfile, README.md, .env.example, .gitignore
└── src/main/
    ├── java/com/turnix/
    │   ├── TurnixApplication.java
    │   ├── config/      SecurityConfig, WebSocketConfig, DataSeeder
    │   ├── controller/  Auth, Perfil, Turno, Chat, WebRTC, Home
    │   ├── dto/         ApiDTOs, AuthDTOs
    │   ├── model/       Usuario, Turno, Mensaje
    │   ├── repository/  3 repositorios JPA
    │   ├── security/    JwtUtil, JwtAuthFilter
    │   └── service/     Auth, Perfil, Turno, Chat
    └── resources/
        ├── application.properties (MySQL por defecto)
        ├── application-h2.properties (modo dev sin BD)
        └── static/      acceso.html, paciente.html, medico.html, css/, js/
```

## Funcionalidades implementadas (✅ probadas)
- Auth: login/register con BCrypt + JWT (probado curl + e2e Playwright)
- Cola de turnos en tiempo real vía STOMP `/topic/cola`
- Pedir turno con prevención de duplicados
- Llamar siguiente turno (con notificación STOMP al paciente concreto)
- Chat texto privado paciente↔médico
- Chat con imágenes (multipart, guardadas como LONGBLOB)
- Foto de perfil (subir/leer/persistir en BD como LONGBLOB) — probado e2e con curl
- Cambio de nombre y contraseña (con verificación de password actual)
- Finalizar consulta + redirección automática a valoración
- Valoración del médico (1‑5 estrellas) + cálculo de media
- Videollamada WebRTC peer‑to‑peer con señalización STOMP `/app/webrtc` y `/user/queue/webrtc`

## Bugs del proyecto original que se corrigieron
- Contraseñas en texto plano → ahora BCrypt
- `CONFIG_UPDATE_PACIENTE/MEDICO` que el front enviaba pero el server NO procesaba → ahora hay endpoint REST real
- Foto de perfil que no se persistía → ahora se guarda en BD como BLOB
- "Dr. Garcia" hardcodeado como fallback del nombre del médico → ahora viaja en el evento STOMP `/user/queue/llamada`
- Imágenes del chat enviadas como base64 por WS (saturaba) → ahora multipart + URL `/api/chat/imagen/{id}`
- Cualquier mensaje sin auth → ahora todo va con JWT
- Videollamada solo abría cámara local (no era real) → ahora peer-to-peer real con offer/answer/ICE

## Próximos pasos sugeridos (Action Items)
1. **Subir a tu GitHub** con el botón "Save to GitHub" del chat de Emergent.
2. **Migrar BD**: dump de XAMPP (`mysqldump -u root -p turnix > turnix.sql`) → restaurar en Railway/Aiven (ver README.md sección "Despliegue").
3. **Probar localmente con XAMPP**: `cd turnix && mvn spring-boot:run`
4. **Desplegar en Railway**: New Project → Provision MySQL → Deploy from GitHub → variables del README.

## Backlog (futuras mejoras)
- P1: Historial de consultas para el paciente (ver mensajes anteriores)
- P1: Notificaciones por email al asignar turno (SendGrid)
- P2: Auditoría/logs por turno (rol SUPERVISOR)
- P2: Documentos PDF subidos por el paciente (analíticas)
- P2: PWA + notificaciones push
- P2: Sala virtual para varios pacientes con triaje
- P2: Dashboard de estadísticas del médico (tiempo medio de atención)

## Enhancement sugerido (engagement)
**¿Y si añadimos un sistema de "valoración con comentario"?** Ahora mismo el paciente solo da estrellas. Si pudiera escribir 1‑2 frases ("muy amable", "explicó muy bien"), eso enriquecería el perfil del médico, daría feedback útil y los pacientes se sentirían más implicados con la app. Lo podemos añadir en una iteración corta.

## Fechas
- 2026-01-04: MVP completo migrado de Java sockets puros → Spring Boot + STOMP + JWT + WebRTC.
