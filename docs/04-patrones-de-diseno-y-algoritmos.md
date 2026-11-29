[← Volver al README Principal](../README.md)

# 04 — Patrones de Diseño y Algoritmos del Sistema

## Tabla de Contenidos
1. [Patrones de Diseño Arquitectónicos y de Comportamiento](#1-patrones-de-diseño-arquitectónicos-y-de-comportamiento)
    - [1.1. Patrón Repository (Fuente Única de Verdad)](#11-patrón-repository-fuente-única-de-verdad)
    - [1.2. Contenedor de Inyección de Dependencias Manual (DI Container)](#12-contenedor-de-inyección-de-dependencias-manual-di-container)
    - [1.3. Patrón Mapper / DTO (Aislamiento de Capas)](#13-patrón-mapper--dto-aislamiento-de-capas)
    - [1.4. Patrón Observer Reactivo con `StateFlow`](#14-patrón-observer-reactivo-con-stateflow)
    - [1.5. Singleton Thread-Safe (`Double-Checked Locking` y `object`)](#15-singleton-thread-safe-double-checked-locking-y-object)
    - [1.6. Patrón Adapter / Wrapper para Internacionalización (`LocaleManager`)](#16-patrón-adapter--wrapper-para-internacionalización-localemanager)
2. [Algoritmos Propios de Recomendación, Búsqueda y Normalización](#2-algoritmos-propios-de-recomendación-búsqueda-y-normalización)
    - [2.1. Motor de Recomendación Multicriterio con Relleno Garantizado (`GameRecommender`)](#21-motor-de-recomendación-multicriterio-con-relleno-garantizado-gamerecommender)
    - [2.2. Ordenación Multi-Atributo con Desempate Determinista (`GameSorter`)](#22-ordenación-multi-atributo-con-desempate-determinista-gamesorter)
    - [2.3. Normalización Canónica de Géneros y Localización (`GenreMatcher` y `GenreUtils`)](#23-normalización-canónica-de-géneros-y-localización-genrematcher-y-genreutils)
    - [2.4. Agrupación Taxonómica de Plataformas (`PlatformFamily`)](#24-agrupación-taxonómica-de-plataformas-platformfamily)
    - [2.5. Formateo Localizado de Divisas y Validación Progresiva (`PriceFormatter` y `ValidationUtils`)](#25-formateo-localizado-de-divisas-y-validación-progresiva-priceformatter-y-validationutils)
3. [Tabla de Trazabilidad en el Código Fuente](#3-tabla-de-trazabilidad-en-el-código-fuente)

---

## 1. Patrones de Diseño Arquitectónicos y de Comportamiento

### 1.1. Patrón Repository (Fuente Única de Verdad)

Los `ViewModel` de GameMatch desconocen por completo si los datos provienen de la caché local SQLite (**Room**), de **Cloud Firestore** o de las APIs REST externas (**IGDB / Steam**). Cada dominio funcional dispone de su propio repositorio que encapsula la lógica de sincronización, persistencia y manejo de errores:

| Repositorio | Fuentes Encapsuladas | Responsabilidad Principal |
| :--- | :--- | :--- |
| **`AuthRepository`** | Firebase Authentication + Firestore (`users`) | Registro, inicio/cierre de sesión, cambio de contraseña y borrado de cuenta. |
| **`GameRepository`** | Room (`GameDao`) + Firestore + IGDB/Steam REST | Catálogo con caché TTL de 24h, favoritos, preferencias de usuario y reseñas. |
| **`CommunityRepository`** | Cloud Firestore (`rooms`, `users`, `following`) | Creación y gestión de salas de juego, control de miembros y seguimiento entre jugadores. |
| **`SettingsRepository`** | Cloud Firestore (`users`) | Persistencia en la nube del tema visual (`isDarkMode`) y del idioma (`language`). |

---

### 1.2. Contenedor de Inyección de Dependencias Manual (DI Container)

En [`AppContainer.kt`](../app/src/main/java/com/pamn/gamematch/data/container/AppContainer.kt), la interfaz `AppContainer` y su implementación `AppContainerImpl` implementan un **Contenedor de Inversión de Control (IoC)** con inicialización perezosa (`by lazy`), conectado a la fábrica [`AppViewModelProvider.kt`](../app/src/main/java/com/pamn/gamematch/ui/AppViewModelProvider.kt).

**Ventaja clave frente a frameworks con generación de código:** Facilita la inyección directa de *mocks* con MockK en los tests unitarios sin requerir anotaciones ni procesamiento en tiempo de compilación.

---

### 1.3. Patrón Mapper / DTO (Aislamiento de Capas)

Para proteger los modelos de dominio puros (`Game`, `User`, `GameRoom`, `GameReview`, `UserProfile`) frente a cambios en esquemas externos o librerías de persistencia, el proyecto aplica dos niveles de transformación:
1. **Capa Remota (`data/remote/mapper/`):** `GameMapper.kt`, `SteamPriceMapper.kt` y `ComputeFlags.kt` transforman los DTOs JSON de IGDB (`IgdbGameDto`) y respuestas dinámicas de Steam (`JsonElement`) en objetos `Game` normalizados.
2. **Capa Local (`data/local/mapper/`):** `GameEntityMapper.kt` convierte bidireccionalmente entre `GameEntity` (tabla SQLite de Room con marca `cachedAt`) y el modelo de dominio `Game`.

---

### 1.4. Patrón Observer Reactivo con `StateFlow`

Cada `ViewModel` actúa como sujeto observable exponiendo un flujo inmutable `StateFlow<UiState>`, mientras que las pantallas Jetpack Compose actúan como observadores suscritos mediante `collectAsState()`. Ante cualquier actualización atómica (`_uiState.update { ... }`), Compose recompone únicamente los nodos afectados en el árbol de interfaz.

---

### 1.5. Singleton Thread-Safe (`Double-Checked Locking` y `object`)

- **Singleton con doble comprobación (`AppDatabase.kt`):** Garantiza una única conexión SQLite en todo el proceso mediante `@Volatile private var INSTANCE` y bloqueo sincronizado `synchronized(this)`.
- **Singletons perezosos idiomáticos (`object`):** Empleados en `RetrofitClient` (con propiedades `by lazy` para los clientes OkHttp/Retrofit) y en las utilidades sin estado (`GenreMatcher`, `GenreUtils`, `LocaleUtils`, `PriceFormatter`, `ValidationUtils`).

---

### 1.6. Patrón Adapter / Wrapper para Internacionalización (`LocaleManager`)

Para desacoplar `AppSettingsViewModel` de las llamadas estáticas del SDK de Android (`AppCompatDelegate.setApplicationLocales`), [`LocaleManager.kt`](../app/src/main/java/com/pamn/gamematch/utils/LocaleManager.kt) define la interfaz `LocaleManager` y su implementación `LocaleManagerImpl`. Gracias a este patrón, `AppSettingsViewModelTest` puede verificar la invocación de `verify { localeManager.setLocale("en") }` de forma limpia y aislada.

---

## 2. Algoritmos Propios de Recomendación, Búsqueda y Normalización

### 2.1. Motor de Recomendación Multicriterio con Relleno Garantizado (`GameRecommender`)

Implementado en [`GameRecommender.kt`](../app/src/main/java/com/pamn/gamematch/utils/GameRecommender.kt), la función pura `recommendGames(...)` genera el mazo personalizado de tarjetas para la pantalla **Swipe** en cuatro fases:

1. **Filtrado de elegibilidad (`candidates`):** Excluye los videojuegos ya marcados como favoritos (`!likedIds.contains(game.id)`) y aplica la restricción de lanzamiento (`!onlyReleased || game.isReleased`).
2. **Ordenación jerárquica multicriterio (`Comparator<Game>`):** Ordena los candidatos aplicando cuatro niveles de prioridad con desempate en cascada:
    - **Nivel 1 (Afinidad de géneros):** Número de géneros canónicos coincidentes con las preferencias del usuario (`GenreMatcher.canonicalGenres(g.genre).intersect(prefGenresSet).size`) en orden descendente.
    - **Nivel 2 (Disponibilidad de precio):** Prioriza los títulos con precio conocido (`g.price != null`) frente a aquellos sin información comercial.
    - **Nivel 3 (Valoración media):** Puntuación `rating` en orden descendente.
    - **Nivel 4 (Popularidad):** Número total de votos `ratingCount` en orden descendente.
3. **Filtrado estricto por preferencias:** Selecciona los candidatos que coinciden con al menos un género preferido y cumplen el rango de precios del usuario (`minPrice..maxPrice`, considerando `maxPrice >= 100.0` como sin límite superior).
4. **Relleno garantizado (*Fallback Deck Padding*):** Si tras el filtrado estricto el mazo tiene menos de `minDeckSize` elementos (por defecto `30`), completa automáticamente el mazo con los mejores candidatos restantes ordenados por el mismo comparador, evitando que el usuario se quede sin tarjetas explorables.

```kotlin
// Fragmento de app/src/main/java/com/pamn/gamematch/utils/GameRecommender.kt
val comparator = Comparator<Game> { g1, g2 ->
    val g1GenresCount = if (prefGenresSet.isEmpty()) 0 else GenreMatcher.canonicalGenres(g1.genre).intersect(prefGenresSet).size
    val g2GenresCount = if (prefGenresSet.isEmpty()) 0 else GenreMatcher.canonicalGenres(g2.genre).intersect(prefGenresSet).size

    if (g1GenresCount != g2GenresCount) return@Comparator g2GenresCount.compareTo(g1GenresCount)

    val g1HasPrice = if (g1.price != null) 1 else 0
    val g2HasPrice = if (g2.price != null) 1 else 0
    if (g1HasPrice != g2HasPrice) return@Comparator g2HasPrice.compareTo(g1HasPrice)

    if (g1.rating != g2.rating) return@Comparator g2.rating.compareTo(g1.rating)

    (g2.ratingCount ?: 0).compareTo(g1.ratingCount ?: 0)
}
```

---

### 2.2. Ordenación Multi-Atributo con Desempate Determinista (`GameSorter`)

[`GameSorter.kt`](../app/src/main/java/com/pamn/gamematch/utils/GameSorter.kt) define el enumerado `SortOption` (`RELEVANCE`, `PRICE_ASC`, `PRICE_DESC`, `RATING`, `VOTES`, `NEWEST`) y la función pura `sortGames(games, option)`.

Un aspecto destacado de su diseño es el **tratamiento seguro de valores nulos o vacíos (`null-last`)** combinado con desempate secundario por valoración (`rating`):
- En `PRICE_ASC` y `PRICE_DESC`, los juegos con `price == null` se desplazan siempre al final de la lista (`return 1` / `-1`) en lugar de tratarse erróneamente como gratuitos (`0.0 €`), desempatando por `rating` descendente.
- En `NEWEST`, los títulos sin fecha de lanzamiento (`releaseDate.isBlank()`) se sitúan al final y se ordenan lexicográficamente en formato ISO (`YYYY-MM-DD`) de más reciente a más antiguo.

---

### 2.3. Normalización Canónica de Géneros y Localización (`GenreMatcher` y `GenreUtils`)

Las etiquetas de género procedentes de IGDB presentan gran granularidad y están en inglés (por ejemplo, *"Role-playing (RPG)"*, *"Hack and slash/Beat 'em up"*, *"Real Time Strategy (RTS)"*, *"Racing"*). Para unificar los filtros, el motor de recomendación y los *matches* entre usuarios:

- **[`GenreMatcher.kt`](../app/src/main/java/com/pamn/gamematch/utils/GenreMatcher.kt) (Lógica pura sin dependencias UI):** Tokeniza la cadena de géneros y mapea variantes en inglés y español hacia las **7 categorías canónicas** del sistema (`Acción`, `Aventura`, `RPG`, `Indie`, `Estrategia`, `Deportes`, `Terror`).
- **[`GenreUtils.kt`](../app/src/main/java/com/pamn/gamematch/utils/GenreUtils.kt) (Capa de presentación `@Composable`):** Traduce dinámicamente cada género canónico al idioma activo de la interfaz mediante `stringResource(R.string.genre_*)`, eliminando duplicados resultantes con `.distinct().joinToString(", ")`.

---

### 2.4. Agrupación Taxonómica de Plataformas (`PlatformFamily`)

[`PlatformFamily.kt`](../app/src/main/java/com/pamn/gamematch/utils/PlatformFamily.kt) agrupa decenas de plataformas específicas devueltas por IGDB (como *"PC (Microsoft Windows)"*, *"Linux"*, *"PlayStation 4"*, *"PlayStation 5"*, *"Xbox Series X|S"*, *"Nintendo Switch"*, *"Super Famicom"*) en **4 familias principales** (`"PC"`, `"PlayStation"`, `"Xbox"`, `"Nintendo"`), simplificando los chips de filtrado en la pantalla **Discover**.

---

### 2.5. Formateo Localizado de Divisas y Validación Progresiva (`PriceFormatter` y `ValidationUtils`)

- **Formateo uniforme de moneda ([`PriceFormatter.kt`](../app/src/main/java/com/pamn/gamematch/utils/PriceFormatter.kt)):** Utiliza `NumberFormat.getCurrencyInstance(Locale("es", "ES"))` con divisa `EUR`, normalizando los espacios de no separación Unicode (`\u00A0`) a espacios estándar para garantizar consistencia visual y determinismo en los tests unitarios (`"19,99 €"`).
- **Validación estricta y progresiva ([`ValidationUtils.kt`](../app/src/main/java/com/pamn/gamematch/utils/ValidationUtils.kt)):**
    - `isBirthYearValid`: Exige 4 dígitos numéricos dentro del rango `[minValidYear, maxValidYear]` al guardar el perfil.
    - `isBirthYearPrefixValid`: Valida prefijos parciales mientras el usuario escribe (1 a 3 dígitos) para evitar alertas prematuras de error antes de terminar de teclear el año.
    - `calculatePasswordStrength`: Calcula una puntuación continua en `[0.0, 1.0]` ponderando longitud mínima (`>= 6` y `>= 8`), presencia de dígitos y caracteres especiales.

---

## 3. Tabla de Trazabilidad en el Código Fuente

| Patrón / Algoritmo | Fichero en el Repositorio | Líneas Clave |
| :--- | :--- | :---: |
| Motor de recomendación multicriterio (`recommendGames`) | [`GameRecommender.kt`](../app/src/main/java/com/pamn/gamematch/utils/GameRecommender.kt) | `5 – 60` |
| Comparadores de ordenación con política *null-last* (`sortGames`) | [`GameSorter.kt`](../app/src/main/java/com/pamn/gamematch/utils/GameSorter.kt) | `14 – 92` |
| Normalización canónica de géneros (`GenreMatcher.canonicalGenres`) | [`GenreMatcher.kt`](../app/src/main/java/com/pamn/gamematch/utils/GenreMatcher.kt) | `4 – 36` |
| Localización de géneros en Jetpack Compose (`GenreUtils`) | [`GenreUtils.kt`](../app/src/main/java/com/pamn/gamematch/utils/GenreUtils.kt) | `7 – 51` |
| Agrupación de plataformas por familia (`platformFamily`) | [`PlatformFamily.kt`](../app/src/main/java/com/pamn/gamematch/utils/PlatformFamily.kt) | `3 – 15` |
| Formateo normalizado de precios en EUR (`PriceFormatter`) | [`PriceFormatter.kt`](../app/src/main/java/com/pamn/gamematch/utils/PriceFormatter.kt) | `7 – 19` |
| Validación progresiva de formularios y fortaleza de clave | [`ValidationUtils.kt`](../app/src/main/java/com/pamn/gamematch/utils/ValidationUtils.kt) | `3 – 50` |
| Wrapper de cambio de idioma en tiempo real (`LocaleManager`) | [`LocaleManager.kt`](../app/src/main/java/com/pamn/gamematch/utils/LocaleManager.kt) | `6 – 15` |
| Abstracción de textos localizados (`UiText`) | [`UiText.kt`](../app/src/main/java/com/pamn/gamematch/utils/UiText.kt) | `8 – 34` |

---

## Documentación Relacionada

* [← Volver al README Principal](../README.md)
* [01 - Arquitectura MVVM y Navegación →](./01-arquitectura-mvvm-y-navegacion.md)
* [02 - Corrutinas, Flujos y Asincronía →](./02-corrutinas-flujos-y-asincronia.md)
* [03 - Persistencia Room y APIs REST →](./03-persistencia-room-y-apis-rest.md)
* [05 - Calidad, SonarQube y Testing →](./05-calidad-sonarqube-y-testing.md)
* [06 - DevOps, GitHub Actions y Despliegue →](./06-devops-github-actions-y-despliegue.md)
* [07 - Interfaz, Accesibilidad y Gestión de Errores →](./07-interfaz-accesibilidad-y-gestion-errores.md)
* [08 - Desarrollo Asistido por Agentes →](./08-desarrollo-asistido-por-agentes.md)
