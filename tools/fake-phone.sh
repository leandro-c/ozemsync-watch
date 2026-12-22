#!/bin/sh
# Hace de móvil para probar la versión de desarrollo en un emulador sin emparejar.
#   tools/fake-phone.sh sesion.json   envía esa sesión
#   tools/fake-phone.sh               muestra lo que el reloj tiene pendiente de enviar
#   tools/fake-phone.sh --confirm     lo borra, como hace el móvil cuando ya lo ha guardado
# Con varios dispositivos conectados, elige uno con ANDROID_SERIAL.
set -e
adb="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb"
set -- "${1:-}"
case "$1" in
  "") args="" ;;
  --confirm) args="--ez confirm true" ;;
  *) args="--es session $(base64 < "$1" | tr -d '\n')" ;;
esac
"$adb" logcat -c
"$adb" shell am broadcast --receiver-foreground -n com.ozemsync.app/com.ozemsync.watch.FakePhoneReceiver $args > /dev/null
sleep 3
"$adb" logcat -d -v raw -s FakePhone
