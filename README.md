# CoWorkHub — Documentacion completa

> Este README es el **unico documento** del proyecto: fusiona el README original, la arquitectura, la matriz de requisitos, las pruebas, el progreso, la auditoria y el texto del enunciado (pro.md).

---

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



---

# Arquitectura del sistema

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



---

# Matriz de trazabilidad de requisitos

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



---

# Pruebas y aseguramiento de calidad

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


---

# Estado y progreso del proyecto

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


---

# Auditoria integral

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


---

# Anexo: enunciado original (pro.md)

> Texto del archivo pro.md (las tablas del enunciado son imagenes base64 en el original y no se transcriben aqui; el archivo pro.md se conserva en el repositorio como fuente).

# **🏆 Proyecto final Spring Boot \- R2 — CoWorkHub**

\> **Trabajo**: individual · **Integra**: módulos 01 a 08 · **Se evalúa con**: la \[rúbrica\](rubrica.md)

## 

## **🎯 Qué vas a construir**

Una **aplicación web para la gestión de una red de coworking**, desarrollada con **Java 21, Spring Boot, JavaScript y MySQL**, que permita administrar los miembros, las salas, los planes de membresía y las reservas.  
El sistema debe evitar las reservas duplicadas, controlar las horas que consume cada miembro, aplicar una regla uniforme para el cobro de cancelaciones y garantizar que cada usuario acceda únicamente a las funcionalidades y los datos que le corresponden según su rol.  
La aplicación estará compuesta por un **backend**, desarrollado con Spring Boot mediante una API REST, y un **frontend**, desarrollado con HTML, CSS y JavaScript, que consumirá los servicios del backend. MySQL será el motor de base de datos para almacenar la información del sistema.  
La aplicación debe permitir gestionar las operaciones desde una interfaz web y también probar los endpoints mediante Swagger UI, Postman (o Insomnia) y curl

## 

## **1\. Usuarios**

**![Tabla 1][image1]**

### 

### **¿Qué es un miembro?**

Un **miembro** es un **cliente del coworking**: una persona que contrata un \*\*plan de  
membresía\*\* para usar las salas. Es a nombre de quien se hacen las reservas y quien  
consume las horas que su plan incluye cada mes.

* **Sus datos** (documento, nombre, email, estado y plan) se guardan en la entidad Member.  
* **Su cuenta** para iniciar sesión en la API es otra entidad, UserAccount, con el rol

MEMBER. Miembro y cuenta están unidos 1 a 1\. Cuando el ADMIN o el RECEPTIONIST  
registra un miembro con POST /api/miembros, se crean los dos a la vez.

* **Puede no tener cuenta** (por ejemplo, algunos de los cargados en import.sql). En ese

caso no inicia sesión, y el ADMIN o el RECEPTIONIST reserva a su nombre.

* **Su estado** es ACTIVE o SUSPENDED. Un miembro suspendido sigue existiendo, pero no

puede reservar (RN-05).

* **Los empleados no son miembros.** El ADMIN y el RECEPTIONIST tienen cuenta, pero no

tienen plan, no reservan a su nombre y no consumen horas.  
\> **Ejemplo.** Ana Gómez contrata un plan con 10 horas al mes. La recepcionista la  
\> registra, y el sistema crea su Member y su UserAccount (usuario ana, rol MEMBER).  
\> Ana inicia sesión, reserva una sala para el viernes y consulta cuántas horas de su plan  
\> le quedan. No puede ver las reservas de otros miembros.

## 

## **2\. Modelo de datos**

Las entidades, sus atributos y las tablas de la base de datos se nombran en inglés.  
![Tabla 2][image2]Tabla 2  
![Tabla 3][image3]Tabla 3  
Los nombres de tabla se fijan con @Table(name \= "..."). La entidad del usuario se llama  
UserAccount y no User para no confundirse con la clase User de Spring Security.

## **3\. Reglas de negocio**

**![Tabla 4][image4]**Tabla 4

## **4\. Requisitos funcionales**

**![Tabla 5][image5]**Tabla 5

## **5\. Endpoints**

Base: http\://localhost:8080. Salvo los públicos, todos llevan el encabezado  
Authorization: Bearer \<token\>.  
Cómo leer la columna **Acceso**:

* **Público**: cualquiera, sin token.  
* **Autenticado**: cualquier usuario con token válido, sea cual sea su rol.  
* **Roles listados** (por ejemplo ADMIN, RECEPTIONIST): solo esos roles. Los demás reciben 403.  
* **MEMBER (solo …)**: el miembro puede usarlo únicamente sobre sus propios datos. Si pide

los de otro miembro, recibe 403.

### **Autenticación y plataforma**

**![Tabla 6][image6]**Tabla 6

### **Catálogos (RF-01)**

Recursos: /api/sedes, /api/salas, /api/equipamientos, /api/servicios-adicionales  
y /api/planes. Cada uno tiene los mismos cinco endpoints:  
![Tabla 7][image7]Tabla 7

### **Miembros**

**![Tabla 8][image8]**Tabla 8

### **Disponibilidad**

**![Tabla 9][image9]**Tabla 9

### **Reservas**

**![Tabla 10][image10]**Tabla 10

### **Respuestas**

**![Tabla 11][image11]**Tabla 11  
Todo error responde con el mismo cuerpo, donde codigo es la regla violada o el tipo  
de error:  
{"error": "La sala ya está reservada en ese horario", "codigo": "RN-01", "timestamp": "2030-06-03T13:00:00Z"}

