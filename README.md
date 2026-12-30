# Peajes UY

Sistema web para administrar puestos de peaje: los propietarios siguen el saldo y los tránsitos de sus vehículos, y los administradores registran tránsitos, asignan bonificaciones y controlan el estado de cada cuenta. **Los cambios aparecen al instante en todas las pantallas abiertas, sin recargar.**

Hecho con Java 17, Spring Boot 3 y JavaScript sin frameworks.

![Panel de administración con recaudación por puesto y últimos tránsitos](docs/resumen.png)

| Tablero del propietario | Emular un tránsito |
| --- | --- |
| ![Tablero del propietario](docs/propietario.png) | ![Comprobante de un tránsito](docs/transito.png) |

![Pantalla de ingreso](docs/ingreso.png)

## Cómo ejecutarlo

Solo hace falta tener Java 17 o superior. Maven se descarga solo.

```bash
./mvnw spring-boot:run        # Linux y macOS
.\mvnw.cmd spring-boot:run    # Windows
```

Después abrí <http://localhost:8080>. Los datos viven en memoria: cada reinicio vuelve al estado inicial.

| Rol | Cédula | Contraseña | Para probar |
| --- | --- | --- | --- |
| Administrador | `12345678` | `admin.123` | Todo el panel |
| Propietario | `23456789` | `prop.123` | Cuenta habilitada con dos bonificaciones |
| Propietario | `45678901` | `prop.123` | Alerta de saldo bajo |
| Propietario | `67890123` | `prop.123` | Cuenta penalizada |
| Propietario | `78901234` | `prop.123` | Cuenta deshabilitada, no puede ingresar |

**Para ver el tiempo real:** abrí una pestaña como propietario y otra como administrador, y registrá un tránsito con la matrícula `ABC1234`. El saldo del propietario baja solo.

## Funcionalidades

**Propietario**
- Saldo, estado, vehículos, bonificaciones y gasto de los últimos seis meses.
- Historial de tránsitos con filtros y descarga en CSV.
- Recarga de saldo simulada.
- Notificaciones de tránsitos, saldo bajo y cambios de estado.

**Administrador**
- Resumen con recaudación, descuentos y tránsitos por período.
- Emulación de tránsitos con comprobante del cobro.
- Búsqueda de propietarios, cambio de estado y gestión de bonificaciones.

### Reglas de negocio

| Bonificación | Descuento |
| --- | --- |
| Exonerados | 100% |
| Frecuentes | 50% desde el segundo tránsito del día por el mismo puesto con el mismo vehículo |
| Trabajadores | 80% de lunes a viernes |

| Estado | Ingresa | Transita | Usa bonificaciones | Recibe notificaciones |
| --- | --- | --- | --- | --- |
| Habilitado | Sí | Sí | Sí | Sí |
| Suspendido | Sí | No | – | Sí |
| Penalizado | Sí | Sí | No | Solo cambios de estado |
| Deshabilitado | No | No | – | Solo cambios de estado |

## Diseño

```mermaid
flowchart LR
    V[Vistas HTML y JS] -->|API REST| C[Controladores]
    C --> F[Fachada]
    F --> S[Servicios]
    S --> M[Modelo]
    M -.->|Observador| F
    F -.->|Observador| N[ConexionNavegador]
    M -.->|Observador| N
    N -.->|Server-Sent Events| V
```

- **State:** cada [`EstadoPropietario`](src/main/java/uy/peajes/modelo/estado/EstadoPropietario.java) redefine solo lo que restringe. No hay `if` por estado en el resto del código.
- **Strategy:** cada [`Bonificacion`](src/main/java/uy/peajes/modelo/bonificacion/Bonificacion.java) sabe cuándo corresponde. Agregar una nueva es crear una clase y registrarla.
- **Observer:** el modelo avisa sus cambios y [`ConexionNavegador`](src/main/java/uy/peajes/controlador/ConexionNavegador.java) los lleva al navegador. Solo viaja el aviso; los datos se piden por la API, que vuelve a validar la sesión.
- **Facade:** los controladores solo conocen a [`Fachada`](src/main/java/uy/peajes/servicios/Fachada.java), que además sincroniza las escrituras para que dos tránsitos simultáneos no gasten el mismo saldo.

Otras decisiones: dinero con `BigDecimal`, contraseñas con BCrypt y un `Clock` inyectado para fijar la zona horaria.

## Tests

```bash
./mvnw verify
```

Cubren las reglas del modelo y la API completa (sesiones, permisos y errores). Se ejecutan en cada push con GitHub Actions.

## Origen

Nació como obligatorio de Diseño y Desarrollo de Aplicaciones en la Universidad ORT Uruguay (2025). Esta versión rehace la interfaz y la API, corrige errores de la entrega y agrega tests, estadísticas y recargas. Personas, matrículas y tarifas son ficticias.
