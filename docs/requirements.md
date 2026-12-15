# CoWorkHub â€” Matriz de Trazabilidad de Requisitos

Este documento relaciona los requisitos del enunciado (`pro.md`) con su implementaciÃ³n en el cÃ³digo y las pruebas asociadas.

## 1. Reglas de negocio (RN-01 a RN-13)

| ID | DescripciÃ³n | ImplementaciÃ³n | Prueba | Estado |
|----|-------------|----------------|--------|--------|
| RN-01 | Sala no puede tener reservas superpuestas (PENDING/CONFIRMED); contiguas sÃ­ | `BookingService.create`, `RoomRepository.findByIdForUpdate`, `countOverlapping` | Prueba de reserva superpuesta y simultÃ¡nea | PARCIAL (requiere ejecuciÃ³n) |
| RN-02 | DuraciÃ³n 30 minâ€“8 h, mÃºltiplo de 30 min, mismo dÃ­a | `BookingService.validateTimes` | Prueba de duraciÃ³n invÃ¡lida | PARCIAL |
| RN-03 | Dentro del horario de sede, futura, al menos 1 h de anticipaciÃ³n | `BookingService.validateTimes`, `validateInsideOpeningHours` | Prueba fuera de horario y sin anticipaciÃ³n | PARCIAL |
| RN-04 | Sala activa y capacidad no superada | `BookingService.create` | Prueba sala inactiva y exceso de capacidad | PARCIAL |
| RN-05 | Solo miembro ACTIVE reserva | `BookingService.create` | Prueba miembro suspendido | PARCIAL |
| RN-06 | MÃ¡ximo reservas activas futuras segÃºn `plan.maxActiveBookings` | `BookingService.create`, `countActiveFuture` | Prueba de lÃ­mite de reservas | PARCIAL |
| RN-07 | CÃ¡lculo de horas excedentes con descuento promedio | `BookingCostCalculator.roomCost` | Prueba de cÃ¡lculo de costos | PARCIAL |
| RN-08 | CancelaciÃ³n: 0 % (â‰¥24 h), 50 % (2â€“24 h), no cancelable (<2 h o iniciada) | `BookingService.cancel` | Pruebas de cancelaciÃ³n con diferentes anticipaciones | PARCIAL |
| RN-09 | Transiciones: PENDINGâ†’CONFIRMEDâ†’COMPLETED y PENDING/CONFIRMEDâ†’CANCELLED | `BookingService.confirm`, `cancel`, `complete` | Prueba de transiciÃ³n invÃ¡lida | PARCIAL |
| RN-10 | Servicios solo mientras PENDING | `BookingService.addService`, `removeService` | Prueba de servicio en reserva no PENDING | PARCIAL |
| RN-11 | Unicidad de documento, email, usuario, nombres | Servicios de catÃ¡logo y miembros | Prueba de duplicados | PARCIAL |
| RN-12 | No eliminar registros en uso | Servicios de eliminaciÃ³n (sede, sala, plan, miembro, equipamiento, servicio) | Prueba de eliminaciÃ³n con dependencias | PARCIAL |
| RN-13 | AutorizaciÃ³n por roles | `SecurityConfig`, `CurrentUser.requireSelfOrStaff`, `@PreAuthorize` | Prueba de acceso ajeno (403) | PARCIAL |

## 2. Requisitos funcionales (RF-01 a RF-15)

| ID | DescripciÃ³n | Endpoints | Estado |
|----|-------------|-----------|--------|
| RF-01 | CRUD de catÃ¡logos (sedes, salas, equipamientos, servicios, planes) | `GET/POST/PUT/DELETE /api/{recurso}` | COMPLETADO |
| RF-02 | GestiÃ³n de miembros y cuentas | `GET/POST/PUT/PATCH/DELETE /api/miembros` | COMPLETADO |
| RF-03 | Consulta de disponibilidad | `GET /api/disponibilidad` | COMPLETADO |
| RF-04 | CreaciÃ³n de reservas | `POST /api/reservas` | COMPLETADO |
| RF-05 | Consulta y filtrado de reservas | `GET /api/reservas`, `GET /api/reservas/{id}` | COMPLETADO |
| RF-06 | AdministraciÃ³n de servicios adicionales en reservas | `POST/DELETE /api/reservas/{id}/servicios` | COMPLETADO |
| RF-07 | ConfirmaciÃ³n de reservas | `POST /api/reservas/{id}/confirmar` | COMPLETADO |
| RF-08 | CancelaciÃ³n de reservas | `POST /api/reservas/{id}/cancelar` | COMPLETADO |
| RF-09 | FinalizaciÃ³n de reservas | `POST /api/reservas/{id}/completar` | COMPLETADO |
| RF-10 | Consulta de consumo mensual | `GET /api/miembros/{id}/consumo-mensual` | COMPLETADO |
| RF-11 | AutenticaciÃ³n JWT | `POST /auth/login`, `GET /auth/me` | COMPLETADO |
| RF-12 | AutorizaciÃ³n por roles | `@PreAuthorize`, `CurrentUser` | COMPLETADO |
| RF-13 | DocumentaciÃ³n Swagger | `/swagger-ui.html`, `/v3/api-docs`, `docs/openapi.json` | COMPLETADO |
| RF-14 | Consulta del usuario autenticado | `GET /auth/me` | COMPLETADO |
| RF-15 | VerificaciÃ³n del estado del servicio | `GET /actuator/health` | COMPLETADO |

