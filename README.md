# Sistema de Gestión Escolar — Proyecto 2 IPC2

Angular 20 (SPA) + Java Servlets REST (Tomcat 9) + MySQL 8 + JasperReports.

```
colegio/
├── database/schema.sql   Esquema completo de MySQL (todas las tablas de los 9 módulos)
├── backend/              API REST (Maven, .war para Tomcat 9)
└── frontend/             Angular 20 + Angular Material
```

## Qué incluye este avance (Día 1)

- Esquema MySQL completo: usuarios, empleados, años lectivos, estructura académica, estudiantes, pagos, notas, biblioteca.
- CU-01 Iniciar sesión (JWT + BCrypt), CU-02 Recuperar contraseña (token de un solo uso, 30 min), CU-03 Cerrar sesión.
- CU-04 / CU-05 Usuarios: lista paginada con filtros, crear, editar, activar/desactivar (nunca se eliminan).
  Solo el Super Admin gestiona Admin y Super Admin; siempre queda al menos un Super Admin activo.
- Guards por rol, interceptor del token (cierra sesión ante un 401), menú lateral por rol, interfaz responsiva.

## Puesta en marcha (Windows, CMD)

### 1. Base de datos

```bat
"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p < database\schema.sql
```

Pide la contraseña de `root`. Crea la base `colegio_db` y el usuario `colegio` / `colegio123`
(los mismos que usa `backend/src/main/resources/app.properties`).

### 2. Backend

```bat
cd backend
mvn clean package
copy target\colegio-api.war "C:\Users\Pablo\apache-tomcat-9\apache-tomcat-9.0.117-windows-x64\apache-tomcat-9.0.117\webapps\"
"C:\Users\Pablo\apache-tomcat-9\apache-tomcat-9.0.117-windows-x64\apache-tomcat-9.0.117\bin\startup.bat"
```

Prueba en el navegador: <http://localhost:8080/colegio-api/api/health>
→ `{"api":"ok","baseDeDatos":"ok"}`.

Al arrancar, si no existe ningún Super Admin, se crea uno: usuario `superadmin`, contraseña `Admin123*`
(se cambian en `app.properties`). Para detener Tomcat: `bin\shutdown.bat`.

### 3. Frontend

```bat
cd frontend
npm install
ng serve
```

Abre <http://localhost:4200> e inicia sesión con `superadmin` / `Admin123*`.

## Configuración

| Qué | Dónde |
| --- | --- |
| Conexión a MySQL, secreto JWT, Super Admin inicial, CORS, correo | `backend/src/main/resources/app.properties` |
| URL de la API para Angular | `frontend/src/app/core/config.ts` |

**Recuperar contraseña:** con `devMode=true` (por defecto) el enlace se muestra en pantalla y se imprime en la
consola de Tomcat. Para enviar correos reales llena `mail.host`, `mail.user` y `mail.password`.

## API REST (hasta ahora)

| Método | Ruta | Acceso |
| --- | --- | --- |
| POST | `/api/auth/login` · `/forgot` · `/reset` · `/logout` | Público (logout con sesión) |
| GET | `/api/auth/me` | Sesión iniciada |
| GET / POST | `/api/usuarios` | Admin, Super Admin |
| GET / PUT | `/api/usuarios/{id}` | Admin, Super Admin |
| PUT | `/api/usuarios/{id}/estado` | Admin, Super Admin |
| GET | `/api/health` | Público |

## Cómo agregar un módulo nuevo

1. Backend: `dao/XDao`, `service/XService` y `servlet/XServlet extends BaseServlet` con `@WebServlet("/api/x/*")` y `allowedRoles`.
2. Frontend: servicio en `core/`, página en `pages/x/`, ruta con `roleGuard` en `app.routes.ts` y entrada en `core/menu.ts`.
