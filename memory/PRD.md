# Turnix · PRD

## Problem statement
Migrar app médica de Java sockets puros + 3 HTML + MySQL XAMPP a **Spring Boot 3** con todas las mejoras solicitadas.

## Stack final
Spring Boot 3.2 · Java 17 · Maven · Spring Security + JWT · BCrypt · Spring Data JPA (MySQL prod / H2 dev) · WebSocket STOMP + SockJS · WebRTC peer‑to‑peer · HTML+CSS+JS vanilla.

## Funcionalidades implementadas (probadas E2E)

### Auth y perfil
- Login/registro con BCrypt + JWT.
- Foto de perfil persistida como LONGBLOB en BD; URL pública `/api/perfil/foto/{id}`.
- Edición de nombre y contraseña con verificación.

### Turnos
- Cola en tiempo real vía STOMP `/topic/cola`.
- Pedir turno con prevención de duplicados.
- Llamar siguiente con notificación al paciente concreto.
- Finalizar consulta con cierre automático del estado.

### Chat
- Texto y multimedia (imágenes como BLOB).
- Vinculado al turno EN_CONSULTA automáticamente.
- **Mensajes SISTEMA automáticos** al iniciar (2 mensajes: "🔒 Consulta iniciada..." y "👋 Hola..., soy ...") y al finalizar ("🛑 Consulta finalizada por el médico"). Persistidos para historial.

### Valoración con comentarios (P1 entregado)
- Estrellas 1-5 + textarea opcional para comentario.
- Endpoint `/api/turnos/valoraciones` para que el médico vea todas con comentarios.
- Modal "Mis valoraciones" en el panel médico que muestra promedio + reseñas individuales.

### Historial de consultas (P1 entregado)
- Endpoint `/api/turnos/historial` filtra por rol (paciente o médico).
- Endpoint `/api/turnos/{id}/mensajes` devuelve toda la conversación (incluye SISTEMA).
- Modal "📜 Mi historial" en paciente y "📜 Historial de consultas" en médico, con detalle de mensajes clickable.

### Videollamada
- WebRTC peer‑to‑peer (offer/answer/ICE) con señalización por STOMP `/app/webrtc` → `/user/queue/webrtc`.
- STUN: `stun:stun.l.google.com:19302`.

## Bugs originales corregidos
- Contraseñas en plano → BCrypt
- `CONFIG_UPDATE_*` que el server ignoraba → endpoints REST reales
- Foto de perfil que no persistía → LONGBLOB en BD
- "Dr. Garcia" hardcodeado → nombre real viaja por STOMP
- Imágenes base64 saturando WS → multipart + URL
- Videollamada falsa (solo cámara local) → WebRTC real
- Sin auth → JWT en cada request y en CONNECT del WS
- Mensajes sin vínculo a turno → ahora se guardan con `turno_id`

## Entregable
- `/app/turnix-completo.zip` (52 KB · 55 archivos) – descargable
- `/app/turnix/` – proyecto Maven listo para `mvn spring-boot:run`
- También accesible vía URL `http://localhost:8080/downloads/turnix-completo.zip` cuando la app está corriendo

## Próximos pasos (Action Items)
1. Descargar el ZIP del explorador de archivos del IDE de Emergent (lado izquierdo, ruta `/app/turnix-completo.zip`) o usar "Save to GitHub".
2. Arrancar local con XAMPP: `cd turnix && mvn spring-boot:run` → `http://localhost:8080`.
3. Para producción: Railway con MySQL siguiendo README sección "Despliegue".

## Backlog
- P1: Notificaciones por email al asignar turno (SendGrid)
- P2: Subida de PDFs por el paciente
- P2: Dashboard de estadísticas para el médico (tiempo medio de atención, tasa de satisfacción)
- P2: PWA + push notifications
- P2: Filtros y búsqueda en el historial

## Fechas
- 2026-01-04: MVP completo.
- 2026-01-05: Historial de consultas + comentarios en valoración + mensajes SISTEMA persistidos + ZIP de entrega.
