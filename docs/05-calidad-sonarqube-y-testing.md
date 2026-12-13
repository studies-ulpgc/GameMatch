[← Volver al README Principal](../README.md)

# 05 — Calidad de Software, SonarQube y Testing

## Tabla de Contenidos
1. [Análisis Estático y Quality Gate en SonarQube](#1-análisis-estático-y-quality-gate-en-sonarqube)
2. [Métricas Reales de Cobertura con JaCoCo](#2-métricas-reales-de-cobertura-con-jacoco)
3. [Estrategia de Mocking y Pruebas de Corrutinas (`MockK`, `runTest` y `MainDispatcherRule`)](#3-estrategia-de-mocking-y-pruebas-de-corrutinas-mockk-runtest-y-maindispatcherrule)
4. [Configuración de JaCoCo y SonarQube en Gradle](#4-configuración-de-jacoco-y-sonarqube-en-gradle)
5. [Ejecución Local de SonarQube con Docker](#5-ejecución-local-de-sonarqube-con-docker)
6. [Tabla de Trazabilidad en el Código Fuente](#6-tabla-de-trazabilidad-en-el-código-fuente)

---

## 1. Análisis Estático y Quality Gate en SonarQube

**GameMatch** somete toda la base de código (**9,2k líneas** en Kotlin y XML) a inspección estática continua mediante **SonarQube**, superando satisfactoriamente todas las condiciones del **Quality Gate (`Passed`)**:

<p align="center">
  <img src="../readme_media/images/sonarqube-overview_part1.png" alt="Estado del Quality Gate en SonarQube en vista general" width="800">
</p>
<p align="center">
  <img src="../readme_media/images/sonarqube-overview_part2.png" alt="Estado del Quality Gate en SonarQube en vista concreta" width="800">
</p>

| Indicador SonarQube | Resultado Obtenido | Calificación | Interpretación Técnica |
| :--- | :---: | :---: | :--- |
| **Quality Gate Status** | **Passed** | — | Todas las condiciones de calidad superadas. |
| **Bugs (Fiabilidad)** | **0** | **A** | Cero defectos lógicos o errores de ejecución detectados. |
| **Vulnerabilities (Seguridad)** | **0** | **A** | Sin credenciales expuestas ni vulnerabilidades de seguridad. |
| **Code Smells (Mantenibilidad)** | **58** (Deuda: 1d 2h) | **A** | Ratio de deuda técnica mínimo sobre 9.200 líneas. |
| **Duplications** | **1,2 %** (4 bloques) | — | Muy por debajo del umbral máximo recomendado del 3 %. |
| **Unit Tests Ejecutados** | **103** | — | 100 % de tests unitarios superados sin fallos ni omisiones. |
| **Tamaño máximo por archivo** | **≤ 250 líneas** | — | Todo el código fuente modularizado cumpliendo el límite estricto (máx. 243 líneas). |

---

## 2. Métricas Reales de Cobertura con JaCoCo

Tras ejecutar `./gradlew testDebugUnitTest jacocoTestReport`, **JaCoCo** genera los informes detallados en XML (consumido por SonarQube) y HTML (`app/build/reports/jacoco/jacocoTestReport/html/index.html`):

<p align="center">
  <img src="../readme_media/images/jacoco-report.png" alt="Informe de Cobertura por Paquete en JaCoCo" width="800">
</p>

---

## 3. Estrategia de Mocking y Pruebas de Corrutinas (`MockK`, `runTest` y `MainDispatcherRule`)

### Aislamiento de dependencias con MockK

Todos los tests unitarios de `ViewModel` y repositorios emplean **MockK** (`io.mockk:mockk`) para simular dependencias externas sin tocar Firebase ni la red real:
- `mockk(relaxed = true)` para repositorios y DAOs.
- `coEvery` / `coVerify` para funciones `suspend` (como `getGamesCatalog` o `getSteamPrice`).
- `slot<(Result<T>) -> Unit>()` para capturar y disparar de forma síncrona los callbacks asíncronos de Firebase.

### Control del hilo principal con `MainDispatcherRule`

[`MainDispatcherRule.kt`](../app/src/test/java/com/pamn/gamematch/ui/MainDispatcherRule.kt) sustituye `Dispatchers.Main` por **`UnconfinedTestDispatcher()`** de `kotlinx-coroutines-test` antes de cada prueba y lo restaura al finalizar:

```kotlin
// app/src/test/java/com/pamn/gamematch/ui/MainDispatcherRule.kt
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
val testDispatcher: TestDispatcher = UnconfinedTestDispatcher()
) : TestWatcher() {

    override fun starting(description: Description) {
        Dispatchers.setMain(testDispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
```

---

## 4. Configuración de JaCoCo y SonarQube en Gradle

En [`app/build.gradle.kts`](../app/build.gradle.kts) se integran los plugins `jacoco` y `org.sonarqube` (`version "5.1.0.4882"`):
- La tarea `jacocoTestReport` depende de `testDebugUnitTest`, genera informes XML y HTML, y filtra clases autogeneradas por Android/Room (`R.class`, `BuildConfig.*`, `*_Impl*`, `ComposableSingletons*`).
- El bloque `sonar` enlaza directamente el informe XML de JaCoCo mediante `sonar.coverage.jacoco.xmlReportPaths`.

---

## 5. Ejecución Local de SonarQube con Docker

Para reproducir la auditoría de calidad completa en cualquier entorno local:

```bash
# 1. Levantar contenedor local de SonarQube Community Edition
docker run -d --name sonarqube -p 9000:9000 sonarqube:lts-community

# 2. Ejecutar tests unitarios, generar cobertura JaCoCo y enviar métricas a SonarQube
./gradlew testDebugUnitTest jacocoTestReport sonar \
-Dsonar.host.url=http://localhost:9000 \
-Dsonar.token=<TOKEN_LOCAL_SONARQUBE>
```

---

## 6. Tabla de Trazabilidad en el Código Fuente

| Elemento de Calidad / Testing | Fichero en el Repositorio |
| :--- | :--- |
| Configuración Gradle de JaCoCo y SonarQube | [`app/build.gradle.kts`](../app/build.gradle.kts) |
| Regla JUnit4 para corrutinas (`UnconfinedTestDispatcher`) | [`MainDispatcherRule.kt`](../app/src/test/java/com/pamn/gamematch/ui/MainDispatcherRule.kt) |
| Suite de tests unitarios JVM (21 clases, 103 tests) | [`app/src/test/java/com/pamn/gamematch/`](../app/src/test/java/com/pamn/gamematch/) |
| Suite de tests instrumentados Room (`GameDaoTest`) | [`app/src/androidTest/java/com/pamn/gamematch/data/local/GameDaoTest.kt`](../app/src/androidTest/java/com/pamn/gamematch/data/local/GameDaoTest.kt) |
| Capturas de auditoría SonarQube y JaCoCo | `readme_media/images/sonarqube-overview_part1.png`, `readme_media/images/sonarqube-overview_part2.png`, `readme_media/images/jacoco-report.png` |

---

## Documentación Relacionada

* [← Volver al README Principal](../README.md)
* [01 - Arquitectura MVVM y Navegación →](./01-arquitectura-mvvm-y-navegacion.md)
* [02 - Corrutinas, Flujos y Asincronía →](./02-corrutinas-flujos-y-asincronia.md)
* [03 - Persistencia Room y APIs REST →](./03-persistencia-room-y-apis-rest.md)
* [04 - Patrones de Diseño y Algoritmos →](./04-patrones-de-diseno-y-algoritmos.md)
* [06 - DevOps, GitHub Actions y Despliegue →](./06-devops-github-actions-y-despliegue.md)
* [07 - Interfaz, Accesibilidad y Gestión de Errores →](./07-interfaz-accesibilidad-y-gestion-errores.md)
* [08 - Desarrollo Asistido por Agentes →](./08-desarrollo-asistido-por-agentes.md)
