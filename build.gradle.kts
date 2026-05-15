// Top-level build file - configuracion comun para todos los modulos del proyecto
plugins {
    id("com.android.application") version "8.5.2" apply false
    id("org.jetbrains.kotlin.android") version "1.9.24" apply false
    // Plugin de Firebase App Distribution para distribucion automatica de builds
    id("com.google.firebase.appdistribution") version "5.0.0" apply false
    // Plugin de Google Services - requerido por el SDK de Firebase Remote Config
    id("com.google.gms.google-services") version "4.4.2" apply false
}
