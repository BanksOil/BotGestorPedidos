# Backend

API Spring Boot para autenticacion, pedidos, sabores, dispositivos, notificaciones y webhooks de mensajeria.

## Stack

- Java 17
- Spring Boot 3
- Spring Security + JWT
- Spring Data JPA
- MySQL
- Flyway
- Swagger OpenAPI
- Firebase Admin SDK

## Paquetes principales

- `auth`
- `user`
- `order`
- `flavor`
- `device`
- `conversation`
- `messaging`
- `telegram`
- `whatsapp`
- `notification`
- `health`
- `config`

## Comandos sugeridos

```bash
mvn spring-boot:run
mvn test
```

## Credenciales iniciales

- Email: `admin@pedidos.local`
- Password: `Admin12345!`

## Swagger

- `http://localhost:3000/docs`

## Firebase FCM

- Para notificaciones reales, usa `ENABLE_MOCK_NOTIFICATIONS=false`.
- Opcion recomendada: definir `FCM_SERVICE_ACCOUNT_FILE` con la ruta al JSON de Firebase Admin SDK.
- Opcion alternativa: definir `FCM_PROJECT_ID`, `FCM_CLIENT_EMAIL` y `FCM_PRIVATE_KEY`.

## Configuracion de mensajeria

- `GET /api/messaging-configs`
- `GET /api/messaging-configs/{channel}`
- `PUT /api/messaging-configs/{channel}`
- `GET /api/telegram/bot-info`
- `GET /api/telegram/webhook-info`
- `POST /api/telegram/generate-webhook-secret`
- `POST /api/telegram/register-webhook`

La configuracion de WhatsApp y Telegram se persiste en la tabla `messaging_configs`.

Ejemplo para `PUT /api/messaging-configs/WHATSAPP`:

```json
{
  "enabled": true,
  "whatsappVerifyToken": "verify-token-seguro",
  "whatsappApiVersion": "v20.0",
  "whatsappAccessToken": "EAAG...",
  "whatsappPhoneNumberId": "123456789012345",
  "whatsappBusinessAccountId": "987654321098765",
  "telegramBotToken": null,
  "telegramWebhookSecret": null
}
```

Ejemplo para `PUT /api/messaging-configs/TELEGRAM`:

```json
{
  "enabled": true,
  "whatsappVerifyToken": null,
  "whatsappApiVersion": null,
  "whatsappAccessToken": null,
  "whatsappPhoneNumberId": null,
  "whatsappBusinessAccountId": null,
  "telegramBotToken": "1234567890:AA...",
  "telegramWebhookSecret": "telegram-secret"
}
```

Ejemplo para `POST /api/telegram/register-webhook`:

```json
{
  "publicBaseUrl": "https://tu-dominio-publico.com"
}
```

`POST /api/telegram/generate-webhook-secret` no requiere body y devuelve el secreto generado una sola vez en la respuesta.

## Migraciones

- `src/main/resources/db/migration/V1__init.sql`
- `src/main/resources/db/migration/V4__messaging_channel_support.sql`
- `src/main/resources/db/migration/V5__telegram_webhook_support.sql`
- `src/main/resources/db/migration/V6__messaging_configs.sql`

## Flujo de webhook

1. WhatsApp usa `GET /webhooks/whatsapp` para verificar el webhook y `POST /webhooks/whatsapp` para mensajes.
2. Telegram usa `POST /webhooks/telegram` y puede validarse con `X-Telegram-Bot-Api-Secret-Token`.
3. El backend registra ids de mensajes o updates para idempotencia.
4. La maquina de estados procesa el paso actual.
5. Al confirmar el pedido se guarda la orden y luego se dispara FCM.
