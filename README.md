# CoWorkHub

Aplicación web para la **gestión de una red de coworking**: miembros, sedes, salas, planes de membresía, equipamientos, servicios adicionales, disponibilidad y reservas. El backend es una **API REST con Spring Boot** y el frontend es una aplicación **HTML, CSS y JavaScript** servida por el mismo proyecto que consume esa API. La base de datos es **MySQL 8**.

El sistema aplica validaciones de negocio para impedir reservas duplicadas, controlar las horas incluidas en cada plan, calcular el cobro de cancelaciones y restringir cada operación según el rol del usuario autenticado.

---

## 1. Integrante

- **Proyecto individual**: José.

> Trabajo final del curso de Spring Boot. Integra los módulos 01 a 08: proyecto base, inyección de dependencias, JPA, base de datos y relaciones, API REST, Swagger, excepciones y seguridad.

---

## 2. Tecnologías utilizadas

| Tecnología | Versión / uso |
|---|---|
| Java | 21 |
| Spring Boot | 4.1.3 |
| Maven | 3.9+ (o el Maven incluido en IntelliJ IDEA) |
| Spring Web | API REST |
| Spring Data JPA / Hibernate | Persistencia |
| Spring Security + JWT (jjwt) | Autenticación y autorización |
| Bean Validation | Validación de DTO |
| Springdoc OpenAPI | Swagger UI y `docs/openapi.json` |
| MySQL | 8.x |
| HTML5, CSS3, JavaScript (vanilla) | Frontend |
| JUnit 5 + Mockito | Pruebas unitarias |

---

## 3. Requisitos previos

- JDK 21 instalado y `JAVA_HOME` configurado.
- Maven 3.9 o superior (o usar el Maven de IntelliJ IDEA).
- MySQL 8 corriendo en `localhost:3306`, o Docker para levantar MySQL.
- Puerto `8080` libre para la aplicación.

Verificar Java y Maven:

```bash
java -version
mvn -v
```

---

## 4. Base de datos

### Opción A: Docker (recomendada)

