# CoWorkHub — Auditoría integral del proyecto

Fecha: 2026-12-15 · Alcance: backend completo, frontend, pruebas, Docker, documentación y cumplimiento de `pro.md`.
Método: revisión estática línea por línea (3 ejes: dominio/servicios, seguridad/API, frontend/pruebas) **más verificación en vivo** contra la app levantada en Docker (`coworkhub-app` :8080 + `coworkhub-mysql` :3307).

## Correcciones aplicadas (2026-12-15)

| Hallazgo | Corrección | Verificación |
|----------|------------|--------------|
| C-1 Import Jackson | Revertido a `tools.jackson.databind.ObjectMapper` | `mvn test` en Docker: BUILD SUCCESS; app arranca |
| C-2 OpenAPI | `@Schema(name=...)` únicos (`BookingResponse`, `MemberResponse`, `AvailabilityResponse`, `BookingItemResponse`, `BookingCreateRequest`, `MemberCreateRequest`), server fijo `:8080`, login público | `docs/openapi.json` regenerado desde `/v3/api-docs` |
| C-3 Dockerfile | Builder `maven:3.9.9-eclipse-temurin-21`, tests en build, `.dockerignore` | `docker build -t coworkhub-app:test .` OK |
| C-4 ddl-auto | `create` solo en desarrollo; perfil `prod` con `validate` + secretos sin default (fail-closed) | `application-prod.properties` |
| D-06 RN-09 | `complete` exige fin ≤ ahora; `confirm` exige inicio ≥ ahora; ambos con `requireStaff` y lock | Test + e2e: completar futura = 409 |
| D-03 RN-06/07 | Lock pesimista por miembro (`MemberRepository.findByIdForUpdate`) al crear reservas | `BookingService.resolveMember` |
| D-01/D-02 RN-07 | `consumedBefore` solo reservas con inicio anterior a la nueva; `consumption` suma el `roomCost` congelado | `BookingService.consumedHoursInMonth`; `MemberService.consumption` |
| D-04 RN-08 | Cancelación exactamente a 2 h permitida (cargo 50 %) | Test unitario borde 2 h |
| D-05 RN-02 | Segundos/nanos ≠ 0 rechazados con RN-02 | Test + e2e = 409 |
| D-08 RN-11 | Unicidad de nombre de sede (BD + servicio) | e2e: sede duplicada = 409 |
| D-10 RN-12 | Borrado solo bloqueado por reservas PENDING/CONFIRMED futuras | Consultas `existsActiveFuture*` |
| D-13 | Lock en transiciones de reserva (`findByIdForUpdate`) | `BookingService` |
| D-07/D-18 | `requireStaff()` en capa de servicio (confirm/complete/member CRUD) | `BookingService`, `MemberService` |
| S-1 Secretos | Placeholders `${VAR:default-dev}` en properties/compose; `.env.example` sin secreto real; `login.json` eliminado; CORS limitado a localhost | Config revisada |
| S-2 Suspendido | `loadUserByUsername` marca `disabled` si el miembro está SUSPENDED | e2e: login de suspendido = 401 |
| Errores 500 | Handlers `MissingServletRequestParameterException` → 400 y método no soportado → 405 | e2e: disponibilidad/consumo sin params = 400 |
| Frontend | Sin credenciales demo en login, botón quitar servicio (RN-10), limpieza de estado en logout, catálogos visibles para MEMBER | `static/js/app.js`, `index.html` |
| Pruebas | 29 tests (6 nuevos: borde 2 h, complete/confirm temporales, segundos, handler 400; RN-13 con `CurrentUser` real) | `mvn test`: 29 run, 0 failures |
| Datos | Semilla sin imposibles RN-05/RN-08 (`import.sql` y `migration.sql`) | `import.sql:45,50` |
| Unicidad BD | `uk_location_name`, `uk_booking_service` | `Location.java`, `BookingItem.java` |
| N+1 | Disponibilidad resuelve salas ocupadas en una sola consulta | `AvailabilityService` |

Pendiente aceptado: Swagger público (requerido para la evaluación académica), JWT en `localStorage` (alternativa `httpOnly` fuera de alcance del enunciado), escenario 13 de Postman secuencial (la concurrencia real se garantiza con locks y se probó en tests).

## Veredicto

La aplicación **funciona**: arranca, crea el esquema, carga `import.sql` (2 sedes, 6 salas, 5 miembros, 4 usuarios, 3 planes, 15 reservas — verificado en MySQL), el login JWT responde, el aislamiento por rol se cumple (MEMBER ajeno = 403 verificado) y el frontend consume la API real.

Pero tiene **4 hallazgos CRÍTICOS**, **4 ALTOS** de negocio y varios MEDIOS que afectan la nota de la rúbrica (reglas de negocio 30 %, seguridad 15 %, modelo JPA 20 %). No está listo para entregar sin correcciones.

