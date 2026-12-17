# Ferretería: API de alquiler de herramientas

API REST con **Spring Boot 4 y Spring Security** para gestionar el alquiler de herramientas de una ferretería: catálogo, alquileres con cálculo de costo, mora por retraso, pagos con control de saldo y reportes de daño. Incluye pruebas de integración que recorren el flujo completo.

## Qué hace

- **Cuentas y roles:** los clientes se registran solos (`CLIENT`); el administrador (`ADMIN`) gestiona el catálogo y las devoluciones.
- **Catálogo:** CRUD de herramientas con estados `AVAILABLE`, `RENTED` y `MAINTENANCE`.
- **Alquiler:** el cliente elige una herramienta disponible y una fecha de devolución. El total es `precio por día × días`.
- **Devolución:** si se devuelve tarde, cada día de retraso suma un día más de tarifa.
- **Pagos:** pagos parciales o totales; la API **rechaza pagos por encima del saldo**.
- **Daños:** un reporte de daño suma su costo al saldo del alquiler y deja la herramienta en `MAINTENANCE`.
- **Privacidad entre clientes:** cada cliente solo ve y paga sus propios alquileres.

## Decisiones técnicas

- **Seguridad:** HTTP Basic sin sesión (stateless), contraseñas con BCrypt y autorización por rol en `SecurityConfig`.
- **Concurrencia:** `@Version` (bloqueo optimista) en la herramienta para que dos clientes no puedan alquilar la misma a la vez; el conflicto responde 409.
- **Errores:** respuestas `application/problem+json` (RFC 9457) con detalle por campo en las validaciones.
- **Capas:** `web` (controladores y DTOs) → `service` (reglas de negocio) → `domain` (entidades y repositorios). Las entidades nunca se exponen directamente.
- **Dinero:** `BigDecimal` en todos los montos.

## Cómo ejecutarlo

Requisitos: **JDK 17+**. Maven viene incluido con el wrapper.

```bash
cd securityapp
./mvnw spring-boot:run
```

Por defecto usa una base **H2 en memoria** (no necesitas instalar nada) y crea un administrador de desarrollo: `admin@ferreteria.local` / `Admin12345!`. Esas credenciales existen solo en el perfil `dev`.

### Probarlo con curl

```bash
# 1. Registrarse como cliente
curl -X POST localhost:8080/api/auth/register -H 'Content-Type: application/json' \
  -d '{"name":"Ana","email":"ana@mail.com","password":"clave12345"}'

# 2. El administrador crea una herramienta
curl -u admin@ferreteria.local:Admin12345! -X POST localhost:8080/api/tools \
  -H 'Content-Type: application/json' \
  -d '{"name":"Taladro","type":"electrica","pricePerDay":20000}'

# 3. La cliente la alquila 3 días (usa el id de la herramienta y una fecha futura)
curl -u ana@mail.com:clave12345 -X POST localhost:8080/api/rentals \
  -H 'Content-Type: application/json' \
  -d '{"toolId":"<id>","returnDate":"2027-01-10"}'
```

### Endpoints

| Método | Ruta | Acceso |
|---|---|---|
| `POST` | `/api/auth/register` | Público |
| `GET` | `/api/auth/me` | Autenticado |
| `GET` | `/api/tools`, `/api/tools/{id}` | Autenticado (filtro `?status=`) |
| `POST` `PUT` `DELETE` | `/api/tools`, `/api/tools/{id}` | Admin |
| `POST` | `/api/rentals` | Autenticado |
| `GET` | `/api/rentals`, `/api/rentals/{id}` | Admin ve todos; cliente, los suyos |
| `POST` | `/api/rentals/{id}/payments` | Dueño del alquiler o admin |
| `POST` | `/api/rentals/{id}/return` | Admin |
| `POST` | `/api/rentals/{id}/damages` | Admin |

## Producción con MySQL

```bash
export SPRING_PROFILES_ACTIVE=prod
export DB_URL="jdbc:mysql://localhost:3306/ferreteria"
export DB_USER=... DB_PASSWORD=...
export ADMIN_EMAIL=... ADMIN_PASSWORD=...   # crea el primer administrador
```

## Pruebas

```bash
cd securityapp && ./mvnw test
```

Las pruebas de integración (`FerreteriaApiTests`) cubren: acceso sin credenciales, permisos por rol, validaciones, el flujo completo de alquiler, pago, daño y devolución, el bloqueo de doble alquiler y el aislamiento entre clientes.

## Próximos pasos

- Migraciones con Flyway (hoy el esquema lo genera Hibernate).
- Autenticación con JWT en lugar de HTTP Basic.
- Documentación OpenAPI/Swagger.
- Paginación en los listados.

## Tecnologías

Java 17 · Spring Boot 4 · Spring Security · Spring Data JPA · Hibernate · H2 · MySQL · Lombok · JUnit 5 · MockMvc · Maven
