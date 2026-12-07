package com.example.uixia.ui.ullada

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.speech.tts.TextToSpeech
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.net.toUri
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.uixia.R
import com.example.uixia.databinding.FragmentUlladaBinding
import com.example.uixia.ui.ble.BLEconnDialog
import java.io.File
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import java.util.Locale
import java.util.concurrent.TimeUnit
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.*


class UlladaFragment : Fragment(), BLEconnDialog.BLEConnectionCallback {

    private var _binding: FragmentUlladaBinding? = null
    private val binding get() = _binding!!
    private var bleDialog: BLEconnDialog? = null
    private var tts: TextToSpeech? = null

    private val BASE_URL =  "https://uxia2.ieti.site/" //"http://172.20.10.5:3000/"   //"http://192.168.1.148:3000/" //recordar sustituir la ip real del server
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentUlladaBinding.inflate(inflater, container, false)

        // 1. Cargar imagen
        loadPersistedImage()

        // 2. Inicializar TTS català
        initTTSCatalan()

        // Botón a Ajustos
        binding.buttonAjustos.setOnClickListener {
            findNavController().navigate(R.id.action_ulladaFragment_to_ajustosFragment)
        }

        // Botón Receptor
        binding.buttonReceptor.setOnClickListener {

            startConnection()
            //Toast.makeText(requireContext(), "Esperando foto del ESP32...", Toast.LENGTH_SHORT).show()
        }
        /*binding.buttonTestServer.setOnClickListener {
            testServerConnection()

             <Button
            android:id="@+id/buttonTestServer"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="Provar conexió"
            android:layout_marginTop="16dp"
            android:layout_gravity="center"
            android:backgroundTint="@color/colorBoton"
            android:textColor="@color/colorTexto"/>
        }*/