## **6\. Requisitos técnicos**

Java 21, Spring Boot 4.1.x, Maven y **MySQL 8**. Con la base de datos corriendo, el  
proyecto arranca con mvn spring-boot:run.

### **Base de datos**

La base de datos es **MySQL**. La conexión se configura en application.properties y  
usa el driver mysql-connector-j:  
spring.datasource.url=jdbc:mysql://localhost:3306/coworkhub  
spring.datasource.username=coworkhub  
spring.datasource.password=coworkhub

Para crear la base tenés dos opciones:  
![Tabla 12][image12]Tabla 12  
Este comando crea el contenedor coworkhub-mysql, con la base, el usuario y la  
contraseña coworkhub (solo para desarrollo). Los datos quedan en el volumen  
coworkhub-datos y se conservan aunque detengas el contenedor:  
docker run \-d \--name coworkhub-mysql \\  
  \-e MYSQL\_DATABASE=coworkhub \\  
  \-e MYSQL\_USER=coworkhub \\  
  \-e MYSQL\_PASSWORD=coworkhub \\  
  \-e MYSQL\_ROOT\_PASSWORD=root \\  
  \-p 3306:3306 \\  
  \-v coworkhub-datos:/var/lib/mysql \\  
  mysql:8.4

En Windows (PowerShell o CMD), escribilo en una sola línea, sin las \\. La primera vez  
tarda unos segundos en preparar la base: esperá a que docker logs coworkhub-mysql  
muestre ready for connections antes de arrancar el proyecto.  
![Tabla 13][image13]Tabla 13  
Si el puerto 3306 ya está ocupado, por ejemplo por un MySQL instalado, usá  
\-p 3307:3306 y cambiá el puerto también en la URL de conexión.

### **Datos de prueba: import.sql (obligatorio)**

Todo proyecto debe tener el archivo **src/main/resources/import.sql** con los datos de  
prueba iniciales. Hibernate lo ejecuta solo al arrancar, justo después de crear las  
tablas, siempre que ddl-auto sea create (o create-drop):  
spring.jpa.hibernate.ddl-auto=create

Con create, cada arranque borra las tablas, las vuelve a crear y ejecuta import.sql:  
siempre empezás con los mismos datos, sin duplicados. Con update o none, el archivo  
no se ejecuta.  
El import.sql debe cargar, como mínimo:  
![Tabla 14][image14]Tabla 14  
Reglas del archivo:

* Usa los nombres de tabla de la sección 2 (locations, rooms…) y los nombres de columna

tal como quedan creados en la base (los ves con DESCRIBE locations;).

* Cada sentencia va en **una sola línea** y termina en ;.  
* Las contraseñas van ya codificadas con BCrypt, nunca en texto plano.  
* Cada fila se inserta después de las filas a las que apunta su clave foránea (por

ejemplo, las sedes antes que las salas).

### **Qué debe verse de cada módulo**

Cada módulo del curso debe verse en el código:  
![Tabla 15][image15]Tabla 15  
**Orden sugerido**: base de datos MySQL y proyecto base (01, 02\) → modelo JPA e import.sql  
(03, 04\) → servicios y controladores (05) → excepciones (07) → Swagger (06) → seguridad (08) → pruebas.

## **7\. Escenarios de aceptación**

**![Tabla 16][image16]**Tabla 16

## **8\. Entregables**

* El repositorio, con un commit por fase y el src/main/resources/import.sql con los

datos de prueba.

* Una colección de Postman o Insomnia con los 14 escenarios.  
* docs/openapi.json.  
* README.md: cómo crear la base de datos (con MySQL instalado o con Docker), cómo

ejecutar el proyecto, usuarios de prueba y dirección de Swagger UI.

## **9\. Evaluación**

**![Tabla 17][image17]**Tabla 17  
El detalle está en la \[rúbrica\](rubrica.md).

## **💡 Pistas**

* **La hora actual.** RN-03 y RN-08 dependen de "ahora". Inyectá un Clock en lugar de

llamar a LocalDateTime.now(), así podés fijar la hora en las pruebas.

* **Fechas en import.sql.** Si escribís fechas fijas, las reservas futuras se vuelven

pasadas con el tiempo. Calculalas a partir de hoy con funciones de MySQL:  
TIMESTAMP(CURDATE() \+ INTERVAL 1 DAY, '10:00:00') es mañana a las 10:00. Si en las  
pruebas fijás la hora con el Clock, usá la misma fecha.  
**Solicitudes simultáneas.** Revisar el cruce de horarios y después guardar no alcanza

Resultado esperado

La entrega se realizará mediante un repositorio de GitHub  
El repositorio deberá incluir:  
1\. Código fuente del frontend y  backend  
Proyecto Spring Boot, javascript con las dependencias y configuraciones necesarias.  
3\. Base de datos  
En resources debe incluir migration.sql con datos de prueba.  
4\. Documentación  
Archivo README.md que contenga:  
Nombre y descripción del proyecto.  
Integrantes, cuando corresponda.  
Tecnologías utilizadas.  
Requisitos previos.  
Instrucciones de instalación.  
Configuración mediante variables de entorno.  
Procedimiento de ejecución del backend y frontend.  
Instrucciones para preparar Mysql.  
Descripción de roles.  
Enlace local para consultar Swagger.  
Evidencias de funcionamiento.  