Ejecutar en una sola línea (Windows PowerShell/CMD, sin las `\`):

```bash
docker run -d --name coworkhub-mysql -e MYSQL_DATABASE=coworkhub -e MYSQL_USER=coworkhub -e MYSQL_PASSWORD=coworkhub -e MYSQL_ROOT_PASSWORD=root -p 3306:3306 -v coworkhub-datos:/var/lib/mysql mysql:8.4
```

Esperar a que el contenedor esté listo:

```bash
docker logs coworkhub-mysql
```

Cuando aparezca `ready for connections`, arrancar el proyecto.

Si el puerto `3306` está ocupado, usar `-p 3307:3306` y cambiar también el puerto en `src/main/resources/application.properties` o usar el perfil `local`.

### Opción B: MySQL instalado localmente

```sql
CREATE DATABASE coworkhub CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'coworkhub'@'localhost' IDENTIFIED BY 'coworkhub';
GRANT ALL PRIVILEGES ON coworkhub.* TO 'coworkhub'@'localhost';
FLUSH PRIVILEGES;
```

### Configuración de la conexión

`src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/coworkhub?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8
spring.datasource.username=coworkhub
spring.datasource.password=coworkhub
```

Con `spring.jpa.hibernate.ddl-auto=create`, **Hibernate elimina y crea las tablas en cada arranque** y después ejecuta automáticamente `src/main/resources/import.sql` con los datos de prueba. Por eso los datos iniciales siempre son los mismos y no se duplican.

El archivo `src/main/resources/migration.sql` contiene los mismos datos de prueba y se incluye como entregable para poder cargarlos manualmente sobre un esquema ya creado.

### Variables de entorno (opcional)

Spring Boot permite sobreescribir la configuración sin editar archivos:

| Variable | Ejemplo |
|---|---|
| `SERVER_PORT` | `8080` |
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://localhost:3306/coworkhub?...` |
| `SPRING_DATASOURCE_USERNAME` | `coworkhub` |
| `SPRING_DATASOURCE_PASSWORD` | `coworkhub` |
| `APP_JWT_SECRET` | una clave de al menos 32 caracteres |
| `APP_JWT_EXPIRATION_MINUTES` | `60` |

En PowerShell:

```powershell
$env:SPRING_DATASOURCE_URL="jdbc:mysql://localhost:3306/coworkhub?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8"
$env:SPRING_DATASOURCE_USERNAME="coworkhub"
$env:SPRING_DATASOURCE_PASSWORD="coworkhub"
```

---

## 5. Ejecución

### Backend + frontend

Desde la raíz del proyecto:

```bash
mvn spring-boot:run
```

La aplicación queda disponible en:

- Frontend: <http://localhost:8080/>
- Swagger UI: <http://localhost:8080/swagger-ui.html>
- OpenAPI JSON: <http://localhost:8080/v3/api-docs>
- Health check: <http://localhost:8080/actuator/health>

El frontend no necesita un servidor aparte: Spring Boot sirve `src/main/resources/static/index.html`, `css/styles.css` y `js/app.js`.

### Perfil local (MySQL en el puerto 3308)

El proyecto incluye `application-local.properties` para un MySQL alternativo en el puerto `3308`:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

### Pruebas

```bash
mvn test
```

Las pruebas unitarias cubren el cálculo de costos, las reglas de reservas, las cancelaciones y el manejo uniforme de errores.

---

## 6. Usuarios de prueba

| Usuario | Contraseña | Rol | memberId |
|---|---|---|---|
| `admin` | `admin123` | ADMIN | — |
| `recepcion` | `recep123` | RECEPTIONIST | — |
| `ana` | `ana123` | MEMBER | 1 |
| `luis` | `luis123` | MEMBER | 2 |

Los miembros `Marta Ruiz` (SUSPENDED), `Camila Torres` y `Pedro Ramírez` existen en los datos de prueba, pero no tienen cuenta de usuario. Esto permite probar el registro de reservas a su nombre por parte de ADMIN o RECEPTIONIST y el escenario de miembros suspendidos.

### Roles

- **ADMIN**: crea, actualiza y elimina todos los catálogos (sedes, salas, equipamientos, servicios y planes). También puede gestionar miembros y reservas.
- **RECEPTIONIST**: gestiona miembros y reservas. No puede modificar catálogos.
- **MEMBER**: consulta catálogos y disponibilidad, crea y gestiona **solo sus propias reservas** y consulta **solo su propio consumo**. Recibe `403` si intenta acceder a datos de otro miembro.

---

## 7. Autenticación

1. Hacer `POST /auth/login` con usuario y contraseña.
2. Copiar el `token` de la respuesta.
3. Enviar en las siguientes peticiones:

```http
Authorization: Bearer <token>
```

El token vence a los 60 minutos. `GET /auth/me` devuelve `username`, `role` y `memberId` del token actual.

Ejemplo:

```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'
```

---

## 8. Endpoints principales

Base URL: `http://localhost:8080`

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| POST | `/auth/login` | Público | Devuelve el JWT |
| GET | `/auth/me` | Autenticado | Datos del usuario autenticado |
| GET | `/actuator/health` | Público | Estado del servicio |
| GET | `/swagger-ui.html`, `/v3/api-docs` | Público | Documentación |
| GET | `/api/sedes`, `/api/salas`, `/api/equipamientos`, `/api/servicios-adicionales`, `/api/planes` | Autenticado | Listar catálogos |
| GET | `/api/{recurso}/{id}` | Autenticado | Consultar un registro |
| POST | `/api/{recurso}` | ADMIN | Crear catálogo |
| PUT | `/api/{recurso}/{id}` | ADMIN | Actualizar catálogo |
| DELETE | `/api/{recurso}/{id}` | ADMIN | Eliminar si no está en uso (RN-12) |
| GET | `/api/miembros?nombre=&estado=` | ADMIN, RECEPTIONIST | Listar miembros |
| GET | `/api/miembros/{id}` | ADMIN, RECEPTIONIST, MEMBER (solo el suyo) | Consultar miembro |
| POST | `/api/miembros` | ADMIN, RECEPTIONIST | Crear miembro + cuenta |
| PUT | `/api/miembros/{id}` | ADMIN, RECEPTIONIST | Actualizar nombre, email y plan |
| PATCH | `/api/miembros/{id}/suspender` | ADMIN, RECEPTIONIST | Suspender |
| PATCH | `/api/miembros/{id}/activar` | ADMIN, RECEPTIONIST | Reactivar |
| DELETE | `/api/miembros/{id}` | ADMIN, RECEPTIONIST | Eliminar sin reservas (RN-12) |
| GET | `/api/miembros/{id}/consumo-mensual?mes=yyyy-MM` | ADMIN, RECEPTIONIST, MEMBER (solo el suyo) | Consumo del mes |
| GET | `/api/disponibilidad?fecha=&horaInicio=&horaFin=&capacidadMinima=&equipamientoIds=` | Autenticado | Salas libres |
| POST | `/api/reservas` | ADMIN, RECEPTIONIST, MEMBER (solo a su nombre) | Crear reserva |
| GET | `/api/reservas/{id}` | ADMIN, RECEPTIONIST, MEMBER (solo la suya) | Consultar reserva |
| GET | `/api/reservas?miembroId=&fecha=&estado=` | ADMIN, RECEPTIONIST, MEMBER (solo las suyas) | Listar reservas |
| POST | `/api/reservas/{id}/servicios` | ADMIN, RECEPTIONIST, MEMBER (solo la suya) | Agregar servicio (PENDING) |
| DELETE | `/api/reservas/{id}/servicios/{serviceId}` | ADMIN, RECEPTIONIST, MEMBER (solo la suya) | Quitar servicio (PENDING) |
| POST | `/api/reservas/{id}/confirmar` | ADMIN, RECEPTIONIST | Confirmar |
| POST | `/api/reservas/{id}/cancelar` | ADMIN, RECEPTIONIST, MEMBER (solo la suya) | Cancelar aplicando RN-08 |
| POST | `/api/reservas/{id}/completar` | ADMIN, RECEPTIONIST | Completar |

Los detalles completos, esquemas y ejemplos están en `docs/openapi.json` y en Swagger UI.

### Formato uniforme de error

```json
{
  "error": "La sala ya está reservada en ese horario",
  "codigo": "RN-01",
  "timestamp": "2030-06-03T13:00:00Z"
}
```

Códigos HTTP:

- `200` / `201`: éxito.
- `400`: datos faltantes o con formato inválido.
- `401`: token ausente, vencido o inválido.
- `403`: el usuario no tiene permiso.
- `404`: el recurso no existe.
- `409`: se violó una regla de negocio (`RN-01`, `RN-02`, `RN-03`, `RN-04`, `RN-05`, `RN-06`, `RN-08`, `RN-09`, `RN-10`, `RN-12`) o hay un duplicado (`RN-11`).

---

## 9. Reglas de negocio implementadas

| Código | Regla |
|---|---|
| RN-01 | Una sala no puede tener dos reservas `PENDING` o `CONFIRMED` que se crucen. Las reservas contiguas (10:00–11:00 y 11:00–12:00) sí se permiten. |
| RN-02 | Duración entre 30 min y 8 h, múltiplo de 30 min, mismo día. |
| RN-03 | La reserva debe estar dentro del horario de la sede, ser futura y tener al menos 1 h de anticipación. |
| RN-04 | La sala debe estar activa y no se puede superar su capacidad. |
| RN-05 | Solo reserva un miembro `ACTIVE`. |
| RN-06 | Máximo de reservas activas futuras según `plan.maxActiveBookings`. |
| RN-07 | Las horas incluidas del plan no se cobran. Solo los excedentes pagan `hourlyRate × (1 − averageDiscount)`. Los servicios pagan `quantity × unitPrice`. |
| RN-08 | Cancelación con 24 h o más: sin cargo. Entre 24 h y 2 h: 50 % del costo de la sala. Con menos de 2 h o si ya comenzó: no se puede cancelar. |
| RN-09 | Transiciones válidas: `PENDING → CONFIRMED → COMPLETED` y `PENDING/CONFIRMED → CANCELLED`. |
| RN-10 | Los servicios solo se administran mientras la reserva está `PENDING`. |
| RN-11 | Documento, email y usuario únicos; nombres de sede, sala, equipamiento, servicio y plan únicos. |
| RN-12 | No se elimina un registro en uso (sede con salas, plan con miembros, sala/miembro con reservas, equipamiento/servicio usado). |
| RN-13 | Cada rol solo accede a las operaciones permitidas. |

La concurrencia de RN-01 se resuelve bloqueando la sala con `SELECT ... FOR UPDATE` (`RoomRepository.findByIdForUpdate`). Así, dos solicitudes simultáneas para la misma sala y horario no pueden confirmarse ambas.

---

## 10. Datos de prueba (`import.sql` / `migration.sql`)

El archivo inicial incluye:

- 2 sedes.
- 6 salas (una inactiva) con equipamiento.
- 4 equipamientos.
- 3 planes: Básico, Profesional y Corporativo.
- 5 miembros, incluida una miembro suspendida.
- 4 cuentas: 1 ADMIN, 1 RECEPTIONIST y 2 MEMBER vinculadas a sus miembros.
- 3 servicios adicionales.
- 15 reservas en todos los estados (`PENDING`, `CONFIRMED`, `COMPLETED`, `CANCELLED`) y varias con servicios.
- Las reservas usan `CURDATE()` de MySQL para que las fechas futuras sigan siendo futuras al ejecutar el proyecto en otra fecha.

Las contraseñas del archivo están codificadas con BCrypt.

---

## 11. Frontend

El frontend está en `src/main/resources/static`:

- `index.html`: login, dashboard, disponibilidad, reservas, miembros, catálogos y consumo.
- `css/styles.css`: estilos responsive.
- `js/app.js`: consumo de la API con `fetch`, manejo del JWT en `localStorage`, filtros, modales y acciones por rol.

Funcionalidades visibles:

- Login con JWT y cierre de sesión.
- Dashboard con indicadores según el rol.
- Búsqueda de disponibilidad con filtros.
- Creación de reservas con servicios adicionales.
- Confirmación, cancelación y finalización de reservas.
- Gestión de miembros y consulta de consumo mensual.
- CRUD de catálogos para ADMIN.
- Mensajes de error del backend en la interfaz.

---

## 12. Colección Postman / Insomnia

La colección se encuentra en:

```text
docs/CoWorkHub.postman_collection.json
```

Incluye los **14 escenarios de aceptación** del enunciado:

1. Reservar una sala libre con 2 servicios → `201`.
2. Reservar en un horario que se cruza con otra reserva → `409` `RN-01`.
3. Reservar 10:00–11:00 cuando otra reserva termina a las 10:00 → `201`.
4. Reservar fuera del horario de la sede → `409` `RN-03`.
5. Cancelar con 36 h de anticipación → `200`, cargo `0`.
6. Cancelar con 5 h de anticipación → `200`, cargo del 50 %.
7. Cancelar con 1 h de anticipación → `409` `RN-08`.
8. Confirmar una reserva cancelada → `409` `RN-09`.
9. Un miembro consulta la reserva de otro → `403`.
10. Llamar un endpoint protegido sin token o con token alterado → `401`.
11. Eliminar una sala con reservas futuras → `409` `RN-12`.
12. Crear una sede sin nombre → `400`.
13. Enviar dos solicitudes simultáneas para la misma sala y horario → una `201` y otra `409`.
14. Listar miembros con `estado=SUSPENDED` → `200` solo con miembros suspendidos.

Para ejecutarla:

1. Importar el archivo en Postman.
2. Confirmar la variable `baseUrl` (`http://localhost:8080`).
3. Ejecutar primero **Auth → Login ADMIN** (u otro usuario) para guardar el token.
4. Ejecutar las carpetas en orden. Algunas solicitudes usan variables (`bookingId`, `roomId`, etc.) que se completan con las respuestas anteriores.
5. Ejecutar los escenarios de cancelación en horario de atención de la sede (preferiblemente entre 08:00 y 16:00), porque las reservas se crean con horas relativas al momento de la ejecución. El escenario 6 crea automáticamente un plan sin horas incluidas y un miembro de prueba para que el cargo del 50 % siempre sea mayor que cero.

---

## 13. Documentación OpenAPI

- `docs/openapi.json`: especificación OpenAPI 3.1 con todos los endpoints, parámetros, cuerpos, respuestas y esquema de seguridad `bearerAuth`.
- Swagger UI: <http://localhost:8080/swagger-ui.html>
- JSON generado por la aplicación: <http://localhost:8080/v3/api-docs>

---

## 14. Evidencias de funcionamiento

Con la aplicación y MySQL en ejecución, se pueden reproducir estos casos:

```bash
# Login
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'

# Catálogos (requiere token)
curl http://localhost:8080/api/sedes -H "Authorization: Bearer <token>"
curl http://localhost:8080/api/salas -H "Authorization: Bearer <token>"

# Disponibilidad
curl "http://localhost:8080/api/disponibilidad?fecha=2026-12-20&horaInicio=09:00&horaFin=11:00&capacidadMinima=4" \
  -H "Authorization: Bearer <token>"

# Miembros suspendidos (escenario 14)
curl "http://localhost:8080/api/miembros?estado=SUSPENDED" \
  -H "Authorization: Bearer <token>"

# Consumo mensual de Ana
curl "http://localhost:8080/api/miembros/1/consumo-mensual?mes=2026-12" \
  -H "Authorization: Bearer <token>"
```

Resultados esperados de los escenarios críticos: `201` al crear una reserva válida, `409` con `codigo: "RN-01"` al cruzar horarios, `409` con `codigo: "RN-08"` al cancelar con menos de 2 h, `403` al consultar datos ajenos como MEMBER y `401` sin token.

Además de las 23 pruebas unitarias (`mvn test`), se ejecutó una validación de extremo a extremo con la aplicación arrancada sobre una base de datos en memoria compatible con MySQL: 24 comprobaciones sobre autenticación, datos iniciales, los 14 escenarios de aceptación y consultas de consumo. Todas finalizaron correctamente, incluida la cancelación con 36 h (cargo 0), la cancelación con ~5 h (50 % de la tarifa de sala), el rechazo por RN-08 y la creación simultánea de dos reservas idénticas (una `201` y otra `409` con RN-01).

---

## 15. Estructura del proyecto

```text
Proyecto_Sprint_Boot/
├── docs/
│   ├── CoWorkHub.postman_collection.json
│   └── openapi.json
├── src/
│   ├── main/
│   │   ├── java/com/coworkhub/
│   │   │   ├── config/         # Seguridad, JWT, Clock, OpenAPI
│   │   │   ├── controller/     # Endpoints REST
│   │   │   ├── domain/         # Entidades JPA y enums
│   │   │   ├── dto/            # DTO de entrada y salida
│   │   │   ├── exception/      # Excepciones propias y handler global
│   │   │   ├── repository/     # Repositorios Spring Data
│   │   │   ├── security/       # JWT, filtro y usuario actual
│   │   │   └── service/        # Reglas de negocio
│   │   └── resources/
│   │       ├── static/         # Frontend HTML/CSS/JS
│   │       ├── application.properties
│   │       ├── import.sql      # Datos iniciales ejecutados por Hibernate
│   │       └── migration.sql   # Copia de los datos para entrega
│   └── test/                    # Pruebas unitarias
├── pom.xml
└── README.md
```
