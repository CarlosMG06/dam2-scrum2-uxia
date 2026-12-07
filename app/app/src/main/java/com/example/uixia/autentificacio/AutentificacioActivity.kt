package com.example.uixia.autentificacio

import android.content.Intent
import android.os.Bundle
import android.util.Log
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
    private val TAG = "AutenticacioDebug"
    private val BASE_URL =  "https://uxia2.ieti.site/" //"http://172.20.10.5:3000/"  //"http://192.168.1.148:3000/"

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

        // REGISTRAR
        findViewById<Button>(R.id.btnRegistrar).setOnClickListener {
            // Capturamos lo que el usuario escribió en los campos de texto
            val nickname = findViewById<EditText>(R.id.etNickname).text.toString()
            val telefon = findViewById<EditText>(R.id.etTelef).text.toString().toIntOrNull()
            val email = findViewById<EditText>(R.id.etEmail).text.toString()

            // Validación simple: no enviar datos vacíos
            if (nickname.isNotEmpty() && email.isNotEmpty() && telefon != null) {
                registrarUsuari(nickname, email, telefon)

            } else {
                Toast.makeText(this, "Omple tots els camps", Toast.LENGTH_SHORT).show()
            }
        }

        //  VALIDAR
        findViewById<Button>(R.id.btnValidar).setOnClickListener {
            val codigo = findViewById<EditText>(R.id.etCodigo).text.toString()
            val user = findViewById<EditText>(R.id.etNickname).text.toString()

            // Verificamos que el código tenga la longitud que pide el enunciado (6 dígitos)
            if (codigo.length == 6) {
                validarCodigo(user, codigo)

            } else {
                Toast.makeText(this, "El código ha de tenir 6 digits", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * FASE 1: Envía los datos al servidor para que este genere un SMS.
     */
    private fun registrarUsuari(nickname: String,  email: String, telefon: Int) {

      // Configuración de Retrofit (El cliente que habla con la API)
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create()) // Convierte JSON a objetos Kotlin
            .build()

        val datos = RegistroRequest(nickname, email, telefon)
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
        })
        /*// pruebas
        Toast.makeText(this, "Simulant: SMS enviat a $telefon", Toast.LENGTH_SHORT).show()

        // Llamamos a la función que oculta el registro y muestra el campo del código
        mostrarPantallaValidacion()*/
    }

    /**
     * FASE 2: Envía el código SMS para obtener la API KEY definitiva.
     */
   /* private fun validarCodigo(nickName: String, codigo: String) {
        Log.d(TAG, "Validando código: $codigo")
        Log.d(TAG, "Conectando a: $BASE_URL")
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val service = retrofit.create(ApiService::class.java)

        service.validarCodi(ValidarRequest( nickName,codigo)).enqueue(object : Callback<AuthResponse> {
            override fun onResponse(call: Call<AuthResponse>, response: Response<AuthResponse>) {
                Log.d(TAG, "Respuesta validación recibida")
                Log.d(TAG, "Código HTTP: ${response.code()}")
                Log.d(TAG, "Body: ${response.body()}")
                val body = response.body()

                // Si el código es correcto, el servidor nos devuelve la API KEY
                if (response.isSuccessful && body?.api_key != null) {
                    Log.d(TAG, "Código correcto. API KEY recibida: ${body.api_key}")
                    guardarToken(body.api_key)

                    // FINALIZACIÓN: Saltamos a la app principal y cerramos el registro
                    startActivity(Intent(this@AutentificacioActivity, MainActivity::class.java))
                    finish()
                } else {
                    Log.e(TAG, "Código inválido o API KEY nula")

                    Toast.makeText(this@AutentificacioActivity, "Código invalit", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<AuthResponse>, t: Throwable) {
                Toast.makeText(this@AutentificacioActivity, "Error de red", Toast.LENGTH_SHORT).show()
            }
        })

        // Pruebas
        /*if (codigo == "123456") {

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
        }*/

    }*/
    private fun validarCodigo(nickName: String, codigo: String) {
        Log.d(TAG, "Conectando a: $BASE_URL")
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val service = retrofit.create(ApiService::class.java)

        service.validarCodi(ValidarRequest(nickName, codigo)).enqueue(object : Callback<AuthResponse> {
            override fun onResponse(call: Call<AuthResponse>, response: Response<AuthResponse>) {
                Log.d(TAG, "Respuesta validación recibida")
                Log.d(TAG, "Código HTTP: ${response.code()}")
                Log.d(TAG, "Body: ${response.body()}")
                val body = response.body()

                when {
                    response.code() == 401 -> {
                        // API KEY inválida, aunque esto no suele pasar aquí todavía
                        Toast.makeText(this@AutentificacioActivity, "Sessió invàlida", Toast.LENGTH_SHORT).show()
                        mostrarPantallaRegistre() // Volver al registro
                    }
                    response.isSuccessful && body?.api_key != null -> {
                        // Código correcto, guardamos API KEY
                        Log.d(TAG, "Codi correcto. API KEY recibuda: ${body.api_key}")
                        guardarToken(body.api_key)

                        Toast.makeText(this@AutentificacioActivity, "Codi correcte! Benvingut.", Toast.LENGTH_SHORT).show()
                        startActivity(Intent(this@AutentificacioActivity, MainActivity::class.java))
                        finish()
                    }

                    else -> {
                        // Código inválido o API KEY nula → volvemos al registro
                        Log.e(TAG, "Codi inválit o API KEY nula")
                        Toast.makeText(this@AutentificacioActivity, "Código incorrecto. Torna a intentar.", Toast.LENGTH_LONG).show()
                        mostrarPantallaRegistre()
                    }
                }
            }

            override fun onFailure(call: Call<AuthResponse>, t: Throwable) {
                // Error de conexión → también podemos permitir volver a registro
                Toast.makeText(this@AutentificacioActivity, "Error de red. Torna a intentar.", Toast.LENGTH_SHORT).show()
                mostrarPantallaRegistre()
            }
        })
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
    private fun mostrarPantallaRegistre() {
        layoutValidacion.visibility = View.GONE
        layoutRegistre.visibility = View.VISIBLE
    }

    // --- API DEFINICIÓN  ---

    interface ApiService {
        @POST("api/usuaris/registrar")
        fun registreUsuari(@Body datos: RegistroRequest): Call<AuthResponse>

        @POST("api/usuaris/validar")
        fun validarCodi(@Body datos: ValidarRequest): Call<AuthResponse>
    }

    // Clases que representan el formato JSON del servidor
    data class RegistroRequest(val nickname: String,  val email: String, val telefon: Int)
    data class ValidarRequest(val nickname: String, val codi: String)
    data class AuthResponse(val status: String, val message: String?, val api_key: String?)
}
