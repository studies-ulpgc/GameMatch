[← Volver al README Principal](../README.md)

# 06 — DevOps, GitHub Actions, Seguridad y Despliegue

## Tabla de Contenidos
1. [Pipeline de Integración Continua (GitHub Actions)](#1-pipeline-de-integración-continua-github-actions)
2. [Fases y Artefactos del Workflow CI](#2-fases-y-artefactos-del-workflow-ci)
3. [Seguridad de Credenciales y Aislamiento de Entornos (`BuildConfig`)](#3-seguridad-de-credenciales-y-aislamiento-de-entornos-buildconfig)
4. [Sistema de Diseño Material 3, Tokens Semánticos y Edge-to-Edge](#4-sistema-de-diseño-material-3-tokens-semánticos-y-edge-to-edge)
5. [Análisis Estático Local con SonarQube y Docker](#5-análisis-estático-local-con-sonarqube-y-docker)
6. [Compilación y Despliegue Local del APK](#6-compilación-y-despliegue-local-del-apk)
7. [Automatización Móvil con Fastlane y Pipeline en Jenkins](#7-automatización-móvil-con-fastlane-y-pipeline-en-jenkins)
8. [Tabla de Trazabilidad en el Código Fuente](#8-tabla-de-trazabilidad-en-el-código-fuente)

---

## 1. Pipeline de Integración Continua (GitHub Actions)

El fichero [`.github/workflows/android-ci.yml`](../.github/workflows/android-ci.yml) automatiza la validación de calidad, pruebas unitarias, análisis estático Lint y empaquetado del APK en cada `push` o `pull_request` dirigido a las ramas `main` y `develop`:

```yaml
on:
push:
branches: [main, develop]
pull_request:
branches: [main, develop]
```

El trabajo (`build-and-test`) se ejecuta sobre `ubuntu-latest` con permisos mínimos (`contents: read`), garantizando que ningún cambio rompa la compilación ni degrade la batería de pruebas.

---

## 2. Fases y Artefactos del Workflow CI

```mermaid
flowchart LR
    Checkout["Checkout (v4)"] --> JDK["Temurin JDK 17"]
    JDK --> Gradle["Setup Gradle (v4)"]
    Gradle --> Props["local.properties (CI)"]
    Props --> Tasks["testDebugUnitTest +<br/>jacocoTestReport +<br/>lintDebug + assembleDebug"]
    Tasks --> Artifacts(["Artefactos (3)"])
```

| Paso del Workflow | Acción / Comando | Propósito Técnico |
| :--- | :--- | :--- |
| **Checkout** | `actions/checkout@v4` | Descarga el código fuente del commit o *Pull Request*. |
| **Entorno Java** | `actions/setup-java@v4` (`temurin`, Java `17`) | Configura la JVM requerida por Android Gradle Plugin y Kotlin 2.x. |
| **Caché Gradle** | `gradle/actions/setup-gradle@v4` | Reutiliza dependencias y cachés de compilación entre ejecuciones. |
| **Inyección de propiedades** | Generación de `local.properties` | Crea credenciales *dummy* (`IGDB_CLIENT_ID` / `IGDB_CLIENT_SECRET`) para permitir la compilación sin exponer secretos reales. |
| **Verificación y Build** | `./gradlew testDebugUnitTest jacocoTestReport lintDebug assembleDebug` / `fastlane test` / `fastlane build_demo` | Ejecuta los 103 tests unitarios, calcula cobertura JaCoCo, pasa Android Lint y genera el APK. |
| **Publicación de Artefactos** | `actions/upload-artifact@v4` | Sube tres artefactos descargables desde la interfaz de GitHub Actions. |

### Artefactos Generados en Cada Ejecución

| Artefacto Publicado | Ruta de Origen | Contenido |
| :--- | :--- | :--- |
| **`test-reports`** | `app/build/reports/tests/` | Informes HTML detallados de JUnit 4 por paquete y clase. |
| **`jacoco-coverage-reports`** | `app/build/reports/jacoco/jacocoTestReport/` | Informes XML y HTML de cobertura de código. |
| **`app-debug-apk`** | `app/build/outputs/apk/debug/app-debug.apk` | Paquete instalable Android firmado con clave de depuración. |

---

## 3. Seguridad de Credenciales y Aislamiento de Entornos (`BuildConfig`)

### Gestión Segura de Secretos (0 Secretos en el Repositorio)

Siguiendo la regla **RSPEC-6418** de SonarQube, ninguna clave de API se almacena en el código fuente versionado:
- El archivo `local.properties` (y `google-services.json` en entornos privados) está excluido en `.gitignore`, ofreciendo [`local.properties.example`](../local.properties.example) como plantilla para desarrolladores.
- En [`app/build.gradle.kts`](../app/build.gradle.kts), Gradle lee `IGDB_CLIENT_ID` e `IGDB_CLIENT_SECRET` desde `local.properties` (o propiedades de entorno `-P`) y los inyecta en tiempo de compilación como constantes `BuildConfig`:

```kotlin
// Fragmento de app/build.gradle.kts
val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localProperties.load(localPropertiesFile.inputStream())
}

val igdbClientId = localProperties.getProperty("IGDB_CLIENT_ID")
    ?: (project.findProperty("IGDB_CLIENT_ID") as? String)
    ?: ""
val igdbClientSecret = localProperties.getProperty("IGDB_CLIENT_SECRET")
    ?: (project.findProperty("IGDB_CLIENT_SECRET") as? String)
    ?: ""

buildConfigField("String", "IGDB_CLIENT_ID", "\"$igdbClientId\"")
buildConfigField("String", "IGDB_CLIENT_SECRET", "\"$igdbClientSecret\"")
```

### Aislamiento de Base de Datos por `buildType`

Para evitar que las pruebas durante el desarrollo alteren el catálogo de producción en Cloud Firestore, `app/build.gradle.kts` define colecciones separadas por variante de compilación:

| Variante (`buildType`) | `BuildConfig.GAMES_COLLECTION` | Logging HTTP (`OkHttp`) | Uso |
| :--- | :--- | :--- | :--- |
| **`debug`** | `"games_test"` | `HttpLoggingInterceptor.Level.BODY` | Desarrollo local, pruebas de sincronización IGDB y tests. |
| **`release`** | `"games"` | `HttpLoggingInterceptor.Level.NONE` | Versión final sin trazas de cabeceras OAuth en Logcat. |

---

## 4. Sistema de Diseño Material 3, Tokens Semánticos y Edge-to-Edge

En el paquete [`ui/theme/`](../app/src/main/java/com/pamn/gamematch/ui/theme/), **GameMatch** extiende el sistema de colores estándar de **Material 3** (`darkColorScheme` y `lightColorScheme` inspirados en la paleta de Steam) mediante un proveedor propio de **tokens semánticos** (`LocalSemanticColors` con `staticCompositionLocalOf`):

- **`Color.kt`:** Define las paletas `DarkColorScheme` / `LightColorScheme` junto con la estructura `@Immutable data class SemanticColors` (`DarkSemanticColors` y `LightSemanticColors`) para elementos específicos del dominio (botones de *Like* `#FF2A5F` / *Dislike*, estrellas de valoración, barra de fortaleza de contraseña y degradados de autenticación).
- **`Theme.kt`:** Envuelve la jerarquía Compose en `CompositionLocalProvider(LocalSemanticColors provides semanticColors)` y expone el accesor `@ReadOnlyComposable GameMatchTheme.semanticColors`.
- **Soporte Edge-to-Edge (`MainActivity.kt`):** Sincroniza dinámicamente `SystemBarStyle.dark` / `SystemBarStyle.light` con el estado `isDarkMode` del usuario.

---

## 5. Análisis Estático Local con SonarQube y Docker

Para ejecutar la auditoría completa de calidad y cobertura en local mediante Docker:

```bash
# 1. Levantar servidor local de SonarQube Community Edition
docker run -d --name sonarqube \
-p 9000:9000 \
-v sonarqube_data:/opt/sonarqube/data \
sonarqube:lts-community

# 2. Ejecutar tests unitarios, generar informe XML/HTML de JaCoCo y analizar con SonarQube
./gradlew testDebugUnitTest jacocoTestReport sonar \
-Dsonar.host.url=http://localhost:9000 \
-Dsonar.token=<TOKEN_GENERADO_EN_SONARQUBE>
```

---

## 6. Compilación y Despliegue Local del APK

```bash
# Compilar e instalar variante Debug en emulador o dispositivo físico conectado por ADB
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk

# Generar paquete Release
./gradlew assembleRelease
# Salida: app/build/outputs/apk/release/app-release-unsigned.apk
```

---

## 7. Automatización Móvil con Fastlane y Pipeline en Jenkins

Para desacoplar los comandos de construcción del proveedor CI/CD y facilitar la ejecución tanto en entornos en la nube como autoalojados, se han incorporado dos capas adicionales de automatización:

* **Fastlane (`fastlane/Appfile` y `fastlane/Fastfile`):** Encapsula las tareas recurrentes de Gradle en tres *lanes* reutilizables:
    * `fastlane test`: Ejecuta los tests unitarios JVM (`testDebugUnitTest`), el informe de cobertura (`jacocoTestReport`) y el análisis estático de Android (`lintDebug`).
    * `fastlane sonar`: Lanza la suite de tests junto con la auditoría de calidad en SonarQube.
    * `fastlane build_demo`: Genera el artefacto instalable `app-debug.apk`.
* **Jenkins (`Jenkinsfile`):** Pipeline declarativo multirrama (*Multibranch Pipeline*) validado en contenedor Docker con Android SDK (`SDK 35`), estructurado en cinco etapas (`Checkout`, `Preparar entorno`, `Tests y Cobertura (JaCoCo)`, `Análisis Estático (SonarQube)` con verificación condicional del servidor y `Empaquetar APK Demo` con archivado del binario resultante).

<p align="center">
  <img src="../readme_media/images/jenkins-pipeline-success_part1.png" alt="Ejecución exitosa del pipeline en Jenkins" width="800">
</p>
<p align="center">
  <img src="../readme_media/images/jenkins-pipeline-success_part2.png" alt="Ejecución exitosa del pipeline en Jenkins dentro de develop" width="800">
</p>

---

## 8. Tabla de Trazabilidad en el Código Fuente

| Componente / Configuración | Fichero en el Repositorio | Líneas Clave |
| :--- | :--- | :---: |
| Workflow de Integración Continua | [`.github/workflows/android-ci.yml`](../.github/workflows/android-ci.yml) | Completo |
| Inyección de `IGDB_CLIENT_ID` y `GAMES_COLLECTION` | [`app/build.gradle.kts`](../app/build.gradle.kts) | `24 – 59` |
| Configuración de `jacocoTestReport` y `sonar { ... }` | [`app/build.gradle.kts`](../app/build.gradle.kts) | `107 – 176` |
| Paleta Steam y `SemanticColors` (`LocalSemanticColors`) | [`Color.kt`](../app/src/main/java/com/pamn/gamematch/ui/theme/Color.kt) | `8 – 84` |
| Composable `GameMatchTheme` y `CompositionLocalProvider` | [`Theme.kt`](../app/src/main/java/com/pamn/gamematch/ui/theme/Theme.kt) | `12 – 65` |
| Tipografía Material 3 | [`Type.kt`](../app/src/main/java/com/pamn/gamematch/ui/theme/Type.kt) | `9 – 34` |
| Plantilla de variables locales | [`local.properties.example`](../local.properties.example) | Completo |

---

## Documentación Relacionada

* [← Volver al README Principal](../README.md)
* [01 - Arquitectura MVVM y Navegación →](./01-arquitectura-mvvm-y-navegacion.md)
* [02 - Corrutinas, Flujos y Asincronía →](./02-corrutinas-flujos-y-asincronia.md)
* [03 - Persistencia Room y APIs REST →](./03-persistencia-room-y-apis-rest.md)
* [04 - Patrones de Diseño y Algoritmos →](./04-patrones-de-diseno-y-algoritmos.md)
* [05 - Calidad, SonarQube y Testing →](./05-calidad-sonarqube-y-testing.md)
* [07 - Interfaz, Accesibilidad y Gestión de Errores →](./07-interfaz-accesibilidad-y-gestion-errores.md)
* [08 - Desarrollo Asistido por Agentes →](./08-desarrollo-asistido-por-agentes.md)
