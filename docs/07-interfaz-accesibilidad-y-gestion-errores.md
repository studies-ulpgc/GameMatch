[← Volver al README Principal](../README.md)

# 07 — Interfaz Material 3, Internacionalización, Accesibilidad y Gestión de Errores

## Tabla de Contenidos
1. [Sistema de Diseño Material 3 y Tokens Semánticos (`GameMatchTheme`)](#1-sistema-de-diseño-material-3-y-tokens-semánticos-gamematchtheme)
2. [Arquitectura de Componentes Reutilizables y Previsualizaciones (`@Preview`)](#2-arquitectura-de-componentes-reutilizables-y-previsualizaciones-preview)
3. [Internacionalización Dinámica (`values` / `values-en` y `LocaleManager`)](#3-internacionalización-dinámica-values--values-en-y-localemanager)
4. [Accesibilidad y Diseño Inclusivo (TalkBack, Contraste y Feedback)](#4-accesibilidad-y-diseño-inclusivo-talkback-contraste-y-feedback)
5. [Gestión Centralizada de Estados de Carga, Vacío y Error (`UiText`)](#5-gestión-centralizada-de-estados-de-carga-vacío-y-error-uitext)
6. [Validación Progresiva de Formularios y Retroalimentación al Usuario](#6-validación-progresiva-de-formularios-y-retroalimentación-al-usuario)
7. [Tabla de Trazabilidad en el Código Fuente](#7-tabla-de-trazabilidad-en-el-código-fuente)

---

## 1. Sistema de Diseño Material 3 y Tokens Semánticos (`GameMatchTheme`)

**GameMatch** implementa una interfaz 100 % declarativa construida sobre **Jetpack Compose** y **Material Design 3**, con una identidad visual inspirada en la estética de Steam y soporte completo para **modo oscuro y modo claro** conmutables en tiempo real.

En [`Color.kt`](../app/src/main/java/com/pamn/gamematch/ui/theme/Color.kt) y [`Theme.kt`](../app/src/main/java/com/pamn/gamematch/ui/theme/Theme.kt), el sistema de color se estructura en dos niveles:
1. **Esquemas estándar de Material 3 (`DarkColorScheme` y `LightColorScheme`):** Configuran los roles base (`primary`, `background`, `surface`, `surfaceVariant`, `onSurfaceVariant`) garantizando contraste óptimo tanto sobre fondo oscuro (`#171A21`) como sobre fondo claro (`#F3F4F6`).
2. **Tokens semánticos personalizados (`SemanticColors` con `CompositionLocalProvider`):** Extienden Material 3 mediante `LocalSemanticColors` (`staticCompositionLocalOf`) para proporcionar colores específicos del dominio que no existen en la paleta estándar (botones de *Like* `#FF2A5F` / *Dislike*, estrellas de valoración `#FFC107`, indicadores de fortaleza de contraseña y degradados de autenticación).

```kotlin
// app/src/main/java/com/pamn/gamematch/ui/theme/Theme.kt
object GameMatchTheme {
    val semanticColors: SemanticColors
    @Composable
    @ReadOnlyComposable
    get() = LocalSemanticColors.current
}

@Composable
fun GameMatchTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
```

---

## 2. Arquitectura de Componentes Reutilizables y Previsualizaciones (`@Preview`)

### Patrón *Stateful Screen + Stateless Content* y `@Preview`

Las pantallas principales desacoplan la obtención del `ViewModel` de la representación visual pura (por ejemplo, `SwipeScreen` → `SwipeScreenContent` y `ProfileScreen` → `ProfileScreenContent`). Gracias a este diseño *stateless*, los componentes aceptan directamente un objeto `UiState` inmutable y lambdas de eventos, permitiendo renderizar previsualizaciones interactivas en Android Studio sin requerir conexión a Firebase ni emulador:

```kotlin
// app/src/main/java/com/pamn/gamematch/ui/swipe/SwipeScreen.kt
@Preview(showBackground = true, widthDp = 360, heightDp = 600)
@Composable
fun SwipeScreenPreview() {
    SwipeScreenContent(
        uiState = SwipeUiState(
            isLoadingCatalog = false,
            gameList = SwipePreviewData.samplePreviewGames
        )
    )
}
```

De igual modo, componentes clave como [`GameCard.kt`](../app/src/main/java/com/pamn/gamematch/ui/swipe/GameCard.kt) (`@Preview fun GameCardPreview()`) utilizan datos de muestra aislados (`SwipePreviewData`) para validar tipografías, degradados y insignias directamente en el editor visual de Android Studio.

### Catálogo de Componentes Compartidos (`ui/components/`)

Para evitar duplicación de código (manteniendo la duplicación global en SonarQube en **1,2 %**) y garantizar coherencia visual entre pantallas, el paquete `ui/components/` centraliza widgets reutilizables:

| Componente | Fichero | Reutilizado en |
| :--- | :--- | :--- |
| **`GameCard` (modo normal y `compact = true`)** | [`GameCard.kt`](../app/src/main/java/com/pamn/gamematch/ui/swipe/GameCard.kt) | `SwipeScreen` (tarjetas deslizables) y `FavoritesScreen` (cuadrícula de 2 columnas). |
| **`AppearanceSettingsCard`** | [`SettingsComponents.kt`](../app/src/main/java/com/pamn/gamematch/ui/components/SettingsComponents.kt) | `ProfileScreen` (conmutador de tema oscuro y selector de idioma ES/EN). |
| **`PriceRangeCard`, `OnlyReleasedCard`, `GenreSelectorSection`** | [`SettingsComponents.kt`](../app/src/main/java/com/pamn/gamematch/ui/components/SettingsComponents.kt) | `OnboardingScreen` y `ProfileEditSection`. |
| **`SearchBarField`** | [`SearchBarField.kt`](../app/src/main/java/com/pamn/gamematch/ui/components/SearchBarField.kt) | `DiscoverScreen` y pestañas de `CommunityScreen` (salas y jugadores). |
| **`ProfileAvatar` y `AvatarSelectionDialog`** | [`ProfileAvatar.kt`](../app/src/main/java/com/pamn/gamematch/ui/components/ProfileAvatar.kt) | `OnboardingScreen` y `ProfileScreen` (avatares DiceBear o selector de galería con `ActivityResultContracts.GetContent`). |
| **`StarRatingDisplay` y `StarRatingSelector`** | [`StarRatingComponents.kt`](../app/src/main/java/com/pamn/gamematch/ui/components/StarRatingComponents.kt) | `GameDetailModal` y `GameDetailScreen` (visualización y selección interactiva de 1 a 5 estrellas). |
| **`UsernameField` y `BirthYearField`** | [`FormFields.kt`](../app/src/main/java/com/pamn/gamematch/ui/components/FormFields.kt) | `OnboardingScreen` y `ProfileEditSection`. |

---

## 3. Internacionalización Dinámica (`values` / `values-en` y `LocaleManager`)

**GameMatch** ofrece soporte bilingüe completo en **Español (`es`, por defecto)** e **Inglés (`en`)** mediante recursos externalizados y cambio de idioma en caliente sin reiniciar manualmente la aplicación:

1. **Externalización de cadenas (`res/values/strings.xml` y `res/values-en/strings.xml`):** Todos los literales visibles, mensajes de validación, etiquetas de navegación y descripciones de accesibilidad están definidos en ambos ficheros XML (por ejemplo, `nav_discover`: *"Descubrir"* / *"Discover"*, `onboarding_title`: *"¡Bienvenido a GameMatch!"* / *"Welcome to GameMatch!"*).
2. **Cambio de idioma en tiempo real (`AppCompatDelegate.setApplicationLocales`):** A través de [`LocaleManager.kt`](../app/src/main/java/com/pamn/gamematch/utils/LocaleManager.kt) y [`LocaleUtils.kt`](../app/src/main/java/com/pamn/gamematch/utils/LocaleUtils.kt), al pulsar el selector de idioma en `AppearanceSettingsCard`, `AppSettingsViewModel` actualiza el estado, invoca `AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(normalized))` y persiste la preferencia en Cloud Firestore (`SettingsRepository.saveLanguage`).
3. **Localización dinámica de géneros de la API (`GenreUtils.kt`):** Dado que IGDB devuelve los géneros en inglés (*"Role-playing (RPG)"*, *"Shooter"*, *"Adventure"*), `GenreUtils.getLocalizedGenre(...)` los traduce dinámicamente al idioma activo de la interfaz mediante `stringResource(...)` y elimina duplicados tras la traducción (`.distinct()`).
4. **Formateo localizado de precios (`PriceFormatter.kt` y `priceLabel`):** Formatea valores numéricos en euros (`"19,99 €"`) y traduce estados especiales mediante recursos (`R.string.game_price_free` para `0.0 €` y `R.string.game_price_not_available` cuando `price == null`).

---

## 4. Accesibilidad y Diseño Inclusivo (TalkBack, Contraste y Feedback)

El diseño de la interfaz incorpora prácticas de accesibilidad nativa en Jetpack Compose:

- **Etiquetas semánticas para lectores de pantalla (TalkBack):** Todos los controles interactivos basados en iconos incorporan descripciones localizadas mediante `contentDescription` (por ejemplo, `R.string.discover_search_cd` y `R.string.discover_search_clear` en `SearchBarField`, `R.string.community_fab_create` en el botón flotante de creación de salas, `R.string.favorites_info` / `R.string.favorites_remove` en las tarjetas de favoritos, y `starContentDescription(starIndex)` en `StarRatingSelector`).
- **Distinción entre iconos decorativos y accionables:** Los iconos puramente acompañantes de texto (como los iconos junto a etiquetas en `AppearanceSettingsCard` o `UsernameField`) declaran explícitamente `contentDescription = null` para evitar lecturas redundantes en TalkBack.
- **Legibilidad sobre imágenes dinámicas:** En [`GameCard.kt`](../app/src/main/java/com/pamn/gamematch/ui/swipe/GameCard.kt), las carátulas de videojuegos incluyen un degradado vertical (`Brush.verticalGradient`) de opacidad progresiva (`0.65f → 0.95f → 1.0f`) detrás del título, género e insignias de precio/estado, asegurando contraste suficiente con independencia de los colores de la carátula.
- **Alternativas táctiles a gestos de arrastre:** En `SwipeScreen`, además del gesto horizontal (`detectHorizontalDragGestures`), se proporcionan botones explícitos (`SwipeActionButtons`) para *Dislike*, *Deshacer*, *Información* y *Like*, garantizando plena operabilidad para usuarios con movilidad reducida.
- **Principios de usabilidad e interacción (Reglas de Oro de Shneiderman):** El diseño de interfaz aplica criterios fundamentales de interacción persona-ordenador (HCI) como la **consistencia visual** (patrón unificado de tarjetas `GameCard` y tokens Material 3), los **atajos para usuarios frecuentes** (gestos táctiles de *swipe* combinados con botones explícitos alternativos), la **retroalimentación informativa inmediata** (*Snackbars* de confirmación, indicadores de carga y validación progresiva), la **reversibilidad de acciones** (botón *Undo* en *Swipe* y opción de deshacer al eliminar un favorito) y la **reducción de carga de memoria a corto plazo** mediante iconografía reconocible y etiquetas localizadas.

---

## 5. Gestión Centralizada de Estados de Carga, Vacío y Error (`UiText`)

### Abstracción `UiText` para mensajes desacoplados de `Context`

Para emitir mensajes de error o confirmación desde los `ViewModel` sin acoplarlos a `android.content.Context` (manteniendo los `ViewModel` 100 % testables en JUnit4), [`UiText.kt`](../app/src/main/java/com/pamn/gamematch/utils/UiText.kt) implementa una jerarquía sellada (`sealed class UiText`):

```kotlin
// app/src/main/java/com/pamn/gamematch/utils/UiText.kt
sealed class UiText {
    data class DynamicString(val value: String) : UiText()

    class StringResource(
        @param:StringRes val resId: Int,
        vararg val args: Any
    ) : UiText()

    data class StringResourceWithSuffix(
        @param:StringRes val resId: Int,
        val suffix: String
    ) : UiText()

    @Composable
    fun asString(): String = when (this) {
        is DynamicString -> value
        is StringResource -> stringResource(resId, *args)
        is StringResourceWithSuffix -> stringResource(resId) + suffix
    }

    fun asString(context: Context): String = when (this) {
        is DynamicString -> value
        is StringResource -> context.getString(resId, *args)
        is StringResourceWithSuffix -> context.getString(resId) + suffix
    }
}
```

### Estados Explícitos en la Interfaz (`Loading`, `Empty`, `Error`, `Success`)

Todas las pantallas asíncronas gestionan de forma explícita los cuatro estados posibles del ciclo de datos:
- **Estado de carga (`Loading`):** Indicadores `CircularProgressIndicator` centrados (`FavoritesScreen`, `SwipeScreen`, `DiscoverScreen`, `ProfileScreen`) y deshabilitación de botones durante operaciones críticas (`isSaving`, `isActionInProgress`).
- **Estado vacío (`Empty`):** Mensajes informativos claros y acciones de recuperación (`SwipeEmptyState` con botón de recarga, `R.string.favorites_empty`, `R.string.discover_empty`).
- **Estado de error con reintento (`Error`):** En pantallas como `FavoritesScreen` o las pestañas de `CommunityScreen`, ante un fallo de red se muestra el mensaje localizado (`state.message.asString()`) acompañado de un botón de reintento (`R.string.favorites_retry` → `viewModel::loadLikedGames`).
- **Confirmaciones con opción de deshacer (`Snackbar` / `Toast`):** En `FavoritesScreen`, eliminar un título dispara un `Snackbar` con acción `R.string.favorites_undo` (`SnackbarResult.ActionPerformed`) que restaura inmediatamente el juego mediante `viewModel.addFavorite(game)`.

---

## 6. Validación Progresiva de Formularios y Retroalimentación al Usuario

En [`FormFields.kt`](../app/src/main/java/com/pamn/gamematch/ui/components/FormFields.kt), los campos de entrada (`UsernameField` y `BirthYearField`) combinan `Modifier.onFocusChanged` con las funciones de [`ValidationUtils.kt`](../app/src/main/java/com/pamn/gamematch/utils/ValidationUtils.kt) para ofrecer **validación progresiva no intrusiva**:
- Los errores de campo obligatorio (`showRequired`) no se muestran mientras el usuario aún no ha interactuado con el campo (`touched`), activándose al perder el foco o al pulsar el botón de envío (`forceShowError`).
- En `BirthYearField`, `ValidationUtils.isBirthYearPrefixValid(...)` valida prefijos parciales de 1 a 3 dígitos mientras el usuario escribe, evitando marcar en rojo un año válido antes de que termine de introducir los 4 dígitos.

---

## 7. Tabla de Trazabilidad en el Código Fuente

| Aspecto de UI / Accesibilidad / Errores | Fichero en el Repositorio | Líneas Clave |
| :--- | :--- | :---: |
| Paleta Steam Dark/Light y `SemanticColors` | [`Color.kt`](../app/src/main/java/com/pamn/gamematch/ui/theme/Color.kt) | `8 – 84` |
| `GameMatchTheme` y `CompositionLocalProvider` | [`Theme.kt`](../app/src/main/java/com/pamn/gamematch/ui/theme/Theme.kt) | `42 – 65` |
| Recursos bilingües Español / Inglés | [`values/strings.xml`](../app/src/main/res/values/strings.xml) y [`values-en/strings.xml`](../app/src/main/res/values-en/strings.xml) | Completo |
| Control de idioma en caliente (`LocaleManager` / `LocaleUtils`) | [`LocaleManager.kt`](../app/src/main/java/com/pamn/gamematch/utils/LocaleManager.kt), [`LocaleUtils.kt`](../app/src/main/java/com/pamn/gamematch/utils/LocaleUtils.kt) | Completo |
| Jerarquía sellada `UiText` para mensajes desacoplados | [`UiText.kt`](../app/src/main/java/com/pamn/gamematch/utils/UiText.kt) | `8 – 34` |
| Previsualizaciones `@Preview` y patrón *Stateless Content* | [`SwipeScreen.kt`](../app/src/main/java/com/pamn/gamematch/ui/swipe/SwipeScreen.kt), [`GameCard.kt`](../app/src/main/java/com/pamn/gamematch/ui/swipe/GameCard.kt) | `48 – 133`, `145 – 159` |
| Componentes compartidos con accesibilidad (`SearchBarField`, `StarRatingSelector`, `ProfileAvatar`, `FormFields`) | [`ui/components/`](../app/src/main/java/com/pamn/gamematch/ui/components/) | Completo |
| Estados `Loading / Empty / Error / Success` y `Snackbar` con *Undo* | [`FavoritesScreen.kt`](../app/src/main/java/com/pamn/gamematch/ui/favorites/FavoritesScreen.kt) | `74 – 145` |

---

## Documentación Relacionada

* [← Volver al README Principal](../README.md)
* [01 - Arquitectura MVVM y Navegación →](./01-arquitectura-mvvm-y-navegacion.md)
* [02 - Corrutinas, Flujos y Asincronía →](./02-corrutinas-flujos-y-asincronia.md)
* [03 - Persistencia Room y APIs REST →](./03-persistencia-room-y-apis-rest.md)
* [04 - Patrones de Diseño y Algoritmos →](./04-patrones-de-diseno-y-algoritmos.md)
* [05 - Calidad, SonarQube y Testing →](./05-calidad-sonarqube-y-testing.md)
* [06 - DevOps, GitHub Actions y Despliegue →](./06-devops-github-actions-y-despliegue.md)
* [08 - Desarrollo Asistido por Agentes →](./08-desarrollo-asistido-por-agentes.md)