        return binding.root
    }

    override fun onResume() {
        super.onResume()
        checkMacAndButtonState()
    }
    private fun checkMacAndButtonState() {
        val savedMac = requireContext()
            .getSharedPreferences("settings", Context.MODE_PRIVATE)
            .getString("DEVICE_MAC", null)
        // Si hay MAC guardada, habilitamos el botón
        binding.buttonReceptor.isEnabled = !savedMac.isNullOrEmpty()
    }
    private fun testServerConnection() {
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val service = retrofit.create(ApiService::class.java)
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val response = service.testConnection().execute()
                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        Toast.makeText(requireContext(), "Servidor OK", Toast.LENGTH_SHORT).show()
                    } else {
                        Log.e("TestServer", "Servidor respondió con error: ${response.code()} ${response.message()}")
                        Toast.makeText(requireContext(), "Servidor respondió con error", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Log.e("TestServer", "Error conectando al servidor", e)
                    Toast.makeText(requireContext(), "No se puede conectar: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }


    private fun loadPersistedImage() {
        val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        val uixiaDir = File(picturesDir, "uixia")
        if (!uixiaDir.exists()) uixiaDir.mkdirs()

        val file = File(uixiaDir, "ultima_image.jpg")
        if (file.exists()) {
            binding.imageReceptor.setImageURI(null)
            binding.imageReceptor.setImageURI(file.toUri())
        }
    }

    @SuppressLint("MissingPermission")
    private fun startConnection() {
        val prefs = requireContext().getSharedPreferences("settings", Context.MODE_PRIVATE)
        val savedMac = prefs.getString("DEVICE_MAC", null)
        val btAdapter = BluetoothAdapter.getDefaultAdapter()

        if (savedMac.isNullOrEmpty() || btAdapter == null) {
            showToast("Bluetooth no disponible")
            return
        }

        val device = btAdapter.getRemoteDevice(savedMac)
        binding.buttonReceptor.isEnabled = false
        showBLEDialog(device)
    }

    // --- CALLBACKS BLEconnDialog ---
    override fun onReceivedImage(file: File) {
        binding.imageReceptor.setImageURI(file.toUri())

        // Subir al servidor
        uploadToServer(file)

        closeBle()
    }


    private fun showBLEDialog(device: BluetoothDevice) {
        bleDialog = BLEconnDialog(requireContext(), device, this).apply {
            setCancelable(false)
            setOnCancelListener { onConnectionCancelled() }
            show()
        }
    }
    override fun onConnectionSuccess(gatt: BluetoothGatt) {
        activity?.runOnUiThread { Toast.makeText(requireContext(), "Conectat", Toast.LENGTH_SHORT).show() }
    }

    override fun onConnectionFailed(error: String) {
        activity?.runOnUiThread {
            Toast.makeText(requireContext(), "Error: $error", Toast.LENGTH_SHORT).show()
            closeBle()
        }
    }

    override fun onConnectionCancelled() {
        activity?.runOnUiThread { closeBle() }
    }
    private fun showToast(message: String) {
        if (isAdded) Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }


    // --- FUNCION TTS CATALA ---
    private fun initTTSCatalan() {
        tts = TextToSpeech(requireContext()) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = tts?.setLanguage(Locale("ca", "ES"))

                when (result) {
                    TextToSpeech.LANG_MISSING_DATA -> {
                        promptInstallCatalanTTS()
                    }
                    TextToSpeech.LANG_NOT_SUPPORTED -> {
                        //showToast("")
                    }
                    else -> {
                        // TTS català llest
                    }
                }
            } else {
                showToast("Error inicialitzant TextToSpeech")
            }
        }
    }

    private fun promptInstallCatalanTTS() {
        //showToast("Cal instal·lar la veu en català per al TTS")
        val installIntent = Intent()
        installIntent.action = TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA
        startActivity(installIntent)
    }

    private fun speakDescriptionAndTags(description: String, tags: List<String>) {
        if (tts == null) return

        if (description.isNotEmpty()) {
            tts?.speak(description, TextToSpeech.QUEUE_ADD, null, "ttsDesc")
        }
        if (tags.isNotEmpty()) {
            val tagsText = tags.joinToString(", ")
            tts?.speak("Etiquetes: $tagsText", TextToSpeech.QUEUE_ADD, null, "ttsTags")
        }
    }

    //--- Funcion para subir al servidor---
    private fun uploadToServer(file: File) {
        val requestFile = file.asRequestBody("image/jpeg".toMediaTypeOrNull()) /// bytes que envio
        val body = MultipartBody.Part.createFormData("photo", file.name, requestFile) // creo formularioa multipart con: name ="photo", file.name, body"que son los bytes de la foto"

        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)  // tiempo para conectar al servidor
            .writeTimeout(180, TimeUnit.SECONDS)   // tiempo para subir imagen grande
            .readTimeout(180, TimeUnit.SECONDS)    // tiempo para esperar respuesta de procesamiento
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .client(okHttpClient)
            .build()

        val service = retrofit.create(ApiService::class.java)
        // llamo a la api y con enqueue empiezo la peticion
        service.uploadPhoto(body).enqueue(object : Callback<UploadResponse> {
            override fun onResponse(call: Call<UploadResponse>, response: Response<UploadResponse>) {
                if (response.isSuccessful) {
                    val result = response.body()
                    if (result != null && result.status == "OK") {
                        Toast.makeText(requireContext(), "Foto enviada amb èxit", Toast.LENGTH_SHORT).show()
                        // Iniciar polling seguro con request_id
                        pollResult(result.request_id)

                        // Aquí reproducimos TTS con descripción y tags
                        speakDescriptionAndTags(result.description ?: "", result.tags ?: emptyList())
                    } else {
                        Log.e("UploadToServer", "Resposta inválida del servidor: ${response.body()}")
                        Toast.makeText(requireContext(), "Error: Resposta invàlida del servidor", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(requireContext(), "Error enviant foto: ${response.code()}", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<UploadResponse>, t: Throwable) {
                if (!isAdded) return // protege si fragment ya no está adjunto
                Toast.makeText(context, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                Log.e("UploadToServer", "Error al enviar la foto", t)

            }
        })
    }
    // Polling sencillo cada 5 segundos si ollama tarda mucho
    private fun pollResult(requestId: Long) {
        lifecycleScope.launch {
            val service = Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService::class.java)

            var completed = false
            var attempts = 0
            val maxAttempts = 12 // máximo 1 minuto (12*5s)
            while (!completed && attempts < maxAttempts && isAdded) {
                try {
                    val response = withContext(Dispatchers.IO) {
                        service.getResult(requestId).execute()
                    }

                    if (response.isSuccessful) {
                        val res = response.body()
                        if (res != null) {
                            when (res.request_status) {
                                "completed" -> {
                                    speakDescriptionAndTags(res.description ?: "", res.tags ?: emptyList())
                                    completed = true
                                }
                                "failed" -> {
                                    withContext(Dispatchers.Main) {
                                        if (isAdded) Toast.makeText(context, "Error procesant imatge", Toast.LENGTH_SHORT).show()
                                    }
                                    completed = true
                                }
                                "pending" -> delay(5000) // reintentar en 5s
                            }
                        } else delay(5000)
                    } else delay(5000)
                } catch (e: Exception) {
                    e.printStackTrace()
                    delay(5000)
                }
                attempts++
            }
            if (!completed && isAdded) {
                Toast.makeText(context, "Timeout procesando la imagen", Toast.LENGTH_SHORT).show()
            }
        }
    }



    // Retrofit interfaces
    interface ApiService {
        @Multipart
        @POST("api/analitzar-imatge")
        fun uploadPhoto(@Part photo: MultipartBody.Part): Call<UploadResponse>
        @GET("api/status")
        fun testConnection(): Call<Void>
        @GET("api/analitzar-imatge/{requestId}")
        fun getResult(@retrofit2.http.Path("requestId") requestId: Long): Call<UploadResult>
    }
    data class UploadResponseAsync(
        val status: String,
        val request_id: Long)
    data class UploadResult(val status: String,
                            val request_status: String,
                            val description: String?,
                            val tags: List<String>?)
    //como recibo del server
    data class UploadResponse(
        val status: String,
        val request_id: Long,
        val description: String?,
        val tags: List<String>? = emptyList()
    )



    private fun closeBle() {
        bleDialog?.dismiss()
        bleDialog = null
        binding.buttonReceptor.isEnabled = true
    }

    override fun onDestroyView() {
        super.onDestroyView()
        bleDialog?.dismiss()
        _binding = null
    }
}