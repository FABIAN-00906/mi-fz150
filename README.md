# Mi FZ

App Android hecha a la medida para **mi Yamaha FZ 150 2.0 modelo 2020**. Lleva el historial
de todo lo que se le hace y se le compra a la moto, avisa cuando toca mantenimiento y guarda
los papeles al día.

## Qué hace

- **Moto interactiva**: la moto dibujada en neón; al tocar una parte (llantas, motor, cadena,
  batería, tanque, suspensión, luces) la cámara hace zoom y muestra su estado e historial.
- **Mantenimientos**: aceite, cadena (tensión, lubricación, kit de arrastre), bujía, válvulas,
  filtro de aire, frenos, batería, llantas, taller, lavadas y lo que sea. Con fecha, kilometraje,
  costo, taller y notas.
- **Avisos por kilómetros y por días**: cada tipo tiene un intervalo (editable) y se calcula si
  está al día, si ya casi toca o si ya se pasó. Lo que llegue primero manda.
- **Compras**: qué se compró, marca, precio en pesos, dónde y para qué parte. Total invertido.
- **Planes**: lista de lo que quiero comprar y de lo que hay que hacerle. Al comprar algo de la
  lista, pasa solo a compras.
- **Papeles**: licencia de tránsito (tarjeta de propiedad) completa, SOAT, tecnomecánica, seguro
  y licencia de conducción con su vencimiento.
- **Gasolina**: cada tanqueada con galones, precio y estación. Calcula km por galón (método de
  tanque lleno a tanque lleno), precio promedio del galón y cuánto cuesta cada km.
- **Kilometraje estimado**: con el ritmo de las últimas semanas calcula cuánto debe ir marcando
  hoy, así los avisos de aceite y cadena llegan a tiempo aunque no se actualice el tablero.
- **Gastos en gráficas**: barras de los últimos 12 meses por tipo (mantenimiento, compras,
  gasolina, papeles), por parte de la moto y por año.
- **Fotos**: de facturas, de los papeles y de la licencia de tránsito, guardadas dentro de la app.
- **Copia de seguridad** en un `.zip` (datos y fotos) para guardar en Drive o pasar a otro celular.
- **Notificaciones** una vez al día: mantenimientos vencidos o por vencer (con botón "Ya lo hice"),
  papeles 30/15/7/3/1 día antes, y cada semana pregunta el kilometraje (se escribe desde la
  misma notificación).
- **Widget** para la pantalla de inicio con el kilometraje y lo más urgente.
- Tema **claro / oscuro / automático**. Todo queda guardado en el celular y entra en la copia de
  seguridad de Google.

## Cómo instalarla

Cada vez que se fusiona algo a `main`, GitHub Actions compila el APK y lo publica en
[Releases](../../releases). Desde el celular: abrir el último release, descargar `MiFZ-x.y.z.apk`
e instalar (hay que permitir "instalar apps desconocidas" la primera vez).

Todas las versiones se firman con la misma llave, así que se actualiza encima sin perder datos.

## Desarrollo

- Kotlin, Jetpack Compose (Material 3), Room, DataStore, WorkManager, Navigation con rutas tipadas,
  Glance (widget), Coil (fotos) y kotlinx.serialization (copias de seguridad).
- `minSdk 26`, `targetSdk 37`. AGP 9 con Kotlin integrado.

```bash
./gradlew testDebugUnitTest   # pruebas (lógica, base de datos y pantallas con Robolectric)
./gradlew lintDebug           # lint
./gradlew assembleRelease     # APK optimizado con R8
# Capturas de pantalla de las pruebas de renderizado:
./gradlew testDebugUnitTest --tests '*AppRenderTest*' -Pmifz.screenshots.dir=/tmp/capturas
```

### Estructura

```
app/src/main/java/com/fabian/mifz150/
├── domain/          reglas puras: avisos, vencimientos, consumo, kilometraje estimado y gastos
├── data/local/      Room: entidades, DAOs, base de datos
├── data/repository/ repositorios (fuente de verdad para la UI)
├── notifications/   planificador de avisos (lógica pura), worker diario y canal
├── widget/          widget de la pantalla de inicio (Glance)
├── ui/moto/         dibujo de la moto y zonas tocables
├── ui/...           pantallas por sección, cada una con su ViewModel
└── AppContainer.kt  dependencias (inyección manual)
```

### Firma

`keystore/mifz-ci.keystore` es la llave con la que CI firma el APK, para que las actualizaciones
se instalen encima. Es una app personal que no va a la Play Store; si algún día se publica, se
crea una llave nueva y se pasa por los secretos `MIFZ_KEYSTORE_BASE64`, `MIFZ_KEYSTORE_PASSWORD`,
`MIFZ_KEY_ALIAS` y `MIFZ_KEY_PASSWORD` (el workflow ya los usa si existen).
