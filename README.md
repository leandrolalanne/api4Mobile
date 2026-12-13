# Recordatorios

Programación Mobile (Teclab). App Android en Kotlin con Jetpack Compose y Material 3 para crear, consultar, modificar y eliminar recordatorios, que también funciona sin conexión.

- **Actividad 1:** modelo, validaciones y una pantalla con datos simulados.
- **Actividad 2:** pantallas de listado, creación y detalle, ViewModel con StateFlow, repositorio en memoria y Navigation Compose.
- **Actividad 3:** preferencias con DataStore, recordatorios guardados en Room, repositorio local-first y sincronización con Retrofit y OkHttp.

## Cómo ejecutarlo

1. Abrir la carpeta del proyecto en Android Studio y esperar la sincronización de Gradle (la primera vez descarga Room, DataStore, Retrofit y OkHttp: hace falta internet).
2. Opcional: copiar las líneas de `local.properties.example` en `local.properties` para usar un servidor real. Si `api.url` queda vacía, la app usa el servidor simulado y no necesita configurar nada.
3. Elegir un emulador o un dispositivo y presionar **Run**.
4. Tests: `./gradlew test`. APK de depuración: `./gradlew assembleDebug`.

minSdk 26 · compileSdk 37 · AGP 9.5.3 · Kotlin 2.2.10 · Room 2.8.4 · DataStore 1.2.1 · Retrofit 3.0.0

## Estructura

```
app/src/main/java/com/example/recordatorios/
├── RecordatoriosApp.kt   crea las instancias únicas y escucha cuando vuelve la red
├── MainActivity.kt
├── domain/       modelos, preferencias, resultado de sincronizar, extensiones y colecciones
├── validation/   reglas de validación
├── data/
│   ├── Dependencias.kt        base, DataStore, Retrofit y repositorio (una sola instancia)
│   ├── RepositorioLocal.kt    repositorio local-first
│   ├── Mapeadores.kt          Recordatorio <-> Entity <-> DTO
│   ├── local/                 entidad, DAO y base de Room
│   ├── preferencias/          DataStore
│   └── remoto/                DTO, interfaz de Retrofit, cliente OkHttp y servidor simulado
└── ui/
    ├── components/   tarjeta, campos del formulario y mensajes de estado
    ├── screens/      listado, formulario, detalle y configuración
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
- Después el repositorio envía los pendientes con `PUT /recordatorios/{id}` (o `DELETE`) y trae los del servidor con `GET /recordatorios`.
- Se sincroniza al abrir la app, cuando vuelve la red y después de cada cambio (si la sincronización automática está activada), y siempre con el botón **Sincronizar**.
- Sin duplicados: cada recordatorio viaja con su mismo id, `PUT` reemplaza el registro en vez de crear otro y un `Mutex` deja correr una sola sincronización a la vez.
- Los errores se traducen en la capa de datos: sin conexión, timeout, error del servidor (5xx) y solicitud inválida (4xx). En todos los casos los datos locales se conservan.

## Probar los estados

El menú de la pantalla principal (⋮) permite vaciar la lista, simular un error al guardar, guardar un tema inválido, hacer que el servidor simulado responda 503, 400 o timeout, y restaurar los datos de ejemplo. Para probar sin conexión, activar el modo avión del emulador.
