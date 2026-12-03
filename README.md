# StyleStore – Proyecto Final (Marcos de Desarrollo Web)

## Cómo ejecutar
1. Tener MySQL en `localhost:3306` (la BD `stylestore` se crea sola).
2. Ajustar `demo/src/main/resources/application.properties` o definir `DB_USER` y `DB_PASSWORD` (por defecto `root` / `admin`).
3. Desde la carpeta `demo`: `./mvnw spring-boot:run` (Windows: `mvnw.cmd spring-boot:run`) y abrir http://localhost:8080
4. Pruebas automáticas (usan H2 en memoria, no necesitan MySQL): `./mvnw test`

## Usuarios de demostración (los crea `DataLoader`, contraseñas cifradas con BCrypt)
| Correo | Contraseña | Rol |
|---|---|---|
| admin@stylestore.com | admin123 | ADMINISTRADOR |
| vendedor1@stylestore.com | vendedor1 | VENDEDOR |
| vendedor2@stylestore.com | vendedor2 | VENDEDOR |

Si la BD ya tenía usuarios con contraseña en texto plano, `DataLoader` los migra a BCrypt al arrancar.

## Seguridad web (sesión + formulario)
| Ruta | Acceso |
|---|---|
| `/`, `/productos`, `/productos/{id}`, `/login`, `/css`, `/img` | Público |
| `/ventas/**` (listar, nueva venta, detalle) | ADMINISTRADOR y VENDEDOR |
| `POST /ventas/{id}/eliminar` | Solo ADMINISTRADOR |
| `/admin/**` (productos, categorías, usuarios) | Solo ADMINISTRADOR |
Sin sesión se redirige a `/login`; con rol insuficiente se muestra la página 403 (`/acceso-denegado`).
La venta se registra siempre a nombre del usuario que inició sesión.

## JWT (API REST, sin sesión) – librería jjwt 0.11.5, como en la Sesión 29
1. `POST /auth/login` con `{"correo":"admin@stylestore.com","contrasena":"admin123"}` → devuelve `token` (HS256, 1 hora).
2. Enviar `Authorization: Bearer <token>`:
   - `GET /api/productos[/{id}]` → ADMINISTRADOR o VENDEDOR
   - `POST|PUT|DELETE /api/productos` → solo ADMINISTRADOR
   - `GET /api/usuarios` → solo ADMINISTRADOR (no devuelve contraseñas)
   - Sin token o token inválido/expirado → 401; rol insuficiente → 403; cuerpo inválido → 400 con mensajes.
3. La API se prueba con Postman o curl (no hay pantalla web para esto).

```bash
TOKEN=$(curl -s -X POST localhost:8080/auth/login -H 'Content-Type: application/json' \
  -d '{"correo":"admin@stylestore.com","contrasena":"admin123"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')
curl -H "Authorization: Bearer $TOKEN" localhost:8080/api/productos
```
El secreto está en `app.jwt.secret` (variable `JWT_SECRET`, mínimo 32 caracteres) y la duración en `app.jwt.expiration` (milisegundos).
Clases: `security/JwtService` (generateToken, esTokenValido, obtenerAutenticacion), `security/JwtAuthenticationFilter` y `controller/AuthController`.

## Estructura relevante
- `config/SecurityConfig.java` – dos `SecurityFilterChain` (API con JWT / web con sesión)
- `security/` – `UsuarioDetailsService`, `JwtService`, `JwtAuthenticationFilter`
- `controller/AuthController.java` – emisión del token (`/auth/login`)
- `src/test/java/...` – 19 pruebas: 15 funcionales de seguridad + 3 unitarias de JWT + 1 de arranque (contextLoads)