> Corrección a afirmaciones de sesiones anteriores:
> - El import correcto en `SecurityConfig.java` es **`tools.jackson.databind.ObjectMapper`** (Jackson 3, Spring Boot 4). El cambio a `com.fasterxml.jackson` hecho en una sesión previa **rompe el arranque** (no existe bean de ese tipo) y debe revertirse. `docs/progress.md:42,48` afirma lo contrario: está mal.
> - El `400 VALIDACION` al hacer login con `curl -d '{"username":...}'` era quoting de PowerShell, **no un defecto**: con `--data-binary @archivo` el login devuelve JWT válido (3600 s).

---

## CRÍTICOS

### C-1 · `SecurityConfig.java:4` — import de Jackson incorrecto en el fuente (el JAR no corresponde al fuente)
`import com.fasterxml.jackson.databind.ObjectMapper;` (sin commitear). Compila solo porque Jackson 2.x entra transitivo vía `jjwt-jackson:0.12.6` (`pom.xml:71-76`), pero en runtime Boot 4.1.3 registra bean `tools.jackson...JsonMapper`; pedir `com.fasterxml...ObjectMapper` → `NoSuchBeanDefinitionException`. El JAR de `target/` sí usa `tools.jackson` y es el que pasó smoke tests. Acción: revertir a `tools.jackson.databind.ObjectMapper`, recompilar.

### C-2 · OpenAPI colisiona esquemas — la spec miente
`docs/openapi.json:1790` el único esquema `Response` es el de miembro, pero se referencia como respuesta de reservas (`:872,902,944,1502`) y disponibilidad (`:1460`). `CreateRequest` (`:1880`) es el de reserva y se usa para `POST /api/miembros` (`:1156`), cuyo cuerpo real exige `documentNumber/planId/username/password`. Causa: tres `Response` y dos `CreateRequest` con el mismo nombre simple (`BookingDtos.java:22,44`, `MemberDtos.java:16,31`, `AvailabilityDtos.java:14`) que springdoc colapsa. Además: servidor `http://localhost:18080` (`openapi.json:13`), seguridad global aplicada también a `/auth/login` (`:17-23,633` → `AppConfig.java:38`), y ninguna operación documenta 400/401/403/404/409 ni el esquema de error, pese a que `README.md` §11 promete ese formato. El inventario sí coincide: 44 operaciones = 44 mappings.

### C-3 · `Dockerfile:1,7,11` no puede construir (creado en sesión previa)
Usa `eclipse-temurin:21-jdk` y ejecuta `mvn ...` sin Maven instalado y sin `mvnw`. `docker compose build` del servicio `app` (`docker-compose.yml:24-27`) fallará siempre. Fix: imagen `maven:3.9-eclipse-temurin-21` o agregar Maven Wrapper.

### C-4 · `application.properties:11` `ddl-auto=create`
Cada arranque borra el esquema y reejecuta `import.sql`. En Docker, reiniciar el contenedor destruye la operación pese al volumen persistente (`docker-compose.yml:14-15`). Aceptable en demo; inaceptable en el despliegue que vende el compose. Fix: `validate`/`update` fuera de desarrollo (perfil).

---

## ALTOS — Reglas de negocio (verificados en vivo donde se indica)

| ID | Regla | Defecto | Evidencia |
|----|-------|---------|-----------|
| D-06 | RN-09 | `complete()` no exige que la reserva haya terminado ni `confirm()` que no haya vencido → completar una CONFIRMED futura la saca de activas y admite solape (bypass RN-01) | `BookingService.java:201-209,234-242`. **Reproducido en vivo**: reserva 17/12 10:00 → confirmar → completar = `COMPLETED` |
| D-03 | RN-06/RN-07 | Sin lock por miembro: el `FOR UPDATE` es por sala (`RoomRepository.java:28-30`); dos peticiones simultáneas en salas distintas superan `maxActiveBookings` y duplican horas incluidas | `BookingService.java:71,93-98,326-334` |
| D-01 | RN-07 | `consumedBefore` = suma total del mes sin importar fecha de la reserva nueva (crear 20-jun antes que 5-jun cobra excedente en la del 5-jun); `MemberService.consumption` reparte cronológicamente (`:163`) → `roomCost` guardado ≠ `excessCost` del endpoint | `BookingService.java:111,326-334`; `BookingRepository.java:45-55`; `MemberService.java:166-183` |
| D-02 | RN-07 | `consumption` usa plan y tarifa **actuales**, no los congelados en la reserva; cambiar plan/tarifa reescribe el histórico | `MemberService.java:166-181` vs `Booking.java:51-58` |