## 3. Escenarios de aceptaciÃ³n (14)

| # | Escenario | Resultado esperado | Estado |
|---|-----------|-------------------|--------|
| 1 | Reservar sala libre con 2 servicios | `201` | PARCIAL |
| 2 | Reservar en horario que se cruza | `409` `RN-01` | PARCIAL |
| 3 | Reservar contiguo (10:00â€“11:00 tras 09:00â€“10:00) | `201` | PARCIAL |
| 4 | Reservar fuera del horario de sede | `409` `RN-03` | PARCIAL |
| 5 | Cancelar con 36 h de anticipaciÃ³n | `200`, cargo `0` | PARCIAL |
| 6 | Cancelar con 5 h de anticipaciÃ³n | `200`, cargo 50 % | PARCIAL |
| 7 | Cancelar con 1 h de anticipaciÃ³n | `409` `RN-08` | PARCIAL |
| 8 | Confirmar reserva cancelada | `409` `RN-09` | PARCIAL |
| 9 | Miembro consulta reserva de otro | `403` | PARCIAL |
| 10 | Endpoint protegido sin token | `401` | PARCIAL |
| 11 | Eliminar sala con reservas futuras | `409` `RN-12` | PARCIAL |
| 12 | Crear sede sin nombre | `400` | PARCIAL |
| 13 | Dos solicitudes simultÃ¡neas misma sala/horario | Una `201`, otra `409` | PARCIAL |
| 14 | Listar miembros suspendidos | `200` solo suspendidos | PARCIAL |

## 4. CÃ³digos HTTP y formato de error

| CÃ³digo | Significado | Formato |
|--------|-------------|---------|
| 200 | OperaciÃ³n exitosa | JSON de respuesta |
| 201 | Recurso creado | JSON de respuesta |
| 204 | EliminaciÃ³n exitosa | Sin contenido |
| 400 | Datos invÃ¡lidos | `{ error, codigo, timestamp }` |
| 401 | Token ausente/vencido/invÃ¡lido | `{ error, codigo, timestamp }` |
| 403 | Sin permiso | `{ error, codigo, timestamp }` |
| 404 | Recurso inexistente | `{ error, codigo, timestamp }` |
| 409 | Conflicto / regla de negocio | `{ error, codigo, timestamp }` |

## 5. Entregables de documentaciÃ³n

| Archivo | DescripciÃ³n | Estado |
|---------|-------------|--------|
| `README.md` | InstalaciÃ³n, ejecuciÃ³n, usuarios, Swagger, roles, evidencias | COMPLETADO |
| `docs/openapi.json` | EspecificaciÃ³n OpenAPI 3.1 | COMPLETADO |
| `docs/CoWorkHub.postman_collection.json` | 14 escenarios de aceptaciÃ³n | COMPLETADO |
| `docs/architecture.md` | Arquitectura del sistema | COMPLETADO (esta sesiÃ³n) |
| `docs/requirements.md` | Matriz de trazabilidad | COMPLETADO (esta sesiÃ³n) |
| `docs/testing.md` | Plan y resultados de pruebas | PENDIENTE |
| `docs/progress.md` | Estado del proyecto y fases | COMPLETADO (esta sesiÃ³n) |

## 6. Estados de requisitos

- **COMPLETADO**: Implementado y documentado.
- **PARCIAL**: Implementado en cÃ³digo pero no ejecutado/verificado por falta de Java/Maven en este entorno.
- **PENDIENTE**: Falta crear o completar.

> Nota: Debido a que en este entorno no estÃ¡n instalados Java 21 ni Maven, no se pudo ejecutar `mvn test` ni levantar la aplicaciÃ³n para verificar los escenarios de aceptaciÃ³n. Los estados marcados como PARCIAL requieren verificaciÃ³n una vez se disponga del entorno de ejecuciÃ³n.

