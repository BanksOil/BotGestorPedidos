# MVP Pedidos por Chat + Android

Sistema modular para recibir pedidos de botellas de agua de sabores por chat, persistirlos en MySQL y administrarlos desde una aplicacion Android nativa.

## Resumen de arquitectura

- `backend`: API Spring Boot con JPA y MySQL.
- `android-app`: App Android nativa en Kotlin + Jetpack Compose.
- `mysql`: Base de datos relacional para pedidos, sesiones, sabores y tokens.
- `firebase`: Integracion configurable para push notifications mediante FCM.
- `whatsapp cloud api`: Integracion configurable para webhook y envio de mensajes.
- `telegram bot api`: Integracion configurable para webhook y envio de mensajes.

## Estructura de carpetas

```text
.
|-- backend
|   `-- src
|-- android-app
|   `-- app
|-- docs
|-- docker-compose.yml
`-- .env.example
```

## Decisiones tecnicas principales

- Backend con Spring Boot por modularidad, Swagger, DTOs, seguridad JWT y testing.
- Spring Data JPA + Flyway sobre MySQL para mantener migraciones y modelo de datos consistente.
- Maquina de estados determinista para conversaciones de mensajeria sin IA.
- Idempotencia por ids procesados de cada canal.
- Push desacoplado: el pedido se confirma aunque FCM falle.
- App Android con MVVM, Compose, Hilt, Retrofit, Coroutines y StateFlow.
- Soporte para integraciones con configuracion persistida en base de datos por canal.

## Riesgos y dependencias externas

- WhatsApp Cloud API requiere configuracion real de Meta para pruebas end-to-end.
- Telegram Bot API requiere configurar token y webhook para pruebas end-to-end.
- FCM necesita proyecto Firebase y archivo `google-services.json`.
- El APK no se compila automaticamente en este entorno si faltan SDKs o credenciales.
- Las dependencias Maven y Gradle deben instalarse localmente antes de ejecutar.

## Plan de implementacion por fases

1. Base del monorepo, documentacion y variables de entorno.
2. Backend Java, modelo de datos, auth, pedidos, sabores y dispositivos.
3. Motor de conversacion por canal y webhooks idempotentes.
4. Notificaciones push y adaptadores configurables.
5. App Android con login, pedidos, detalle, sabores y FCM.
6. Seeds, pruebas, Postman, diagramas y guias de despliegue local.

## Variables de entorno necesarias

Las variables completas estan en [.env.example](/C:/Users/zarco/OneDrive/Documents/App%20Pedidos%20Android/.env.example).

Variables principales:

- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- `JWT_SECRET_BASE64`
- `JWT_EXPIRATION`
- `ADMIN_EMAIL`
- `ADMIN_PASSWORD`
- `CONVERSATION_SESSION_TTL`
- `FCM_PROJECT_ID`
- `FCM_CLIENT_EMAIL`
- `FCM_PRIVATE_KEY`
- `ENABLE_MOCK_NOTIFICATIONS`

La configuracion de WhatsApp y Telegram ahora vive en base de datos, en la tabla `messaging_configs`.
La administracion se hace con `GET/PUT /api/messaging-configs/{channel}` despues de iniciar sesion.
Para Telegram tambien quedaron disponibles `GET /api/telegram/bot-info`, `GET /api/telegram/webhook-info`, `POST /api/telegram/generate-webhook-secret` y `POST /api/telegram/register-webhook`.

## Diagramas

### Arquitectura

```mermaid
flowchart LR
    C["Cliente de chat"] --> M["WhatsApp o Telegram"]
    M --> B["Backend Spring Boot"]
    B --> P["MySQL"]
    B --> F["Firebase Cloud Messaging"]
    F --> A["App Android"]
    A --> B
```

### Flujo de conversacion

```mermaid
stateDiagram-v2
    [*] --> WAITING_FOR_NAME: Pedido
    WAITING_FOR_NAME --> WAITING_FOR_FLAVOR: nombre valido
    WAITING_FOR_FLAVOR --> WAITING_FOR_QUANTITY: sabor valido
    WAITING_FOR_QUANTITY --> WAITING_ADD_ANOTHER: cantidad valida
    WAITING_ADD_ANOTHER --> WAITING_FOR_FLAVOR: Si
    WAITING_ADD_ANOTHER --> WAITING_CONFIRMATION: No
    WAITING_CONFIRMATION --> WAITING_FOR_FLAVOR: Corregir
    WAITING_CONFIRMATION --> COMPLETED: Confirmar
    WAITING_CONFIRMATION --> CANCELLED: Cancelar
    WAITING_FOR_NAME --> CANCELLED: Cancelar
    WAITING_FOR_FLAVOR --> CANCELLED: Cancelar
    WAITING_FOR_QUANTITY --> CANCELLED: Cancelar
    WAITING_ADD_ANOTHER --> CANCELLED: Cancelar
```

## Ejecucion local

1. Usar [.env.example](/C:/Users/zarco/OneDrive/Documents/App%20Pedidos%20Android/.env.example) como referencia para variables de entorno del backend.
2. Levantar MySQL con `docker compose up -d mysql`.
3. Exportar esas variables en tu terminal o IDE y luego ejecutar `mvn spring-boot:run` dentro de `backend`.
4. Configurar los canales de mensajeria en la tabla `messaging_configs` o mediante la API autenticada `GET/PUT /api/messaging-configs/{channel}`.
5. Configurar Firebase y `google-services.json` para Android.
6. Levantar backend y luego abrir `android-app` en Android Studio.

Las guias detalladas estan en:

- [backend/README.md](/C:/Users/zarco/OneDrive/Documents/App%20Pedidos%20Android/backend/README.md)
- [android-app/README.md](/C:/Users/zarco/OneDrive/Documents/App%20Pedidos%20Android/android-app/README.md)
- [docs/deploy_backend_hostinger_ubuntu.md](/C:/Users/zarco/OneDrive/Documents/App%20Pedidos%20Android/docs/deploy_backend_hostinger_ubuntu.md)
