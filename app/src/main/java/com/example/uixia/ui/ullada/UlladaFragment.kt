package com.example.uixia.ui.ullada

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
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

        // 1. Cargar imagen
        loadPersistedImage()

        // Botón a Ajustos
        binding.buttonAjustos.setOnClickListener {
            findNavController().navigate(R.id.action_ulladaFragment_to_ajustosFragment)
        }

        // Botón Receptor
        binding.buttonReceptor.setOnClickListener {

            startConnection()
            Toast.makeText(requireContext(), "Esperando foto del ESP32...", Toast.LENGTH_SHORT).show()
        }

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

        binding.buttonReceptor.isEnabled = !savedMac.isNullOrEmpty()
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
        val prefs = requireContext().getSharedPreferences("settings", Context.MODE_PRIVATE)
        val savedMac = prefs.getString("DEVICE_MAC", null)
        val btAdapter = BluetoothAdapter.getDefaultAdapter()

        if (savedMac.isNullOrEmpty() || btAdapter == null) {
            Toast.makeText(requireContext(), "Bluetooth no disponible", Toast.LENGTH_SHORT).show()
            return
        }

        val device = btAdapter.getRemoteDevice(savedMac)
        binding.buttonReceptor.isEnabled = false
        showBLEDialog(device)
    }


    // --- CALLBACKS DEL DIÁLOGO ---
    override fun onReceivedImage(file: File) {
        activity?.runOnUiThread {
            try {
                // Copiar a archivo permanente (el que siempre cargamos)
                val finalFile = File(requireContext().filesDir, "ultima_imagen.jpg")

                file.copyTo(finalFile, overwrite = true)

                // Refrescar ImageView
                binding.imageReceptor.setImageURI(null)
                binding.imageReceptor.setImageURI(finalFile.toUri())

                Toast.makeText(requireContext(),
                    "📸 Imagen recibida",
                    Toast.LENGTH_SHORT).show()

            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                closeBle()
            }
        }
    }

    private fun showBLEDialog(device: BluetoothDevice) {
        bleDialog = BLEconnDialog(requireContext(), device, this).apply {
            setCancelable(false)
            setOnCancelListener { onConnectionCancelled() }
            show()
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