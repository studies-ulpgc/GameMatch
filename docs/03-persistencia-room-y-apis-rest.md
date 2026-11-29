[← Volver al README Principal](../README.md)

# 03 — Persistencia Híbrida (Room + Cloud Firestore) y Consumo de APIs REST

## Tabla de Contenidos
1. [Arquitectura de Datos Híbrida y Estrategia de Caché Offline](#1-arquitectura-de-datos-híbrida-y-estrategia-de-caché-offline)
2. [Persistencia Local SQLite con Room (`AppDatabase`, `GameDao` y `GameEntity`)](#2-persistencia-local-sqlite-con-room-appdatabase-gamedao-y-gameentity)
3. [Conversores de Tipos y Mappers de Entidad (`PlatformsConverter` y `GameEntityMapper`)](#3-conversores-de-tipos-y-mappers-de-entidad-platformsconverter-y-gameentitymapper)
4. [Persistencia Remota en Cloud Firestore (`GameRepository`)](#4-persistencia-remota-en-cloud-firestore-gamerepository)
5. [Clientes REST con Retrofit y OkHttp (`RetrofitClient`)](#5-clientes-rest-con-retrofit-y-okhttp-retrofitclient)
6. [Autenticación OAuth2 con Twitch y Renovación Automática (`IgdbTokenProvider` e `IgdbAuthInterceptor`)](#6-autenticación-oauth2-con-twitch-y-renovación-automática-igdbtokenprovider-e-igdbauthinterceptor)
7. [Tabla de Trazabilidad en el Código Fuente](#7-tabla-de-trazabilidad-en-el-código-fuente)

---

## 1. Arquitectura de Datos Híbrida y Estrategia de Caché Offline

**GameMatch** combina almacenamiento local en dispositivo (**Room / SQLite**), base de datos NoSQL en tiempo real (**Cloud Firestore**) y servicios externos (**IGDB API v4**, **Twitch OAuth2** y **Steam Store API**).

En [`GameRepository.kt`](../app/src/main/java/com/pamn/gamematch/data/repository/GameRepository.kt), la recuperación del catálogo (`getGamesCatalog`) implementa una estrategia **Cache-First con TTL de 24 horas y respaldo multinivel (*Offline Fallback*)**:

```mermaid
---
config:
  flowchart:
    curve: basis
    rankSpacing: 50
    nodeSpacing: 35
    diagramPadding: 15
---
flowchart TD
    Start(["getGamesCatalog(page, pageSize, searchQuery, genres)"]) --> Step1["1. Leer caché local Room (gameDao)"]
    Step1 --> CheckCache{"¿Hay registros y<br/>(now - max(cachedAt)) &lt;= 24h?"}

    CheckCache -- "SÍ" --> ReturnRoom["Devolver lista desde Room<br/>(Sin consumo de red)"]
    CheckCache -- "NO" --> Step2["2. Consultar Cloud Firestore<br/>(BuildConfig.GAMES_COLLECTION)"]

    Step2 -- "Hay datos" --> UpdateRoom["Actualizar Room (upsertAll)<br/>y devolver catálogo"]
    Step2 -- "Vacío / Sin red" --> CheckExpired{"¿Había caché expirada<br/>en Room?"}

    CheckExpired -- "SÍ" --> ReturnExpired["Devolver caché expirada<br/>(Offline Fallback seguro)"]
    CheckExpired -- "NO" --> Step3["3. Sincronizar desde<br/>IGDB + Steam API<br/>(syncCatalogFromIgdb)"]
```

Esta arquitectura garantiza:
- **Respuesta instantánea y ahorro de cuota:** Mientras la caché local de Room tenga menos de 24 horas (`CACHE_DURATION_MS = 24 * 3600 * 1000L`), la aplicación evita lecturas innecesarias en Firestore.
- **Resiliencia total sin conexión:** Si el dispositivo pierde acceso a Internet o Firestore falla, `loadRemoteOrFallbackCatalog` captura la excepción de forma segura y sirve los datos almacenados previamente en Room sin bloquear ni cerrar la aplicación.
- **Aislamiento de entornos:** Mediante `BuildConfig.GAMES_COLLECTION`, las compilaciones `debug` leen/escriben sobre la colección `games_test`, protegiendo los datos de producción (`games` en `release`).

---

## 2. Persistencia Local SQLite con Room (`AppDatabase`, `GameDao` y `GameEntity`)

### Base de datos Singleton (`AppDatabase.kt`)

[`AppDatabase.kt`](../app/src/main/java/com/pamn/gamematch/data/local/AppDatabase.kt) configura la base de datos SQLite `"gamematch_database"` (versión `1`) registrando la entidad `GameEntity` y el conversor `PlatformsConverter`. Se implementa mediante el patrón **Singleton *thread-safe* con doble comprobación (*Double-Checked Locking*)** y anotación `@Volatile`:

```kotlin
// app/src/main/java/com/pamn/gamematch/data/local/AppDatabase.kt
@Database(entities = [GameEntity::class], version = 1, exportSchema = false)
@TypeConverters(PlatformsConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "gamematch_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
```

### Esquema de la tabla `games` (`GameEntity.kt`)

[`GameEntity.kt`](../app/src/main/java/com/pamn/gamematch/data/local/GameEntity.kt) modela los metadatos cacheados de cada videojuego, incorporando el campo `cachedAt` para el control de expiración TTL:

| Columna | Tipo Kotlin | Tipo SQLite | Restricciones / Propósito |
| :--- | :--- | :--- | :--- |
| **`id`** | `String` | `TEXT` | `@PrimaryKey` — Identificador único del juego (IGDB / Firestore). |
| **`title`** | `String` | `TEXT` | Título oficial del videojuego. |
| **`description`** | `String` | `TEXT` | Sinopsis o descripción del título. |
| **`imageUrl`** | `String` | `TEXT` | URL HTTPS de la carátula procesada desde IGDB. |
| **`genre`** | `String` | `TEXT` | Géneros asociados separados por comas. |
| **`price`** | `Double?` | `REAL` | Precio en euros obtenido desde Steam Store API (`null` si no disponible). |
| **`releaseDate`** | `String` | `TEXT` | Fecha de lanzamiento formateada o estado de disponibilidad. |
| **`isReleased`** | `Boolean` | `INTEGER` | Indica si el título ya ha sido lanzado al mercado. |
| **`platforms`** | `List<String>` | `TEXT` | Lista de plataformas serializada mediante `PlatformsConverter`. |
| **`steamAppId`** | `Int?` | `INTEGER` | Identificador numérico en Steam para consultas de precio bajo demanda. |
| **`rating`** | `Double` | `REAL` | Puntuación media normalizada. |
| **`ratingCount`** | `Int?` | `INTEGER` | Número total de valoraciones registradas. |
| **`isFeatured`** / **`isTrending`** | `Boolean` | `INTEGER` | Banderas calculadas para secciones destacadas en `DiscoverScreen`. |
| **`cachedAt`** | `Long` | `INTEGER` | Marca temporal (`System.currentTimeMillis()`) de inserción en caché. |

### Operaciones del DAO (`GameDao.kt`)

[`GameDao.kt`](../app/src/main/java/com/pamn/gamematch/data/local/GameDao.kt) define las operaciones de acceso a datos como funciones `suspend` (*Main-Safe*):

```kotlin
// app/src/main/java/com/pamn/gamematch/data/local/GameDao.kt
@Dao
interface GameDao {
    @Query("SELECT * FROM games")
    suspend fun getAll(): List<GameEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(games: List<GameEntity>)

    @Query("SELECT COUNT(*) FROM games")
    suspend fun count(): Int

    @Query("DELETE FROM games")
    suspend fun clear()
}
```

El uso de `OnConflictStrategy.REPLACE` en `upsertAll` permite actualizar masivamente el catálogo tras cada sincronización sin duplicar filas ni requerir borrados previos.

---

## 3. Conversores de Tipos y Mappers de Entidad (`PlatformsConverter` y `GameEntityMapper`)

### Serialización ligera sin sobrecarga (`PlatformsConverter.kt`)

Dado que SQLite no soporta colecciones de forma nativa, [`PlatformsConverter.kt`](../app/src/main/java/com/pamn/gamematch/data/local/PlatformsConverter.kt) transforma `List<String>` en una cadena delimitada por punto y coma (`;`), evitando la sobrecarga de reflexión de librerías JSON en la capa de base de datos local:

```kotlin
// app/src/main/java/com/pamn/gamematch/data/local/PlatformsConverter.kt
class PlatformsConverter {
    @TypeConverter
    fun fromListToString(platforms: List<String>?): String {
        return platforms?.joinToString(";") ?: ""
    }

    @TypeConverter
    fun fromStringToList(data: String?): List<String> {
        if (data.isNullOrBlank()) return emptyList()
        return data.split(";").map { it.trim() }.filter { it.isNotEmpty() }
    }
}
```

### Mapeo bidireccional (`GameEntityMapper.kt`)

[`GameEntityMapper.kt`](../app/src/main/java/com/pamn/gamematch/data/local/mapper/GameEntityMapper.kt) proporciona las funciones de extensión `GameEntity.toDomain()` y `Game.toEntity(cachedAt)`, manteniendo el modelo de dominio `Game` completamente desacoplado de las anotaciones `@Entity` de Room.

---

## 4. Persistencia Remota en Cloud Firestore (`GameRepository`)

Además de cachear el catálogo en `GAMES_COLLECTION`, [`GameRepository.kt`](../app/src/main/java/com/pamn/gamematch/data/repository/GameRepository.kt) gestiona los datos dinámicos y sociales del usuario en **Cloud Firestore**:

| Colección Firestore | Estructura / Campos Clave | Operaciones Implementadas |
| :--- | :--- | :--- |
| **`users/{uid}`** | Perfil (`User`), preferencias (`preferredGenres`, `minPrice`, `maxPrice`, `onlyReleased`), ajustes (`isDarkMode`, `language`) y array `likedGames`. | `saveLikedGame` (`FieldValue.arrayUnion`), `removeLikedGame` (`FieldValue.arrayRemove`), `getLikedGames`, `getUserPreferences`, `saveUserPreferences` (`SetOptions.merge()`). |
| **`reviews/{reviewId}`** | `gameId`, `gameTitle`, `userId`, `userName`, `rating`, `comment`, `timestamp`. | `getReviewsForGame` (consulta filtrada por `gameId` ordenada descendentemente), `addReviewForGame`, `updateReview`, `deleteReview`. |
| **`games` / `games_test`** | Catálogo sincronizado desde IGDB + Steam (`title`, `description`, `imageUrl`, `genre`, `platforms`, `steamAppId`, `price`, `rating`, `updatedAt`). | Escritura transaccional mediante `WriteBatch` en `IgdbCatalogSyncService` y lectura paginada en `fetchFirestoreCatalogSafe`. |

---

## 5. Clientes REST con Retrofit y OkHttp (`RetrofitClient`)

[`RetrofitClient.kt`](../app/src/main/java/com/pamn/gamematch/data/remote/RetrofitClient.kt) centraliza la creación perezosa (`by lazy`) de los tres clientes HTTP de la aplicación:

| Servicio Retrofit | URL Base | Conversores | Interceptores OkHttp | Endpoint(s) Consumidos |
| :--- | :--- | :--- | :--- | :--- |
| **`twitchAuthApiService`** | `https://id.twitch.tv/` | `GsonConverterFactory` | `HttpLoggingInterceptor` | `POST oauth2/token` (`@FormUrlEncoded` para flujo `client_credentials`). |
| **`igdbApiService`** | `https://api.igdb.com/` | `ScalarsConverterFactory` + `GsonConverterFactory` | `IgdbAuthInterceptor` + `HttpLoggingInterceptor` | `POST v4/games` (envía consultas en lenguaje **Apicalypse** como `text/plain`). |
| **`steamApiService`** | `https://store.steampowered.com/` | `GsonConverterFactory` | `HttpLoggingInterceptor` | `GET api/appdetails` (consultas por lote con `filters=price_overview` e individuales con `filters=basic` y `cc=es`). |

> **Nota sobre seguridad y rendimiento en producción:** `HttpLoggingInterceptor` se configura dinámicamente a `Level.BODY` únicamente cuando `BuildConfig.DEBUG` es verdadero, desactivándose (`Level.NONE`) en compilaciones `release` para evitar fugas de cabeceras de autorización en Logcat.

---

## 6. Autenticación OAuth2 con Twitch y Renovación Automática (`IgdbTokenProvider` e `IgdbAuthInterceptor`)

La API v4 de IGDB requiere autenticación mediante Twitch OAuth2 (`Client-ID` + `Authorization: Bearer <token>`). Para automatizar este ciclo de forma transparente y segura frente a concurrencia:

### 1. Caché de token protegida con `Mutex` (`IgdbTokenProvider.kt`)

[`IgdbTokenProvider.kt`](../app/src/main/java/com/pamn/gamematch/data/remote/auth/IgdbTokenProvider.kt) almacena el token en memoria junto con su marca de expiración (`expiresAtMillis`). Utiliza una exclusión mutua de corrutinas (**`Mutex.withLock`**) para evitar que múltiples peticiones concurrentes soliciten tokens duplicados, aplicando además un margen preventivo de renovación de **60 segundos** (`now < expiresAtMillis - 60_000`):

```kotlin
// app/src/main/java/com/pamn/gamematch/data/remote/auth/IgdbTokenProvider.kt
class IgdbTokenProvider(
    private val authApiService: TwitchAuthApiService
) {
    private var cachedAccessToken: String? = null
    private var expiresAtMillis: Long = 0L
    private val mutex = Mutex()

    suspend fun getAccessToken(forceRefresh: Boolean = false): String {
        return mutex.withLock {
            val now = System.currentTimeMillis()
            if (!forceRefresh && cachedAccessToken != null && now < expiresAtMillis - 60_000) {
                return@withLock cachedAccessToken!!
            }

            val clientId = BuildConfig.IGDB_CLIENT_ID
            val clientSecret = BuildConfig.IGDB_CLIENT_SECRET

            if (clientId.isBlank() || clientSecret.isBlank()) {
                throw IllegalStateException("IGDB_CLIENT_ID o IGDB_CLIENT_SECRET no están configurados en local.properties")
            }

            val response = authApiService.getAccessToken(
                clientId = clientId,
                clientSecret = clientSecret
            )

            cachedAccessToken = response.accessToken
            expiresAtMillis = System.currentTimeMillis() + (response.expiresIn * 1000L)
            response.accessToken
        }
    }
}
```

### 2. Interceptación y reintento automático ante HTTP 401 (`IgdbAuthInterceptor.kt`)

[`IgdbAuthInterceptor.kt`](../app/src/main/java/com/pamn/gamematch/data/remote/auth/IgdbAuthInterceptor.kt) inyecta automáticamente las cabeceras `Client-ID` y `Authorization` en cada petición dirigida a `api.igdb.com`. Si el servidor responde con código **`401 Unauthorized`** (token revocado o caducado), cierra la respuesta original, fuerza la obtención de un nuevo token (`forceRefresh = true`) y reintenta la petición original de forma transparente:

```kotlin
// app/src/main/java/com/pamn/gamematch/data/remote/auth/IgdbAuthInterceptor.kt
class IgdbAuthInterceptor(
    private val tokenProvider: IgdbTokenProvider
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = runBlocking { tokenProvider.getAccessToken(forceRefresh = false) }
        val request = chain.request().newBuilder()
        .header("Client-ID", BuildConfig.IGDB_CLIENT_ID)
        .header("Authorization", "Bearer $token")
        .build()

        var response = chain.proceed(request)

        if (response.code == 401) {
            response.close()
            val newToken = runBlocking { tokenProvider.getAccessToken(forceRefresh = true) }
            val newRequest = chain.request().newBuilder()
                .header("Client-ID", BuildConfig.IGDB_CLIENT_ID)
                .header("Authorization", "Bearer $newToken")
                .build()
            response = chain.proceed(newRequest)
        }

        return response
    }
}
```

---

## 7. Tabla de Trazabilidad en el Código Fuente

| Componente / Patrón | Fichero en el Repositorio | Líneas Clave |
| :--- | :--- | :---: |
| Base de datos Room Singleton (`AppDatabase`) | [`AppDatabase.kt`](../app/src/main/java/com/pamn/gamematch/data/local/AppDatabase.kt) | `9 – 29` |
| Operaciones DAO `suspend` (`getAll`, `upsertAll`, `count`, `clear`) | [`GameDao.kt`](../app/src/main/java/com/pamn/gamematch/data/local/GameDao.kt) | `8 – 22` |
| Esquema de entidad SQLite `games` con `cachedAt` | [`GameEntity.kt`](../app/src/main/java/com/pamn/gamematch/data/local/GameEntity.kt) | `6 – 23` |
| Conversor `List<String> ↔ String` delimitado por `;` | [`PlatformsConverter.kt`](../app/src/main/java/com/pamn/gamematch/data/local/PlatformsConverter.kt) | `5 – 15` |
| Mappers bidireccionales `toDomain()` / `toEntity()` | [`GameEntityMapper.kt`](../app/src/main/java/com/pamn/gamematch/data/local/mapper/GameEntityMapper.kt) | `6 – 43` |
| Estrategia *Cache-First (24h)*, *Offline Fallback* y CRUD Firestore | [`GameRepository.kt`](../app/src/main/java/com/pamn/gamematch/data/repository/GameRepository.kt) | `24 – 243` |
| Clientes Retrofit (`Twitch`, `IGDB`, `Steam`) y `HttpLoggingInterceptor` | [`RetrofitClient.kt`](../app/src/main/java/com/pamn/gamematch/data/remote/RetrofitClient.kt) | `15 – 73` |
| Caché de token OAuth2 protegida con `Mutex` | [`IgdbTokenProvider.kt`](../app/src/main/java/com/pamn/gamematch/data/remote/auth/IgdbTokenProvider.kt) | `8 – 40` |
| Interceptor OkHttp con reintento automático ante `401` | [`IgdbAuthInterceptor.kt`](../app/src/main/java/com/pamn/gamematch/data/remote/auth/IgdbAuthInterceptor.kt) | `8 – 31` |
| Contratos REST (`IgdbApiService`, `SteamApiService`, `TwitchAuthApiService`) | [`api/`](../app/src/main/java/com/pamn/gamematch/data/remote/api/) | — |

---

## Documentación Relacionada

* [← Volver al README Principal](../README.md)
* [01 - Arquitectura MVVM y Navegación →](./01-arquitectura-mvvm-y-navegacion.md)
* [02 - Corrutinas, Flujos y Asincronía →](./02-corrutinas-flujos-y-asincronia.md)
* [04 - Patrones de Diseño y Algoritmos →](./04-patrones-de-diseno-y-algoritmos.md)
* [05 - Calidad, SonarQube y Testing →](./05-calidad-sonarqube-y-testing.md)
* [06 - DevOps, GitHub Actions y Despliegue →](./06-devops-github-actions-y-despliegue.md)
* [07 - Interfaz, Accesibilidad y Gestión de Errores →](./07-interfaz-accesibilidad-y-gestion-errores.md)
* [08 - Desarrollo Asistido por Agentes →](./08-desarrollo-asistido-por-agentes.md)
