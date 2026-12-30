# AquaControl v5.2 - Administración de usuarios (backend)

## Alcance

- ADMIN gestiona cuentas OPERARIO y SUPERVISOR. No hereda permisos operacionales.
- La cuenta ADMIN se provisiona explícitamente mediante variables de entorno; no se crea con el CRUD ni se modifica o desactiva desde éste.
- Username es inmutable por trazabilidad de JWT y operaciones offline.
- DELETE desactiva; PUT de actualización permite reactivar. No se eliminan filas.
- Las contraseñas se codifican con BCrypt. Los DTOs de respuesta no contienen hashes ni claves.
- Los registros previos a v5.2 no tienen necesariamente nombre o fecha de creación; se conserva null en vez de inventar información.
- Ultimo acceso = última emisión de JWT exitosa, no presencia en tiempo real ni duración de uso.
- La administración requiere conexión. Una desactivación impide nuevas solicitudes online; un dispositivo desconectado no recibe revocaciones hasta reconectar.

## Contrato de API

Base: `/api/v1/usuarios`. Authorization: Bearer JWT vigente.

| Método y ruta | Rol | Resultado |
| --- | --- | --- |
| GET / | ADMIN | 200 lista |
| GET /{id} | ADMIN | 200 detalle |
| POST / | ADMIN | 201 alta |
| PUT /{id} | ADMIN | 200 actualiza nombre, rol y estado |
| DELETE /{id} | ADMIN | 204 desactivación lógica |
| PUT /{id}/password | ADMIN | 204 restablece clave de trabajador |
| GET /me | autenticado | 200 perfil anterior (sin cambios) |
| PUT /me/password | autenticado | 204 cambia su propia clave |

Ejemplo POST (valores de demostración, usar contraseña nueva):

```json
{"username":"operario.nuevo","nombre":"Operario Nuevo","password":"CambiarEnUnaDemo123","rol":"OPERARIO"}
```

PUT /{id}:

```json
{"nombre":"Operario Nuevo","rol":"OPERARIO","activo":true}
```

PUT /{id}/password: campos `password` (nueva clave).
PUT /me/password: campos `passwordActual`, `passwordNueva`.
Contraseña nueva: mínimo 12 caracteres y máximo 72 bytes UTF-8.

## Sesión

La firma RS256, emisor y expiración siguen validados por Spring Security.
Cada JWT nuevo contiene una versión de sesión. Se verifica en la base que
el usuario sigue activo, su rol coincide y la versión es la actual.
Cambiar rol, estado o contraseña incrementa la versión. Los JWT anteriores
a v5.2 no contienen este claim y se rechazan; iniciar sesión de nuevo.
Los cambios de nombre no invalidan la sesión.

## Migración manual

Respaldar y probar primero en una base QA restaurada. El proyecto v5.1 no
usa Flyway. Ejecutar `db/migrations/V5_2_01__administracion_usuarios.sql`
con psql y `-v ON_ERROR_STOP=1` antes de iniciar v5.2.
Conservar la base original intacta hasta finalizar las pruebas.

## Provisionamiento inicial

Con la migración aplicada y las variables habituales de PostgreSQL/JWT
configuradas, habilitar temporalmente:

- `AQUA_ADMIN_BOOTSTRAP_ENABLED=true`
- `AQUA_ADMIN_BOOTSTRAP_USERNAME=admin.ariztia`
- `AQUA_ADMIN_BOOTSTRAP_PASSWORD`: elegir una clave segura, no registrar en Git.

Iniciar el backend una vez. El bootstrap no reescribe una cuenta existente.
Deshabilitar estas variables al terminar. Los perfiles demo conservan
las cuentas existentes y no revierten las decisiones del administrador.

## Verificación

Ejecutar `mvn test` contra la base QA y comprobar el login ADMIN, alta,
consulta, actualización, baja lógica, reactivación, duplicado de username,
rechazos 401/403, cambio de contraseña y revocación de token. El frontend
de v5.2 se integra después de validar el contrato de API.
