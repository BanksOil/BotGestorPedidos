# Android App

Aplicacion nativa Android para el encargado de pedidos.

## Stack

- Kotlin
- Jetpack Compose
- Material 3
- MVVM
- Retrofit
- Hilt
- StateFlow
- DataStore
- Firebase Cloud Messaging

## Configuracion

1. Abrir `android-app` en Android Studio.
2. Ajustar `BASE_URL` en `BuildConfig`.
3. Sincronizar Gradle.
4. Para activar Firebase/FCM real, descargar `google-services.json` desde Firebase Console:
   `Project settings > General > Your apps > Android app > Download google-services.json`
5. Colocar el archivo en `android-app/app/google-services.json`.

## Push reales

- La app registra el token FCM del dispositivo cuando Firebase esta configurado.
- El backend debe ejecutarse con `ENABLE_MOCK_NOTIFICATIONS=false`.
- Tambien necesita credenciales de una Service Account de Firebase Admin SDK:
  `Firebase Console > Project settings > Service accounts > Generate new private key`
- De ese JSON se usan `project_id`, `client_email` y `private_key`.

## Funciones incluidas

- Login
- Splash
- Pedidos nuevos y entregados
- Detalle de pedido
- Marcar como entregado
- Administracion de sabores
- Registro de token FCM
