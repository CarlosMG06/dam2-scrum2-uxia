package com.example.uixia.autentificacio

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {

    // Nombre del archivo de preferencias
    private val PREF_NAME = "Token"
    private val KEY_API_TOKEN = "api_key"

    // Inicializamos las SharedPreferences
    private val sharedPreferences: SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    /**
     * Guarda la API KEY recibida del servidor
     */
    fun saveApiKey(token: String) {
        val editor = sharedPreferences.edit()
        editor.putString(KEY_API_TOKEN, token)
        editor.apply() // Guarda los cambios de forma asíncrona
    }

    /**
     * Recupera la clave. Si no existe, devuelve null.
     */
    fun getApiKey(): String? {
        return sharedPreferences.getString(KEY_API_TOKEN, null)
    }

    /**
     * Borra la clave (Logout o error de API).
     * Útil para el requisito de borrar la key si falla.
     */
    fun clearSession() {
        sharedPreferences.edit().remove(KEY_API_TOKEN).apply()
    }

    /**
     * Función extra para saber rápidamente si hay sesión activa
     */
    fun isLoggedIn(): Boolean {
        return getApiKey() != null
    }
}