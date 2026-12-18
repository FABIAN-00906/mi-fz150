# Mi FZ: notas para trabajar en el repo

- App personal para una sola moto: Yamaha FZ 150 2.0 modelo 2020. Textos de la UI en español de Colombia.
- Arquitectura: `domain` (lógica pura, sin Android) → `data` (Room + repositorios) → `ui` (Compose + ViewModel con StateFlow).
  Las dependencias se crean en `AppContainer`; los ViewModels se obtienen con `appViewModel { container, handle -> ... }`.
- La lógica de avisos y cálculos (`ReminderCalculator`, `ExpiryCalculator`, `NotificationPlanner`, `FuelCalculator`,
  `OdometerEstimator`, `ExpenseCalculator`) es pura y tiene pruebas; mantenerla así.
- Todo registro que cambie el kilometraje debe pasar por `OdometerRepository.record` para que el estimado funcione.
- Tabla nueva = agregarla también a `BackupData`/`BackupDao` (copia de seguridad) y probar el viaje de ida y vuelta.
- Fotos: solo en `filesDir/photos`, registradas en `attachment`; los nombres se validan al restaurar.
- Cambios al esquema de Room: subir `version`, agregar migración y conservar el JSON en `app/schemas/`. Nunca usar migración destructiva: son los datos reales del dueño.
  `MigrationTest` prueba las migraciones (los esquemas se exponen como assets de debug).
- Antes de un PR: `./gradlew lintDebug testDebugUnitTest assembleRelease` (lint debe quedar sin advertencias).
- Trabajo por ramas y PR a `main`; CI publica un release con el APK en cada merge.
