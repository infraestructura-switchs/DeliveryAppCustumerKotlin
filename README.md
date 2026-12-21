# DeliveryAppCustumerKotlin
DeliveryAppCustumerKotlin

Aplicación Android **CHASQUI Clientes** migrada progresivamente desde Java/XML a **Kotlin, Jetpack Compose, Material 3 y MVVM**, conservando la equivalencia funcional del sistema original y la identidad visual **CHASQUI V1** (español de Colombia `es-CO`).

> **Nota de origen:** publicada en rama `develop` desde el punto de control local saneado `5dc76757` (sin historiales de claves, binarios APK ni configuraciones privadas).

## Arquitectura y migración

- **Stack objetivo:** Kotlin, Jetpack Compose, Material 3, ViewModels, Coroutines, `StateFlow`, flujo unidireccional de datos, repositorios desacoplados y almacenamiento seguro de sesión (`SecureTokenStore`).
- **Cobertura visual:** **94.9% (37 / 39)** — 100% de pantallas propias de negocio en Compose M3 (24 Activities propias + 13 flujos de Fragments). Las 2 pasarelas externas heredadas (`PaypalActivity.java`, `RazerpayActivity.java`) se preservan deshabilitadas en laboratorio hasta decisión comercial COP.
- **Equivalencia funcional:** **100% (40 / 40)** incluyendo carrito local SQLite (`DatabaseHelper`), catálogo, búsqueda, direcciones, cotización en servidor, creación de pedidos con `idempotency_key`, historial, seguimiento, billetera, notificaciones y manejo de expiración de sesión (`401`).

## Requisitos técnicos

- **JDK:** 21 (verificado con Amazon Corretto `21.0.5`).
- **Gradle / AGP:** Gradle `9.1.0` · Android Gradle Plugin `9.0.1`.
- **Android SDK:** `compileSdk 36` · `targetSdk 36` · `minSdk 23` · Build Tools `36.0.0`.
- **Firebase / OneSignal (opcional en local):** el repositorio **no incluye** `app/google-services.json` ni IDs reales. Para habilitar Firebase localmente, copiar `app/google-services.example.json` a `app/google-services.json` (ignorado por Git) y pasar `-PchasquiOneSignalAppId=<UUID>`.

## Separación de entornos (`ApiEnvironment`)

| Entorno | URL / Activación | Uso |
|---|---|---|
| `MOCK_LAB` *(por defecto)* | `http://127.0.0.1:18080/` (sin parámetros) | Pruebas aisladas sin backend real ni producción |
| `INTEGRATED_LAB` | `-PchasquiApiUrl=http://127.0.0.1:6284/` (con `adb reverse tcp:6284 tcp:6284`) | Laboratorio integrado NestJS Mobile API v1 + MariaDB `delivery_manual` |
| `PRODUCTION` | `-PchasquiApiUrl=https://<host-autorizado>/` | Exclusivo para despliegues autorizados con TLS estricto |

## Compilación y pruebas

```powershell
# Compilar y ejecutar pruebas unitarias (por defecto apunta a MOCK_LAB 18080)
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon --max-workers=1

# Compilar APK debug para laboratorio integrado NestJS (6284)
adb reverse tcp:6284 tcp:6284
.\gradlew.bat assembleDebug "-PchasquiApiUrl=http://127.0.0.1:6284/" --no-daemon --max-workers=1
```

## Integración con NestJS Mobile API v1 (`/api/mobile/v1`)

- **Cobertura verificada en vivo:** **25 / 26 operaciones concretas de Cliente (96.2%)** sobre `delivery_manual` (total combinado Cliente + Domiciliario: **45 / 49 = 91.8%** sin duplicidades).
- **Operación no requerida en UI Cliente:** `GET /client/order-issues` (ruta compartida por `:kind`, utilizada únicamente en Domiciliario).
- **Seguridad verificada:** aislamiento entre roles (`401/403`), propietario (`403/404`), prevención de duplicados (`idempotency_key` con `replayed=true` y `409 Conflict` ante totales alterados), revocación de tokens (`401` post-logout) y redirección limpia a login ante sesión expirada.

## Reservas y dependencias externas pendientes

- **PQR móvil:** bloqueado en backend hasta validación de contrato.
- **Pasarela de pagos COP:** pagos externos deshabilitados; solo contraentrega/efectivo activo en laboratorio.
- **Push FCM externo (`image_url` / `icon_url`):** soporte retrocompatible preparado en cliente; envío externo deshabilitado en laboratorio.
