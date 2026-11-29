[← Volver al README Principal](../README.md)

# 05 — Calidad de Software, SonarQube y Testing

## Tabla de Contenidos
1. [Análisis Estático y Quality Gate en SonarQube](#1-análisis-estático-y-quality-gate-en-sonarqube)
2. [Métricas Reales de Cobertura con JaCoCo](#2-métricas-reales-de-cobertura-con-jacoco)
3. [Catálogo Completo de Pruebas Automatizadas (98 Unit Tests + 4 Instrumented Tests)](#3-catálogo-completo-de-pruebas-automatizadas-98-unit-tests--4-instrumented-tests)
4. [Estrategia de Mocking y Pruebas de Corrutinas (`MockK`, `runTest` y `MainDispatcherRule`)](#4-estrategia-de-mocking-y-pruebas-de-corrutinas-mockk-runtest-y-maindispatcherrule)
5. [Configuración de JaCoCo y SonarQube en Gradle](#5-configuración-de-jacoco-y-sonarqube-en-gradle)
6. [Ejecución Local de SonarQube con Docker](#6-ejecución-local-de-sonarqube-con-docker)
7. [Tabla de Trazabilidad en el Código Fuente](#7-tabla-de-trazabilidad-en-el-código-fuente)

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
| **Unit Tests Ejecutados** | **98** | — | 100 % de tests unitarios superados sin fallos ni omisiones. |
| **Tamaño máximo por archivo** | **≤ 250 líneas** | — | Todo el código fuente modularizado cumpliendo el límite estricto (máx. 243 líneas). |

---

## 2. Métricas Reales de Cobertura con JaCoCo

Tras ejecutar `./gradlew testDebugUnitTest jacocoTestReport`, **JaCoCo** genera los informes detallados en XML (consumido por SonarQube) y HTML (`app/build/reports/jacoco/jacocoTestReport/html/index.html`):

<p align="center">
  <img src="../readme_media/images/jacoco-report.png" alt="Informe de Cobertura por Paquete en JaCoCo" width="800">
</p>

### Resumen Global (`app`)

| Métrica JaCoCo | Cubiertas | Perdidas | Total | Cobertura |
| :--- | :---: | :---: | :---: | :---: |
| **INSTRUCTIONS (Bytecode)** | 8.998 | 14.846 | 23.844 | **37,74 %** |
| **BRANCHES (Ramas lógicas)** | 560 | 829 | 1.389 | **40,32 %** |
| **LINES (Líneas ejecutables)** | 1.267 | 1.594 | 2.861 | **44,29 %** |
| **SONARQUBE COVERAGE** | — | — | 3,8k líneas | **35,4 %** |

### Cobertura en Paquetes Críticos de Lógica y Estado

La cobertura global incluye en su denominador el código declarativo de las pantallas Jetpack Compose (`ui.components`, `*Screen.kt`, `*Modal.kt`), que se validan visualmente. En los paquetes que concentran la **lógica de negocio, algoritmos, mappers y gestión de estado**, la cobertura alcanza niveles elevados:

| Paquete | Cobertura Instrucciones | Cobertura Ramas | Rol en la Arquitectura |
| :--- | :---: | :---: | :--- |
| **`com.pamn.gamematch.data.local.mapper`** | **100 %** | — | Conversión bidireccional `Game ↔ GameEntity`. |
| **`com.pamn.gamematch.ui.favorites`** | **98 %** | **86 %** | Gestión reactiva de favoritos con estados sellados. |
| **`com.pamn.gamematch.ui.settings`** | **85 %** | **87 %** | Control de tema oscuro e internacionalización. |
| **`com.pamn.gamematch.data.remote.mapper`** | **79 %** | **59 %** | Parseo de precios Steam, DTOs IGDB y cálculo de *flags*. |
| **`com.pamn.gamematch.data.model`** | **73 %** | — | Modelos de dominio (`Game`, `User`, `GameRoom`, `GameReview`). |
| **`com.pamn.gamematch.utils`** | **62 %** | **63 %** | Recomendador, ordenación, géneros, plataformas y validación. |
| **`com.pamn.gamematch.ui.auth`** | **59 %** | **33 %** | Autenticación, registro y validación de *onboarding*. |

---

## 3. Catálogo Completo de Pruebas Automatizadas (98 Unit Tests + 4 Instrumented Tests)

La suite de pruebas está estructurada en dos niveles siguiendo la pirámide de testing de Android:

### 3.1. Pruebas Unitarias JVM (`app/src/test/java/com/pamn/gamematch/`) — 98 Tests

| Paquete / Clase de Test | Nº Tests | Qué Verifica | Herramientas |
| :--- | :---: | :--- | :--- |
| **`ui/auth/AuthViewModelTest`** | 5 | Validación de email/campos vacíos, coincidencia/longitud de contraseña y login exitoso. | JUnit4, MockK, `MainDispatcherRule` |
| **`ui/auth/OnboardingViewModelTest`** | 5 | Selección/deselección de géneros, rango de año de nacimiento y guardado de preferencias. | JUnit4, MockK, `MainDispatcherRule` |
| **`ui/community/CommunityViewModelTest`** | 9 | Filtrado de usuarios/seguidos, búsqueda textual y ordenación por afinidad y géneros comunes. | JUnit4, MockK, `MainDispatcherRule` |
| **`ui/detail/GameDetailViewModelTest`** | 8 | Carga asíncrona de precios Steam (con *fallback*), media de reseñas y CRUD de comentarios. | JUnit4, MockK, `runTest` |
| **`ui/discover/DiscoverViewModelTest`** | 7 | Carga de catálogo, destacados/tendencias, filtros multi-género, precio máximo y favoritos. | JUnit4, MockK, `runTest` |
| **`ui/favorites/FavoritesViewModelTest`** | 7 | Transiciones `Loading → Success / Empty / Error`, eliminación y restauración de favoritos. | JUnit4, MockK, `runTest` |
| **`ui/profile/ProfileViewModelTest`** | 4 | Carga de perfil autenticado, validación de año de nacimiento y actualización de contraseña. | JUnit4, MockK, `MainDispatcherRule` |
| **`ui/settings/AppSettingsViewModelTest`** | 6 | Carga de ajustes desde Firestore, conmutación de tema oscuro y normalización de idioma. | JUnit4, MockK, `mockkStatic` |
| **`ui/swipe/SwipeViewModelTest`** | 5 | Carga de mazo recomendado, deslizamiento izquierda/derecha, historial y acción deshacer (*Undo*). | JUnit4, MockK, `MainDispatcherRule` |
| **`data/repository/GameRepositoryTest`** | 11 | Caché Room válida (<24h), *fallback* offline, sincronización IGDB y CRUD de likes/reseñas. | JUnit4, MockK, `runTest` |
| **`data/repository/SettingsRepositoryTest`** | 6 | Lectura y guardado de tema/idioma en Firestore y manejo de usuarios no autenticados. | JUnit4, MockK |
| **`GameRecommenderTest`** | 8 | Exclusión de favoritos, filtro `onlyReleased`, prioridad por géneros/precio y relleno `minDeckSize`. | JUnit4 |
| **`GameSorterTest`** | 7 | Ordenación por relevancia, precio asc/desc (*null-last*), valoración, votos y fechas ISO. | JUnit4 |
| **`SteamPriceMapperTest`** | 3 | Parseo de lotes de precios Steam en céntimos, juegos *Free-to-Play* y respuestas `data: []`. | JUnit4, Gson |
| **`GameMapperTest`** | 2 | Extracción del primer `steamAppId` válido y mapeo de `ratingCount` desde DTOs de IGDB. | JUnit4 |
| **`ComputeFlagsTest`** | 1 | Cálculo de banderas `isFeatured` e `isTrending` según nota, votos y ventana temporal. | JUnit4 |
| **`GameEntityMapperTest`** | 1 | Conversión ida y vuelta (*round-trip*) `Game → GameEntity → Game` preservando nulos y listas. | JUnit4 |
| **`GenreMatcherTest`** | 1 | Normalización de etiquetas IGDB en inglés/español hacia las 7 categorías canónicas. | JUnit4 |
| **`PlatformFamilyTest`** | 1 | Agrupación taxonómica de plataformas en `PC`, `PlayStation`, `Xbox` y `Nintendo`. | JUnit4 |
| **`PriceFilterTest`** | 1 | Lógica de umbral máximo de precio (`100.0` sin límite vs filtrado estricto con `price == null`). | JUnit4 |
| **`PriceFormatterTest`** | 1 | Formateo uniforme en euros (`"0,00 €"`, `"19,99 €"`) eliminando espacios Unicode `\u00A0`. | JUnit4 |
| **`ExampleUnitTest`** | 1 | Verificación base del entorno JUnit4. | JUnit4 |

### 3.2. Pruebas Instrumentadas Android (`app/src/androidTest/java/com/pamn/gamematch/`) — 4 Tests

Ejecutadas sobre motor SQLite real en memoria (`Room.inMemoryDatabaseBuilder`) mediante `./gradlew connectedDebugAndroidTest`:

| Clase de Test | Nº Tests | Qué Verifica |
| :--- | :---: | :--- |
| **`data/local/GameDaoTest`** | 3 | Inserción masiva con `upsertAll`, persistencia de `List<String>` mediante `PlatformsConverter`, reemplazo por clave primaria (`OnConflictStrategy.REPLACE`) y vaciado con `clear()`. |
| **`ExampleInstrumentedTest`** | 1 | Verificación del contexto de aplicación (`com.pamn.gamematch`). |

---

## 4. Estrategia de Mocking y Pruebas de Corrutinas (`MockK`, `runTest` y `MainDispatcherRule`)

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

## 5. Configuración de JaCoCo y SonarQube en Gradle

En [`app/build.gradle.kts`](../app/build.gradle.kts) se integran los plugins `jacoco` y `org.sonarqube` (`version "5.1.0.4882"`):
- La tarea `jacocoTestReport` depende de `testDebugUnitTest`, genera informes XML y HTML, y filtra clases autogeneradas por Android/Room (`R.class`, `BuildConfig.*`, `*_Impl*`, `ComposableSingletons*`).
- El bloque `sonar` enlaza directamente el informe XML de JaCoCo mediante `sonar.coverage.jacoco.xmlReportPaths`.

---

## 6. Ejecución Local de SonarQube con Docker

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

## 7. Tabla de Trazabilidad en el Código Fuente

| Elemento de Calidad / Testing | Fichero en el Repositorio |
| :--- | :--- |
| Configuración Gradle de JaCoCo y SonarQube | [`app/build.gradle.kts`](../app/build.gradle.kts) |
| Regla JUnit4 para corrutinas (`UnconfinedTestDispatcher`) | [`MainDispatcherRule.kt`](../app/src/test/java/com/pamn/gamematch/ui/MainDispatcherRule.kt) |
| Suite de tests unitarios JVM (22 clases, 98 tests) | [`app/src/test/java/com/pamn/gamematch/`](../app/src/test/java/com/pamn/gamematch/) |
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
