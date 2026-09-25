# Diamond Planner GC - No oficial

Aplicación Android no oficial para calcular estimaciones manuales de diamantes.
No está afiliada al juego, no se conecta a sus servicios y no necesita Internet.

## Funciones

- Planificador con saldo actual, objetivo opcional y fechas.
- Inclusión o exclusión de la fecha inicial.
- Misiones diarias, semanales y recompensa PvP semanal.
- Inicio de sesión con ciclo configurable.
- Eventos puntuales y fuentes personalizadas.
- Cálculo semanal por semanas completas o día de reinicio.
- Desglose por fuente, total proyectado, faltante, excedente y progreso.
- Persistencia local de configuración y última proyección con DataStore.

## Arquitectura

- `domain`: motor de cálculo Kotlin puro, modelos y validaciones.
- `data`: repositorio DataStore y formato JSON versionado.
- `PlannerViewModel`: estado de la interfaz y coordinación de guardado.
- `ui`: pantallas Compose Material 3 para Planificador, Fuentes y Ajustes.

## Requisitos de compilación

- Java 17.
- Android SDK con la plataforma 35.

## Verificación local

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug --stacktrace
```

La APK debug se genera en `app/build/outputs/apk/debug/app-debug.apk`.
