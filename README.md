# Notix EFT

## Requisitos de la pauta EP4 como referencia

La pauta recibida es **Evaluación Parcial 4 de DSY1105**, no la del examen EFT. No asumir que son idénticas.

| Indicador | Ponderación | Estado actual |
| --- | ---: | --- |
| IE 3.1.1 App, pantallas y flujos sin fallos | 15% | Interfaz adaptable con bandeja, actividad y visor de PDF |
| IE 3.1.2 Microservicios Spring Boot con DB y endpoints | 15% | Dos microservicios Spring Boot con H2 y pruebas HTTP |
| IE 3.1.3 CRUD Android ↔ microservicios | 15% | Retrofit con JWT para crear, revisar, corregir y eliminar solicitudes |
| IE 3.1.4 API externa Retrofit en interfaz | 15% | Pantalla de feriados con Xano y respaldo de Nager.Date |
| IE 3.2.1 Pruebas unitarias >=80% de lógica | 15% | Pruebas Android JVM e informe JaCoCo en GitHub Actions |
| IE 3.3.1 APK release firmado y jks | 10% | Pendiente: requiere Android Studio y llave privada |
| IE 3.3.2 GitHub y Trello colaboración real | 15% | GitHub actualizado; evidencias Trello/comisiones pendientes |

**Advertencia de la pauta EP4:** no modificar el repositorio de esa evaluación después de su fecha límite. Este es el repositorio nuevo `Notix-EFT`, no el anterior.

## Descripción

Notix simula trámites notariales con **cuentas Persona y Notario**, autenticación segura mediante contraseña BCrypt y token JWT, operaciones CRUD y datos persistentes en dos bases H2. No procesa solicitudes notariales reales ni firmas legales.

### Flujo de un trámite

1. Una cuenta Persona crea una solicitud y adjunta un PDF de hasta 5 MB.
2. El notario abre el PDF desde la bandeja y confirma su legibilidad antes de aprobarlo. También puede devolver la solicitud con una observación.
3. La persona consulta la observación, puede reemplazar el PDF y reenviar la solicitud. Los cambios de estado quedan registrados en Actividad y en el detalle.
4. La bandeja permite buscar por folio, tipo, descripción o PDF y combinar la búsqueda con los filtros de estado. La navegación se adapta a teléfonos y pantallas anchas.

### Arquitectura

```
Pantalla Compose → NotixViewModel → NotixRepository → Retrofit
                                                    ├─ ms-usuarios :8081 → H2 usuarios
                                                    ├─ ms-tramites :8082 → H2 tramites
                                                    └─ Xano /feriados → Xano Database
                                                        (fallback: Nager.Date)
```

La base Xano NO es la fuente de verdad de usuarios ni trámites: esas entidades corresponden a los microservicios **propios** Spring Boot. Xano se usa como API externa para feriados. Así se distingue claramente el criterio IE 3.1.2/3.1.3 del IE 3.1.4.

## Dónde está cada archivo

| Archivo | Responsabilidad |
| --- | --- |
| `android/.../MainActivity.kt` | Punto de entrada |
| `android/.../ui/LoginScreen.kt` | Registro/login |
| `android/.../ui/PantallaNotix.kt` | Formularios, bandeja y lista de feriados |
| `android/.../viewmodel/NotixViewModel.kt` | Estado y acciones |
| `android/.../viewmodel/ReglasTramite.kt` | Validación |
| `android/.../data/NotixRepository.kt` | Elige qué API consultar |
| `android/.../data/AuthApi.kt` | Rutas HTTP de autenticación |
| `android/.../data/TramitesApi.kt` | GET/POST/PUT/DELETE de trámites |
| `android/.../data/FeriadosApi.kt` | Xano y Nager.Date |
| `android/.../data/RetrofitCliente.kt` | Crea clientes Retrofit |
| `android/.../data/ApiConfig.kt` | URLs locales y externas |
| `backend/ms-usuarios/.../AuthController.java` | Signup/login/perfil y JWT |
| `backend/ms-usuarios/.../UsuarioEntity.java` | Tabla de usuarios en H2 |
| `backend/ms-tramites/.../TramiteController.java` | CRUD y permisos |
| `backend/ms-tramites/.../TramiteEntity.java` | Tabla de trámites en H2 |

La explicación oral está en [GUIA_DEFENSA.md](GUIA_DEFENSA.md) y los pasos exactos en [INICIAR_PROYECTO.md](INICIAR_PROYECTO.md).

## Endpoints

| Método | URL (ruta) | Función |
| --- | --- | --- |
| POST | `http://localhost:8081/api/auth/signup` | Crear Persona |
| POST | `http://localhost:8081/api/auth/login` | Iniciar sesión |
| GET | `http://localhost:8081/api/auth/me` | Ver cuenta autenticada |
| GET | `http://localhost:8082/api/tramites` | Persona ve los suyos; Notario todos |
| POST | `http://localhost:8082/api/tramites` | Crear trámite |
| GET | `http://localhost:8082/api/tramites/{id}/documento` | Abrir PDF como solicitante o notario |
| PUT | `http://localhost:8082/api/tramites/{id}` | Aprobar con confirmación de legibilidad o devolver con observación |
| PUT | `http://localhost:8082/api/tramites/{id}/reenvio` | Corregir un trámite devuelto y reemplazar el PDF |
| DELETE | `http://localhost:8082/api/tramites/{id}` | Borrar trámite propio no aprobado |
| GET | `https://x8ki-letl-twmt.n7.xano.io/api:8Q9ARAS-/feriados` | Consultar feriados de Xano |
| GET | `https://date.nager.at/api/v3/NextPublicHolidays/CL` | Respaldo externo |

En Android emulador el PC se representa con `10.0.2.2` en vez de `localhost`. Trámites requiere `Authorization: Bearer <token>`. Los proyectos de prueba pueden definir otras URLs con las propiedades Gradle `-Pnotix.usuariosUrl=...` y `-Pnotix.tramitesUrl=...`.

Los adjuntos se envían como `documento: { nombre, contenidoBase64 }`. Las listas devuelven metadatos e historial. El PDF se obtiene mediante el endpoint autenticado del documento. Los trámites previos sin PDF se pueden consultar en la app.

## Estados y pruebas

- El flujo de PDF se prueba con el acceso de solicitante y notario, el rechazo de otras cuentas, la devolución, el reemplazo y la confirmación de legibilidad.
- GitHub Actions ejecuta pruebas de ambos microservicios y Android, compila el APK de prueba y genera el informe JaCoCo.
- Para firmar un APK de entrega, consulta las variables de firma privada de Gradle y conserva la llave fuera del repositorio.
