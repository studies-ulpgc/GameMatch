[← Volver al README Principal](../README.md)

# 08 — Metodología de Desarrollo Asistido por Agentes (SDD + Antigravity)

## Tabla de Contenidos
1. [Enfoque Metodológico: Spec-Driven Development (SDD) con Agentes](#1-enfoque-metodológico-spec-driven-development-sdd-con-agentes)
2. [Arquitectura de Contexto del Agente (`AGENTS.md` y `.opencode/`)](#2-arquitectura-de-contexto-del-agente-agentsmd-y-opencode)
3. [Trazabilidad de Especificaciones Generadas (`.specs/`)](#3-trazabilidad-de-especificaciones-generadas-specs)
4. [Caso de Estudio Real: Sesión de Antigravity para Integración Continua](#4-caso-de-estudio-real-sesión-de-antigravity-para-integración-continua)
5. [Control de Calidad, Verificación Humana y Auditoría](#5-control-de-calidad-verificación-humana-y-auditoría)
6. [Tabla de Trazabilidad en el Repositorio](#6-tabla-de-trazabilidad-en-el-repositorio)

---

## 1. Enfoque Metodológico: Spec-Driven Development (SDD) con Agentes

Durante el desarrollo, refactorización, aseguramiento de calidad y documentación de **GameMatch**, se aplicó una metodología de **Desarrollo Dirigido por Especificaciones (*Spec-Driven Development*, SDD)** utilizando **Antigravity** (entorno agéntico de escritorio) junto con una estructura de contexto persistente versionada en el propio repositorio (`AGENTS.md`, `.opencode/` y `.specs/`).

En lugar de delegar generación de código de forma improvisada, el flujo de trabajo impone un ciclo estricto de **cuatro fases con validación humana obligatoria**:

```mermaid
---
config:
  flowchart:
    curve: basis
    rankSpacing: 60
    nodeSpacing: 35
    diagramPadding: 15
---
flowchart LR
    Step1["1. Contexto<br/>(AGENTS.md + .opencode/)"] --> Step2["2. Especificación<br/>(.specs/&lt;tarea&gt;/spec.md, plan.md, tasks.md)"]
    Step2 --> Step3["3. Aprobación Humana y<br/>Ejecución Incremental"]
    Step3 --> Step4(["4. Auditoría<br/>(Gradle + JUnit + SonarQube)"])
```

---

## 2. Arquitectura de Contexto del Agente (`AGENTS.md` y `.opencode/`)

Para garantizar que el agente respetase la arquitectura MVVM de la aplicación, las restricciones de calidad de SonarQube y la seguridad de credenciales, se diseñó una jerarquía de documentación de contexto en la raíz del proyecto:

### 2.1. Contrato Global del Proyecto ([`AGENTS.md`](../AGENTS.md))

Define las reglas no negociables que el agente debe leer antes de ejecutar cualquier acción:
- **SDD obligatorio antes de editar código:** Prohibición de modificar ficheros fuente sin generar antes `spec.md`, `plan.md` y `tasks.md` y obtener confirmación explícita.
- **Límite estricto de longitud (≤ 250 líneas por fichero `.kt`):** Obligación de dividir pantallas Compose o clases extensas en subcomponentes cohesivos.
- **Seguridad de secretos:** Prohibición absoluta de incluir credenciales reales de IGDB, Twitch o tokens de SonarQube en el código o en la documentación.
- **Comandos de verificación obligatorios:** `./gradlew assembleDebug`, `./gradlew testDebugUnitTest`, `./gradlew connectedDebugAndroidTest` y `./gradlew testDebugUnitTest jacocoTestReport sonar`.

### 2.2. Guías Especializadas, Comandos y Habilidades ([`.opencode/`](../.opencode/))

| Fichero en `.opencode/` | Rol en el Flujo Agéntico |
| :--- | :--- |
| [`.opencode/agents/constitution.md`](../.opencode/agents/constitution.md) | Fronteras de capa (`data/local`, `data/remote`, `data/repository`, `ui/`), inyección de `CoroutineDispatcher` y límite de complejidad ciclomática (≤ 3 niveles). |
| [`.opencode/agents/testing-guide.md`](../.opencode/agents/testing-guide.md) | Protocolo de auditoría de `src/test` (MockK + `MainDispatcherRule`) y creación de pruebas instrumentadas Room en `src/androidTest`. |
| [`.opencode/agents/deployment.md`](../.opencode/agents/deployment.md) | Configuración de JaCoCo, SonarQube local en Docker (`:9000`) y pipeline CI en GitHub Actions. |
| [`.opencode/agents/docs-guide.md`](../.opencode/agents/docs-guide.md) | Estructura académica ULPGC del `README.md` y de los documentos técnicos en `docs/`. |
| [`.opencode/agents/troubleshooting.md`](../.opencode/agents/troubleshooting.md) | Catálogo de resolución rápida ante fallos de `BuildConfig`, `UnconfinedTestDispatcher`, compatibilidad AGP/JaCoCo o Room. |
| [`.opencode/commands/feature.md`](../.opencode/commands/feature.md) | Flujo estandarizado para iniciar cualquier tarea generando su carpeta `.specs/<tarea>/`. |
| [`.opencode/skills/clean-human-code/SKILL.md`](../.opencode/skills/clean-human-code/SKILL.md) | Reglas de estilo natural en Kotlin/Compose y redacción técnica sin muletillas genéricas. |

---

## 3. Trazabilidad de Especificaciones Generadas (`.specs/`)

Cada bloque de mejora técnica ejecutado con Antigravity quedó registrado en el directorio [`.specs/`](../.specs/) mediante tres artefactos auditables (`spec.md`, `plan.md` y `tasks.md`):

| Carpeta en `.specs/` | Objetivo Técnico de la Iteración | Resultado Verificado |
| :--- | :--- | :--- |
| [`.specs/refactor-code-quality/`](../.specs/refactor-code-quality/) | División de pantallas y modales largos (`SwipeScreen`, `GameDetailModal`, `DiscoverScreen`, `ProfileScreen`, `CommunityScreen`) para cumplir ≤ 250 líneas por archivo. | 100 % de los archivos `.kt` por debajo de 250 líneas (máx. 243 líneas) y **0 Bugs** en SonarQube. |
| [`.specs/viewmodel-unit-tests/`](../.specs/viewmodel-unit-tests/) | Ampliación de la batería de pruebas unitarias para los 9 `ViewModel` usando MockK y `MainDispatcherRule`. | Cobertura completa de la capa de presentación en `app/src/test/`. |
| [`.specs/repository-and-dao-tests/`](../.specs/repository-and-dao-tests/) | Pruebas unitarias de `GameRepository` / `SettingsRepository` y pruebas instrumentadas de Room (`GameDaoTest`) con base de datos en memoria. | 103 tests unitarios JVM + 4 tests instrumentados ejecutándose en verde. |
| [`.specs/devops-sonarqube/`](../.specs/devops-sonarqube/) | Integración de JaCoCo XML, `sonar-project.properties`, `local.properties.example` y plugin `org.sonarqube` compatible con AGP 9.4.1. | Quality Gate en estado **`Passed`** en SonarQube local (`http://localhost:9000`). |
| [`.specs/jacoco-compose-exclusions/`](../.specs/jacoco-compose-exclusions/) | Exclusión de vistas UI declarativas puras (`ui/theme`, `ui/components`, `*Screen`, `*Modal`, `*Card`) del denominador de JaCoCo y SonarQube. | Cobertura medida sobre lógica real elevada al **52,3 %**. |
| [`.specs/github-actions/`](../.specs/github-actions/) | Creación del pipeline CI en `.github/workflows/android-ci.yml` con credenciales *dummy* y publicación de artefactos. | Workflow validado localmente (`testDebugUnitTest jacocoTestReport lintDebug assembleDebug`). |

---

## 4. Caso de Estudio Real: Sesión de Antigravity para Integración Continua

Dado que **Antigravity** opera como agente de escritorio en entorno local, se documenta a continuación una transcripción representativa del flujo real de interacción (*Prompt → Planificación SDD → Aprobación Humana → Ejecución y Verificación*):

### Paso 1 — Prompt del Desarrollador
> *"Lee `@AGENTS.md` y `@.opencode/agents/deployment.md`. Crea `.github/workflows/android-ci.yml` usando SDD en `.specs/github-actions/` para ejecutar `testDebugUnitTest`, `jacocoTestReport`, `lintDebug` y `assembleDebug` en push/PR a `main` y `develop`, subiendo los reportes de tests/cobertura y el APK debug como artefactos."*

### Paso 2 — Respuesta del Agente (Fase de Planificación SDD sin editar código)
- El agente inspecciona `AGENTS.md`, `deployment.md`, `gradle/wrapper/gradle-wrapper.properties` (Gradle `9.6.0`) y `libs.versions.toml` (AGP `9.4.1`).
- Genera los tres archivos en `.specs/github-actions/` (`spec.md`, `plan.md`, `tasks.md`), detectando preventivamente que `gradlew` tenía permisos `100644` en Windows (lo que provocaría `Permission denied` en `ubuntu-latest`) y proponiendo `chmod +x gradlew` y la creación de un `local.properties` ficticio (`dummy_id` / `dummy_secret`).
- Detiene la ejecución y solicita confirmación explícita: *"¿Confirmas el plan para proceder con su implementación y verificación?"*

### Paso 3 — Confirmación Humana, Ejecución y Verificación
- Tras la aprobación del desarrollador, el agente ejecuta previamente `.\gradlew.bat testDebugUnitTest jacocoTestReport lintDebug assembleDebug` (`BUILD SUCCESSFUL`, 57 tareas), crea `.github/workflows/android-ci.yml`, marca las tareas en `.specs/github-actions/tasks.md` y verifica la existencia de todas las rutas de artefactos generadas (`app/build/reports/tests`, `app/build/reports/jacoco/jacocoTestReport` y `app/build/outputs/apk/debug/app-debug.apk`).

---

## 5. Control de Calidad, Verificación Humana y Auditoría

Ningún cambio propuesto por el agente se aceptó sin pasar por tres barreras de validación independientes:
1. **Revisión de código y contratos:** Verificación manual de firmas de constructores, inyección de dependencias en `AppContainer` y ausencia de dependencias de Android en los `ViewModel`.
2. **Batería de pruebas automatizadas:** Ejecución completa de los **103 tests unitarios** (`./gradlew testDebugUnitTest`) y pruebas de persistencia SQLite (`./gradlew connectedDebugAndroidTest`).
3. **Auditoría estática en SonarQube:** Validación final mediante `./gradlew testDebugUnitTest jacocoTestReport sonar`, confirmando **0 Bugs (A)**, **0 Vulnerabilities (A)**, **52,3 % de cobertura**, **1,2 % de duplicación** y estado **`Passed`** en el Quality Gate.

---

## 6. Tabla de Trazabilidad en el Repositorio

| Artefacto del Flujo Agéntico | Ubicación en el Proyecto |
| :--- | :--- |
| Reglas globales y comandos obligatorios para agentes | [`AGENTS.md`](../AGENTS.md) |
| Constitución arquitectónica, guías de testing, DevOps y estilo | [`.opencode/agents/`](../.opencode/agents/), [`.opencode/commands/`](../.opencode/commands/), [`.opencode/skills/`](../.opencode/skills/) |
| Historial de especificaciones, planes y tareas SDD | [`.specs/`](../.specs/) |
| Pipeline CI generado bajo SDD | [`.github/workflows/android-ci.yml`](../.github/workflows/android-ci.yml) |
| Suite final de 103 tests unitarios verificados | [`app/src/test/java/com/pamn/gamematch/`](../app/src/test/java/com/pamn/gamematch/) |

---

* [← Volver al README Principal](../README.md)
* [01 - Arquitectura MVVM y Navegación →](./01-arquitectura-mvvm-y-navegacion.md)
* [02 - Corrutinas, Flujos y Asincronía →](./02-corrutinas-flujos-y-asincronia.md)
* [03 - Persistencia Room y APIs REST →](./03-persistencia-room-y-apis-rest.md)
* [04 - Patrones de Diseño y Algoritmos →](./04-patrones-de-diseno-y-algoritmos.md)
* [05 - Calidad, SonarQube y Testing →](./05-calidad-sonarqube-y-testing.md)
* [06 - DevOps, GitHub Actions y Despliegue →](./06-devops-github-actions-y-despliegue.md)
* [07 - Interfaz, Accesibilidad y Gestión de Errores →](./07-interfaz-accesibilidad-y-gestion-errores.md)