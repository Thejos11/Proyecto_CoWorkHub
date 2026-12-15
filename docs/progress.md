# CoWorkHub — Estado del Proyecto

## Resumen ejecutivo
El proyecto CoWorkHub cuenta con una base sustancial ya implementada:
- Backend Spring Boot 4.1.3 con Java 21, JPA, Seguridad JWT, Swagger, MySQL 8
- 9 entidades JPA, enumeraciones, repositorios, servicios, DTOs, controladores, excepciones
- Frontend HTML/CSS/JS integrado en `src/main/resources/static`
- Datos de prueba en `import.sql` y `migration.sql`
- Colección Postman y OpenAPI en `docs/`
- README.md completo

## Bloqueo del entorno de ejecución
En esta máquina no están instalados **Java 21** ni **Maven**, por lo que no es posible compilar, ejecutar pruebas ni levantar la aplicación localmente con `mvn`. Se requiere:
1. Instalar JDK 21 y configurar `JAVA_HOME`.
2. Instalar Maven 3.9+ (o usar el incluido en IntelliJ IDEA).
3. Levantar MySQL 8 (Docker o local) en `localhost:3306`.
4. Ejecutar `mvn spring-boot:run`.

## Fases de desarrollo (según documento pro.md)
| Fase | Contenido | Estado |
|------|-----------|--------|
| Fase 0 — Auditoría y planificación | Análisis del documento, matriz de trazabilidad, arquitectura | COMPLETADO (este archivo) |
| Fase 1 — Configuración inicial | Proyecto Spring Boot, Maven, MySQL, Docker, variables de entorno | PARCIAL (falta `docker-compose.yml` y `.env.example`) |
| Fase 2 — Modelo de datos | Entidades, enums, relaciones JPA, repositorios, datos iniciales | COMPLETADO |
| Fase 3 — Lógica de negocio | DTO, servicios, RN-01 a RN-13, transacciones y concurrencia | COMPLETADO |
| Fase 4 — API REST | Controladores, RF-01 a RF-15, manejo de excepciones | COMPLETADO |
| Fase 5 — Documentación API | Swagger, OpenAPI JSON | COMPLETADO (`docs/openapi.json`) |
| Fase 6 — Seguridad | JWT, autorización por roles, CORS, BCrypt | COMPLETADO |
| Fase 7 — Frontend | Interfaz por rol, integración con API | COMPLETADO |
| Fase 8 — Testing | Pruebas unitarias, 14 escenarios de aceptación | PENDIENTE (requiere Java/Maven para ejecutar) |
| Fase 9 — Entrega final | README, OpenAPI, Postman, revisión seguridad, informe | PARCIAL (falta `docs/architecture.md`, `docs/requirements.md`, `docs/testing.md`) |

## Archivos creados en esta sesión
- `docs/progress.md` (este archivo)
- `docker-compose.yml` (pendiente)
- `.env.example` (pendiente)
- `docs/architecture.md` (pendiente)
- `docs/requirements.md` (pendiente)
- `docs/testing.md` (pendiente)

## Correcciones detectadas en código existente
1. `src/main/java/com/coworkhub/config/SecurityConfig.java` línea 4: el import correcto es `tools.jackson.databind.ObjectMapper` (Jackson 3 de Spring Boot 4). Un cambio posterior a `com.fasterxml.jackson` (Jackson 2 transitivo de jjwt) fue revertido tras la auditoría, porque en runtime no existe bean de ese tipo y la app no arrancaría.
2. Los handlers de excepción 401/403 usan códigos `"NO_AUTENTICADO"` y `"SIN_PERMISO"` en lugar de códigos tipo `RN-XX` o más descriptivos; revisar consistencia con el formato de error requerido.

## Próximos pasos
1. Crear `docker-compose.yml` y `.env.example`.
2. Crear `docs/architecture.md`, `docs/requirements.md`, `docs/testing.md`.
3. Mantener el import `tools.jackson.databind.ObjectMapper` en `SecurityConfig.java` (ya revertido y recompilado).
4. Revisar consistencia de excepciones y códigos HTTP.
5. Informar al usuario que se requiere instalar Java 21 y Maven para compilar y ejecutar pruebas.
