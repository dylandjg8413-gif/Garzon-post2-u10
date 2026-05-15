# Unidad 10 - Post Contenido 2: CI/CD, Publicacion y Operacion

Automatizacion del proceso de publicacion de una aplicacion Android usando
**Fastlane**, **GitHub Actions**, **Firebase Remote Config** y **Conventional Commits**.

Este repositorio extiende el pipeline construido en el Post Contenido 1
agregando:

- 3 lanes de Fastlane (`beta`, `production`, `promote_to_beta`).
- Pipeline de GitHub Actions que invoca `bundle exec fastlane beta` en cada
  push a `main`.
- Feature flag `new_home_screen_enabled` controlado desde Firebase Remote Config
  para alternar entre la pantalla legacy y la nueva home en runtime.
- Versionamiento por Conventional Commits (`feat`, `fix`, `chore`...).

---

## Flujo end-to-end

```
[developer]
    |  git commit -m "feat: ..."  (commitlint valida formato)
    v
[GitHub main]
    |  push
    v
[GitHub Actions]
    |  Job 1: lint + test + quality gate (cobertura >= 60%)
    |  Job 2: Ruby + Fastlane
    |          - decodifica Keystore y service account de Play
    |          - bundle exec fastlane beta
    v
[Fastlane beta lane]
    |  gradle bundle Release   -> AAB firmado
    |  upload_to_play_store    -> track "internal"
    v
[Google Play Console - Internal Testing]
    |  (manual) bundle exec fastlane production    -> rollout 5% a produccion
    v
[Usuarios en produccion]
    |  Firebase Remote Config evalua condicion (10% audience)
    v
[App]   isNewHomeEnabled ?  NewHomeScreen  :  LegacyHomeScreen
```

---

## Estructura del repositorio

```
.
├── .commitlintrc.json              # Reglas de Conventional Commits
├── .github/workflows/android-ci.yml# Pipeline GitHub Actions (lint + test + Fastlane)
├── .gitignore                      # Excluye keystore, credenciales y artefactos
├── Gemfile                         # Dependencias de Fastlane via Bundler
├── Gemfile.lock                    # Versiones pinned (commiteado para reproducibilidad)
├── README.md
├── app/                            # Modulo Android
│   ├── build.gradle.kts            # Plugins: google-services + firebase-config
│   ├── google-services.json.example# Plantilla; reemplazar por archivo real (no commitear)
│   └── src/main/java/com/example/cicdapp/
│       ├── Calculator.kt
│       ├── MainActivity.kt         # Decide layout segun feature flag
│       └── MainViewModel.kt        # Lee Firebase Remote Config
├── fastlane/
│   ├── Appfile                     # package_name + ruta a service account
│   └── Fastfile                    # 3 lanes con desc
├── screenshots/                    # Evidencias de los checkpoints
└── build.gradle.kts, settings.gradle.kts, gradlew, ...
```

---

## Requisitos previos

- Ruby 3.0+ (`ruby --version`).
- Bundler (`gem install bundler`).
- JDK 17.
- Firebase CLI autenticado (`firebase login`).
- Cuenta de Google Play Console con la app `com.example.cicdapp` creada y al
  menos una version publicada manualmente.
- Service account de Google Play API con permisos de "Release Manager" (archivo
  JSON descargado desde Google Cloud Console).

---

## Configuracion local (paso a paso)

1. **Instalar gemas**

   ```bash
   bundle install
   ```

2. **Colocar credenciales (NO commitear)**

   - `fastlane/google-play-credentials.json` <- service account de Google Play.
   - `app/google-services.json` <- descargado de la consola de Firebase
     para el package `com.example.cicdapp`. Usar `google-services.json.example`
     como plantilla.
   - `release-key.jks` en la raiz <- keystore para firmar el AAB.

3. **Variables de entorno requeridas para las lanes de Fastlane**

   | Variable             | Descripcion                                          |
   |----------------------|------------------------------------------------------|
   | `KEYSTORE_PATH`      | Ruta absoluta a `release-key.jks`.                   |
   | `KEYSTORE_PASS`      | Contrasena del keystore.                             |
   | `KEY_ALIAS`          | Alias de la clave dentro del keystore.               |
   | `KEY_PASS`           | Contrasena de la clave.                              |
   | `SLACK_WEBHOOK_URL`  | (Opcional) Webhook para la notificacion en `beta`.   |

4. **Listar lanes disponibles**

   ```bash
   bundle exec fastlane lanes
   ```

   Salida esperada (Checkpoint 1):

   ```
   ----- android -----
   ----- beta -----            Distribuir build de prueba a Internal Testing
   ----- production -----      Publicar en produccion con staged rollout al 5%
   ----- promote_to_beta ----- Promover el build actual de internal a beta
   ```

5. **Ejecutar una lane**

   ```bash
   bundle exec fastlane beta            # publica a Internal Testing
   bundle exec fastlane production      # rollout 5% en produccion (manual)
   bundle exec fastlane promote_to_beta # promueve internal -> beta al 100%
   ```

---

## GitHub Secrets requeridos

