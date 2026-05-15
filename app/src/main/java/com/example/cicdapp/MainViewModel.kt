package com.example.cicdapp

import androidx.lifecycle.ViewModel
import com.google.firebase.ktx.Firebase
import com.google.firebase.remoteconfig.ktx.remoteConfig

/**
 * ViewModel que expone los feature flags definidos en Firebase Remote Config.
 *
 * - Establece defaults locales para que la app funcione aunque la consola este
 *   inalcanzable.
 * - fetchAndActivate dispara la descarga del config remoto y lo activa
 *   en la siguiente lectura.
 */
class MainViewModel : ViewModel() {

    private val remoteConfig = Firebase.remoteConfig

    init {
        remoteConfig.setDefaultsAsync(
            mapOf(KEY_NEW_HOME to false)
        )
        remoteConfig.fetchAndActivate()
    }

    val isNewHomeEnabled: Boolean
        get() = remoteConfig.getBoolean(KEY_NEW_HOME)

    companion object {
        // Nombre del parametro configurado en la consola de Firebase Remote Config.
        const val KEY_NEW_HOME = "new_home_screen_enabled"
    }
}