## ALTOS — Seguridad / entrega

| ID | Defecto | Evidencia |
|----|---------|-----------|
| S-1 | Secreto JWT y claves de BD hardcodeados y versionados, sin fail-closed (si falta la env arranca con el secreto público) | `application.properties:6-7,18`; repetido en `.env.example:15` y `docker-compose.yml:38`; `login.json` en raíz con credenciales en claro |
| S-2 | Miembro `SUSPENDED` puede seguir autenticándose y leyendo sus datos (solo se bloquea crear reservas) | `AppUserDetailsService.java:24-27`; `AuthService.java:36-43`; bloqueo solo en `BookingService.java:83-85` |
| E-1 | `Dockerfile`, `docker-compose.yml`, `.env.example` y docs nuevos **sin trackear en git** (un clon no incluye Docker); `.env.example` además no está cableado (compose no usa `env_file`/`interpolación`) | `git status`: untracked; `.gitignore:9-10` modificado sin commitear |
| E-2 | Escenario 13 de Postman no prueba concurrencia real: el Runner ejecuta secuencial y el assert `{201,409}` pasa igual | `docs/CoWorkHub.postman_collection.json:757,784-792` |

---

## MEDIOS

| Área | Hallazgo | Evidencia |
|------|----------|-----------|
| Errores | Sin parámetro obligatorio → **500** en vez de 400 (reproducido en vivo: `/api/disponibilidad` sin params y `consumo-mensual` sin `mes`); errores `/error` devuelven formato Boot por defecto, no el uniforme | `GlobalExceptionHandler.java:89-93` (sin handler `MissingServletRequestParameterException`); `AvailabilityController.java:32-34`; `MemberController.java:93` |
| RN-08 | Borde exacto 2 h rechazado (`!start.isAfter(now+2h)`); la regla admite cancelación con cargo 50 % a las 2 h | `BookingService.java:220` |
| RN-02 | Segundos ignorados: 10:00:00→10:30:59 pasa como múltiplo de 30 min | `BookingService.java:278-279`; `BookingCostCalculator.java:17` |
| RN-11 | `Location` sin unicidad de nombre (**reproducido en vivo**: segunda «Sede Centro» creada) | `Location.java:13`; `LocationService.java:40-53` |
| RN-10/11 | Sin única `(booking_id, service_id)`; la fusión es solo de código y raceable | `BookingItem.java:16`; `BookingService.java:166-179` |
| RN-12 | Bloquea borrado ante **cualquier** reserva histórica, no solo futuras/en uso | `RoomService.java:81`; `MemberService.java:141`; `AdditionalServiceService.java:68` |
| RN-13 | `confirm`/`complete` y admin de miembros verifican rol solo en controller (`@PreAuthorize`), no en servicio; `MemberService.findAll` sin `requireStaff` | `BookingService.java:201-209,234-242`; `MemberService.java:58-64` |
| Concurrencia | Transiciones sin lock y sin `@Version` en ninguna entidad: confirm/cancel/addService concurrentes se pisan | `BookingService.java:244-247` |
| Swagger | `/v3/api-docs/**` y `/swagger-ui/**` públicos sin token | `SecurityConfig.java:52-54` |
| Frontend | JWT en `localStorage` (robable por XSS; `innerHTML`/`onclick` masivo mitigado solo parcialmente por `esc()`); credenciales demo visibles en el login; sin UI para quitar servicios (RN-10 sí soportado por API); `logout()` no limpia estado en memoria | `app.js:5,9,113,324,347,480-503,924-937`; `index.html:31-39,62` |
| Pruebas | 23 unitarias reales, pero sin controladores/seguridad/integración; RN-10 y RN-12 sin cubrir; test RN-13 tautológico (mockea el método bajo prueba) | `BookingServiceTest.java:101,254-255,275`; solo 3 de 11 handlers probados |
| Postman | IDs de semilla fijos (`cancelledBookingId=9`, sala 1); esc. 7 depende de la hora (fuera de ~08:00-16:00 la creación falla y cascada); esc. 10b puede pasar vacuamente sin login previo | `CoWorkHub.postman_collection.json:29-30,536,549,665` |
| Datos | `migration.sql` es copia byte a byte de `import.sql` (doble ejecución explota por únicos; sin DDL no es migración); semilla con una CONFIRMED para miembro suspendido (imposible por RN-05) y una CANCELLED con fee pero room_cost 0 (imposible por RN-08) | `migration.sql:5-66` vs `import.sql:1-62`; `import.sql:45,50` |
| Docs | `docs/testing.md:50-58` contradice al README («no se pudo ejecutar ninguna prueba» — falso: hay surefire reports con 23/23 y smoke e2e); README afirma «25 comprobaciones e2e» sin artefacto que lo respalde; puerto 3307≠3308 entre README y perfil local | `docs/testing.md`; `README.md:106,136,652` |

