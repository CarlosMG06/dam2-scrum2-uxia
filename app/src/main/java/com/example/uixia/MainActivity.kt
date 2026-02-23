package com.example.uixia

import android.content.Intent
import android.os.Bundle
import com.google.android.material.bottomnavigation.BottomNavigationView
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.findNavController
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import com.example.uixia.databinding.ActivityMainBinding
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.uixia.autentificacio.AutentificacioActivity
import com.example.uixia.autentificacio.SessionManager


class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var session: SessionManager
    private var splashStartTime = 0L
    private val splashDuration = 3000L // Duración en milisegundos (3 segundos)



    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        // aqui iniciamos la imagen del logo
        splashStartTime = System.currentTimeMillis()

        splashScreen.setKeepOnScreenCondition {
            System.currentTimeMillis() < splashStartTime + splashDuration

        }
        super.onCreate(savedInstanceState)
        session = SessionManager(this)

        //Bloqueo si no hay api__key
        if (!session.isLoggedIn()) {
            irARegistro()
            return
        }


        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        val navView: BottomNavigationView = binding.navView
        val navController = findNavController(R.id.nav_host_fragment_activity_main)
        // Passing each menu ID as a set of Ids because each
        // menu should be considered as top level destinations.
        val appBarConfiguration = AppBarConfiguration(
            setOf(
                R.id.navigation_ullada, R.id.navigation_historial, R.id.navigation_ajustos
            )
        )
        setupActionBarWithNavController(navController, appBarConfiguration)
        navView.setupWithNavController(navController)
    }
    private fun irARegistro() {
        startActivity(Intent(this, AutentificacioActivity::class.java))
        finish()
    }
    fun handleUnauthorized() {
        session.clearSession()   // Borramos API KEY
        irARegistro()            // Volvemos al registro
    }
}