
# 💧 AquaControl — Backend API REST

**Desarrollo de Aplicaciones Móviles | Duoc UC | 2026**

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1.2-6DB33F)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-4169E1)
![Security](https://img.shields.io/badge/JWT-RS256-blue)
![API](https://img.shields.io/badge/API-REST-green)
![Android](https://img.shields.io/badge/Android-Kotlin-7F52FF)
![Version](https://img.shields.io/badge/Version-5.1_candidate-orange)

## 1. Descripción

AquaControl es un sistema de monitoreo y gestión
operacional de líneas de bebederos en instalaciones
avícolas.

La solución integra una aplicación Android desarrollada
con Kotlin y Jetpack Compose, una API REST desarrollada
con Java 21 y Spring Boot 4.1.2, y persistencia mediante
PostgreSQL.

El proyecto evoluciona desde las evaluaciones parciales
hasta la Evaluación Final Transversal (EFT), incorporando
seguridad, trazabilidad operacional, almacenamiento
local y mecanismos de sincronización offline.

## 2. Objetivos

- Centralizar la información operacional.
- Gestionar granjas, galpones y líneas de bebederos.
- Registrar mediciones de temperatura.
- Registrar eventos de flushing.
- Gestionar fotografías y alertas.
- Proteger el acceso mediante autenticación y roles.
- Facilitar la continuidad operacional ante pérdidas
  de conectividad.
- Integrar información meteorológica externa.
- Garantizar trazabilidad de las operaciones.
- Documentar y probar los servicios REST.

## 3. Tecnologías

| Backend | Aplicación Android |
|---|---|
| Java 21 | Kotlin |
| Spring Boot 4.1.2 | Jetpack Compose |
| Spring Web MVC | MVVM |
| Spring Security | StateFlow |
| JWT RS256 | Retrofit |
| Spring Data JPA | Room / SQLite |
| Hibernate | WorkManager |
| PostgreSQL 17 | Navigation Compose |
| Bean Validation | Android Keystore |
| Spring HATEOAS | Gradle |
| Swagger / OpenAPI | Android SDK |
| Maven | JUnit |
| JUnit / Mockito | Pruebas unitarias |
| JaCoCo | Android Studio |
| Postman | APK Debug / Release |

## 4. Arquitectura

El sistema utiliza una arquitectura cliente-servidor
con un backend modular organizado por responsabilidades.

```text
Aplicación Android
Kotlin + Jetpack Compose
          |
          v
ViewModel / StateFlow
          |
          v
Repository
    |                |
    v                v
Room / SQLite     Retrofit
    |                |
    v                |
Outbox local         |
    |                |
WorkManager ---------+
                     |
                     v
               API REST / JWT
                     |
                     v
               Spring Security
                     |
                     v
                 Controller
                     |
                     v
                   Service
                     |
                     v
                 Repository
                     |
                     v
                 PostgreSQL

API externa: Open-Meteo
```

### Responsabilidades del backend

| Capa | Responsabilidad |
|---|---|
| Controller | Solicitudes y respuestas HTTP |
| Service | Reglas de negocio |
| Repository | Acceso a datos |
| Entity | Entidades persistentes |
| DTO | Transferencia y validación de datos |
| Security | Autenticación y autorización |
| HATEOAS | Enlaces entre recursos REST |

El backend corresponde a un monolito modular,
no a una arquitectura de microservicios independientes.

## 5. Módulos principales

| Módulo | Responsabilidad |
|---|---|
| Auth | Autenticación y JWT |
| Usuario | Información y gestión de usuarios |
| Granja | Gestión de granjas |
| Galpón | Gestión de galpones |
| Línea | Líneas de bebederos |
| Temperatura | Registro de mediciones |
| Flushing | Eventos de limpieza |
| Foto | Evidencia fotográfica |
| Alerta | Alertas operacionales |
| Meteorología | Integración con Open-Meteo |
| Operación offline | Trazabilidad e idempotencia |

Paquete principal:

```text
com.example.aquacontrol_backend
```

## 6. Seguridad

El sistema incorpora:

- Spring Security.
- JWT firmado mediante RSA (RS256).
- Contraseñas protegidas mediante BCrypt.
- Autorización basada en roles (RBAC).
- Protección de endpoints.
- Validación de datos mediante Bean Validation.
- Gestión externa de claves criptográficas.
- Autenticación offline condicionada en Android.
- Protección local mediante Android Keystore.

### Roles operacionales

| Operación | Operario | Supervisor |
|---|---|---|
| Consultar temperatura | Sí | Sí |
| Consultar flushing | Sí | Sí |
| Registrar mediciones | Sí | No |
| Modificar registros | Sí | No |
| Eliminar registros | No | Sí |

La matriz corresponde al diseño de autorización
documentado para los recursos de temperatura y flushing.
Su validación funcional completa debe reproducirse en QA.

El rol administrador constituye una ampliación futura.

### Autenticación

```http
Authorization: Bearer <TOKEN_JWT>
```

El backend valida el token y los permisos asociados
antes de ejecutar las operaciones protegidas.

## 7. Persistencia y base de datos

PostgreSQL 17 es el motor de persistencia remoto.

La aplicación Android utiliza Room/SQLite para
almacenamiento local, caché y operaciones pendientes.

### Entidades y registros principales

- Usuario.
- Granja.
- Galpón.
- Línea.
- Temperatura.
- Flushing.
- Foto.
- Operación offline.

La configuración de conexión se encuentra en:

```text
src/main/resources/application.properties
```

Variables de entorno de conexión:

```env
DB_URL=jdbc:postgresql://localhost:5432/app_bebederos
DB_USER=usuario_postgresql
DB_PASSWORD=contraseña_local
```

Los valores anteriores son ilustrativos y deben
adaptarse al entorno de instalación.

No publicar credenciales, claves privadas, respaldos
de bases de datos ni configuraciones sensibles.

### Respaldo y recuperación

Durante la consolidación de v5.1 se verificó:

- Generación de respaldo PostgreSQL.
- Restauración en una base QA independiente.
- Recuperación de nueve tablas.
- Restauración sin errores reportados.

La restauración acredita recuperabilidad del respaldo,
pero no sustituye las pruebas funcionales integradas.

## 8. Operación online y offline

La versión candidata v5.1 incorpora mecanismos
orientados a la continuidad operacional.

### Modo online

```text
Android
   -> Retrofit
   -> API REST
   -> Spring Boot
   -> PostgreSQL
```

### Modo offline

```text
Registro operacional
   -> Room / SQLite
   -> Cola persistente (Outbox)
   -> WorkManager
   -> Recuperación de conectividad
   -> API REST
   -> PostgreSQL
```

### Capacidades incorporadas

- Caché local del catálogo.
- Registro local de temperatura y flushing.
- Persistencia de operaciones pendientes.
- Conservación local de fotografías pendientes.
- Sincronización mediante WorkManager.
- Reintentos con backoff.
- Identificación de operaciones mediante UUID.
- Control de duplicidad en el backend.

La sincronización requiere conectividad y un JWT
vigente. La autenticación offline requiere una
autenticación online previa.

### Limitaciones

- No existe CRUD remoto completo en modo offline.
- Editar y eliminar registros remotos requiere conexión.
- Los históricos dependen de consultas previas.
- La meteorología requiere acceso al servicio externo.
- No existe renovación persistente de refresh tokens.
- La validación integral de sincronización está pendiente.

## 9. Idempotencia y trazabilidad

Las operaciones de temperatura y flushing pueden
incorporar un identificador UUID (`operacionId`).

El backend registra la operación para identificar
reintentos y evitar duplicidades.

Comportamiento previsto:

| Escenario | Resultado |
|---|---|
| Nueva operación | Registro del recurso |
| UUID repetido con contenido equivalente | Recurso previamente registrado |
| UUID repetido con contenido diferente | HTTP 409 |
| Recurso asociado eliminado | HTTP 410 |

La idempotencia considera propietario, tipo de operación
y huella del contenido.

Las condiciones de concurrencia requieren pruebas
adicionales. No se garantiza todavía la ausencia de
errores transitorios bajo solicitudes simultáneas.

## 10. API REST

Rutas principales:

| Método | Endpoint |
|---|---|
| POST | /api/v1/auth/login |
| GET | /api/v1/usuarios/me |
| GET | /api/v1/granjas |
| GET | /api/v1/galpones |
| GET | /api/v1/lineas |
| GET / POST | /api/v1/temperatura |
| GET / POST | /api/v1/flushing |

La documentación OpenAPI del backend en ejecución
constituye la referencia para el contrato exacto.

### Swagger

```text
http://localhost:8080/swagger-ui/index.html
http://localhost:8080/v3/api-docs
```

### Postman

1. Importar la colección AquaControl API.
2. Configurar el entorno AquaControl Local.
3. Definir baseUrl según el servidor utilizado.
4. Autenticarse.
5. Guardar el JWT en la variable token.
6. Ejecutar las solicitudes correspondientes.

### HATEOAS

La API incorpora enlaces de navegación en recursos
compatibles, incluyendo relaciones con líneas,
colecciones y fotografías.

Android puede consumir las rutas Retrofit existentes
sin interpretar automáticamente estos enlaces.

## 11. Instalación y ejecución

### Requisitos

- JDK 21.
- PostgreSQL.
- Git.
- Maven Wrapper o Maven instalado.
- Conexión a Internet para descargar dependencias.
- Postman, opcional.

### Clonar repositorio

```bash
git clone https://github.com/rimsfar73/aquacontrol-backend.git

cd aquacontrol-backend
```

### Verificar Java

```bash
java -version
```

### Compilar

```bash
./mvnw.cmd clean compile
```

### Ejecutar pruebas

```bash
./mvnw.cmd clean verify
```

Ejecutar las pruebas de integración utilizando
una base de datos QA independiente.

### Iniciar backend

```bash
./mvnw.cmd spring-boot:run
```

En PowerShell, utilizar `.\mvnw.cmd`.

Configurar previamente la conexión PostgreSQL y
las claves requeridas para la autenticación.

### Conexión Android

Emulador Android:

```text
http://10.0.2.2:8080/
```

Para dispositivos físicos se debe configurar la
dirección del servidor accesible desde la red.

El entorno QA candidato contempla el puerto 8081.
Su arranque integrado todavía requiere validación.

HTTP local se limita al entorno de desarrollo.
Para producción se debe utilizar HTTPS.

## 12. Testing y aseguramiento de calidad

### Resultados históricos — EA3

Fecha: 16/11/2026.

| Indicador | Resultado |
|---|---:|
| Pruebas backend aprobadas | 111 |
| Fallos | 0 |
| Cobertura de instrucciones | 82% |
| Cobertura de ramas | 67% |
| Líneas cubiertas | 657/804 |

Estas métricas corresponden a la versión histórica,
no a la cobertura definitiva de v5.1.

### Resultados v5.1 candidata

Fecha: 14/12/2026.

| Indicador | Resultado |
|---|---:|
| Pruebas backend seleccionadas | 8/8 |
| Pruebas Android | 94/94 |
| Total de pruebas ejecutadas | 102/102 |
| Fallos reportados | 0 |
| Compilación backend | Exitosa |
| Compilación Android Debug | Exitosa |
| Instalación en emulador | Exitosa |
| Restauración PostgreSQL QA | Exitosa |

La ejecución completa del backend y la actualización
de cobertura JaCoCo permanecen pendientes.

### Reporte JaCoCo

```text
target/site/jacoco/index.html
```

Generar mediante:

```bash
./mvnw.cmd clean verify
```

## 13. Control de versiones

### Versión candidata v5.1

| Componente | Commit local |
|---|---|
| Backend | 2e8da38 |
| Android | 471de60 |

Rama de integración:

```text
feature/eft-v5.1-offline-connectivity
```

Los commits corresponden a la consolidación local
documentada el 14/12/2026.

Su publicación y merge en GitHub no forman parte
de las validaciones acreditadas en esa fecha.

## 14. Estado del proyecto

### Implementado

- API REST modular.
- Persistencia PostgreSQL.
- Autenticación JWT RS256.
- Autorización por roles.
- Documentación Swagger/OpenAPI.
- HATEOAS.
- Integración Android mediante Retrofit.
- Almacenamiento local Room.
- Cola de operaciones offline.
- Sincronización mediante WorkManager.
- Idempotencia mediante UUID.
- Integración meteorológica externa.

### Validaciones acreditadas

- Compilación backend y Android.
- Pruebas automatizadas seleccionadas.
- Instalación APK Debug en Pixel 7 emulado.
- Respaldo y restauración PostgreSQL.

### Validaciones pendientes

- Suite completa de pruebas backend.
- Cobertura definitiva JaCoCo.
- Arranque integrado contra PostgreSQL QA.
- Pruebas funcionales online y offline.
- Sincronización después del reinicio de la aplicación.
- Idempotencia bajo concurrencia.
- Validación integral de permisos.
- Firma y correspondencia de la APK Release.

Estado: versión candidata local consolidada,
con cierre funcional condicionado.

## 15. Roadmap

- [ ] Cobertura backend superior al 90%.
- [ ] Cobertura Android instrumentada.
- [ ] Pruebas de concurrencia e idempotencia.
- [ ] Rol administrador y gestión de usuarios.
- [ ] Dashboard operacional.
- [ ] Indicadores históricos de temperatura.
- [ ] Indicadores de cumplimiento de flushing.
- [ ] Gestión avanzada de alertas.
- [ ] CI/CD mediante GitHub Actions.
- [ ] Contenedores Docker para el backend.
- [ ] Observabilidad y monitoreo.
- [ ] Despliegue cloud mediante HTTPS.
- [ ] Gestión centralizada de fotografías.

## 16. Repositorios

- Backend:
  https://github.com/rimsfar73/aquacontrol-backend

- Frontend Android:
  https://github.com/rimsfar73/AquaControl

## 17. Equipo

- Rimsky Farías Soto.
- Christian Quiroz Roa.

**Duoc UC — Sede Melipilla**

Ingeniería Informática.
Desarrollo de Aplicaciones Móviles — EFT 2026.

---

AquaControl — Proyecto académico de desarrollo
de software aplicado a operaciones avícolas.
