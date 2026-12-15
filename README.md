# CoWorkHub

Aplicación web para la **gestión de una red de coworking**. Permite administrar sedes, salas, equipamientos, planes de membresía, servicios adicionales, miembros, disponibilidad y reservas. El backend es una **API REST con Spring Boot** y el frontend es una aplicación **HTML, CSS y JavaScript** servida por el mismo proyecto. La base de datos es **MySQL 8**.

El sistema aplica reglas de negocio para impedir reservas duplicadas, controlar las horas incluidas en cada plan, calcular el cobro de cancelaciones y restringir cada operación según el rol del usuario autenticado.

---

## Contenido

1. [Descripción](#1-descripción)
2. [Integrante](#2-integrante)
3. [Tecnologías utilizadas](#3-tecnologías-utilizadas)
4. [Requisitos previos](#4-requisitos-previos)
5. [Base de datos](#5-base-de-datos)
6. [Ejecución](#6-ejecución)
7. [URLs del sistema](#7-urls-del-sistema)
8. [Usuarios, roles y contraseñas](#8-usuarios-roles-y-contraseñas)
9. [Autenticación con JWT](#9-autenticación-con-jwt)
10. [Recursos y endpoints](#10-recursos-y-endpoints)
11. [Formato de error y códigos HTTP](#11-formato-de-error-y-códigos-http)
12. [Reglas de negocio](#12-reglas-de-negocio)
13. [Datos de prueba](#13-datos-de-prueba)
14. [Frontend](#14-frontend)
15. [Colección Postman](#15-colección-postman)
16. [Documentación OpenAPI](#16-documentación-openapi)
17. [Evidencias de funcionamiento](#17-evidencias-de-funcionamiento)
18. [Estructura del proyecto](#18-estructura-del-proyecto)
19. [Commits por fase](#19-commits-por-fase)

---

## 1. Descripción

CoWorkHub centraliza la operación de varios espacios de coworking:

- Catálogos de **sedes, salas, equipamientos, planes y servicios adicionales**.
- **Miembros** con plan, estado (`ACTIVE` / `SUSPENDED`) y cuenta de usuario.
- Consulta de **disponibilidad** por fecha, horario, capacidad y equipamiento.
- **Reservas** con cálculo automático de costos, servicios adicionales, confirmación, cancelación y finalización.
- **Seguridad JWT** con tres roles: `ADMIN`, `RECEPTIONIST` y `MEMBER`.
- **Frontend** integrado, **Swagger UI**, colección Postman y documentación OpenAPI.

---

## 2. Integrante

- **Proyecto individual**: José.

> Trabajo final del curso de Spring Boot. Integra los módulos 01 a 08: proyecto base, inyección de dependencias, JPA, base de datos y relaciones, API REST, Swagger, excepciones y seguridad.

---

## 3. Tecnologías utilizadas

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

## 4. Requisitos previos

- JDK 21 instalado y `JAVA_HOME` configurado.
- Maven 3.9 o superior, o el Maven incluido en IntelliJ IDEA.
- MySQL 8 en `localhost:3306`, o Docker para levantar MySQL.
- Puerto `8080` libre para la aplicación.

Verificar las herramientas:

```bash
java -version
mvn -v
```

---

## 5. Base de datos

### Opción A: Docker (recomendada)

Desde PowerShell o CMD, en una sola línea:

```bash
docker run -d --name coworkhub-mysql -e MYSQL_DATABASE=coworkhub -e MYSQL_USER=coworkhub -e MYSQL_PASSWORD=coworkhub -e MYSQL_ROOT_PASSWORD=root -p 3306:3306 -v coworkhub-datos:/var/lib/mysql mysql:8.4
```

Esperar a que el contenedor esté listo:

```bash
docker logs coworkhub-mysql
```

Cuando aparezca `ready for connections`, arrancar el proyecto.

Si el puerto `3306` está ocupado, usar `-p 3307:3306` y cambiar el puerto en `application.properties` o usar el perfil `local`.

### Opción B: MySQL instalado localmente

Conectar con un usuario administrador y ejecutar:

```sql
CREATE DATABASE coworkhub CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'coworkhub'@'localhost' IDENTIFIED BY 'coworkhub';
GRANT ALL PRIVILEGES ON coworkhub.* TO 'coworkhub'@'localhost';
FLUSH PRIVILEGES;
```

### Configuración de la conexión

Archivo `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/coworkhub?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8
spring.datasource.username=coworkhub
spring.datasource.password=coworkhub
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
```

Con `spring.jpa.hibernate.ddl-auto=create`, Hibernate **crea las tablas en cada arranque** y después ejecuta automáticamente `src/main/resources/import.sql` con los datos de prueba. Esto garantiza que los datos iniciales siempre estén disponibles y no se dupliquen.

El archivo `src/main/resources/migration.sql` contiene los mismos datos y se incluye como entregable para cargarlos manualmente sobre un esquema ya creado.

### Perfil local alternativo

Para un MySQL en el puerto `3307` existe `src/main/resources/application-local.properties`:

```properties
spring.datasource.url=jdbc:mysql://localhost:3307/coworkhub?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8
spring.datasource.username=coworkhub
spring.datasource.password=coworkhub
```

Se activa con:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

### Variables de entorno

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

## 6. Ejecución

### Backend + frontend

Desde la raíz del proyecto:

```bash
mvn spring-boot:run
```

También se puede compilar y ejecutar el JAR:

```bash
mvn clean package
java -jar target/coworkhub-1.0.0.jar
```

La aplicación queda disponible en **<http://localhost:8080/>**.

El frontend no necesita un servidor aparte: Spring Boot sirve `src/main/resources/static/index.html`, `css/styles.css` y `js/app.js`.

### Pruebas unitarias

```bash
mvn test
```

Las **29 pruebas unitarias** cubren el cálculo de costos, las reglas de reservas, las cancelaciones, la autorización y el manejo uniforme de errores.

---

## 7. URLs del sistema

| Recurso | URL |
|---|---|
| Frontend | <http://localhost:8080/> |
| Swagger UI | <http://localhost:8080/swagger-ui.html> |
| OpenAPI JSON | <http://localhost:8080/v3/api-docs> |
| Health check | <http://localhost:8080/actuator/health> |
| Login | <http://localhost:8080/auth/login> |
| Usuario autenticado | <http://localhost:8080/auth/me> |
| Sedes | <http://localhost:8080/api/sedes> |
| Salas | <http://localhost:8080/api/salas> |
| Equipamientos | <http://localhost:8080/api/equipamientos> |
| Planes | <http://localhost:8080/api/planes> |
| Miembros | <http://localhost:8080/api/miembros> |
| Servicios adicionales | <http://localhost:8080/api/servicios-adicionales> |
| Disponibilidad | <http://localhost:8080/api/disponibilidad> |
| Reservas | <http://localhost:8080/api/reservas> |

Todas las URLs usan el puerto `8080`. Si se cambia `SERVER_PORT`, deben cambiarse también en el frontend, en Postman y en esta documentación.

---

## 8. Usuarios, roles y contraseñas

### 8.1 Roles del sistema

| Rol | Descripción |
|---|---|
| `ADMIN` | Acceso total. Gestiona catálogos, miembros y reservas. |
| `RECEPTIONIST` | Gestiona miembros y reservas. No modifica catálogos. |
| `MEMBER` | Consulta catálogos y disponibilidad, crea y gestiona **solo sus propias reservas** y consulta **solo su propio consumo**. Recibe `403` si intenta acceder a datos de otro miembro. |

### 8.2 Cuentas de prueba

Todas las cuentas usan autenticación JWT. Las contraseñas están codificadas con BCrypt en `import.sql`.

| Rol | Usuario | Contraseña | memberId | Nombre | Documento | Email | Plan | Estado |
|---|---|---|---|---|---|---|---|---|
| `ADMIN` | `admin` | `admin123` | — | Administrador | — | — | — | — |
| `RECEPTIONIST` | `recepcion` | `recep123` | — | Recepción | — | — | — | — |
| `MEMBER` | `ana` | `ana123` | `1` | Ana Gómez | `10203040` | ana@coworkhub.com | Profesional | `ACTIVE` |
| `MEMBER` | `luis` | `luis123` | `2` | Luis Pérez | `20304050` | luis@coworkhub.com | Básico | `ACTIVE` |

### 8.3 Miembros sin cuenta de usuario

Estos miembros existen en los datos de prueba, pero no tienen usuario. Permiten probar el registro de reservas a su nombre por parte de `ADMIN` o `RECEPTIONIST`, el consumo mensual y el escenario de miembros suspendidos.

| memberId | Nombre | Documento | Email | Plan | Estado |
|---|---|---|---|---|---|
| `3` | Marta Ruiz | `30405060` | marta@coworkhub.com | Corporativo | `SUSPENDED` |
| `4` | Camila Torres | `40506070` | camila@coworkhub.com | Profesional | `ACTIVE` |
| `5` | Pedro Ramírez | `50607080` | pedro@coworkhub.com | Corporativo | `ACTIVE` |

### 8.4 Matriz de permisos

| Operación | `ADMIN` | `RECEPTIONIST` | `MEMBER` |
|---|---|---|---|
| Listar y consultar catálogos | Sí | Sí | Sí |
| Crear, actualizar y eliminar catálogos | Sí | No | No |
| Listar miembros | Sí | Sí | No |
| Consultar miembro | Sí | Sí | Solo el suyo |
| Crear, actualizar, suspender, activar y eliminar miembros | Sí | Sí | No |
| Consultar consumo mensual | Sí | Sí | Solo el suyo |
| Consultar disponibilidad | Sí | Sí | Sí |
| Crear reservas | Sí | Sí | Solo a su nombre |
| Listar y consultar reservas | Todas | Todas | Solo las suyas |
| Agregar o quitar servicios | Sí | Sí | Solo en las suyas |
| Confirmar y completar reservas | Sí | Sí | No |
| Cancelar reservas | Sí | Sí | Solo las suyas |

---

## 9. Autenticación con JWT

1. Hacer `POST /auth/login` con usuario y contraseña.
2. Copiar el campo `token` de la respuesta.
3. Enviar el token en las siguientes peticiones:

```http
Authorization: Bearer <token>
```

El token vence a los **60 minutos**. `GET /auth/me` devuelve `username`, `role` y `memberId` del token actual.

Ejemplo de login:

```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'
```

Respuesta:

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresInSeconds": 3600,
  "username": "admin",
  "role": "ADMIN",
  "memberId": null
}
```

---

## 10. Recursos y endpoints

**Base URL:** `http://localhost:8080`

### 10.1 Autenticación

| Método | URL | Acceso | Descripción |
|---|---|---|---|
| `POST` | `http://localhost:8080/auth/login` | Público | Inicia sesión y devuelve el JWT |
| `GET` | `http://localhost:8080/auth/me` | Autenticado | Usuario, rol y `memberId` del token |

### 10.2 Sedes

| Método | URL | Acceso | Descripción |
|---|---|---|---|
| `GET` | `http://localhost:8080/api/sedes` | Autenticado | Lista las sedes |
| `GET` | `http://localhost:8080/api/sedes/{id}` | Autenticado | Consulta una sede |
| `POST` | `http://localhost:8080/api/sedes` | `ADMIN` | Crea una sede |
| `PUT` | `http://localhost:8080/api/sedes/{id}` | `ADMIN` | Actualiza una sede |
| `DELETE` | `http://localhost:8080/api/sedes/{id}` | `ADMIN` | Elimina una sede sin salas (RN-12) |

### 10.3 Salas

| Método | URL | Acceso | Descripción |
|---|---|---|---|
| `GET` | `http://localhost:8080/api/salas` | Autenticado | Lista las salas |
| `GET` | `http://localhost:8080/api/salas/{id}` | Autenticado | Consulta una sala |
| `POST` | `http://localhost:8080/api/salas` | `ADMIN` | Crea una sala |
| `PUT` | `http://localhost:8080/api/salas/{id}` | `ADMIN` | Actualiza una sala |
| `DELETE` | `http://localhost:8080/api/salas/{id}` | `ADMIN` | Elimina una sala sin reservas (RN-12) |

### 10.4 Equipamientos

| Método | URL | Acceso | Descripción |
|---|---|---|---|
| `GET` | `http://localhost:8080/api/equipamientos` | Autenticado | Lista los equipamientos |
| `GET` | `http://localhost:8080/api/equipamientos/{id}` | Autenticado | Consulta un equipamiento |
| `POST` | `http://localhost:8080/api/equipamientos` | `ADMIN` | Crea un equipamiento |
| `PUT` | `http://localhost:8080/api/equipamientos/{id}` | `ADMIN` | Actualiza un equipamiento |
| `DELETE` | `http://localhost:8080/api/equipamientos/{id}` | `ADMIN` | Elimina un equipamiento sin uso (RN-12) |

### 10.5 Planes

| Método | URL | Acceso | Descripción |
|---|---|---|---|
| `GET` | `http://localhost:8080/api/planes` | Autenticado | Lista los planes |
| `GET` | `http://localhost:8080/api/planes/{id}` | Autenticado | Consulta un plan |
| `POST` | `http://localhost:8080/api/planes` | `ADMIN` | Crea un plan |
| `PUT` | `http://localhost:8080/api/planes/{id}` | `ADMIN` | Actualiza un plan |
| `DELETE` | `http://localhost:8080/api/planes/{id}` | `ADMIN` | Elimina un plan sin miembros (RN-12) |

### 10.6 Miembros

| Método | URL | Acceso | Descripción |
|---|---|---|---|
| `GET` | `http://localhost:8080/api/miembros?nombre=&estado=` | `ADMIN`, `RECEPTIONIST` | Lista miembros con filtros opcionales |
| `GET` | `http://localhost:8080/api/miembros/{id}` | `ADMIN`, `RECEPTIONIST`, `MEMBER` (solo el suyo) | Consulta un miembro |
| `POST` | `http://localhost:8080/api/miembros` | `ADMIN`, `RECEPTIONIST` | Registra un miembro y su cuenta |
| `PUT` | `http://localhost:8080/api/miembros/{id}` | `ADMIN`, `RECEPTIONIST` | Actualiza nombre, email y plan |
| `PATCH` | `http://localhost:8080/api/miembros/{id}/suspender` | `ADMIN`, `RECEPTIONIST` | Suspende un miembro |
| `PATCH` | `http://localhost:8080/api/miembros/{id}/activar` | `ADMIN`, `RECEPTIONIST` | Reactiva un miembro |
| `DELETE` | `http://localhost:8080/api/miembros/{id}` | `ADMIN`, `RECEPTIONIST` | Elimina un miembro sin reservas (RN-12) |
| `GET` | `http://localhost:8080/api/miembros/{id}/consumo-mensual?mes=yyyy-MM` | `ADMIN`, `RECEPTIONIST`, `MEMBER` (solo el suyo) | Consumo del mes |

Filtros de la lista:

- `nombre`: búsqueda parcial por nombre.
- `estado`: `ACTIVE` o `SUSPENDED`.

Ejemplo de creación:

```json
{
  "documentNumber": "60708090",
  "fullName": "Nuevo Miembro",
  "email": "nuevo@coworkhub.com",
  "planId": 1,
  "username": "nuevo",
  "password": "nuevo123"
}
```

### 10.7 Servicios adicionales

| Método | URL | Acceso | Descripción |
|---|---|---|---|
| `GET` | `http://localhost:8080/api/servicios-adicionales` | Autenticado | Lista los servicios |
| `GET` | `http://localhost:8080/api/servicios-adicionales/{id}` | Autenticado | Consulta un servicio |
| `POST` | `http://localhost:8080/api/servicios-adicionales` | `ADMIN` | Crea un servicio |
| `PUT` | `http://localhost:8080/api/servicios-adicionales/{id}` | `ADMIN` | Actualiza un servicio |
| `DELETE` | `http://localhost:8080/api/servicios-adicionales/{id}` | `ADMIN` | Elimina un servicio sin uso (RN-12) |

### 10.8 Disponibilidad

| Método | URL | Acceso | Descripción |
|---|---|---|---|
| `GET` | `http://localhost:8080/api/disponibilidad?fecha=&horaInicio=&horaFin=` | Autenticado | Lista las salas libres |

Parámetros:

| Parámetro | Obligatorio | Descripción |
|---|---|---|
| `fecha` | Sí | Fecha en formato `yyyy-MM-dd` |
| `horaInicio` | Sí | Hora en formato `HH:mm` |
| `horaFin` | Sí | Hora en formato `HH:mm` |
| `capacidadMinima` | No | Capacidad mínima requerida |
| `equipamientoIds` | No | Lista de IDs de equipamiento separados por coma |
| `roomId` | No | Filtra una sala concreta |

Ejemplo:

```bash
curl "http://localhost:8080/api/disponibilidad?fecha=2026-12-20&horaInicio=09:00&horaFin=11:00&capacidadMinima=4" \
  -H "Authorization: Bearer <token>"
```

### 10.9 Reservas

| Método | URL | Acceso | Descripción |
|---|---|---|---|
| `POST` | `http://localhost:8080/api/reservas` | Todos (MEMBER solo a su nombre) | Crea una reserva y calcula su costo |
| `GET` | `http://localhost:8080/api/reservas/{id}` | Todos (MEMBER solo la suya) | Consulta una reserva |
| `GET` | `http://localhost:8080/api/reservas?miembroId=&fecha=&estado=` | Todos (MEMBER solo las suyas) | Lista reservas con filtros |
| `POST` | `http://localhost:8080/api/reservas/{id}/servicios` | Todos (MEMBER solo la suya) | Agrega un servicio a una reserva `PENDING` |
| `DELETE` | `http://localhost:8080/api/reservas/{id}/servicios/{serviceId}` | Todos (MEMBER solo la suya) | Quita un servicio de una reserva `PENDING` |
| `POST` | `http://localhost:8080/api/reservas/{id}/confirmar` | `ADMIN`, `RECEPTIONIST` | Confirma una reserva `PENDING` |
| `POST` | `http://localhost:8080/api/reservas/{id}/cancelar` | Todos (MEMBER solo la suya) | Cancela aplicando RN-08 |
| `POST` | `http://localhost:8080/api/reservas/{id}/completar` | `ADMIN`, `RECEPTIONIST` | Marca una reserva `CONFIRMED` como `COMPLETED` |

Filtros de la lista:

- `miembroId`: filtra por miembro.
- `fecha`: fecha de la reserva (`yyyy-MM-dd`).
- `estado`: `PENDING`, `CONFIRMED`, `COMPLETED` o `CANCELLED`.

Ejemplo de creación:

```json
{
  "memberId": 1,
  "roomId": 1,
  "startTime": "2026-12-20T10:00:00",
  "endTime": "2026-12-20T12:00:00",
  "attendees": 6,
  "services": [
    { "serviceId": 1, "quantity": 2 },
    { "serviceId": 2, "quantity": 1 }
  ]
}
```

Ejemplo para agregar un servicio:

```json
{
  "serviceId": 1,
  "quantity": 3
}
```

### 10.10 Documentación y monitoreo

| Método | URL | Acceso | Descripción |
|---|---|---|---|
| `GET` | `http://localhost:8080/swagger-ui.html` | Público | Interfaz Swagger UI |
| `GET` | `http://localhost:8080/v3/api-docs` | Público | Especificación OpenAPI |
| `GET` | `http://localhost:8080/actuator/health` | Público | Estado del servicio |

Los detalles completos, esquemas y ejemplos están en `docs/openapi.json` y en Swagger UI.

---

## 11. Formato de error y códigos HTTP

Todas las errores usan el mismo formato:

```json
{
  "error": "La sala ya está reservada en ese horario",
  "codigo": "RN-01",
  "timestamp": "2030-06-03T13:00:00Z"
}
```

| Código | Significado |
|---|---|
| `200` / `201` | Operación exitosa |
| `204` | Eliminación exitosa |
| `400` | Datos faltantes o con formato inválido |
| `401` | Token ausente, vencido o inválido |
| `403` | El usuario no tiene permiso |
| `404` | El recurso no existe |
| `409` | Se violó una regla de negocio o hay un duplicado (`RN-01` a `RN-12`) |

---

## 12. Reglas de negocio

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

## 13. Datos de prueba

Los datos están en `src/main/resources/import.sql` y en `src/main/resources/migration.sql`:

- 2 sedes.
- 6 salas (una inactiva) con equipamiento.
- 4 equipamientos.
- 3 planes: Básico, Profesional y Corporativo.
- 5 miembros, incluida una miembro suspendida.
- 4 cuentas: 1 `ADMIN`, 1 `RECEPTIONIST` y 2 `MEMBER` vinculadas a sus miembros.
- 3 servicios adicionales.
- 15 reservas en todos los estados (`PENDING`, `CONFIRMED`, `COMPLETED`, `CANCELLED`) y varias con servicios.
- Las reservas usan `CURDATE()` de MySQL para que las fechas futuras sigan siendo futuras al ejecutar el proyecto en otra fecha.

Las contraseñas del archivo están codificadas con BCrypt.

---

## 14. Frontend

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
- CRUD de catálogos para `ADMIN`.
- Mensajes de error del backend en la interfaz.

---

## 15. Colección Postman

La colección se encuentra en:

```text
docs/CoWorkHub.postman_collection.json
```

Incluye los **14 escenarios de aceptación** del enunciado:

| # | Escenario | Resultado esperado |
|---|---|---|
| 1 | Reservar una sala libre con 2 servicios | `201` |
| 2 | Reservar en un horario que se cruza con otra reserva | `409` `RN-01` |
| 3 | Reservar 10:00–11:00 cuando otra reserva termina a las 10:00 | `201` |
| 4 | Reservar fuera del horario de la sede | `409` `RN-03` |
| 5 | Cancelar con 36 h de anticipación | `200`, cargo `0` |
| 6 | Cancelar con 5 h de anticipación | `200`, cargo del 50 % |
| 7 | Cancelar con 1 h de anticipación | `409` `RN-08` |
| 8 | Confirmar una reserva cancelada | `409` `RN-09` |
| 9 | Un miembro consulta la reserva de otro | `403` |
| 10 | Llamar un endpoint protegido sin token o con token alterado | `401` |
| 11 | Eliminar una sala con reservas futuras | `409` `RN-12` |
| 12 | Crear una sede sin nombre | `400` |
| 13 | Enviar dos solicitudes simultáneas para la misma sala y horario | Una `201` y otra `409` |
| 14 | Listar miembros con `estado=SUSPENDED` | `200` solo con suspendidos |

Para ejecutarla:

1. Importar el archivo en Postman.
2. Confirmar la variable `baseUrl` con el valor `http://localhost:8080`.
3. Ejecutar primero **Auth → Login ADMIN** (u otro usuario) para guardar el token.
4. Ejecutar las carpetas en orden. Algunas solicitudes usan variables (`bookingId`, `roomId`, etc.) que se completan con las respuestas anteriores.
5. Ejecutar los escenarios de cancelación en horario de atención de la sede (preferiblemente entre 08:00 y 16:00), porque las reservas se crean con horas relativas al momento de la ejecución. El escenario 6 crea automáticamente un plan sin horas incluidas y un miembro de prueba para que el cargo del 50 % siempre sea mayor que cero.

---

## 16. Documentación OpenAPI

- `docs/openapi.json`: especificación OpenAPI 3.1 con todos los endpoints, parámetros, cuerpos, respuestas y esquema de seguridad `bearerAuth`.
- Swagger UI: <http://localhost:8080/swagger-ui.html>
- JSON generado por la aplicación: <http://localhost:8080/v3/api-docs>

---

## 17. Evidencias de funcionamiento

Con la aplicación y MySQL en ejecución se pueden reproducir estos casos:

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

Resultados esperados de los escenarios críticos:

- `201` al crear una reserva válida.
- `409` con `codigo: "RN-01"` al cruzar horarios.
- `409` con `codigo: "RN-08"` al cancelar con menos de 2 h.
- `403` al consultar datos ajenos como `MEMBER`.
- `401` sin token o con token alterado.

Validación realizada:

- **29 pruebas unitarias** con `mvn test`, sin fallos.
- **25 comprobaciones de extremo a extremo contra MySQL**, sin fallos, cubriendo autenticación, datos iniciales, los 14 escenarios de aceptación y consultas de consumo.
- Casos verificados: cancelación con 36 h (cargo `0`), cancelación con ~5 h (50 % de la tarifa de sala), rechazo por RN-08 y creación simultánea de dos reservas idénticas (una `201` y otra `409` con RN-01).

---

## 18. Estructura del proyecto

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
│   │       ├── application-local.properties
│   │       ├── import.sql      # Datos iniciales ejecutados por Hibernate
│   │       └── migration.sql   # Copia de los datos para entrega
│   └── test/                    # Pruebas unitarias
├── pom.xml
└── README.md
```

---

## 19. Commits por fase

El repositorio conserva un commit por fase:

| Fase | Contenido |
|---|---|
| Fase 1 | Configuración base del proyecto Spring Boot |
| Fase 2 | Modelo de dominio, enums y repositorios JPA |
| Fase 3 | Seguridad JWT, roles y manejo uniforme de errores |
| Fase 4 | DTO y reglas de negocio de reservas, miembros y catálogos |
| Fase 5 | API REST y anotaciones OpenAPI |
| Fase 6 | Datos iniciales, configuración y frontend |
| Fase 7 | Pruebas unitarias de costos, reservas y errores |
| Fase 8 | README, OpenAPI y colección Postman con los 14 escenarios |
| Fase 9 | Validación de extremo a extremo y ajuste de datos de aceptación |
| Fase 10 | Documentación final detallada |

Para consultar el historial:

```bash
git log --oneline --decorate
```

