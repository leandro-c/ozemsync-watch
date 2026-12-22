# OzemSync para reloj

La app de Wear OS de [OzemSync](https://github.com/leandro-c/ozemsync), pensada para el Galaxy Watch6. Sigues la sesión desde la muñeca y todo se guarda en el móvil.

## Qué hace

- Muestra el ejercicio y la serie que tocan en la sesión que empezaste en el móvil.
- Eliges el peso y las repeticiones, y marcas la serie.
- Cuenta el descanso y vibra al acabar, también con la pantalla apagada.
- Si se corta la conexión, sigue funcionando y envía las series al volver.

Pendiente: elegir y empezar la sesión, y saltar de ejercicio desde el reloj; pulso en vivo.

## Cómo se comunica con el móvil

El móvil calcula el orden de las series y los descansos; el reloj no conoce las reglas del plan. Usan la capa de datos de Wear OS, sin servidores:

| Ruta | Quién escribe | Contenido |
|---|---|---|
| `/ozemsync/session` | Móvil | La sesión: ejercicios, pasos en orden, series hechas y descanso |
| `/ozemsync/event/…` | Reloj | Una serie marcada o un descanso saltado. El móvil lo borra cuando lo ha guardado |

El formato se define en `src/core/watch.ts` del repo del móvil y se lee en `Session.kt`. Si cambia, hay que subir la versión en los dos.

Wear OS solo conecta apps con **el mismo identificador y la misma firma**. Por eso `app/debug.keystore` es el mismo que usa la app del móvil. Es la clave de desarrollo pública de React Native: vale para uso personal, no para publicar en una tienda.

## Desarrollo

Hace falta el SDK de Android 37 y JDK 17 o posterior.

```bash
./gradlew :app:testDebugUnitTest   # tests
./gradlew :app:assembleDebug       # versión de desarrollo
./gradlew :app:assembleRelease     # versión normal
```

Para probar en un emulador sin emparejar, `tools/fake-phone.sh sesion.json` envía una sesión como si fuera el móvil. Solo funciona en la versión de desarrollo.
