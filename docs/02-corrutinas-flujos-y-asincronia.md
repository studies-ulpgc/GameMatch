[← Volver al README Principal](../README.md)

# 02 — Corrutinas, Flujos Reactivos y Programación Asíncrona

## Tabla de Contenidos
1. [Modelo de Concurrencia y Seguridad en el Hilo Principal (*Main-Safety*)](#1-modelo-de-concurrencia-y-seguridad-en-el-hilo-principal-main-safety)
2. [Gestión de Ciclos de Vida con `viewModelScope` e Integración Híbrida](#2-gestión-de-ciclos-de-vida-con-viewmodelscope-e-integración-híbrida)
3. [Flujos Reactivos (`StateFlow`) y Actualizaciones Atómicas](#3-flujos-reactivos-stateflow-y-actualizaciones-atómicas)
4. [Canalización Asíncrona en `IgdbCatalogSyncService`](#4-canalización-asíncrona-en-igdbcatalogsyncservice)
5. [Pruebas Deterministas de Corrutinas (`MainDispatcherRule` y `UnconfinedTestDispatcher`)](#5-pruebas-deterministas-de-corrutinas-maindispatcherrule-y-unconfinedtestdispatcher)
6. [Tabla de Trazabilidad en el Código Fuente](#6-tabla-de-trazabilidad-en-el-código-fuente)

---

## 1. Modelo de Concurrencia y Seguridad en el Hilo Principal (*Main-Safety*)

En Android, bloquear el hilo principal (*Main / UI Thread*) durante más de unos pocos milisegundos provoca pérdida de fotogramas (*jank*) o errores *ANR (Application Not Responding)*. **GameMatch** resuelve todas las operaciones de entrada/salida (red REST, consultas a Cloud Firestore y persistencia local SQLite) mediante **concurrencia estructurada con Kotlin Coroutines**.

Siguiendo las recomendaciones oficiales de Android, los `ViewModel` lanzan sus corrutinas en `viewModelScope` (vinculado por defecto a `Dispatchers.Main.immediate`) delegando el cambio de contexto a las capas inferiores (*Main-Safety*):
- **Retrofit (`IgdbApiService`, `SteamApiService`, `TwitchAuthApiService`):** Las funciones `suspend` delegan automáticamente la I/O de red al pool de hilos interno de OkHttp.
- **Room (`GameDao`):** Las operaciones `suspend` (`getAll()`, `upsertAll()`, `count()`, `clear()`) se ejecutan automáticamente en el `Executor` de transacciones de Room fuera del hilo principal.
- **Firebase SDK (`kotlinx-coroutines-play-services`):** Las tareas asíncronas de Firestore y Auth se suspenden sin bloqueo mediante `.await()` o se resuelven mediante callbacks asíncronos gestionados por los hilos de trabajo del SDK de Google Play Services.

```mermaid
---
config:
  flowchart:
    curve: basis
    rankSpacing: 55
    nodeSpacing: 35
    diagramPadding: 15
---
flowchart TD
    subgraph MAIN ["HILO PRINCIPAL (Main / UI Thread)"]
        direction LR
        VM["ViewModel<br/>(viewModelScope.launch)"] -- "_uiState.update { ... }" --> State["StateFlow&lt;UiState&gt;<br/>(Thread-Safe)"]
        State -- "collectAsState()" --> Comp["Composable"]
    end

    subgraph BG ["HILOS DE FONDO (OkHttp / Room / Play Services)"]
        direction TB
        subgraph R1 [" "]
            direction LR
            Retro["Retrofit suspend funs"] --> OkHttp["OkHttp Dispatcher Pool<br/>(IGDB / Steam)"]
        end
        subgraph R2 [" "]
            direction LR
            Room["Room DAO suspend funs"] --> RoomExec["Room Query Executor<br/>(SQLite local)"]
        end
        subgraph R3 [" "]
            direction LR
            Fire["Firestore Tasks"] --> Task["Task.await() /<br/>Callbacks asíncronos"]
        end
    end

    MAIN <-- "Suspensión no bloqueante (Main-Safe)" --> BG

    style R1 fill:transparent,stroke:transparent
    style R2 fill:transparent,stroke:transparent
    style R3 fill:transparent,stroke:transparent
```

> **Garantía frente a fugas de memoria (*Memory Leaks*):** En todo el proyecto se evita el uso de `GlobalScope`. Toda corrutina lanzada desde la capa de presentación pertenece a `viewModelScope`, cancelándose automáticamente cuando el `ViewModel` es destruido (`onCleared()`).

---

## 2. Gestión de Ciclos de Vida con `viewModelScope` e Integración Híbrida

En los `ViewModel` de GameMatch conviven de forma coordinada **dos mecanismos asíncronos**:
1. **Corrutinas `suspend` en `viewModelScope.launch`:** Empleadas para operaciones de repositorio basadas en `Result<T>` (como la consulta de precios en Steam, la sincronización del catálogo IGDB o las operaciones de comunidad).
2. **Callbacks asíncronos desacoplados:** Empleados en operaciones orientadas a eventos de Firebase (`AuthRepository` y `GameRepository`), actualizando el `MutableStateFlow` únicamente cuando la operación remota confirma su resultado.

### Ejemplo 1: Consulta asíncrona de precios y carga de reseñas (`GameDetailViewModel.kt`)

En [`GameDetailViewModel.kt`](../app/src/main/java/com/pamn/gamematch/ui/detail/GameDetailViewModel.kt), al abrir la ficha de un juego con identificador de Steam (`steamAppId`), se activa el indicador de carga `isPriceLoading = true` y se lanza una corrutina que resuelve el precio en segundo plano sin bloquear el renderizado de la sinopsis ni las reseñas:

```kotlin
// app/src/main/java/com/pamn/gamematch/ui/detail/GameDetailViewModel.kt
fun loadSteamPrice(steamAppId: Int?, defaultPrice: Double?) {
    if (steamAppId != null) {
        _uiState.update { it.copy(isPriceLoading = true, price = null) }
        viewModelScope.launch {
            val result = gameRepository.getSteamPrice(steamAppId)
            result
            .onSuccess { price ->
                _uiState.update { it.copy(price = price ?: defaultPrice, isPriceLoading = false) }
            }
            .onFailure {
                _uiState.update { it.copy(price = defaultPrice, isPriceLoading = false) }
            }
        }
    } else {
        _uiState.update { it.copy(price = defaultPrice, isPriceLoading = false) }
    }
}
```

### Ejemplo 2: Composición de fuentes en `SwipeViewModel.kt` y `FavoritesViewModel.kt`

En [`SwipeViewModel.kt`](../app/src/main/java/com/pamn/gamematch/ui/swipe/SwipeViewModel.kt), `loadCatalog()` obtiene primero el catálogo completo de forma suspendida (`gameRepository.getGamesCatalog(pageSize = 500)`) y posteriormente cruza los resultados con los juegos ya marcados como favoritos y las preferencias del usuario para ejecutar el motor `recommendGames(...)`.

---

## 3. Flujos Reactivos (`StateFlow`) y Actualizaciones Atómicas

Cada `ViewModel` expone su estado mediante un único `StateFlow` inmutable (`val uiState: StateFlow<UiState> = _uiState.asStateFlow()`).

Para evitar condiciones de carrera (*race conditions*) cuando múltiples operaciones asíncronas finalizan simultáneamente (por ejemplo, al cargar en paralelo el catálogo, los favoritos, los usuarios seguidos y las salas en `CommunityViewModel.loadInitialData()`), todas las transiciones de estado utilizan el operador atómico **`.update { currentState -> ... }`** basado en *Compare-And-Set (CAS)*:

```kotlin
// app/src/main/java/com/pamn/gamematch/ui/community/CommunityViewModel.kt
fun toggleFollowUser(targetUserId: String) {
    val isFollowing = _uiState.value.followingUserIds.contains(targetUserId)
    _uiState.update { it.copy(isActionInProgress = true) }

    viewModelScope.launch {
        val result = if (isFollowing) {
            communityRepository.unfollowUser(targetUserId)
        } else {
            communityRepository.followUser(targetUserId)
        }
        result
        .onSuccess {
            val updated = if (isFollowing) {
                _uiState.value.followingUserIds - targetUserId
            } else {
                _uiState.value.followingUserIds + targetUserId
            }
            val msgRes = if (isFollowing) R.string.community_user_unfollow_success
                            else R.string.community_user_follow_success
            _uiState.update {
                it.copy(
                    followingUserIds = updated,
                    isActionInProgress = false,
                    successMessage = UiText.StringResource(msgRes)
                )
            }
            applyUserFilters()
            loadRooms()
        }
        .onFailure { error ->
            _uiState.update {
                it.copy(
                    isActionInProgress = false,
                    errorMessage = error.toCommunityUiText(R.string.community_follow_error)
                )
            }
        }
    }
}
```

En `FavoritesViewModel.kt`, el estado se modela además mediante una jerarquía sellada (`sealed interface FavoritesUiState` con `Loading`, `Empty`, `Success` y `Error`), garantizando que la interfaz nunca pueda encontrarse en estados contradictorios (como mostrar simultáneamente carga y error).

---

## 4. Canalización Asíncrona en `IgdbCatalogSyncService`

Uno de los procesos asíncronos más exigentes del sistema es la sincronización del catálogo desde **IGDB API v4** y **Steam Store API** hacia **Cloud Firestore** y **Room**, encapsulada en [`IgdbCatalogSyncService.kt`](../app/src/main/java/com/pamn/gamematch/data/repository/IgdbCatalogSyncService.kt).

El método `suspend fun syncCatalog(collectionName: String, limit: Int): Result<Int>` ejecuta una canalización en **tres etapas suspendidas**:

1. **Extracción dual en IGDB (`fetchIgdbDomainGames`):**
    - Ejecuta dos consultas Apicalypse (`queryA` para los juegos mejor valorados históricamente y `queryB` para lanzamientos destacados del último año), combinando y deduplicando resultados mediante `.distinctBy { it.id }.map { it.toDomain() }`.
    - Si `queryB` falla, captura la excepción de forma aislada para no abortar la sincronización completa con `queryA`.
2. **Enriquecimiento de precios por lotes con control de tasa (`fetchSteamPricesForGames`):**
    - Agrupa los juegos con `steamAppId` en bloques de **20 elementos (`chunked(20)`)** para minimizar el número de peticiones HTTP (`getAppDetailsBatch`).
    - Para aquellos títulos sin precio explícito en el lote (`parseSteamBatchWithoutPrice`), consulta individualmente si son *Free-to-Play* (`getAppDetailsBasic`) aplicando una pausa cooperativa no bloqueante **`delay(300)`** entre peticiones para evitar bloqueos por *rate limiting* (HTTP 429) de Steam.
3. **Persistencia transaccional dual (`persistSyncedGames`):**
    - Construye un `WriteBatch` en Firestore y suspende la corrutina hasta su confirmación con **`batch.commit().await()`** (de `kotlinx-coroutines-play-services`).
    - Persiste los mismos registros en la caché local SQLite mediante **`gameDao?.upsertAll(games.map { it.toEntity() })`**, devolviendo `Result.success(games.size)` si al menos uno de los dos almacenamientos tiene éxito.

```kotlin
// Fragmento de app/src/main/java/com/pamn/gamematch/data/repository/IgdbCatalogSyncService.kt
private suspend fun fetchSteamPricesForGames(games: List<Game>): Map<Int, Double> {
    val steamPrices = mutableMapOf<Int, Double>()
    games.filter { it.steamAppId != null }.chunked(20).forEach { batchGames ->
        try {
            val appIdsStr = batchGames.mapNotNull { it.steamAppId }.joinToString(",")
            val steamResponse = RetrofitClient.steamApiService.getAppDetailsBatch(appIds = appIdsStr)
            steamPrices.putAll(parseSteamBatchPrices(steamResponse))

            for (appId in parseSteamBatchWithoutPrice(steamResponse)) {
                try {
                    delay(300) // Pausa cooperativa no bloqueante para respetar rate-limit de Steam
                    val basicResponse = RetrofitClient.steamApiService.getAppDetailsBasic(appIds = appId.toString())
                    if (parseSteamIsFree(basicResponse[appId.toString()])) {
                        steamPrices[appId] = 0.0
                    }
                } catch (indivErr: Exception) {
                    Log.w("GameRepository", "Error consultando is_free individual para appId $appId: ${indivErr.localizedMessage}")
                }
            }
        } catch (e: Exception) {
            Log.w("GameRepository", "Error al consultar lote de precios a Steam: ${e.localizedMessage}")
        }
    }
    return steamPrices
}
```

---

## 5. Pruebas Deterministas de Corrutinas (`MainDispatcherRule` y `UnconfinedTestDispatcher`)

En los tests unitarios JVM no existe el bucle de mensajes de Android (`Looper.getMainLooper()`), por lo que invocar `viewModelScope.launch` sin configurar un *dispatcher* de pruebas provocaría una `IllegalStateException`.

Para resolverlo de forma limpia en los **9 tests de ViewModel**, se implementó [`MainDispatcherRule.kt`](../app/src/test/java/com/pamn/gamematch/ui/MainDispatcherRule.kt), una regla JUnit 4 que reemplaza `Dispatchers.Main` por un **`UnconfinedTestDispatcher()`** antes de cada test y lo restaura al finalizar:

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

Gracias a `UnconfinedTestDispatcher` combinado con `runTest` de `kotlinx-coroutines-test` y las respuestas suspendidas simuladas con `coEvery` de MockK, las corrutinas lanzadas dentro de los `ViewModel` se ejecutan de forma inmediata y determinista en el hilo de pruebas:

```kotlin
// Fragmento de app/src/test/java/com/pamn/gamematch/ui/detail/GameDetailViewModelTest.kt
@get:Rule
val mainDispatcherRule = MainDispatcherRule()

@Test
fun loadSteamPrice_success_usesSteamPriceOrFallsBackToDefault() = runTest {
    coEvery { gameRepository.getSteamPrice(100) } returns Result.success(14.50)
    viewModel.loadSteamPrice(steamAppId = 100, defaultPrice = 29.99)
    assertEquals(14.50, viewModel.uiState.value.price!!, 0.001)
}
```

---

## 6. Tabla de Trazabilidad en el Código Fuente

| Mecanismo / Concepto | Fichero en el Repositorio | Líneas Clave |
| :--- | :--- | :---: |
| Canalización `suspend`, `chunked(20)`, `delay(300)` y `batch.commit().await()` | [`IgdbCatalogSyncService.kt`](../app/src/main/java/com/pamn/gamematch/data/repository/IgdbCatalogSyncService.kt) | `21 – 140` |
| `viewModelScope.launch` y `StateFlow` en detalle y precios Steam | [`GameDetailViewModel.kt`](../app/src/main/java/com/pamn/gamematch/ui/detail/GameDetailViewModel.kt) | `38 – 56` |
| Actualizaciones atómicas `.update { ... }` y coordinación múltiple | [`CommunityViewModel.kt`](../app/src/main/java/com/pamn/gamematch/ui/community/CommunityViewModel.kt) | `124 – 155` |
| Modelado reactivo con `sealed interface FavoritesUiState` | [`FavoritesViewModel.kt`](../app/src/main/java/com/pamn/gamematch/ui/favorites/FavoritesViewModel.kt) | `14 – 20` |
| Composición de catálogo suspendido, favoritos y preferencias | [`SwipeViewModel.kt`](../app/src/main/java/com/pamn/gamematch/ui/swipe/SwipeViewModel.kt) | `30 – 75` |
| Regla JUnit 4 con `UnconfinedTestDispatcher` | [`MainDispatcherRule.kt`](../app/src/test/java/com/pamn/gamematch/ui/MainDispatcherRule.kt) | `10 – 23` |

---

## Documentación Relacionada

* [← Volver al README Principal](../README.md)
* [01 - Arquitectura MVVM y Navegación →](./01-arquitectura-mvvm-y-navegacion.md)
* [03 - Persistencia Room y APIs REST →](./03-persistencia-room-y-apis-rest.md)
* [04 - Patrones de Diseño y Algoritmos →](./04-patrones-de-diseno-y-algoritmos.md)
* [05 - Calidad, SonarQube y Testing →](./05-calidad-sonarqube-y-testing.md)
* [06 - DevOps, GitHub Actions y Despliegue →](./06-devops-github-actions-y-despliegue.md)
* [07 - Interfaz, Accesibilidad y Gestión de Errores →](./07-interfaz-accesibilidad-y-gestion-errores.md)
* [08 - Desarrollo Asistido por Agentes →](./08-desarrollo-asistido-por-agentes.md)
