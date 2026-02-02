package com.example.uixia.ui.ullada

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.net.toUri
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.example.uixia.R
import com.example.uixia.databinding.FragmentUlladaBinding
import com.example.uixia.ui.ajustos.utils.BluetoothUtils
import com.example.uixia.ui.ble.BLEconnDialog
import java.io.File
class UlladaFragment : Fragment(), BLEconnDialog.BLEConnectionCallback {

    private var _binding: FragmentUlladaBinding? = null

    // This property is only valid between onCreateView and
    // onDestroyView.
    private val binding get() = _binding!!
    private var bleDialog: BLEconnDialog? = null

    // Variable para saber si ya hay conexión
    private var isDeviceConnected = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        val ulladaViewModel =
            ViewModelProvider(this).get(UlladaViewModel::class.java)

        _binding = FragmentUlladaBinding.inflate(inflater, container, false)

        ulladaViewModel.text.observe(viewLifecycleOwner) {
            binding.textUllada.text = it
        }
        // Botón Settings → Ajustos
        binding.buttonAjustos.setOnClickListener {
            findNavController()
                .navigate(R.id.action_ulladaFragment_to_ajustosFragment)
        }

        // Botón Receptor
        setupReceptorButton()

        return binding.root
    }

    // ---------------------------------
    // BOTÓN RECEPTOR
    // ---------------------------------

    private fun setupReceptorButton() {
        val button = binding.buttonReceptor
        val savedMac = BluetoothUtils.getSavedDeviceMac(requireContext())
        button.isEnabled = !savedMac.isNullOrEmpty()

        button.setOnClickListener {
            if (savedMac != null) {
                button.isEnabled = false // deshabilitar mientras conecta
                val device = BluetoothAdapter.getDefaultAdapter().getRemoteDevice(savedMac)

                bleDialog = BLEconnDialog(requireContext(), device, this).apply {
                    setCancelable(false)
                    show()
                }
            } else {
                showToast("No hay dispositivo configurado. Ve a Settings")
            }
        }
    }
    // ---------------------------------
    // GUARDAR IMAGEN RECIBIDA
    // ---------------------------------
    private fun saveLastImage(file: File) {
        try {
            val lastImageFile = File(requireContext().filesDir, "ultima_imagen.jpg")
            file.copyTo(lastImageFile, overwrite = true)
            showToast("Imagen guardada en ULLADA")
        } catch (e: Exception) {
            e.printStackTrace()
            showToast("Error guardando imagen")
        }
    }


    // ---------------------------------
    // CALLBACKS BLE
    // ---------------------------------
    override fun onConnectionSuccess(gatt: BluetoothGatt) {
        activity?.runOnUiThread {
            showToast("ESP32 conectado")
        }
    }

    override fun onConnectionFailed(error: String) {
        activity?.runOnUiThread {
            showToast("Error BLE: $error")
            bleDialog?.dismiss()
            bleDialog = null
            binding.buttonReceptor.isEnabled = true
        }
    }

    override fun onConnectionCancelled() {
        activity?.runOnUiThread {
            showToast("Conexión cancelada")
            bleDialog?.dismiss()
            bleDialog = null
            binding.buttonReceptor.isEnabled = true
        }
    }

    override fun onReceivedImage(file: File) {
        activity?.runOnUiThread {
            // Mostrar imagen solo cuando llega
            binding.imageReceptor.setImageURI(file.toUri())
            saveLastImage(file)
            showToast("Imagen recibida: ${file.name}")

            bleDialog?.dismiss()
            bleDialog = null
            binding.buttonReceptor.isEnabled = true
        }
    }

    private fun getSavedDeviceMac(): String? {
        val prefs = requireContext().getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)
        return prefs.getString("DEVICE_MAC", null)
    }


    private fun showToast(message: String) {
        if (isAdded) {
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}