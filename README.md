<div align="center">

<img src="readme_media/assets/ulpgc.png" alt="Escudo ULPGC" width="180" />

### UNIVERSIDAD DE LAS PALMAS DE GRAN CANARIA
**Grado en Ingeniería Informática — Asignatura: Programación de Aplicaciones Móviles Nativas (PAMN)**  
*Curso Académico 2026/2027*

---

<h1>GameMatch</h1>

<p>
  <strong>Aplicación móvil nativa Android para el descubrimiento personalizado de videojuegos, gestión de favoritos con soporte offline y conexión entre jugadores por afinidad.</strong>
</p>

<p>
  Desarrollado por:
  <a href="https://github.com/studies-ulpgc"><strong>Dácil Santana Ortega</strong></a> y
  <a href="https://github.com/Naiara262005"><strong>Naiara Díaz Hernández</strong></a>
</p>

![Kotlin](https://img.shields.io/badge/Kotlin-2.0+-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-Material3-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)
![Android SDK](https://img.shields.io/badge/Android_SDK-Min_24_%7C_Target_37-3DDC84?style=flat-square&logo=android&logoColor=white)
![Room](https://img.shields.io/badge/Room-SQLite_Offline-00897B?style=flat-square&logo=sqlite&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase-Auth_%26_Firestore-FFCA28?style=flat-square&logo=firebase&logoColor=white)
![GitHub Actions](https://img.shields.io/badge/CI-GitHub_Actions-2088FF?style=flat-square&logo=githubactions&logoColor=white)
![SonarQube](https://img.shields.io/badge/SonarQube-Docker_Quality_Gate-CB3032?style=flat-square&logo=sonarqube&logoColor=white)
![Estado](https://img.shields.io/badge/Estado-Completado_100%25-brightgreen?style=flat-square)

---

</div>

## Índice de Contenidos

1. [Resumen y Objetivos del Proyecto](#1-resumen-y-objetivos-del-proyecto)
2. [Demostraciones en Vídeo y Recorrido Funcional](#2-demostraciones-en-vídeo-y-recorrido-funcional)
    - [2.1. Registro (Sign Up) y Onboarding Inicial](#21-registro-sign-up-y-onboarding-inicial)
    - [2.2. Inicio de Sesión (Login) y Gestión de Errores](#22-inicio-de-sesión-login-y-gestión-de-errores)
    - [2.3. Catálogo (Discover), Filtros y Ficha de Detalle](#23-catálogo-discover-filtros-y-ficha-de-detalle)
    - [2.4. Descubrimiento Interactivo (Swipe) y Recomendaciones](#24-descubrimiento-interactivo-swipe-y-recomendaciones)
    - [2.5. Favoritos y Persistencia Offline con Room](#25-favoritos-y-persistencia-offline-con-room)
    - [2.6. Comunidad: Salas de Juego y Matches entre Jugadores](#26-comunidad-salas-de-juego-y-matches-entre-jugadores)
    - [2.7. Perfil, Tema Dinámico (Claro/Oscuro) e Internacionalización (ES/EN)](#27-perfil-tema-dinámico-clarooscuro-e-internacionalización-esen)
3. [Requisitos, Configuración y Ejecución](#3-requisitos-configuración-y-ejecución)
4. [Arquitectura y Estructura del Repositorio](#4-arquitectura-y-estructura-del-repositorio)
5. [Batería de Pruebas y Cobertura (JUnit 4, MockK y JaCoCo)](#5-batería-de-pruebas-y-cobertura-junit-4-mockk-y-jacoco)
6. [Documentación Técnica Detallada](#6-documentación-técnica-detallada)
7. [Servicios Externos, Librerías, IA y Autoras](#7-servicios-externos-librerías-ia-y-autoras)

---

## 1. Resumen y Objetivos del Proyecto

**GameMatch** es una aplicación móvil nativa desarrollada en **Kotlin** con **Jetpack Compose** para Android, diseñada siguiendo la arquitectura **MVVM (Model-View-ViewModel)** y el flujo unidireccional de datos (**UDF**).

El proyecto resuelve la fragmentación a la hora de descubrir videojuegos multiplataforma y encontrar compañeros de partida con gustos afines, integrando fuentes de datos externas en tiempo real (**IGDB API v4** y **Steam Store API**) con servicios en la nube (**Firebase Authentication** y **Cloud Firestore**) y persistencia local (**Room**) para garantizar funcionamiento sin conexión.

| Objetivo Técnico / Funcional | Implementación en GameMatch |
| :--- | :--- |
| **Catálogo y Metadatos Reales** | Sincronización mediante Retrofit + OkHttp con autenticación OAuth2 automática (`TwitchAuthApiService` + `IgdbAuthInterceptor`) y enriquecimiento de precios desde Steam. |
| **Descubrimiento Personalizado** | Exploración avanzada con búsqueda, filtros combinados (género, familia de plataformas, precio, valoración), ordenación y motor de recomendación (`GameRecommender`) en vista tipo *Swipe*. |
| **Persistencia Híbrida (Cloud + Offline)** | Sincronización de perfiles, reseñas, favoritos y salas en Cloud Firestore, respaldada por caché local SQLite mediante **Room** (`AppDatabase`, `GameDao`). |
| **Comunidad y Afinidad** | Creación y gestión de salas de juego (`GameRoom`) en tiempo real y cálculo de compatibilidad entre jugadores (`GenreMatcher`) según sus géneros favoritos. |
| **Experiencia de Usuario e I18n** | Interfaz Material 3 adaptable con soporte nativo para **Modo Claro / Oscuro** y cambio de idioma en tiempo real (**Español / Inglés**) mediante `LocaleManager`. |
| **Calidad de Software y CI/CD** | Suite automatizada de pruebas unitarias e instrumentadas, cobertura medida con **JaCoCo**, análisis estático en **SonarQube** (0 archivos > 250 líneas) y pipeline en GitHub Actions, con integración con Fastlane y Jenkins. |

---

## 2. Demostraciones en Vídeo y Recorrido Funcional

A continuación se presentan las demostraciones grabadas de cada módulo funcional de la aplicación.

> [!NOTE]
> **Nota sobre formato y respaldo para defensa:** Todos los vídeos están grabados sin pista de audio directamente desde el emulador Android. Cada módulo incluye el reproductor embebido de GitHub y un desplegable de respaldo con **GIF animado** (`readme_media/shorts/`) y enlace directo al **archivo `.mp4` local** (`readme_media/demos/`) para garantizar su visualización incluso sin conexión a Internet.

---

### 2.1. Registro (Sign Up) y Onboarding Inicial

Flujo completo de alta de un nuevo usuario y configuración inicial de sus preferencias de juego.

<details>
<summary> Ver GIF de respaldo y descarga MP4 (Sign Up & Onboarding)</summary>
<br>
<p align="center">
  <img src="readme_media/shorts/01_signup_onboarding.gif" alt="Demo Registro y Onboarding" width="280" />
</p>
<p align="center">
  <a href="./readme_media/demos/01_signup_onboarding.mp4"> Abrir vídeo MP4 original (01_signup_onboarding.mp4)</a>
</p>
</details>

**Funcionalidades mostradas:**
- **Validación reactiva de formularios (`ValidationUtils.kt`):** Comprobación en tiempo real de formato de correo electrónico, longitud de contraseña y coincidencia de confirmación.
- **Registro en Firebase Auth y Firestore (`AuthRepository.kt`):** Creación de credenciales y generación automática del documento de perfil del usuario.
- **Asistente de Onboarding (`OnboardingScreen.kt` / `OnboardingViewModel.kt`):** Selección inicial de géneros favoritos y plataformas habituales para alimentar el motor de recomendaciones.

---

### 2.2. Inicio de Sesión (Login) y Gestión de Errores

Demostración de autenticación de usuarios registrados y tratamiento controlado de errores de entrada o credenciales inválidas.

<details>
<summary> Ver GIF de respaldo y descarga MP4 (Login y Control de Errores)</summary>
<br>
<p align="center">
  <img src="readme_media/shorts/02_login_error_handling.gif" alt="Demo Login y Errores" width="280" />
</p>
<p align="center">
  <a href="./readme_media/demos/02_login_error_handling.mp4"> Abrir vídeo MP4 original (02_login_error_handling.mp4)</a>
</p>
</details>

**Funcionalidades mostradas:**
- **Caso límite / Error controlado:** Intento de acceso con credenciales erróneas y visualización de mensajes de error traducidos mediante `UiText.kt` sin bloquear la interfaz.
- **Persistencia de sesión:** Acceso directo al contenedor principal (`MainContainerScreen.kt`) tras validar la identidad con Firebase Authentication.

---

### 2.3. Catálogo (Discover), Filtros y Ficha de Detalle

Exploración del catálogo sincronizado desde IGDB, aplicación combinada de filtros y consulta de la ficha detallada de un título.

<details>
<summary> Ver GIF de respaldo y descarga MP4 (Discover y Detalle de Juego)</summary>
<br>
<p align="center">
  <img src="readme_media/shorts/03_discover_detail.gif" alt="Demo Discover y Detalle" width="280" />
</p>
<p align="center">
  <a href="./readme_media/demos/03_discover_detail.mp4"> Abrir vídeo MP4 original (03_discover_detail.mp4)</a>
</p>
</details>

**Funcionalidades mostradas:**
- **Búsqueda y filtrado multicriterio (`DiscoverFilters.kt` / `PlatformFamily.kt`):** Filtrado instantáneo por texto, género, familia de plataformas (PC, PlayStation, Xbox, Nintendo), rango de precio y puntuación mínima.
- **Ordenación dinámica (`GameSorter.kt`):** Reordenación por relevancia, valoración, fecha de lanzamiento o precio.
- **Modal de detalle y reseñas (`GameDetailModal.kt` / `GameDetailViewModel.kt`):** Visualización de sinopsis, carátula cargada con Coil, precio obtenido desde Steam (`SteamPriceMapper.kt`) y sistema de publicación y lectura de reseñas (`GameReview`).

---

### 2.4. Descubrimiento Interactivo (Swipe) y Recomendaciones

Interfaz basada en tarjetas deslizables que prioriza videojuegos según el perfil del jugador.

<details>
<summary> Ver GIF de respaldo y descarga MP4 (Modo Swipe)</summary>
<br>
<p align="center">
  <img src="readme_media/shorts/04_swipe_recommendations.gif" alt="Demo Swipe" width="280" />
</p>
<p align="center">
  <a href="./readme_media/demos/04_swipe_recommendations.mp4"> Abrir vídeo MP4 original (04_swipe_recommendations.mp4)</a>
</p>
</details>

**Funcionalidades mostradas:**
- **Algoritmo de recomendación (`GameRecommender.kt`):** Cálculo de afinidad entre los géneros/plataformas del usuario y los títulos no explorados.
- **Interacción fluida (`SwipeScreen.kt` / `GameCard.kt`):** Descarte o guardado directo en favoritos mediante gestos táctiles o botones de acción (`SwipeActionButtons.kt`).

---

### 2.5. Favoritos y Persistencia Offline con Room

Gestión de la biblioteca personal de favoritos y demostración de resiliencia sin conexión a Internet.

<details>
<summary> Ver GIF de respaldo y descarga MP4 (Favoritos y Caché Offline)</summary>
<br>
<p align="center">
  <img src="readme_media/shorts/05_favorites_offline.gif" alt="Demo Favoritos y Offline" width="280" />
</p>
<p align="center">
  <a href="./readme_media/demos/05_favorites_offline.mp4"> Abrir vídeo MP4 original (05_favorites_offline.mp4)</a>
</p>
</details>

**Funcionalidades mostradas:**
- **Sincronización con Cloud Firestore (`FavoritesViewModel.kt`):** Adición y eliminación instantánea de juegos favoritos asociados al usuario autenticado.
- **Caché local SQLite (`AppDatabase.kt` / `GameDao.kt`):** Recuperación del catálogo almacenado localmente cuando el dispositivo pierde conectividad de red.

---

### 2.6. Comunidad: Salas de Juego y Matches entre Jugadores

Módulo social para organizar partidas en grupo y descubrir usuarios con intereses similares.

<details>
<summary> Ver GIF de respaldo y descarga MP4 (Comunidad: Salas y Matches)</summary>
<br>
<p align="center">
  <img src="readme_media/shorts/06_community_rooms_matches.gif" alt="Demo Comunidad" width="280" />
</p>
<p align="center">
  <a href="./readme_media/demos/06_community_rooms_matches.mp4"> Abrir vídeo MP4 original (06_community_rooms_matches.mp4)</a>
</p>
</details>

**Funcionalidades mostradas:**
- **Gestión de salas (`RoomFormModal.kt` / `CommunityRoomActions.kt`):** Creación de salas con límite de plazas, plataforma y juego asociado; unión, salida y consulta de participantes (`RoomMembersModal.kt`).
- **Matches por afinidad (`UserMatchCard.kt` / `GenreMatcher.kt`):** Listado de jugadores ordenados por porcentaje de géneros en común.

---

### 2.7. Perfil, Tema Dinámico (Claro/Oscuro) e Internacionalización (ES/EN)

Personalización de la cuenta de usuario, cambio de apariencia visual y soporte bilingüe en tiempo real.

<details>
<summary> Ver GIF de respaldo y descarga MP4 (Perfil, Tema e Idioma)</summary>
<br>
<p align="center">
  <img src="readme_media/shorts/07_profile_theme_language.gif" alt="Demo Perfil, Tema e Idioma" width="280" />
</p>
<p align="center">
  <a href="./readme_media/demos/07_profile_theme_language.mp4"> Abrir vídeo MP4 original (07_profile_theme_language.mp4)</a>
</p>
</details>

**Funcionalidades mostradas:**
- **Edición de perfil (`ProfileEditSection.kt` / `ProfileAvatarSelector.kt`):** Actualización de nombre de usuario, avatar y preferencias de géneros/plataformas.
- **Conmutación de Tema (`Theme.kt` / `AppSettingsViewModel.kt`):** Cambio inmediato entre **Modo Claro** y **Modo Oscuro** Material 3 persistido en Firestore.
- **Cambio de Idioma (`LocaleManager.kt` / `values-en/strings.xml`):** Traducción completa de la interfaz entre **Español** e **Inglés** sin reiniciar la aplicación.

---

## 3. Requisitos, Configuración y Ejecución

### 3.1. Requisitos del Entorno

| Herramienta / SDK | Versión | Observaciones |
| :--- | :--- | :--- |
| **Android Studio** | Ladybug 2024.2+ | Soporte para Android Gradle Plugin (AGP) 9.4.1 y Compose Preview |
| **Java Development Kit (JDK)** | JDK 17 (Eclipse Temurin) | Requerido para ejecutar Gradle; `compileOptions` configurado a `Java 11` |
| **Android SDK (`compileSdk` / `targetSdk`)** | API 37 | `minSdk = 24` (compatible desde Android 7.0 Nougat) |
| **Gradle Wrapper** | Incluido (`./gradlew`) | No requiere instalación global previa de Gradle |
| **Docker** *(opcional)* | 24.0+ | Necesario únicamente si se desea levantar el servidor local de SonarQube |

---

### 3.2. Configuración de Credenciales y Servicios

Para compilar y ejecutar la aplicación conectada a los servicios reales de IGDB y Firebase:

1. **Clonar el repositorio:**

Puedes descargar el zip del repositorio en [GameMatch](https://github.com/studies-ulpgc/GameMatch.git) o clonarlo con:

```bash
git clone https://github.com/studies-ulpgc/GameMatch.git
cd GameMatch
```

2. **Configurar las credenciales de Twitch / IGDB API:**
   Crea una copia de [`local.properties.example`](./local.properties.example) llamada `local.properties` en la raíz del proyecto y completa tus claves obtenidas desde la [Consola de Desarrolladores de Twitch](https://dev.twitch.tv/console/apps):

```properties
sdk.dir=/ruta/a/tu/Android/Sdk
IGDB_CLIENT_ID=tu_igdb_client_id
IGDB_CLIENT_SECRET=tu_igdb_client_secret
```

> **Nota:** En `buildTypes.debug`, el catálogo de Firestore apunta automáticamente a la colección de pruebas `games_test` (`BuildConfig.GAMES_COLLECTION`), mientras que en `release` apunta a `games`.

3. **Configurar Firebase (`google-services.json`):**
    - Accede a [Firebase Console](https://console.firebase.google.com/) y crea/selecciona el proyecto con **Authentication** (proveedor Email/Contraseña habilitado) y **Cloud Firestore** activos.
    - Descarga el archivo `google-services.json` y colócalo en `app/google-services.json`.

> [!CAUTION]
> **Seguridad de Credenciales:** Tanto `local.properties` como `app/google-services.json` están excluidos en [`.gitignore`](./.gitignore). **Nunca subas claves privadas o tokens al repositorio.**

---

### 3.3. Comandos de Compilación, Pruebas y Análisis

```bash
# 1. Compilar el APK de depuración (genera app/build/outputs/apk/debug/app-debug.apk)
./gradlew assembleDebug

# 2. Ejecutar la suite completa de tests unitarios (JUnit 4 + MockK), en total son 103 tests
./gradlew testDebugUnitTest

# 3. Ejecutar tests instrumentados de Room (requiere emulador o dispositivo conectado)
./gradlew connectedDebugAndroidTest

# 4. Generar informe de cobertura de código con JaCoCo
#    Salida HTML: "GameMatch\app\build\reports\jacoco\jacocoTestReport\html\index.html"
./gradlew testDebugUnitTest jacocoTestReport

# 5. Ejecutar análisis estático completo en SonarQube local (http://localhost:9000)
.\gradlew.bat sonar --no-daemon --no-configuration-cache "-Dsonar.login=<TU_TOKEN_SONAR>"
```

---

## 4. Arquitectura y Estructura del Repositorio

GameMatch implementa **MVVM (Model-View-ViewModel)** con separación estricta en tres capas (**UI**, **Domain/Model**, **Data**) e inyección de dependencias manual mediante [`AppContainer.kt`](./app/src/main/java/com/pamn/gamematch/data/container/AppContainer.kt) y [`AppViewModelProvider.kt`](./app/src/main/java/com/pamn/gamematch/ui/AppViewModelProvider.kt).

```mermaid
---
config:
  flowchart:
    curve: basis
    rankSpacing: 160
    nodeSpacing: 50
---
flowchart LR
   UI["UI (Jetpack Compose)"] -->|"Eventos de<br/>usuario"| VM["ViewModel<br/>(StateFlow&lt;UiState&gt;)"]
   VM -->|"collectAsState<br/>WithLifecycle()"| UI
   VM --> REPO["Repository<br/>(Fuente Única de Verdad)"]
   REPO <--> ROOM["Room<br/>(AppDatabase / GameDao)"]
   REPO <--> FIRE["Cloud Firestore &amp;<br/>Firebase Auth"]
   REPO <--> RETRO["Retrofit<br/>(IGDB, Twitch, Steam)"]
```

### Árbol Completo de Archivos del Proyecto

<pre><b>GameMatch/</b>
├── <a href="./.github/workflows/android-ci.yml">.github/workflows/android-ci.yml</a>               # Pipeline CI/CD (Tests, JaCoCo, Lint y APK)
├── <a href="./docs/">docs/</a>                                          # Documentación técnica detallada por bloques
├── <a href="./fastlane/">fastlane/</a>                             # Automatización móvil (Appfile y Fastfile: lanes test, sonar, build_demo)
├── <a href="./Jenkinsfile">Jenkinsfile</a>                           # Pipeline declarativo multi-etapa para Jenkins (tests, SonarQube y APK)
├── <a href="./readme_media/">readme_media/</a>                                  # Recursos multimedia (escudo ULPGC, vídeos y GIFs)
├── <a href="./build.gradle.kts">build.gradle.kts</a>                               # Configuración raíz de Gradle y plugin SonarQube
├── <a href="./local.properties.example">local.properties.example</a>                       # Plantilla de configuración de claves API
├── <a href="./sonar-project.properties">sonar-project.properties</a>                       # Configuración de análisis estático SonarQube
└── <a href="./app/">app/</a>
    ├── <a href="./app/build.gradle.kts">build.gradle.kts</a>                           # Dependencias, BuildConfig, JaCoCo y Sonar
    └── <a href="./app/src/">src/</a>
        ├── <a href="./app/src/main/java/com/pamn/gamematch/">main/java/com/pamn/gamematch/</a>
        │   ├── <a href="./app/src/main/java/com/pamn/gamematch/GameMatchApp.kt">GameMatchApp.kt</a>                    # Clase Application e inicialización de AppContainer
        │   ├── <a href="./app/src/main/java/com/pamn/gamematch/MainActivity.kt">MainActivity.kt</a>                    # Actividad principal y configuración de tema/idioma
        │   ├── <a href="./app/src/main/java/com/pamn/gamematch/data/">data/</a>
        │   │   ├── <a href="./app/src/main/java/com/pamn/gamematch/data/container/AppContainer.kt">container/AppContainer.kt</a>      # Contenedor de inyección de dependencias manual
        │   │   ├── <a href="./app/src/main/java/com/pamn/gamematch/data/local/">local/</a>                         # Persistencia local con Room (SQLite)
        │   │   │   ├── <a href="./app/src/main/java/com/pamn/gamematch/data/local/AppDatabase.kt">AppDatabase.kt</a>             # Singleton RoomDatabase (v1)
        │   │   │   ├── <a href="./app/src/main/java/com/pamn/gamematch/data/local/GameDao.kt">GameDao.kt</a>                 # Operaciones DAO suspend (getAll, upsertAll, count, clear)
        │   │   │   ├── <a href="./app/src/main/java/com/pamn/gamematch/data/local/GameEntity.kt">GameEntity.kt</a>              # Entidad de tabla "games"
        │   │   │   ├── <a href="./app/src/main/java/com/pamn/gamematch/data/local/PlatformsConverter.kt">PlatformsConverter.kt</a>      # TypeConverter List&lt;String&gt; ↔ JSON
        │   │   │   └── <a href="./app/src/main/java/com/pamn/gamematch/data/local/mapper/GameEntityMapper.kt">mapper/GameEntityMapper.kt</a>
        │   │   ├── <a href="./app/src/main/java/com/pamn/gamematch/data/model/">model/</a>                         # Modelos de dominio puros (Game, GameReview, GameRoom, User, UserProfile)
        │   │   ├── <a href="./app/src/main/java/com/pamn/gamematch/data/remote/">remote/</a>                        # Capa de red REST (Retrofit + OkHttp)
        │   │   │   ├── <a href="./app/src/main/java/com/pamn/gamematch/data/remote/RetrofitClient.kt">RetrofitClient.kt</a>          # Clientes IGDB, Steam y Twitch Auth
        │   │   │   ├── <a href="./app/src/main/java/com/pamn/gamematch/data/remote/api/">api/</a>                           # Interfaces IgdbApiService, SteamApiService, TwitchAuthApiService
        │   │   │   ├── <a href="./app/src/main/java/com/pamn/gamematch/data/remote/auth/">auth/</a>                      # IgdbAuthInterceptor (retry 401) e IgdbTokenProvider (OAuth2)
        │   │   │   ├── <a href="./app/src/main/java/com/pamn/gamematch/data/remote/dto/igdb/IgdbDtos.kt">dto/igdb/IgdbDtos.kt</a>       # DTOs de respuesta de IGDB v4
        │   │   │   └── <a href="./app/src/main/java/com/pamn/gamematch/data/remote/mapper/">mapper/</a>                    # ComputeFlags, GameMapper y SteamPriceMapper
        │   │   └── <a href="./app/src/main/java/com/pamn/gamematch/data/repository/">repository/</a>                    # Repositorios (Auth, Community, Game, Settings, FirestoreGameParser, IgdbCatalogSyncService)
        │   ├── <a href="./app/src/main/java/com/pamn/gamematch/ui/">ui/</a>
        │   │   ├── <a href="./app/src/main/java/com/pamn/gamematch/ui/AppViewModelProvider.kt">AppViewModelProvider.kt</a>        # Factory centralizada para los 9 ViewModels
        │   │   ├── <a href="./app/src/main/java/com/pamn/gamematch/ui/MainContainerScreen.kt">MainContainerScreen.kt</a>         # Grafo NavHost y barra de navegación inferior
        │   │   ├── <a href="./app/src/main/java/com/pamn/gamematch/ui/auth/">auth/</a>                          # Login, SignUp, Onboarding y AuthViewModel / OnboardingViewModel
        │   │   ├── <a href="./app/src/main/java/com/pamn/gamematch/ui/community/">community/</a>                     # Salas de juego, matches de usuarios y CommunityViewModel
        │   │   ├── <a href="./app/src/main/java/com/pamn/gamematch/ui/detail/">detail/</a>                        # Modal de detalle, reseñas y GameDetailViewModel
        │   │   ├── <a href="./app/src/main/java/com/pamn/gamematch/ui/discover/">discover/</a>                      # Catálogo, filtros y DiscoverViewModel
        │   │   ├── <a href="./app/src/main/java/com/pamn/gamematch/ui/favorites/">favorites/</a>                     # Biblioteca de favoritos y FavoritesViewModel
        │   │   ├── <a href="./app/src/main/java/com/pamn/gamematch/ui/profile/">profile/</a>                       # Perfil de usuario, edición, devtools y ProfileViewModel
        │   │   ├── <a href="./app/src/main/java/com/pamn/gamematch/ui/settings/">settings/</a>                      # AppSettingsViewModel (tema e idioma)
        │   │   ├── <a href="./app/src/main/java/com/pamn/gamematch/ui/swipe/">swipe/</a>                         # Tarjetas deslizables y SwipeViewModel
        │   │   ├── <a href="./app/src/main/java/com/pamn/gamematch/ui/components/">components/</a>                    # Componentes UI reutilizables (SearchBarField, StarRatingRow, PriceLabel…)
        │   │   └── <a href="./app/src/main/java/com/pamn/gamematch/ui/theme/">theme/</a>                         # Paleta de colores, tipografía y tema Material 3
        │   └── <a href="./app/src/main/java/com/pamn/gamematch/utils/">utils/</a>                             # GameRecommender, GameSorter, GenreMatcher, PlatformFamily, PriceFormatter, LocaleManager…
        ├── <a href="./app/src/main/res/">main/res/</a>                              # Recursos Android, strings.xml (ES), values-en/strings.xml (EN) y locales_config.xml
        ├── <a href="./app/src/test/java/com/pamn/gamematch/">test/java/com/pamn/gamematch/</a>          # 21 clases de tests unitarios (ViewModels, Repositories, Mappers y Utils)
        └── <a href="./app/src/androidTest/java/com/pamn/gamematch/">androidTest/java/com/pamn/gamematch/</a>   # Tests instrumentados de Room (GameDaoTest)
</pre>

---

## 5. Batería de Pruebas y Cobertura (JUnit 4, MockK y JaCoCo)

El proyecto cuenta con una suite automatizada compuesta por **21 clases de prueba unitaria** (JVM) y **tests instrumentados** sobre base de datos Room en memoria:

| Clase de Test | Tipo | Capa / Módulo Probado | Ámbito de Verificación |
| :--- | :--- | :--- | :--- |
| [**`AuthViewModelTest`**](./app/src/test/java/com/pamn/gamematch/ui/auth/AuthViewModelTest.kt) | Unitario | `ui/auth` | Inicio de sesión, registro, cierre de sesión y gestión de errores de autenticación. |
| [**`OnboardingViewModelTest`**](./app/src/test/java/com/pamn/gamematch/ui/auth/OnboardingViewModelTest.kt) | Unitario | `ui/auth` | Selección de géneros/plataformas iniciales y guardado de preferencias. |
| [**`CommunityViewModelTest`**](./app/src/test/java/com/pamn/gamematch/ui/community/CommunityViewModelTest.kt) | Unitario | `ui/community` | Creación de salas, unión/salida, filtros de comunidad y cálculo de matches. |
| [**`GameDetailViewModelTest`**](./app/src/test/java/com/pamn/gamematch/ui/detail/GameDetailViewModelTest.kt) | Unitario | `ui/detail` | Carga de detalle, consulta de precios Steam y publicación/borrado de reseñas. |
| [**`DiscoverViewModelTest`**](./app/src/test/java/com/pamn/gamematch/ui/discover/DiscoverViewModelTest.kt) | Unitario | `ui/discover` | Búsqueda por texto, filtros combinados, ordenación y estados de carga/error. |
| [**`FavoritesViewModelTest`**](./app/src/test/java/com/pamn/gamematch/ui/favorites/FavoritesViewModelTest.kt) | Unitario | `ui/favorites` | Listado de favoritos, alta/baja reactiva y sincronización de estado. |
| [**`ProfileViewModelTest`**](./app/src/test/java/com/pamn/gamematch/ui/profile/ProfileViewModelTest.kt) | Unitario | `ui/profile` | Carga y edición del perfil de usuario, cambio de avatar y preferencias. |
| [**`AppSettingsViewModelTest`**](./app/src/test/java/com/pamn/gamematch/ui/settings/AppSettingsViewModelTest.kt) | Unitario | `ui/settings` | Conmutación de modo claro/oscuro e idioma (ES/EN) con persistencia. |
| [**`SwipeViewModelTest`**](./app/src/test/java/com/pamn/gamematch/ui/swipe/SwipeViewModelTest.kt) | Unitario | `ui/swipe` | Pila de recomendaciones, acciones de like/dislike y actualización de favoritos. |
| [**`GameRepositoryTest`**](./app/src/test/java/com/pamn/gamematch/data/repository/GameRepositoryTest.kt) | Unitario | `data/repository` | Estrategia *Network-first with Room fallback*, sincronización y favoritos. |
| [**`SettingsRepositoryTest`**](./app/src/test/java/com/pamn/gamematch/data/repository/SettingsRepositoryTest.kt) | Unitario | `data/repository` | Lectura y escritura de preferencias de usuario en Cloud Firestore. |
| [**`GameEntityMapperTest`**](./app/src/test/java/com/pamn/gamematch/GameEntityMapperTest.kt) | Unitario | `data/local/mapper` | Conversión bidireccional `GameEntity ↔ Game`. |
| [**`GameMapperTest`**](./app/src/test/java/com/pamn/gamematch/GameMapperTest.kt) | Unitario | `data/remote/mapper` | Transformación de `IgdbGameDto` al modelo de dominio `Game`. |
| [**`SteamPriceMapperTest`**](./app/src/test/java/com/pamn/gamematch/SteamPriceMapperTest.kt) | Unitario | `data/remote/mapper` | Parseo de precios, descuentos y juegos gratuitos desde Steam API. |
| [**`ComputeFlagsTest`**](./app/src/test/java/com/pamn/gamematch/ComputeFlagsTest.kt) | Unitario | `data/remote/mapper` | Cálculo de banderas de disponibilidad y modos de juego. |
| [**`GameRecommenderTest`**](./app/src/test/java/com/pamn/gamematch/GameRecommenderTest.kt) | Unitario | `utils` | Puntuación y ordenación de recomendaciones según afinidad del usuario. |
| [**`GameSorterTest`**](./app/src/test/java/com/pamn/gamematch/GameSorterTest.kt) | Unitario | `utils` | Comparadores de ordenación por puntuación, precio, título y fecha. |
| [**`GenreMatcherTest`**](./app/src/test/java/com/pamn/gamematch/GenreMatcherTest.kt) | Unitario | `utils` | Cálculo de coincidencias de géneros entre jugadores para el sistema de matches. |
| [**`PlatformFamilyTest`**](./app/src/test/java/com/pamn/gamematch/PlatformFamilyTest.kt) | Unitario | `utils` | Agrupación de plataformas específicas en familias (PC, PS, Xbox, Nintendo). |
| [**`PriceFilterTest`** / **`PriceFormatterTest`**](./app/src/test/java/com/pamn/gamematch/PriceFormatterTest.kt) | Unitario | `utils` | Filtrado por rangos de precio y formateo localizado de divisas. |
| [**`ValidationUtilsTest`**](./app/src/test/java/com/pamn/gamematch/utils/ValidationUtilsTest.kt) | Unitario | `utils` | Validación de emails, contraseñas y campos de formulario. |
| [**`GameDaoTest`**](./app/src/androidTest/java/com/pamn/gamematch/data/local/GameDaoTest.kt) | Instrumentado | `data/local` | Operaciones CRUD reales (`upsertAll`, `getAll`, `count`, `clear`) en Room in-memory. |

### Métricas de Cobertura JaCoCo

Resultados obtenidos ejecutando `./gradlew testDebugUnitTest jacocoTestReport` (excluyendo clases autogeneradas y vistas declarativas Compose):

<p align="center">
  <img src="./readme_media/images/jacoco-report.png" alt="Informe de Cobertura por Paquete en JaCoCo" width="800">
</p>

---

## 6. Documentación Técnica Detallada

Para profundizar en las decisiones de diseño, diagramas de secuencia, fragmentos de código comentados y trazabilidad completa del proyecto, consulta los documentos técnicos en [`docs/`](./docs/):

| # | Documento Técnico | Contenidos Principales |
| :---: | :--- | :--- |
| **01** | [**Arquitectura MVVM y Navegación**](./docs/01-arquitectura-mvvm-y-navegacion.md) | Separación en capas, inyección manual (`AppContainer`), fábrica de los 9 ViewModels (`AppViewModelProvider`), rutas en `MainContainerScreen` y flujo UDF con `StateFlow`. |
| **02** | [**Corrutinas, Flujos y Asincronía**](./docs/02-corrutinas-flujos-y-asincronia.md) | Modelo de concurrencia sin bloqueo de UI, `viewModelScope` + `Dispatchers.IO`, sincronización del catálogo (`IgdbCatalogSyncService`) y `MainDispatcherRule` en tests. |
| **03** | [**Persistencia Room y APIs REST**](./docs/03-persistencia-room-y-apis-rest.md) | Diseño de `AppDatabase`, `GameDao`, `TypeConverter`, clientes Retrofit, autenticación OAuth2 con renovación automática (`IgdbAuthInterceptor`) y caché offline. |
| **04** | [**Patrones de Diseño y Algoritmos**](./docs/04-patrones-de-diseno-y-algoritmos.md) | Aplicación práctica de Repository, DI Container, Mapper/DTO, Observer y Singleton; análisis de `GameRecommender`, `GenreMatcher`, `GameSorter` y `PlatformFamily`. |
| **05** | [**Calidad, SonarQube y Testing**](./docs/05-calidad-sonarqube-y-testing.md) | Reglas de calidad (0 archivos > 250 líneas), configuración de JaCoCo en Gradle, ejecución de SonarQube en Docker y detalle de la suite de pruebas con MockK. |
| **06** | [**DevOps, GitHub Actions y Despliegue**](./docs/06-devops-github-actions-y-despliegue.md) | Pipeline de integración continua (`.github/workflows/android-ci.yml`), gestión segura de secretos, artefactos publicados y generación del APK. |
| **07** | [**Interfaz, Accesibilidad y Gestión de Errores**](./docs/07-interfaz-accesibilidad-y-gestion-errores.md) | Sistema de diseño Material 3, internacionalización dinámica (`LocaleManager` + `values-en`), accesibilidad y manejo centralizado de estados de carga y error (`UiText`). |
| **08** | [**Desarrollo Asistido por Agentes (SDD)**](./docs/08-desarrollo-asistido-por-agentes.md) | Metodología *Spec-Driven Development* con Antigravity, contexto en `AGENTS.md` / `.opencode/`, historial `.specs/` y verificación en SonarQube. |

---

## 7. Servicios Externos, Librerías, IA y Autoras

### 7.1. APIs y Servicios Cloud

| Servicio / API | Propósito en GameMatch | Mecanismo de Autenticación | Documentación Oficial |
| :--- | :--- | :--- | :--- |
| **IGDB API v4** | Catálogo principal de videojuegos, carátulas, géneros y plataformas | Bearer Token OAuth2 + `Client-ID` | [IGDB API Docs](https://api-docs.igdb.com/) |
| **Twitch OAuth2** | Obtención y refresco automático del token de acceso para IGDB | `client_credentials` (`local.properties`) | [Twitch Auth Docs](https://dev.twitch.tv/docs/authentication/) |
| **Steam Store API** | Consulta de precios actuales, ofertas y disponibilidad en PC | API pública REST (`appdetails`) | [Steamworks Web API](https://partner.steamgames.com/doc/webapi_overview) |
| **Firebase Authentication** | Registro, inicio de sesión y gestión de sesión de usuarios | SDK Firebase (`google-services.json`) | [Firebase Auth Docs](https://firebase.google.com/docs/auth) |
| **Cloud Firestore** | Persistencia en tiempo real de perfiles, reseñas, favoritos y salas | SDK Firebase (`google-services.json`) | [Cloud Firestore Docs](https://firebase.google.com/docs/firestore) |

---

### 7.2. Librerías y Dependencias Principales

| Librería / Herramienta | Versión | Uso en el Proyecto |
| :--- | :---: | :--- |
| **Jetpack Compose + Material 3** | Compose BOM | Construcción declarativa de toda la interfaz de usuario |
| **Lifecycle ViewModel Compose** | `2.8.7` | Gestión del ciclo de vida y exposición de `StateFlow` |
| **Room (`runtime`, `ktx`, `compiler`)** | KSP | Base de datos local SQLite para caché offline del catálogo |
| **Firebase BOM (`auth`, `firestore`, `analytics`)** | `33.9.0` | Backend serverless de autenticación y base de datos NoSQL |
| **Retrofit 2 + Gson + Scalars** | `2.11.0` | Cliente HTTP tipado para consultas Apicalypse (IGDB) y JSON (Steam/Twitch) |
| **OkHttp Logging Interceptor** | `4.12.0` | Interceptación de cabeceras OAuth2 y depuración de tráfico HTTP |
| **Coil Compose** | `2.5.0` | Carga asíncrona y caché en memoria/disco de carátulas de juegos |
| **Kotlinx Coroutines (`play-services` / `test`)** | `1.8.1` | Programación asíncrona estructurada e integración con `Task.await()` |
| **MockK** | `1.13.10` | Creación de *mocks* y verificación de llamadas en tests unitarios |
| **JaCoCo & SonarQube Gradle Plugin** | `7.6.0.18749` | Medición de cobertura de pruebas y análisis estático de calidad |

---

### 7.3. Declaración de Uso de Inteligencia Artificial Generativa

En cumplimiento con las directrices de transparencia académica de la asignatura (PAMN — ULPGC), se declara el uso de herramientas de IA generativa (**Google Gemini / Antigravity**) como apoyo durante el desarrollo:

- **Ámbitos de asistencia:** Generación inicial de estructura repetitiva (*boilerplate*), apoyo en la redacción de pruebas unitarias con MockK, consultas sobre configuración de JaCoCo/SonarQube en Gradle y estructuración de la documentación técnica.
- **Revisión y control humano:** Todo el código y documentación generados fueron revisados línea a línea, refactorizados para cumplir con el límite de **250 líneas por archivo**, adaptados a la arquitectura manual `AppContainer` y verificados mediante la suite de tests y ejecución real en emulador Android.

---

### 7.4. Autoras, Organización del Equipo y Reparto de Tareas

El trabajo se distribuyó de forma equilibrada entre las dos integrantes del grupo, integrando los cambios mediante ramas de funcionalidad y [Pull Requests](https://github.com/studies-ulpgc/GameMatch/pulls?q=is%3Apr+state%3Aclosed) revisados conjuntamente:

<div align="center">

| Integrante | Subgrupo | Perfil GitHub |
| :--- | :---: | :---: |
| **Dácil Santana Ortega** | Subgrupo 41 | [![GitHub](https://img.shields.io/badge/GitHub-studies--ulpgc-100000?style=for-the-badge&logo=github&logoColor=white)](https://github.com/studies-ulpgc) |
| **Naiara Díaz Hernández** | Subgrupo 42 | [![GitHub](https://img.shields.io/badge/GitHub-Naiara262005-100000?style=for-the-badge&logo=github&logoColor=white)](https://github.com/Naiara262005) |

</div>

#### Integrante 1 — Dácil Santana Ortega (Subgrupo 41 · [`@studies-ulpgc`](https://github.com/studies-ulpgc))
- Diseño e implementación del flujo de autenticación (`LoginScreen`, `SignUpScreen`, `AuthViewModel`), asistente inicial (`OnboardingScreen`) y pantalla de perfil (`ProfileScreen`, edición de avatar y credenciales).
  - [Issue #1](https://github.com/studies-ulpgc/GameMatch/issues/1) · [Issue #3](https://github.com/studies-ulpgc/GameMatch/issues/3) · [Issue #4](https://github.com/studies-ulpgc/GameMatch/issues/4)
- Implementación de la pantalla principal de Swipe (`SwipeScreen`, `GameCard`, `SwipeViewModel` y lógica de *Undo*).
  - [Issue #2](https://github.com/studies-ulpgc/GameMatch/issues/2)
- Configuración de calidad y DevOps: JaCoCo, SonarQube local, pipeline CI en GitHub Actions y ampliación de pruebas unitarias e instrumentadas de Room.
  - [Issue #25](https://github.com/studies-ulpgc/GameMatch/issues/25) · [Issue #26](https://github.com/studies-ulpgc/GameMatch/issues/26)

#### Integrante 2 — Naiara Díaz Hernández (Subgrupo 42 · [`@Naiara262005`](https://github.com/Naiara262005))
- Diseño e implementación de la pantalla de Favoritos con cuadrícula y opción de deshacer (`FavoritesScreen`, `FavoritesViewModel`).
  - [Issue #10](https://github.com/studies-ulpgc/GameMatch/issues/10)
- Desarrollo de la pantalla Descubrir con carruseles de destacados/tendencias, búsqueda y filtros combinados (`DiscoverScreen`, `DiscoverViewModel`).
  - [Issue #14](https://github.com/studies-ulpgc/GameMatch/issues/14)
- Implementación completa del módulo de Comunidad y salas multijugador (`CommunityScreen`, `CommunityViewModel`, `CommunityRepository`) y del sistema de valoraciones y reseñas comunitarias.
  - [Issue #17](https://github.com/studies-ulpgc/GameMatch/issues/17) · [Issue #20](https://github.com/studies-ulpgc/GameMatch/issues/20)

#### Trabajo conjunto y transversal
- Integración de las APIs externas de IGDB y Steam — [Issue #5](https://github.com/studies-ulpgc/GameMatch/issues/5)
- Soporte bilingüe ES/EN y tema oscuro/claro persistente en Firestore — [Issue #6](https://github.com/studies-ulpgc/GameMatch/issues/6)
- Refactorización modular de componentes — [Issue #7](https://github.com/studies-ulpgc/GameMatch/issues/7)
- Batería de tests unitarios — [Issue #11](https://github.com/studies-ulpgc/GameMatch/issues/11)
- Documentación técnica, agentes y demos — [Issue #8](https://github.com/studies-ulpgc/GameMatch/issues/8) · [Issue #9](https://github.com/studies-ulpgc/GameMatch/issues/9) · [Issue #12](https://github.com/studies-ulpgc/GameMatch/issues/12) · [Issue #27](https://github.com/studies-ulpgc/GameMatch/issues/27)

---

### 7.5. Trazabilidad en GitHub (Issues y Versionado)

La planificación y el seguimiento se gestionaron mediante [GitHub Issues](https://github.com/studies-ulpgc/GameMatch/issues?q=is%3Aissue+state%3Aclosed) vinculados a los *commits*, ramas de desarrollo y [Pull Requests](https://github.com/studies-ulpgc/GameMatch/pulls?q=is%3Apr+state%3Aclosed) (desde [`issues/#1`](https://github.com/studies-ulpgc/GameMatch/issues/1) hasta [`issues/#27`](https://github.com/studies-ulpgc/GameMatch/issues/27)), entregando una versión estable etiquetada (`v1.0.0`) en la rama [`main`](https://github.com/studies-ulpgc/GameMatch/tree/main).

- **Repositorio:** [https://github.com/studies-ulpgc/GameMatch](https://github.com/studies-ulpgc/GameMatch)
- **Issues cerrados:** [Ver todos los Issues cerrados](https://github.com/studies-ulpgc/GameMatch/issues?q=is%3Aissue+state%3Aclosed)
  - [Issue #1](https://github.com/studies-ulpgc/GameMatch/issues/1) — Flujo de autenticación (`LoginScreen`, `SignUpScreen`, `AuthViewModel`)
  - [Issue #2](https://github.com/studies-ulpgc/GameMatch/issues/2) — Pantalla principal de Swipe (`SwipeScreen`, `GameCard`, `SwipeViewModel`, *Undo*)
  - [Issue #3](https://github.com/studies-ulpgc/GameMatch/issues/3) — Pantalla de perfil (`ProfileScreen`, avatar y credenciales)
  - [Issue #4](https://github.com/studies-ulpgc/GameMatch/issues/4) — Asistente inicial (`OnboardingScreen`)
  - [Issue #5](https://github.com/studies-ulpgc/GameMatch/issues/5) — Integración de APIs externas (IGDB y Steam)
  - [Issue #6](https://github.com/studies-ulpgc/GameMatch/issues/6) — Soporte bilingüe ES/EN y tema oscuro/claro en Firestore
  - [Issue #7](https://github.com/studies-ulpgc/GameMatch/issues/7) — Refactorización modular de componentes
  - [Issue #8](https://github.com/studies-ulpgc/GameMatch/issues/8) — Realizar la memoria
  - [Issue #9](https://github.com/studies-ulpgc/GameMatch/issues/9) — Realizar un README
  - [Issue #10](https://github.com/studies-ulpgc/GameMatch/issues/10) — Realizar la página de favoritos (`FavoritesScreen`, `FavoritesViewModel`)
  - [Issue #11](https://github.com/studies-ulpgc/GameMatch/issues/11) — Implementación de los tests unitarios
  - [Issue #12](https://github.com/studies-ulpgc/GameMatch/issues/12) — Emplear agentes
  - [Issue #14](https://github.com/studies-ulpgc/GameMatch/issues/14) — Realizar la pantalla de Descubrir (`DiscoverScreen`, `DiscoverViewModel`)
  - [Issue #17](https://github.com/studies-ulpgc/GameMatch/issues/17) — Implementación de la pantalla de Comunidad y salas de juego
  - [Issue #20](https://github.com/studies-ulpgc/GameMatch/issues/20) — Sistema de valoraciones y reseñas comunitarias en detalle de juego
  - [Issue #25](https://github.com/studies-ulpgc/GameMatch/issues/25) — Configurar CI/CD y SonarQube
  - [Issue #26](https://github.com/studies-ulpgc/GameMatch/issues/26) — Ampliar batería de tests y Room `androidTest`
  - [Issue #27](https://github.com/studies-ulpgc/GameMatch/issues/27) — Add demos

---

<div align="center">

*Proyecto desarrollado para la asignatura **Programación de Aplicaciones Móviles Nativas (PAMN)** — Grado en Ingeniería Informática (ULPGC).*

</div>v
