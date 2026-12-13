# Recordatorios

Programación Mobile (Teclab). App Android en Kotlin con Jetpack Compose y Material 3 para crear, consultar, modificar y eliminar recordatorios. Funciona sin conexión y sincroniza los recordatorios de cada cuenta con Firebase.

- **Actividad 1:** modelo, validaciones y una pantalla con datos simulados.
- **Actividad 2:** pantallas de listado, creación y detalle, ViewModel con StateFlow, repositorio en memoria y Navigation Compose.
- **Actividad 3:** preferencias con DataStore, recordatorios guardados en Room, repositorio local-first y sincronización con Retrofit y OkHttp.
- **Actividad 4:** Firebase Authentication, sincronización con Cloud Firestore por usuario, reglas de seguridad, flavors de desarrollo y pruebas, y release firmado (versión 4.0).

## Cómo ejecutarlo

1. Abrir la carpeta del proyecto en Android Studio y esperar la sincronización de Gradle (la primera vez descarga las dependencias: hace falta internet).
2. Elegir la variante en **Build Variants**:
   - `desarrolloDebug`: login y servidor simulados dentro de la app, no necesita configurar nada. Cuenta de prueba: `demo@recordatorios.com` / `clave123`.
   - `pruebasDebug`: Firebase. Copiar `firebase.properties.example` como `firebase.properties` y completarlo con los datos del proyecto de Firebase. Si falta, usa los servicios simulados.
3. Elegir un emulador o un dispositivo y presionar **Run**.
4. Tests: `./gradlew testDesarrolloDebugUnitTest`.

minSdk 26 · compileSdk 37 · AGP 9.5.3 · Kotlin 2.2.10 · Room 2.8.4 · DataStore 1.2.1 · Retrofit 3.0.0 · Firebase BoM 34.4.0

## Firebase

- En la consola: Authentication con **Correo electrónico/contraseña**, Firestore Database y las reglas de `firestore.rules` publicadas.
- Los recordatorios se guardan en `users/{uid}/reminders/{reminderId}`. El id del documento es el id remoto del recordatorio (un UUID), así que un reintento actualiza el mismo documento.
- Las reglas solo dejan leer y escribir a la cuenta dueña del `uid`. El menú ⋮ tiene la opción **Leer datos de otra cuenta** para comprobarlo: Firestore responde permiso denegado.
- Firebase se inicializa en `Dependencias` con los datos de `firebase.properties`, sin el plugin google-services, y nunca desde una pantalla.

## Release

- `versionCode` 4 y `versionName` "4.0" (en desarrollo, "4.0-dev" y el paquete `com.example.recordatorios.dev`).
- Copiar `keystore.properties.example` como `keystore.properties` con la ruta y las claves de la keystore, que se guarda fuera del proyecto. Sin ese archivo el release sale sin firmar.
- APK: `./gradlew assemblePruebasRelease`. AAB: `./gradlew bundlePruebasRelease`.
- R8 está activado en el release, por eso se prueba instalado y no solo en debug.

## Estructura

```
app/src/main/java/com/example/recordatorios/
├── RecordatoriosApp.kt   crea las instancias únicas y escucha cuando vuelve la red
├── MainActivity.kt
├── domain/       modelos, preferencias, resultado de sincronizar, extensiones y colecciones
├── validation/   reglas de validación
├── data/
│   ├── Dependencias.kt        Firebase, base, DataStore, fuente remota y repositorio (una sola instancia)
│   ├── RepositorioLocal.kt    repositorio local-first
│   ├── Mapeadores.kt          Recordatorio <-> Entity <-> DTO
│   ├── auth/                  autenticación con Firebase y simulada
│   ├── local/                 entidad, DAO y base de Room
│   ├── preferencias/          DataStore
│   └── remoto/                fuente remota: Firestore, o Retrofit con el servidor simulado
└── ui/
    ├── components/   tarjeta, campos del formulario y mensajes de estado
    ├── screens/      acceso, listado, formulario, detalle y configuración
    ├── state/        UiState de cada pantalla
    ├── viewmodel/    un ViewModel por pantalla
    ├── navegacion/   NavHost y rutas
    └── theme/
```

## Navegación

| Ruta | Pantalla | Argumentos |
|---|---|---|
| `lista` (inicial) | Listado de recordatorios | — |
| `crear` | Formulario de creación | — |
| `detalle/{id}` | Detalle, avanzar estado y eliminar | `id: Int` |
| `configuracion` | Preferencias | — |

## Preferencias (DataStore)

| Preferencia | Por defecto |
|---|---|
| Tema claro u oscuro | Claro |
| Mostrar completados | Sí |
| Orden del listado (fecha o prioridad) | Fecha |
| Sincronización automática | Sí |

Si no hay nada guardado, si el valor guardado no es una opción válida o si falla la lectura, se usa el valor por defecto.

## Local-first y sincronización

- Las pantallas leen solo de Room. Crear, avanzar el estado o eliminar se guarda primero en la base, marcado como **pendiente**.
- Después el repositorio envía los pendientes de la cuenta y trae lo que hay en el servidor. Con Firebase usa `set()` y `delete()` sobre el documento; con el servidor simulado, `PUT` y `DELETE` en `usuarios/{uid}/recordatorios/{id}`.
- Se sincroniza al abrir la app, cuando vuelve la red y después de cada cambio (si la sincronización automática está activada), y siempre con el botón **Sincronizar**.
- Sin duplicados: cada recordatorio viaja con su mismo id remoto, guardar reemplaza el registro en vez de crear otro y un `Mutex` deja correr una sola sincronización a la vez.
- Los errores se traducen en la capa de datos: sin conexión, timeout, error del servidor (5xx), solicitud inválida (4xx) y sin autorización. En todos los casos los datos locales se conservan.

## Sesión y datos locales

- Sin sesión activa solo se ve la pantalla de acceso. Al reabrir la app, Firebase recupera la sesión y no hace falta volver a ingresar.
- Cada fila de Room guarda el `uid` de su dueño y todas las consultas filtran por la cuenta activa.
- Al cerrar sesión se borra del dispositivo lo que ya está en Firestore. Lo pendiente queda guardado pero oculto, y se envía cuando esa cuenta vuelve a entrar.
- Si la cuenta se elimina o se deshabilita, al abrir la app se cierra la sesión y se avisa en el acceso.
- La app no guarda contraseñas ni tokens: la sesión la maneja el SDK de Firebase. La base, las sharedprefs y los datos del servidor simulado quedan fuera de las copias de seguridad.

## Probar los estados

El menú de la pantalla principal (⋮) permite vaciar la lista, simular un error al guardar, guardar un tema inválido, hacer que el servidor simulado responda 503, 400 o timeout (solo en desarrollo), intentar leer los datos de otra cuenta y restaurar los datos de ejemplo. Para probar sin conexión, activar el modo avión del emulador.
