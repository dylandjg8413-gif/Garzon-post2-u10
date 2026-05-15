Unidad 10 - Post Contenido 2: Automatización de Entrega y Despliegue Continuo

Implementación de un flujo automatizado para la distribución y monitoreo de una aplicación Android utilizando Jenkins, Firebase App Distribution, Crashlytics y Semantic Release.

Este repositorio amplía la solución desarrollada en el Post Contenido 1 incorporando:

3 pipelines automatizados en Jenkins (develop, staging, release).
Integración continua ejecutada automáticamente en cada merge hacia develop.
Gestión dinámica de funcionalidades mediante Firebase Remote Config.
Reportes automáticos de fallos usando Firebase Crashlytics.
Versionamiento automático utilizando Semantic Release y Conventional Commits.

Flujo completo del sistema

[Developer]
    | git commit -m "feat: ..."
    v
[Repositorio GitHub]
    | merge/push hacia develop
    v
[Jenkins Pipeline]
    | Stage 1: Checkout + Gradle Build
    | Stage 2: Lint + Unit Tests
    | Stage 3: Generación APK/AAB firmado
    | Stage 4: Firebase App Distribution
    | Stage 5: Semantic Release
    v
[Firebase App Distribution]
    | testers internos descargan build beta
    v
[Firebase Remote Config]
    | habilita/deshabilita funcionalidades en runtime
    v
[Usuarios Finales]
    | Crashlytics captura errores en producción

Estructura del repositorio
.
├── .github/
│   └── workflows/
│       └── android-quality.yml         # Validaciones de calidad
├── Jenkinsfile                         # Pipeline CI/CD principal
├── .releaserc.json                     # Configuración Semantic Release
├── .gitignore                          # Exclusión de archivos sensibles
├── README.md
├── app/
│   ├── build.gradle.kts               # Configuración Android/Firebase
│   ├── google-services.json.example   # Plantilla Firebase
│   └── src/main/java/com/example/mobileops/
│       ├── MainActivity.kt
│       ├── FeatureManager.kt
│       ├── CrashHandler.kt
│       └── RemoteConfigService.kt
├── firebase/
│   └── remote_config_defaults.xml
├── screenshots/
│   ├── checkpoint1.png
│   ├── checkpoint2.png
│   └── checkpoint3.png
├── gradle/
├── build.gradle.kts
├── settings.gradle.kts
└── gradlew

Requisitos previos

Android Studio Hedgehog o superior.
JDK 17 instalado.
Jenkins configurado localmente o en servidor.
Cuenta Firebase con:
Firebase App Distribution.
Firebase Crashlytics.
Firebase Remote Config.
Node.js 20+ para Semantic Release.
Git instalado y configurado.
Configuración inicial (paso a paso)



1. Configurar Firebase

Descargar desde Firebase Console:

google-services.json

Ubicarlo en:

app/google-services.json

2. Configurar Jenkins

Crear un nuevo Pipeline Job y conectar el repositorio GitHub.

Agregar variables de entorno:

Variable	Descripción
ANDROID_KEYSTORE	Ruta del keystore
KEYSTORE_PASSWORD	Contraseña del keystore
KEY_ALIAS	Alias de la clave
KEY_PASSWORD	Contraseña de la clave
FIREBASE_TOKEN	Token Firebase CLI
GITHUB_TOKEN	Token para Semantic Release
4. Instalar dependencias Node.js
npm install
5. Ejecutar pruebas localmente
./gradlew lint
./gradlew test
Configuración del pipeline Jenkins
Jenkinsfile

El pipeline ejecuta automáticamente:

1. Checkout del proyecto
2. Compilación Gradle
3. Validación estática (lint)
4. Unit Testing
5. Firma del APK/AAB
6. Distribución Firebase
7. Publicación de versión automática
Firebase Remote Config

Se implementó el parámetro:

enable_new_dashboard

Configuración:

Propiedad	Valor
Tipo	Boolean
Valor por defecto	false

Condición configurada:

Usuarios beta <= 15%
Funcionamiento en la aplicación

RemoteConfigService.kt realiza:

Firebase.remoteConfig.fetchAndActivate()

MainActivity.kt valida:

if(featureManager.isDashboardEnabled()) {
    openNewDashboard()
} else {
    openLegacyDashboard()
}
Firebase Crashlytics

La aplicación registra automáticamente:

Crashes fatales.
Excepciones controladas.
Logs personalizados.
Información de dispositivos.

Ejemplo:

FirebaseCrashlytics.getInstance().log("Usuario autenticado")
Semantic Release y Conventional Commits

Formato obligatorio de commits:

tipo(scope): descripcion

Ejemplos válidos:

feat(auth): agregar login biometrico
fix(api): corregir timeout en peticiones
docs(readme): actualizar instrucciones CI/CD
ci(jenkins): integrar despliegue automatico
Reglas de versionamiento
Tipo	Incremento
feat	MINOR
fix	PATCH
BREAKING CHANGE	MAJOR
docs	Sin cambio
chore	Sin cambio
Configuración Semantic Release

Archivo:

.releaserc.json

Plugins utilizados:

[
  "@semantic-release/commit-analyzer",
  "@semantic-release/release-notes-generator",
  "@semantic-release/changelog",
  "@semantic-release/github"
]
Distribución automática

Firebase App Distribution envía builds automáticamente a:

Equipo QA.
Testers internos.
Grupo beta.

Comando utilizado:

firebase appdistribution:distribute app-release.apk
Evidencias / Checkpoints

Checkpoint 1 - Jenkins configurado
Jenkinsfile funcionando.
Build automático ejecutándose correctamente.
Pipeline dividido por stages.

Validación de pruebas y lint exitosa.
Evidencia
Build SUCCESS en Jenkins Dashboard

Checkpoint 2 - Firebase integrado
Firebase App Distribution operativo.
Remote Config conectado.
Crashlytics registrando eventos.
Feature flags funcionando dinámicamente.
Evidencia
Remote Config alternando vistas en runtime

Checkpoint 3 - Versionamiento automatizado
Semantic Release generando versiones automáticamente.
Conventional Commits validados.
Changelog actualizado automáticamente.
Releases publicados en GitHub.

Evidencia
Release v1.2.0 generado automaticamente
Comandos útiles

Ejecutar pruebas
./gradlew test
Ejecutar lint
./gradlew lint
Generar release local
./gradlew assembleRelease
Validar commit manualmente
echo "feat: agregar dashboard" | npx commitlint
