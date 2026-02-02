package com.example.uixia.ui.ullada

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothGatt
import android.content.Context
import android.os.Bundle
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

class UlladaFragment : Fragment(), BLEconnDialog.BLEConnectionCallback {

    private var _binding: FragmentUlladaBinding? = null
    private val binding get() = _binding!!
    private var bleDialog: BLEconnDialog? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentUlladaBinding.inflate(inflater, container, false)

        // 1. Cargar imagen previa al entrar
        loadPersistedImage()

        // Botón a Ajustos
        binding.buttonAjustos.setOnClickListener {
            findNavController().navigate(R.id.action_ulladaFragment_to_ajustosFragment)
        }

        // Botón Receptor
        binding.buttonReceptor.setOnClickListener {
            startConnection()
        }

        return binding.root
    }

    override fun onResume() {
        super.onResume()
        checkMacAndButtonState()
    }
    private fun checkMacAndButtonState() {
        val savedMac = requireContext().getSharedPreferences("settings", Context.MODE_PRIVATE)
            .getString("DEVICE_MAC", null)

        if (savedMac.isNullOrEmpty()) {
            binding.buttonReceptor.isEnabled = false
            // Opcional: podrías cambiar el texto para guiar al usuario
            // binding.buttonReceptor.text = "Configura Bluetooth en Ajustes"
        } else {
            binding.buttonReceptor.isEnabled = true
        }
    }

    private fun loadPersistedImage() {
        val file = File(requireContext().filesDir, "ultima_imagen.jpg")
        if (file.exists()) {
            binding.imageReceptor.setImageURI(null)
            binding.imageReceptor.setImageURI(file.toUri())
        }
    }

    @SuppressLint("MissingPermission")
    private fun startConnection() {
        val savedMac = requireContext().getSharedPreferences("settings", Context.MODE_PRIVATE)
            .getString("DEVICE_MAC", null)

        if (savedMac != null) {
            val device = BluetoothAdapter.getDefaultAdapter().getRemoteDevice(savedMac)
            binding.buttonReceptor.isEnabled = false // Bloquear para evitar doble click

            bleDialog = BLEconnDialog(requireContext(), device, this).apply {
                setCancelable(false)
                show()
            }
        }
    }

    // --- CALLBACKS DEL DIÁLOGO ---
    override fun onReceivedImage(file: File) {
        activity?.runOnUiThread {
            try {
                // Guardar en memoria interna permanentemente
                val permanentFile = File(requireContext().filesDir, "ultima_imagen.jpg")
                file.copyTo(permanentFile, overwrite = true)

                // Actualizar UI
                binding.imageReceptor.setImageURI(null)
                binding.imageReceptor.setImageURI(permanentFile.toUri())

                Toast.makeText(requireContext(), "¡Imagen de ESP32 recibida!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                closeBle()
            }
        }
    }

    override fun onConnectionSuccess(gatt: BluetoothGatt) {
        activity?.runOnUiThread { Toast.makeText(requireContext(), "Conectado", Toast.LENGTH_SHORT).show() }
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