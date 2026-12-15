# CoWorkHub — Plan y Resultados de Pruebas

## 1. Pruebas automatizadas (backend)

Se requieren pruebas unitarias y de integración con JUnit 5, Mockito y Spring Boot Test.

### Pruebas unitarias (sin base de datos)
| Clase bajo prueba | Qué se prueba | Reglas |
|-------------------|---------------|--------|
| `BookingCostCalculator` | `durationHours`, `roomCost` | RN-02, RN-07 |
| Servicios de catálogo | Validación de unicidad | RN-11 |
| Servicios de miembro | Cambio de estado ACTIVE/SUSPENDED | RN-05 |

### Pruebas de integración (con base de datos)
| Escenario | Método | Endpoint | Resultado esperado | Regla |
|-----------|--------|----------|-------------------|-------|
| Crear reserva válida | POST | `/api/reservas` | `201` | RF-04 |
| Reserva superpuesta | POST | `/api/reservas` | `409` `RN-01` | RN-01 |
| Reserva contigua | POST | `/api/reservas` | `201` | RN-01 |
| Fuera de horario | POST | `/api/reservas` | `409` `RN-03` | RN-03 |
| Cancelar ≥24 h | POST | `/api/reservas/{id}/cancelar` | `200`, cargo `0` | RN-08 |
| Cancelar 2–24 h | POST | `/api/reservas/{id}/cancelar` | `200`, cargo 50 % | RN-08 |
| Cancelar <2 h | POST | `/api/reservas/{id}/cancelar` | `409` `RN-08` | RN-08 |
| Confirmar cancelada | POST | `/api/reservas/{id}/confirmar` | `409` `RN-09` | RN-09 |
| Miembro consulta ajeno | GET | `/api/reservas/{id}` | `403` | RN-13 |
| Sin token | Cualquier protegido | — | `401` | RF-11 |
| Eliminar sala con reservas | DELETE | `/api/salas/{id}` | `409` `RN-12` | RN-12 |
| Sede sin nombre | POST | `/api/sedes` | `400` | RF-01 |
| Solicitudes simultáneas | POST | `/api/reservas` | Una `201`, otra `409` | RN-01 |
| Miembros suspendidos | GET | `/api/miembros?estado=SUSPENDED` | `200` solo suspendidos | RF-02 |

## 2. Ejecución de pruebas

```bash
# Pruebas unitarias
mvn test

# Ejecutar la aplicación
mvn spring-boot:run
```

## 3. Pruebas de extremo a extremo (Postman)

Colección: `docs/CoWorkHub.postman_collection.json`

Incluye los 14 escenarios de aceptación con variables de entorno reutilizables (`baseUrl`, `token`, `bookingId`, `roomId`, etc.).

## 4. Estado de ejecución

Las pruebas unitarias se ejecutan con `mvn test` (JDK 21 + Maven, o el contenedor Docker) y los resultados quedan en `target/surefire-reports`. La aplicación se ejecuta contra MySQL 8 (`mvn spring-boot:run` o Docker) y los 14 escenarios se verifican con la colección Postman de `docs/`.

Limitación conocida: el escenario 13 (simultaneidad) no puede probarse de forma realmente concurrente con el Collection Runner de Postman (ejecuta secuencial); la concurrencia RN-01 se garantiza con el bloqueo `PESSIMISTIC_WRITE` por sala y se verifica manualmente con dos clientes en paralelo.
