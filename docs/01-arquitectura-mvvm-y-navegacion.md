[← Volver al README Principal](../README.md)

# 01 — Arquitectura MVVM, Inyección de Dependencias y Navegación

## Tabla de Contenidos
1. [Visión General y Principios de Diseño](#1-visión-general-y-principios-de-diseño)
2. [Separación en Capas de la Arquitectura](#2-separación-en-capas-de-la-arquitectura)
3. [Ciclo de Vida e Inyección Manual de Dependencias (`AppContainer`)](#3-ciclo-de-vida-e-inyección-manual-de-dependencias-appcontainer)
4. [Fábrica Centralizada de ViewModels (`AppViewModelProvider`)](#4-fábrica-centralizada-de-viewmodels-appviewmodelprovider)
5. [Sistema de Navegación Declarativa (`MainActivity` y `MainContainerScreen`)](#5-sistema-de-navegación-declarativa-mainactivity-y-maincontainerscreen)
6. [Flujo Unidireccional de Datos (UDF) con `StateFlow`](#6-flujo-unidireccional-de-datos-udf-con-stateflow)
7. [Tabla de Trazabilidad en el Código Fuente](#7-tabla-de-trazabilidad-en-el-código-fuente)

---

## 1. Visión General y Principios de Diseño

**GameMatch** implementa el patrón arquitectónico **MVVM (Model-View-ViewModel)** recomendado por Google para aplicaciones nativas Android con **Jetpack Compose**, combinado con un **Flujo Unidireccional de Datos (UDF — *Unidirectional Data Flow*)**.

El diseño de la arquitectura responde a tres objetivos clave de ingeniería del software:
1. **Desacoplamiento total entre UI y lógica de negocio:** Las pantallas Compose son componentes declarativos que únicamente observan estados inmutables (`UiState`) y notifican eventos de usuario a su `ViewModel`.
2. **Fuente Única de Verdad (*Single Source of Truth*):** Los repositorios abstraen el origen de los datos (caché local SQLite con Room, Cloud Firestore o APIs REST de IGDB/Steam), evitando que la capa de presentación conozca detalles de red o persistencia.
3. **Inyección de Dependencias Manual y Explícita:** En lugar de introducir complejidad oculta mediante generación de código (como Hilt o Dagger), se emplea el patrón *Service Locator / DI Container* explícito (`AppContainer`), facilitando la trazabilidad completa del grafo de dependencias y el *mocking* en pruebas unitarias.

```mermaid
---
config:
  flowchart:
    curve: basis
    rankSpacing: 65
    nodeSpacing: 35
    diagramPadding: 20
---
flowchart TD
    subgraph UI ["CAPA DE PRESENTACIÓN (UI)"]
        direction LR
        MainAct["MainActivity"] --> MainCont["MainContainerScreen"] --> Screens["Screens / Modals (Compose)"]
    end

    subgraph VM ["CAPA DE LÓGICA DE PRESENTACIÓN"]
        direction LR
        Factory["AppViewModelProvider (Factory)"] --> VMs["9 ViewModels (viewModelScope)"]
    end

    subgraph DATA ["CAPA DE DATOS Y DOMINIO (DATA)"]
        direction TB
        subgraph D_TOP [" "]
            direction LR
            Container["AppContainer"] --> Repos["Repositories<br/>(Auth, Game, Community, Settings)"]
        end
        subgraph D_SOURCES [" "]
            direction LR
            Room["Local: Room<br/>(AppDatabase / GameDao)"]
            Firebase["Cloud: Firebase Auth<br/>&amp; Cloud Firestore"]
            Retrofit["Remote: Retrofit<br/>(IGDB API v4, Twitch, Steam)"]
        end
        Repos <--> Room
        Repos <--> Firebase
        Repos <--> Retrofit
    end

    UI -- "Eventos de usuario" --> VM
    VM -- "collectAsStateWithLifecycle()<br/>(StateFlow&lt;UiState&gt;)" --> UI
    VM <-- "Llamadas suspend / Flow (IO)" --> DATA

    style D_TOP fill:transparent,stroke:transparent
    style D_SOURCES fill:transparent,stroke:transparent
```

---

## 2. Separación en Capas de la Arquitectura

El paquete base `com.pamn.gamematch` se organiza en módulos funcionales con responsabilidades bien delimitadas y manteniendo todos los archivos por debajo del umbral de **250 líneas** definido en las reglas de calidad de SonarQube:

| Capa | Paquete(s) | Componentes Principales | Responsabilidad Arquitectónica |
| :--- | :--- | :--- | :--- |
| **Entrada y Ciclo de Vida** | `com.pamn.gamematch` | `GameMatchApp.kt`, `MainActivity.kt` | Inicialización global del contenedor DI, gestión de sesión inicial, tema dinámico y barra de estado (*Edge-to-Edge*). |
| **Presentación (Vistas)** | `ui/auth/`, `ui/swipe/`, `ui/discover/`, `ui/community/`, `ui/favorites/`, `ui/profile/`, `ui/detail/`, `ui/components/` | Pantallas Compose, modales, tarjetas y componentes reutilizables | Renderizado declarativo de `UiState` y emisión de acciones hacia los `ViewModel`. |
| **Presentación (Estado)** | `ui/*/` y `ui/AppViewModelProvider.kt` | Los **9 ViewModels** y sus clases `UiState` | Orquestación de casos de uso, transformación de datos y exposición de `StateFlow<UiState>`. |
| **Utilidades y Dominio** | `utils/` y `data/model/` | `GameRecommender`, `GenreMatcher`, `GameSorter`, `PlatformFamily`, `LocaleManager`, modelos puros | Lógica algorítmica pura (recomendación, afinidad, ordenación, validación) sin dependencias de Android SDK. |
| **Repositorios** | `data/repository/` | `AuthRepository`, `GameRepository`, `CommunityRepository`, `SettingsRepository`, `IgdbCatalogSyncService` | Coordinación entre caché local, nube y APIs externas; exposición de operaciones `suspend`. |
| **Fuentes de Datos** | `data/local/` y `data/remote/` | `AppDatabase`, `GameDao`, `RetrofitClient`, `IgdbAuthInterceptor`, mappers y DTOs | Persistencia SQLite con Room, autenticación OAuth2 con Twitch y peticiones REST a IGDB y Steam. |

---

## 3. Ciclo de Vida e Inyección Manual de Dependencias (`AppContainer`)

La inicialización de dependencias arranca en [`GameMatchApp.kt`](../app/src/main/java/com/pamn/gamematch/GameMatchApp.kt), clase que extiende de `android.app.Application` (registrada en `AndroidManifest.xml`). Al crearse el proceso de la aplicación, se instancia la base de datos Room y se construye el contenedor global `AppContainerImpl`:

```kotlin
// app/src/main/java/com/pamn/gamematch/GameMatchApp.kt
class GameMatchApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        val database = AppDatabase.getInstance(this)
        container = AppContainerImpl(database)
    }
}
```

En [`AppContainer.kt`](../app/src/main/java/com/pamn/gamematch/data/container/AppContainer.kt) se define tanto el contrato (`interface AppContainer`) como su implementación concreta (`class AppContainerImpl`). Todas las instancias de Firebase y los cuatro repositorios principales se crean mediante **inicialización perezosa (`by lazy`)**, garantizando:
- **Ahorro de memoria en el arranque:** Ningún repositorio se instancia hasta que un `ViewModel` lo solicita por primera vez.
- **Instancia única (*Singleton* dentro del contenedor):** Todos los `ViewModel` que comparten un repositorio (por ejemplo, `GameRepository`) acceden exactamente a la misma instancia y caché en memoria.

```kotlin
// app/src/main/java/com/pamn/gamematch/data/container/AppContainer.kt
interface AppContainer {
    val authRepository: AuthRepository
    val communityRepository: CommunityRepository
    val gameRepository: GameRepository
    val settingsRepository: SettingsRepository
}

class AppContainerImpl(
    private val database: AppDatabase
    ) : AppContainer {
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

private val firebaseAuth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    override val authRepository: AuthRepository by lazy {
        AuthRepository(auth = firebaseAuth, db = firestore)
    }
    override val communityRepository: CommunityRepository by lazy {
        CommunityRepository(db = firestore, auth = firebaseAuth)
    }
    override val gameRepository: GameRepository by lazy {
        GameRepository(db = firestore, auth = firebaseAuth, gameDao = database.gameDao())
    }
    override val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(db = firestore, auth = firebaseAuth)
    }
}
```

---

## 4. Fábrica Centralizada de ViewModels (`AppViewModelProvider`)

Para inyectar los repositorios en los `ViewModel` respetando su ciclo de vida ante cambios de configuración (rotación de pantalla, cambio de tema o idioma), [`AppViewModelProvider.kt`](../app/src/main/java/com/pamn/gamematch/ui/AppViewModelProvider.kt) utiliza la API moderna `viewModelFactory` de AndroidX Lifecycle junto con la función de extensión `CreationExtras.gameMatchApplication()`.

De este modo, cualquier Composable puede obtener su instancia mediante `viewModel(factory = AppViewModelProvider.Factory)`:

| # | ViewModel | Paquete | Dependencias Inyectadas desde `AppContainer` | Responsabilidad Principal |
| :-: | :--- | :--- | :--- | :--- |
| **1** | **`AuthViewModel`** | `ui/auth/` | `authRepository` | Gestiona inicio de sesión, registro y validación de credenciales. |
| **2** | **`OnboardingViewModel`** | `ui/auth/` | `gameRepository` | Configura las preferencias iniciales (géneros/plataformas) del usuario nuevo. |
| **3** | **`SwipeViewModel`** | `ui/swipe/` | `gameRepository` | Administra la pila de tarjetas recomendadas y acciones de *like* / *dislike*. |
| **4** | **`DiscoverViewModel`** | `ui/discover/` | `gameRepository` | Controla el catálogo completo, búsqueda textual, filtros múltiples y ordenación. |
| **5** | **`GameDetailViewModel`** | `ui/detail/` | `gameRepository`, `authRepository` | Carga detalles extendidos, precios Steam y gestión de reseñas del juego. |
| **6** | **`CommunityViewModel`** | `ui/community/` | `communityRepository`, `gameRepository` | Gestiona salas de juego (crear, unirse, salir) y matches entre usuarios. |
| **7** | **`FavoritesViewModel`** | `ui/favorites/` | `gameRepository` | Sincroniza y filtra la lista personal de videojuegos favoritos. |
| **8** | **`ProfileViewModel`** | `ui/profile/` | `authRepository`, `gameRepository` | Gestiona la edición del perfil, selección de avatar y herramientas de desarrollo. |
| **9** | **`AppSettingsViewModel`** | `ui/settings/` | `settingsRepository` | Controla de forma global el modo claro/oscuro y el idioma (ES/EN). |

```kotlin
// Fragmento de app/src/main/java/com/pamn/gamematch/ui/AppViewModelProvider.kt
object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer {
            CommunityViewModel(
                communityRepository = gameMatchApplication().container.communityRepository,
                gameRepository = gameMatchApplication().container.gameRepository
            )
        }
        initializer {
            GameDetailViewModel(
                gameRepository = gameMatchApplication().container.gameRepository,
                authRepository = gameMatchApplication().container.authRepository
            )
        }
        // ... resto de los 9 ViewModels
    }
}

fun CreationExtras.gameMatchApplication(): GameMatchApp =
(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as GameMatchApp)
```

---

## 5. Sistema de Navegación Declarativa (`MainActivity` y `MainContainerScreen`)

A diferencia de enfoques basados en cadenas de rutas complejas, GameMatch implementa una **navegación declarativa en dos niveles** gobernada por estado persistente (`rememberSaveable`), lo que elimina errores de rutas mal escritas en tiempo de ejecución y conserva la pantalla/pestaña activa ante recomposiciones o cambios de configuración.

### Nivel 1: Enrutamiento de Sesión en `MainActivity.kt`

En [`MainActivity.kt`](../app/src/main/java/com/pamn/gamematch/MainActivity.kt) (que hereda de `AppCompatActivity` para soportar `AppCompatDelegate.setApplicationLocales` en el cambio de idioma), se evalúa el estado de autenticación en el arranque:
- Si `authRepository.currentUser != null`, el destino inicial (`startScreen`) es directamente `"main"`.
- En caso contrario, se presenta el flujo de autenticación (`"login"` → `"signup"` → `"onboarding"` → `"main"`).
- Además, `MainActivity` eleva (*State Hoisting*) el estado global de `AppSettingsViewModel` (`isDarkMode` y `language`) hacia `GameMatchTheme` y sincroniza los iconos de la barra de estado del sistema operativo mediante `enableEdgeToEdge`.

```mermaid
flowchart TD
    Start["Arranque: MainActivity<br/>authRepository.currentUser != null?"]
    Login["'login'<br/>(LoginScreen)"]
    Signup["'signup'<br/>(SignUpScreen)"]
    Onboarding["'onboarding'<br/>(OnboardingScreen)"]
    Main["'main' --> MainContainerScreen<br/>(Scaffold + NavigationBar con 5 Tabs)"]

    Start -- "NO" --> Login
    Start -- "SÍ" --> Main
    Login -- "Registrarse" --> Signup
    Login -- "Login OK" --> Main
    Signup -- "Registro OK" --> Onboarding
    Onboarding -- "Completado" --> Main
```

---

### Nivel 2: Navegación Principal por Pestañas en `MainContainerScreen.kt`

Una vez dentro de `"main"`, [`MainContainerScreen.kt`](../app/src/main/java/com/pamn/gamematch/ui/MainContainerScreen.kt) estructura la interfaz mediante un `Scaffold` de Material 3 con una barra de navegación inferior (`NavigationBar`) indexada por `selectedTab` (`rememberSaveable { mutableIntStateOf(0) }`):

| Índice (`selectedTab`) | Destino Composable | Icono Material | Recurso Localizado (`R.string`) | Función en el Recorrido |
| :---: | :--- | :--- | :--- | :--- |
| **`0`** | **`SwipeScreen`** | `Icons.Default.PlayArrow` | `R.string.nav_swipe` | Pantalla principal de descubrimiento rápido por tarjetas deslizables. |
| **`1`** | **`DiscoverScreen`** | `Icons.Default.Search` | `R.string.nav_discover` | Exploración completa del catálogo con búsqueda, filtros y ordenación. |
| **`2`** | **`CommunityScreen`** | `Icons.Default.Groups` | `R.string.nav_community` | Gestión de salas de juego y búsqueda de usuarios con gustos afines. |
| **`3`** | **`FavoritesScreen`** | `Icons.Default.Favorite` | `R.string.nav_favorites` | Biblioteca personal de juegos marcados como favoritos. |
| **`4`** | **`ProfileScreen`** | `Icons.Default.Person` | `R.string.nav_profile` | Edición de perfil, avatar, tema claro/oscuro, idioma y cierre de sesión. |

> **Detalle de interacción cruzada:** Desde `SwipeScreen` (pestaña `0`), si el usuario aún no ha configurado sus preferencias o desea ajustarlas, la callback `onNavigateToProfile = { selectedTab = 4 }` redirige directamente a la pestaña de **Perfil**.

---

## 6. Flujo Unidireccional de Datos (UDF) con `StateFlow`

Todos los `ViewModel` de GameMatch siguen estrictamente el patrón de encapsulación de estado reactivo:
- **Estado interno mutable privado:** `_uiState = MutableStateFlow(...)`, modificable exclusivamente desde el propio `ViewModel` mediante actualizaciones atómicas `.update { currentState -> currentState.copy(...) }`.
- **Estado público de solo lectura:** `val uiState: StateFlow<UiState> = _uiState.asStateFlow()`, consumido por la interfaz Compose.
- **Eventos ascendentes mediante funciones tipadas:** Las vistas invocan métodos explícitos del `ViewModel` (por ejemplo, `onSearchQueryChanged(query)`, `onToggleFavorite(game)`), manteniendo firmas limpias y fáciles de probar en JUnit.

```kotlin
// Patrón estándar aplicado en los 9 ViewModels de GameMatch
private val _uiState = MutableStateFlow(DiscoverUiState())
val uiState: StateFlow<DiscoverUiState> = _uiState.asStateFlow()

fun onSearchQueryChanged(query: String) {
    _uiState.update { it.copy(searchQuery = query) }
}
```

---

## 7. Tabla de Trazabilidad en el Código Fuente

| Elemento Arquitectónico | Fichero en el Repositorio | Líneas Clave |
| :--- | :--- | :---: |
| Inicialización `Application` y `AppContainer` | [`GameMatchApp.kt`](../app/src/main/java/com/pamn/gamematch/GameMatchApp.kt) | `8 – 18` |
| Interfaz `AppContainer` e implementación `AppContainerImpl` | [`AppContainer.kt`](../app/src/main/java/com/pamn/gamematch/data/container/AppContainer.kt) | `11 – 37` |
| Fábrica de los 9 ViewModels (`AppViewModelProvider.Factory`) | [`AppViewModelProvider.kt`](../app/src/main/java/com/pamn/gamematch/ui/AppViewModelProvider.kt) | `17 – 72` |
| Enrutamiento de sesión, tema global y Edge-to-Edge | [`MainActivity.kt`](../app/src/main/java/com/pamn/gamematch/MainActivity.kt) | `17 – 79` |
| `Scaffold`, `NavigationBar` y conmutación de las 5 pestañas | [`MainContainerScreen.kt`](../app/src/main/java/com/pamn/gamematch/ui/MainContainerScreen.kt) | `19 – 108` |

---

## Documentación Relacionada

* [← Volver al README Principal](../README.md)
* [02 - Corrutinas, Flujos y Asincronía →](./02-corrutinas-flujos-y-asincronia.md)
* [03 - Persistencia Room y APIs REST →](./03-persistencia-room-y-apis-rest.md)
* [04 - Patrones de Diseño y Algoritmos →](./04-patrones-de-diseno-y-algoritmos.md)
* [05 - Calidad, SonarQube y Testing →](./05-calidad-sonarqube-y-testing.md)
* [06 - DevOps, GitHub Actions y Despliegue →](./06-devops-github-actions-y-despliegue.md)
* [07 - Interfaz, Accesibilidad y Gestión de Errores →](./07-interfaz-accesibilidad-y-gestion-errores.md)
* [08 - Desarrollo Asistido por Agentes →](./08-desarrollo-asistido-por-agentes.md)
