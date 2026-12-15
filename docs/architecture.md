# CoWorkHub â€” DocumentaciÃ³n de Arquitectura

## 1. VisiÃ³n general
CoWorkHub es una aplicaciÃ³n monolÃ­tica compuesta por un **backend Spring Boot** y un **frontend vanilla** (HTML5, CSS3, JavaScript) servido estÃ¡ticamente desde el propio backend. La base de datos es MySQL 8.

## 2. Capas del backend
Se aplica arquitectura por capas con separaciÃ³n de responsabilidades y principios SOLID:

| Capa | Paquete | Responsabilidad |
|------|---------|-----------------|
| `config` | `com.coworkhub.config` | ConfiguraciÃ³n de seguridad, CORS, JWT, OpenAPI, Clock |
| `controller` | `com.coworkhub.controller` | Endpoints REST, anotaciones OpenAPI, recepciÃ³n de peticiones |
| `service` | `com.coworkhub.service` | Reglas de negocio (RN-01 a RN-13), transacciones, concurrencia |
| `repository` | `com.coworkhub.repository` | Acceso a datos con Spring Data JPA, consultas personalizadas |
| `domain` | `com.coworkhub.domain` | Entidades JPA y enumeraciones |
| `dto` | `com.coworkhub.dto` | DTO de entrada y salida, mapeador (ApiMapper) |
| `exception` | `com.coworkhub.exception` | Excepciones propias y handler global con `@RestControllerAdvice` |
| `security` | `com.coworkhub.security` | Filtro JWT, usuario actual, utilidades de token |

## 3. Modelo de datos (9 entidades)
| Entidad | Tabla | Relaciones principales |
|---------|-------|------------------------|
| `Location` | `locations` | 1:N con `Room` |
| `Room` | `rooms` | N:1 `Location`, N:N `Equipment` (vÃ­a `room_equipment`), 1:N `Booking` |
| `Equipment` | `equipments` | N:N `Room` |
| `MembershipPlan` | `membership_plans` | 1:N `Member` |
| `Member` | `members` | N:1 `MembershipPlan`, 1:1 `UserAccount`, 1:N `Booking` |
| `UserAccount` | `user_accounts` | 1:1 `Member` |
| `Booking` | `bookings` | N:1 `Room`, N:1 `Member`, 1:N `BookingItem` |
| `AdditionalService` | `additional_services` | 1:N `BookingItem` |
| `BookingItem` | `booking_items` | N:1 `Booking`, N:1 `AdditionalService` |

### Enumeraciones
- `RoomType`: MEETING_ROOM, PRIVATE_OFFICE, DESK
- `MemberStatus`: ACTIVE, SUSPENDED
- `BookingStatus`: PENDING, CONFIRMED, COMPLETED, CANCELLED
- `Role`: ADMIN, RECEPTIONIST, MEMBER

## 4. Reglas de negocio implementadas (RN-01 a RN-13)
| CÃ³digo | Regla | UbicaciÃ³n |
|--------|-------|-----------|
| RN-01 | No reservas superpuestas (bloqueo `SELECT FOR UPDATE`) | `BookingService.create` + `RoomRepository.findByIdForUpdate` |
| RN-02 | DuraciÃ³n 30 minâ€“8 h, mÃºltiplo de 30 min, mismo dÃ­a | `BookingService.validateTimes` |
| RN-03 | Dentro del horario de la sede, futura, al menos 1 h de anticipaciÃ³n | `BookingService.validateTimes` / `validateInsideOpeningHours` |
| RN-04 | Sala activa y capacidad no superada | `BookingService.create` |
| RN-05 | Solo miembro ACTIVE reserva | `BookingService.create` |
| RN-06 | MÃ¡ximo reservas activas futuras segÃºn plan | `BookingService.create` |
| RN-07 | CÃ¡lculo de horas excedentes con descuento | `BookingCostCalculator.roomCost` |
| RN-08 | PolÃ­ticas de cancelaciÃ³n (0 %, 50 %, no cancelable) | `BookingService.cancel` |
| RN-09 | Transiciones vÃ¡lidas de estado | `BookingService.confirm` / `cancel` / `complete` |
| RN-10 | Servicios solo en PENDING | `BookingService.addService` / `removeService` |
| RN-11 | Unicidad de documento, email, usuario, nombres | Validaciones en servicios de catÃ¡logo y miembros |
| RN-12 | No eliminar registros en uso | Servicios de eliminaciÃ³n (sede, sala, plan, miembro, equipamiento, servicio) |
| RN-13 | AutorizaciÃ³n por roles | `SecurityConfig` + `@PreAuthorize` + `CurrentUser.requireSelfOrStaff` |

## 5. Seguridad
- AutenticaciÃ³n stateless con JWT (jjwt, expiraciÃ³n 60 min).
- ContraseÃ±as con BCrypt.
- `SecurityFilterChain` con CORS configurado.
- Endpoints pÃºblicos: `/auth/login`, `/actuator/health`, `/actuator/info`, `/v3/api-docs/**`, `/swagger-ui/**`, recursos estÃ¡ticos.
- Resto de endpoints requieren autenticaciÃ³n.
- AutorizaciÃ³n por rol con `@PreAuthorize` y validaciÃ³n de propiedad de recursos (`CurrentUser.requireSelfOrStaff`).

## 6. Frontend
- Servido estÃ¡ticamente desde `/static`.
- `index.html` con navegaciÃ³n por rol (sidebar, barra superior).
- `js/app.js` con cliente HTTP (`fetch`), gestiÃ³n de JWT en `localStorage`, modales, notificaciones toast, validaciÃ³n de formularios.
- DiseÃ±o responsive con variables CSS (morado #7C3AED, Ã­ndigo #4F46E5).

## 7. Base de datos
- MySQL 8, esquema creado por Hibernate (`ddl-auto=create` en desarrollo).
- Datos iniciales en `src/main/resources/import.sql` (ejecutado automÃ¡ticamente por Hibernate).
- `src/main/resources/migration.sql` como copia para carga manual.

## 8. DocumentaciÃ³n API
- Swagger UI en `/swagger-ui.html`.
- OpenAPI JSON en `/v3/api-docs` y exportado a `docs/openapi.json`.

## 9. Infraestructura
- `docker-compose.yml`: MySQL 8.4 + aplicaciÃ³n Spring Boot.
- `Dockerfile`: build multi-etapa con Eclipse Temurin 21.
- `.env.example`: variables de entorno de ejemplo.

## 10. Decisiones tÃ©cnicas
- `Clock` inyectado para controlar la hora actual (pruebas deterministas).
- `SELECT ... FOR UPDATE` para evitar reservas duplicadas bajo concurrencia.
- `BigDecimal` para valores monetarios.
- DTOs para entrada y salida; las entidades no se exponen directamente.
- `@RestControllerAdvice` para manejo centralizado de excepciones con formato uniforme `{ error, codigo, timestamp }`.
- `spring.jpa.open-in-view=false` para evitar carga perezosa inesperada y forzar consultas explÃ­citas.

