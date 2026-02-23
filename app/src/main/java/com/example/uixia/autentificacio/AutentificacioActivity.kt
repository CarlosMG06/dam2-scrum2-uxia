package com.example.uixia.autentificacio

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.uixia.MainActivity
import com.example.uixia.R
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST


class AutentificacioActivity : AppCompatActivity() {

    // URL base de tu servidor (siempre debe terminar en /)
    private val BASE_URL =   "http://172.20.10.5:3000/"  //"http://192.168.1.148:3000/"   //"https://uxia2.ieti.site/"

    // Variables de clase para los contenedores (Layouts)
    // Usamos lateinit porque las inicializaremos en el onCreate
    private lateinit var layoutRegistre: LinearLayout
    private lateinit var layoutValidacion: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.autentificacio) // Inflamos el diseño XML

        // vinculamos layauts
        // Localizamos los dos contenedores que intercambiaremos
        layoutRegistre = findViewById(R.id.layoutRegistre)
        layoutValidacion = findViewById(R.id.layoutValidacio)

        // 2. EVENTO BOTÓN REGISTRAR (Fase 1)
        findViewById<Button>(R.id.btnRegistrar).setOnClickListener {
            // Capturamos lo que el usuario escribió en los campos de texto
            val nickname = findViewById<EditText>(R.id.etNickname).text.toString()
            val telefon = findViewById<EditText>(R.id.etTelef).text.toString()
            val email = findViewById<EditText>(R.id.etEmail).text.toString()

            // Validación simple: no enviar datos vacíos
            if (nickname.isNotEmpty() && telefon.isNotEmpty() && email.isNotEmpty()) {
                registrarUsuari(nickname, telefon, email)

            } else {
                Toast.makeText(this, "Omple tots els camps", Toast.LENGTH_SHORT).show()
            }
        }

        // 3. EVENTO BOTÓN VALIDAR (Fase 2)
        findViewById<Button>(R.id.btnValidar).setOnClickListener {
            val codigo = findViewById<EditText>(R.id.etCodigo).text.toString()

            // Verificamos que el código tenga la longitud que pide el enunciado (6 dígitos)
            if (codigo.length == 6) {
                validarCodigo(codigo)

            } else {
                Toast.makeText(this, "El código ha de tenir 6 digits", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * FASE 1: Envía los datos al servidor para que este genere un SMS.
     */
    private fun registrarUsuari(nickname: String, telefon: String, email: String) {

      /* // Configuración de Retrofit (El cliente que habla con la API)
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create()) // Convierte JSON a objetos Kotlin
            .build()

        val datos = RegistroRequest(nickname, telefon, email)
        val service = retrofit.create(ApiService::class.java)

        // Enqueue realiza la llamada en segundo plano (para no congelar la pantalla)
        service.registreUsuari(datos).enqueue(object : Callback<AuthResponse> {
            override fun onResponse(call: Call<AuthResponse>, response: Response<AuthResponse>) {
                if (response.isSuccessful) {
                    // Si el servidor dice OK, ocultamos registro y mostramos validación
                    mostrarPantallaValidacion()
                    Toast.makeText(this@AutentificacioActivity, "SMS enviat", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@AutentificacioActivity, "Error servidor", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<AuthResponse>, t: Throwable) {
                // Si no hay internet o el servidor está apagado
                Toast.makeText(this@AutentificacioActivity, "Error de conexió", Toast.LENGTH_SHORT).show()
            }
        })*/
        // SIMULACIÓN: Saltamos directamente a la validación
        Toast.makeText(this, "Simulant: SMS enviat a $telefon", Toast.LENGTH_SHORT).show()

        // Llamamos a la función que oculta el registro y muestra el campo del código
        mostrarPantallaValidacion()
    }

    /**
     * FASE 2: Envía el código SMS para obtener la API KEY definitiva.
     */
    private fun validarCodigo(codigo: String) {
        /*val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val service = retrofit.create(ApiService::class.java)

        service.validarCodi(ValidarRequest(codigo)).enqueue(object : Callback<AuthResponse> {
            override fun onResponse(call: Call<AuthResponse>, response: Response<AuthResponse>) {
                val body = response.body()

                // Si el código es correcto, el servidor nos devuelve la API KEY
                if (response.isSuccessful && body?.api_key != null) {

                    guardarToken(body.api_key)

                    // FINALIZACIÓN: Saltamos a la app principal y cerramos el registro
                    startActivity(Intent(this@AutentificacioActivity, MainActivity::class.java))
                    finish()
                } else {
                    Toast.makeText(this@AutentificacioActivity, "Código invalit", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<AuthResponse>, t: Throwable) {
                Toast.makeText(this@AutentificacioActivity, "Error de red", Toast.LENGTH_SHORT).show()
            }
        })*/

        // SIMULACIÓN: Inventamos que el código correcto es 123456
        if (codigo == "123456") {

            // 1. Guardamos una API KEY falsa en el SessionManager
            val session = SessionManager(this)
            session.saveApiKey("KEY_FALSA_DE_PRUEBA_999")

            // 2. Avisamos y entramos a la App
            Toast.makeText(this, "Codi correcte! Benvingut.", Toast.LENGTH_SHORT).show()

            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
            finish() // Cerramos el registro
        } else {
            // Si escriben otra cosa, fallará
            Toast.makeText(this, "Codi incorrecte (prova amb 123456)", Toast.LENGTH_SHORT).show()
        }

    }

    //guardamos Token
    private fun guardarToken(token: String) {
        val session = SessionManager(this)
        session.saveApiKey(token) // lo guarda en SharedPreferences
    }

    /**
     * Cambia la interfaz visual de la Activity sin cambiar de pantalla.
     */
    private fun mostrarPantallaValidacion() {
        layoutRegistre.visibility = View.GONE   // Desaparece el formulario
        layoutValidacion.visibility = View.VISIBLE // Aparece el campo del código
    }

    // --- API DEFINICIÓN  ---

    interface ApiService {
        @POST("api/usuaris/registrar")
        fun registreUsuari(@Body datos: RegistroRequest): Call<AuthResponse>

        @POST("api/usuari/validar")
        fun validarCodi(@Body datos: ValidarRequest): Call<AuthResponse>
    }

    // Clases que representan el formato JSON de tu servidor
    data class RegistroRequest(val nickname: String, val telefon: String, val email: String)
    data class ValidarRequest(val codi: String)
    data class AuthResponse(val status: String, val api_key: String?, val message: String?)
}
