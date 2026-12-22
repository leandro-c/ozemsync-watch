<p align="center">
  <img src="docs/images/logo.png" width="200" alt="Logotipo de OzemSync">
</p>

<h1 align="center">OzemSync para reloj</h1>

<p align="center"><strong>Tu sesión de fuerza en la muñeca, con el móvil en el bolsillo.</strong></p>

La app de Wear OS de [OzemSync](https://github.com/leandro-c/ozemsync), pensada para el Galaxy Watch6. Te dice qué serie toca, cuenta el descanso y guarda todo en el móvil.

<p align="center">
  <img src="docs/images/serie.png" width="220" alt="Serie que toca, con el peso, las repeticiones y el botón Hecha">
  <img src="docs/images/peso.png" width="220" alt="Selector de peso">
  <img src="docs/images/descanso.png" width="220" alt="Cuenta atrás del descanso con lo que toca después">
</p>

## Por qué existe

Entre dos series del método 3/7 hay 15 segundos. No da tiempo a sacar el móvil, desbloquearlo y apuntar. En el reloj es un toque.

## Qué hace

### La serie que toca, sin buscarla
- Muestra el ejercicio, el bloque y la serie de la sesión que empezaste en el móvil.
- El peso y las repeticiones ya vienen puestos. Si es la primera vez con una máquina, eliges tú el peso.
- Tocas **Hecha** y pasa a lo siguiente, también en las superseries.

### Descansos que se notan
- El descanso empieza solo y el reloj vibra al acabar, también con la pantalla apagada y la app cerrada.
- Ves qué toca después, y puedes saltarte la espera.

### Siempre al día con el móvil
- Lo que marcas en el reloj aparece en el móvil, y al revés.
- Si se corta la conexión, sigues entrenando: las series se guardan en el reloj y se envían al volver.
- Si el móvil tiene la app cerrada, las recoge al abrirla.

## Privacidad

- Sin cuenta, sin servidor propio y sin analíticas.
- La sesión pasa del móvil al reloj por el sistema de Wear OS, que es de Google.
- El historial vive en el móvil; el reloj solo tiene la sesión en marcha.

## Estado

| Paso | Contenido | Estado |
| --- | --- | --- |
| 1 | Seguir la sesión, marcar series y descansos | Hecho, pendiente de probar en el gimnasio |
| 2 | Elegir y empezar la sesión, y saltar de ejercicio | Pendiente |
| 3 | Pulso en vivo | Pendiente |

## Cómo se usa

1. Instala OzemSync en el móvil y carga tu plan.
2. Instala esta app en el reloj, que tiene que estar emparejado con ese móvil.
3. En el móvil, toca **Empezar sesión**.
4. Abre **OzemSync** en el reloj: ahí está tu primera serie.
5. Al acabar, termina la sesión en el móvil.

## Instalarla en el reloj

Wear OS ya no permite instalar por Bluetooth; se hace por Wi-Fi, con el reloj y el ordenador en la misma red.

1. En el reloj, activa las opciones de desarrollador: **Ajustes > Información del reloj > Información de software**, y toca 5 veces **Versión de software**.
2. En **Opciones de desarrollador**, activa **Depuración inalámbrica** y toca **Vincular dispositivo nuevo**.
3. Usa el puerto que sale **junto al código** para vincular, y el de la pantalla anterior para conectar:

```bash
adb pair IP:PUERTO_DEL_CODIGO
adb connect IP:PUERTO
./gradlew :app:assembleRelease
adb -s IP:PUERTO install -r app/build/outputs/apk/release/app-release.apk
```

Al terminar, desactiva la depuración inalámbrica: gasta batería.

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

| Archivo | Contenido |
| --- | --- |
| `Session.kt` | La sesión, los mensajes y qué serie toca. Sin interfaz y con tests |
| `PhoneLink.kt`, `PhoneListener.kt` | Comunicación con el móvil |
| `RestAlarm.kt` | Vibración al acabar el descanso |
| `Screens.kt`, `Theme.kt` | Pantallas y colores, los mismos que en el móvil |

## Aviso

OzemSync es una herramienta personal de registro, no un producto sanitario, y no da consejo médico. No tiene relación con Novo Nordisk; Ozempic es una marca de esa empresa.

## Licencia

[MIT](LICENSE)
