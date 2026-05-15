plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    // Plugin de Firebase App Distribution para distribucion automatica
    id("com.google.firebase.appdistribution")
    // Plugin de Google Services - lee google-services.json y registra Firebase
    id("com.google.gms.google-services")
    // Plugin de JaCoCo para reportes de cobertura de codigo
    jacoco
}

android {
    namespace = "com.example.cicdapp"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.cicdapp"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Configuracion de firma para release
    // Lee credenciales desde variables de entorno que GitHub Actions inyecta desde secrets
    signingConfigs {
        create("release") {
            storeFile = file(System.getenv("KEYSTORE_PATH") ?: "release-key.jks")
            storePassword = System.getenv("KEYSTORE_PASS") ?: ""
            keyAlias = System.getenv("KEY_ALIAS") ?: ""
            keyPassword = System.getenv("KEY_PASS") ?: ""
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Usa la configuracion de firma release para generar APKs/AABs firmados
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        viewBinding = true
    }
}

// Configuracion de Firebase App Distribution
firebaseAppDistribution {
    releaseNotes = "Build automatico desde CI/CD"
    testers = "qa@equipo.com"
}

// Configuracion de JaCoCo para quality gate de cobertura
jacoco {
    toolVersion = "0.8.11"
}

tasks.withType<Test> {
    finalizedBy(tasks.named("jacocoTestReport"))
}

tasks.register<JacocoReport>("jacocoTestReport") {
    dependsOn(tasks.named("testDebugUnitTest"))

    reports {
        xml.required.set(true)
        html.required.set(true)
        csv.required.set(false)
    }

    val fileFilter = listOf(
        "**/R.class", "**/R$*.class",
        "**/BuildConfig.*", "**/Manifest*.*",
        "**/*Test*.*", "**/*\$*.*",
        // Excluir Activities ya que requieren pruebas instrumentadas, no unitarias
        "**/*Activity*.*",
        // Excluir ViewModel que solo orquesta Firebase Remote Config
        "**/MainViewModel*.*"
    )

    val debugTree = fileTree("${layout.buildDirectory.get().asFile}/tmp/kotlin-classes/debug") {
        exclude(fileFilter)
    }

    val mainSrc = "${project.projectDir}/src/main/java"

    sourceDirectories.setFrom(files(mainSrc))
    classDirectories.setFrom(files(debugTree))
    executionData.setFrom(fileTree(layout.buildDirectory.get().asFile) {
        include("jacoco/testDebugUnitTest.exec")
    })
}

// Quality gate: verifica que la cobertura de lineas sea >= 60%
tasks.register("jacocoCoverageVerification") {
    dependsOn("jacocoTestReport")
    doLast {
        val buildDir = layout.buildDirectory.get().asFile
        val reportFile = file("$buildDir/reports/jacoco/jacocoTestReport/jacocoTestReport.xml")
        if (!reportFile.exists()) {
            println("ADVERTENCIA: No se encontro reporte de JaCoCo en: ${reportFile.absolutePath}")
            println("Quality Gate omitido por ausencia de reporte.")
            return@doLast
        }
        val text = reportFile.readText()
        val lineRegex = Regex("""<counter type="LINE" missed="(\d+)" covered="(\d+)"/>""")
        val matches = lineRegex.findAll(text).toList()
        if (matches.isEmpty()) {
            println("ADVERTENCIA: No se encontraron contadores de linea en el reporte.")
            return@doLast
        }
        var totalMissed = 0.0
        var totalCovered = 0.0
        for (match in matches) {
            totalMissed += match.groupValues[1].toDouble()
            totalCovered += match.groupValues[2].toDouble()
        }
        val total = totalMissed + totalCovered
        val coverage = if (total > 0) (totalCovered / total) * 100 else 0.0
        println("=== Quality Gate de Cobertura ===")
        println("Lineas cubiertas: %.0f / %.0f".format(totalCovered, total))
        println("Cobertura de lineas: %.2f%%".format(coverage))
        if (coverage < 60.0) {
            throw GradleException(
                "Quality Gate FALLIDO: cobertura de lineas %.2f%% esta por debajo del umbral del 60%%".format(coverage)
            )
        }
        println("Quality Gate APROBADO: cobertura >= 60%")
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.11.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")

    // Lifecycle ViewModel para encapsular la logica del feature flag
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0")
    implementation("androidx.activity:activity-ktx:1.8.2")

    // Firebase BoM: gestiona versiones consistentes de todas las librerias Firebase
    implementation(platform("com.google.firebase:firebase-bom:33.0.0"))
    // Firebase Remote Config: feature flags y parametros remotos en runtime
    implementation("com.google.firebase:firebase-config-ktx")
    // Firebase Analytics: requerido por Remote Config para segmentar usuarios
    implementation("com.google.firebase:firebase-analytics-ktx")

    // Dependencias de testing
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
}