## BAJOS

- CORS `allowedOriginPatterns("*")` + headers `*` (`SecurityConfig.java:88-92`; mitigado por `allowCredentials=false` + Bearer).
- `JwtService.java:28` usa `Instant.now()` en vez del `Clock` inyectado; sin `iss/aud`, sin validación de longitud del secreto, sin revocación.
- `CurrentUser.java:25` `isAuthenticated()` true para anónimos; `MemberDtos.java:22` contraseña mínima 6; `@Valid` sobre lista deprecado (HV000271).
- Entidades sin `equals/hashCode` ni `@Version`; EAGER casi universal; sin paginación en `findAll`; `getEntity` públicos sin `@Transactional` (LazyInitialization fuera de tx del llamante, mitigado por `open-in-view=false`).
- `docker-compose.yml:1` `version:` obsoleto; `Dockerfile` con `-DskipTests` y sin `.dockerignore`; nombre de repositorio en `docs/architecture.md:42` cita `BookingRepository.findByIdForUpdate` (inexistente; es `RoomRepository`).
- Codificación: la API devuelve `Bogotǭ` por `Bogotá` (charset de conexión/import), visible en `GET /api/sedes`.

---

## Cumplimiento RN-01…RN-13 (resumen)

| RN | Estado | Nota |
|----|--------|------|
| RN-01 | ✅ | Solape + contiguas OK; lock por sala correcto (pero escenario 13 no lo prueba en simultáneo real) |
| RN-02 | ⚠️ | Segundos ignorados (D-05) |
| RN-03 | ✅ | Anticipación 1 h y horario de sede correctos, bordes incluidos |
| RN-04 | ✅ | Sala activa y capacidad |
| RN-05 | ⚠️ | Bloquea crear, no el login/lectura del suspendido (S-2) |
| RN-06 | ⚠️ | Race entre salas (D-03) |
| RN-07 | ⚠️ | Núcleo correcto; agregación retroactiva e inconsistente (D-01/D-02) |
| RN-08 | ⚠️ | Borde exacto 2 h (D-04) |
| RN-09 | ⚠️ | Grafo correcto, sin guarda temporal (D-06) ni lock (D-13) |
| RN-10 | ✅ | Solo PENDING; merge en servicio (falta UI de quitar + única en BD) |
| RN-11 | ⚠️ | `Location` sin unicidad (D-08); resto OK |
| RN-12 | ⚠️ | Sobre-bloqueante con históricos (D-10) |
| RN-13 | ⚠️ | API: 403 verificados; servicio sin defensa propia (D-07) |

RF-01…RF-15: implementados en controladores/servicios (44 operaciones). Frontend consume API real con `fetch`+JWT, roles UI = backend; sin mocks (el único `localStorage` es el token).

## Verificado en vivo (esta auditoría)

- `GET /actuator/health` → `UP`; frontend `/` → 200; login `admin/admin123` → JWT HS512, 3600 s.
- BCrypt en `import.sql:32-35` ($2a$10$, 60 chars) y login correcto para los 4 usuarios semilla.
- `ana` (MEMBER) → `GET /api/miembros/2` = 403; sin token → 401; sede 999 → 404; `?estado=SUSPENDED` devuelve solo a Marta Ruiz.
- **Bug reproducido**: D-06 (COMPLETED anticipado) y D-08 (sede duplicada, limpiada). **Bug reproducido**: parámetros faltantes → 500.
- Logs de arranque: warnings de FK en fase drop (`Table ... doesn't exist`) de `ddl-auto=create`; las FK quedan creadas (verificado en `information_schema`).
- 23 tests en `target/surefire-reports`: 15+5+3, 0 fallos.

## Plan de corrección priorizado

1. Revertir import Jackson en `SecurityConfig.java:4` y recompilar (C-1); arreglar `Dockerfile` con imagen Maven (C-3).
2. Renombrar DTOs de respuesta/request por recurso (`BookingResponse`, `MemberResponse`, …) y regenerar `docs/openapi.json` en el puerto 8080 (C-2).
3. Guardia temporal en `complete`/`confirm` (D-06) + test; lock por miembro o `@Version` (D-03/D-13).
4. Handlers 400/405 para parámetros faltantes y método no soportado; formato uniforme también en `/error`.
5. Secretos por env fail-closed (`${APP_JWT_SECRET}` sin default), bloquear login de suspendidos, unicidad en `Location`, borde 2 h de RN-08, segundos en RN-02.
6. Fuente única de cálculo RN-07 (persistir costo y reutilizar en `consumption`); RN-12 solo futuras; `ddl-auto=validate` fuera de dev; versionar Docker/docs.
