# NautaFlow

Aplicación Android nativa en Kotlin + Jetpack Compose, con Material 3 y color dinámico de Android.

## Incluye en esta primera base

- Inicio con accesos rápidos y estado del temporizador.
- Catálogo informativo de paquetes con los valores visibles en las capturas facilitadas.
- Sección Nauta con apertura del portal web y administración local de nombres de usuario.
- Temporizador local en servicio foreground, notificación persistente y burbuja flotante movible sobre otras aplicaciones.
- Avisos locales al cruzar los umbrales de 30, 15 y 5 minutos.
- Historial local de temporizadores iniciados.
- Diseño Material 3 con colores dinámicos en Android 12 o superior y modo oscuro/claro seleccionable.

## Requisitos

- Android Studio reciente.
- JDK 17.
- Android SDK Platform 35.
- Gradle 8.11.1 (el workflow de GitHub lo instala automáticamente).

## Compilar en GitHub

1. Crea un repositorio llamado `NautaFlow`.
2. Sube el contenido de esta carpeta a la raíz del repositorio.
3. Abre la pestaña **Actions** y ejecuta **Build NautaFlow APK** (o haz un push a `main`).
4. Al terminar, abre la ejecución y descarga el artefacto `NautaFlow-debug-apk`.
5. Dentro encontrarás `app-debug.apk`.

El workflow compila con `gradle assembleDebug`; no necesita un `gradlew` ni secretos.

## Compilar localmente

Abre la carpeta en Android Studio y sincroniza Gradle. Desde una terminal con Gradle 8.11.1 y JDK 17:

```bash
gradle assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`.

## Permiso de burbuja

Para mostrar el contador encima de cualquier aplicación, el usuario debe conceder manualmente el permiso **Mostrar sobre otras aplicaciones**. En Android recientes también se solicita permiso de notificaciones. La burbuja se mueve arrastrándola por la pantalla. Si no se concede el permiso de superposición, el servicio de conteo y su notificación siguen siendo independientes de la burbuja.

## Límites importantes de esta versión

- **El temporizador es manual y local.** Cuenta desde la duración que introduzca el usuario; no consulta el saldo real del servidor Nauta ni puede garantizar que coincida con él.
- **El portal Nauta se abre en el navegador.** La aplicación no captura ni guarda contraseñas.
- **Las compras no están integradas.** El catálogo es informativo; no se ejecutan recargas ni compras. Para hacerlo de forma real hace falta una integración oficial/autorizada de ETECSA.
- Los precios y paquetes son una transcripción de referencia de las capturas aportadas y pueden cambiar. No se presenta como aplicación oficial de ETECSA.
- La optimización de batería depende del fabricante y de la configuración de Android. No se fuerza una exclusión automática de las optimizaciones del sistema.
- El historial guarda inicios de temporizador, no sesiones verificadas por ETECSA.

## Seguridad y privacidad

Los nombres de usuario guardados se almacenan localmente en preferencias privadas de la aplicación. No se almacenan contraseñas ni se envían datos a servidores propios.

## Identidad

**NautaFlow — Tu conexión, bajo control.**