| Secret                       | Descripcion                                                              |
|------------------------------|--------------------------------------------------------------------------|
| `KEYSTORE_BASE64`            | `release-key.jks` codificado en Base64 (`base64 -w 0 release-key.jks`).  |
| `KEYSTORE_PASS`              | Contrasena del keystore.                                                 |
| `KEY_ALIAS`                  | Alias dentro del keystore.                                               |
| `KEY_PASS`                   | Contrasena de la clave.                                                  |
| **`PLAY_CREDENTIALS_BASE64`**| `google-play-credentials.json` codificado en Base64. Se decodifica en CI a `fastlane/google-play-credentials.json` para que Fastlane supply lo consuma. |
| `FIREBASE_APP_ID` (opc.)     | App ID de Firebase si ademas distribuyes con App Distribution.           |
| `FIREBASE_TOKEN` (opc.)      | Token CLI para Firebase App Distribution.                                |
| `SLACK_WEBHOOK_URL` (opc.)   | Webhook para notificaciones desde la lane `beta`.                        |

Generar `PLAY_CREDENTIALS_BASE64`:

```bash
base64 -w 0 fastlane/google-play-credentials.json | clip   # Linux/WSL
# o en macOS:
base64 -i fastlane/google-play-credentials.json | pbcopy
```

---

## Activacion del Feature Flag

1. Ir a la **consola de Firebase** > proyecto > Remote Config.
2. Crear el parametro:
   - **Nombre**: `new_home_screen_enabled`
   - **Tipo**: Boolean
   - **Valor por defecto**: `false`
3. Agregar una **condicion**:
   - **Nombre**: `rollout_10_percent`
   - **Aplica a**: `Random percentile of users <= 10%`
   - **Valor del parametro bajo esa condicion**: `true`
4. **Publicar cambios**.

En la app:

- `MainViewModel` llama a `setDefaultsAsync` con `false` y luego `fetchAndActivate`.
- `MainActivity.onCreate` consulta `viewModel.isNewHomeEnabled` y elige el
  layout (`activity_main` legacy vs `activity_main_new`).

---

## Conventional Commits y versionamiento

Todos los mensajes a `main` deben seguir el formato:

```
<tipo>(<scope opcional>): <descripcion en imperativo, < 72 chars>

<cuerpo opcional>
```

Tipos permitidos e impacto en versionado semantico (`MAJOR.MINOR.PATCH`):

| Tipo        | Impacto SemVer | Ejemplo                                                                 |
|-------------|----------------|-------------------------------------------------------------------------|
| `feat`      | **MINOR**      | `feat: agregar lane production con staged rollout al 5%`               |
| `fix`       | **PATCH**      | `fix: corregir lectura de versionCode cuando track internal esta vacio`|
| `feat!` o `BREAKING CHANGE:` en el cuerpo | **MAJOR** | `feat!: migrar a Play App Signing v2`                  |
| `chore`     | sin bump       | `chore: actualizar Gemfile.lock`                                       |
| `docs`      | sin bump       | `docs: documentar secrets adicionales en README`                       |
| `ci`        | sin bump       | `ci: integrar lane beta en workflow android-ci.yml`                    |
| `refactor`  | sin bump       | `refactor: extraer logica de Remote Config a MainViewModel`            |

Validacion local con commitlint:

```bash
npm install --save-dev @commitlint/cli @commitlint/config-conventional
echo "feat: prueba" | npx commitlint
```

---

## Evidencias / Checkpoints

### Checkpoint 1 - Fastlane configurado

- Directorio `fastlane/` con `Appfile` y `Fastfile`.
- `bundle exec fastlane lanes` lista las 3 lanes con `desc`.
- `Gemfile.lock` commiteado.
- `*.jks` y `google-play-credentials.json` en `.gitignore`, NO en el repo.

![Checkpoint 1 - lanes](screenshots/checkpoint1-fastlane-lanes.png)

### Checkpoint 2 - Feature flag implementado

- SDK Firebase Remote Config integrado (`firebase-bom:33.0.0`).
- Parametro `new_home_screen_enabled` creado con default `false` y condicion al 10%.
- App muestra **Legacy** cuando flag es `false`, **New** cuando es `true`.

![Checkpoint 2 - Firebase Remote Config](screenshots/checkpoint2-firebase-remote-config.png)

### Checkpoint 3 - Versionamiento y documentacion

- Fastfile tiene las 3 lanes con `desc`.
- Este README documenta el flujo completo (commit -> pipeline -> Fastlane -> Play Store -> Feature Flag).
- Repositorio con al menos 3 commits en formato Conventional Commits.
- Pipeline ejecutando `bundle exec fastlane beta` exitosamente.

![Checkpoint 3 - Pipeline Fastlane](screenshots/checkpoint3-pipeline-fastlane.png)

---

## Comandos utiles

```bash
# Verificar formato del Fastfile
bundle exec fastlane lanes

# Ejecutar lane localmente (requiere credenciales reales)
bundle exec fastlane beta

# Validar commit ad-hoc
echo "feat: mensaje" | npx commitlint --extends @commitlint/config-conventional
```
