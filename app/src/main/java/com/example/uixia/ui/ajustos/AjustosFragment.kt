package com.example.uixia.ui.ajustos

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.uixia.databinding.FragmentAjustosBinding
import com.example.uixia.ui.ajustos.adapters.BluetoothAdapterRecycler
import com.example.uixia.ui.classes.BluetoothDeviceItem
import com.example.uixia.ui.ble.BLEconnDialog
import java.io.File

class AjustosFragment : Fragment(), BLEconnDialog.BLEConnectionCallback {

    private var _binding: FragmentAjustosBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: AjustosViewModel
    private lateinit var adapter: BluetoothAdapterRecycler
    private val devices = mutableListOf<BluetoothDeviceItem>()

    private var bleDialog: BLEconnDialog? = null

    private val REQUEST_CODE_BLUETOOTH = 100

    override fun onCreateView(
        inflater: LayoutInflater,
        container: android.view.ViewGroup?,
        savedInstanceState: Bundle?
    ): android.view.View {
        _binding = FragmentAjustosBinding.inflate(inflater, container, false)
        viewModel = ViewModelProvider(this)[AjustosViewModel::class.java]

        // configuro el RecyclerView
        adapter = BluetoothAdapterRecycler(devices,
            onClick = { deviceItem -> connectToDevice(deviceItem) },
            onDelete = { deviceItem -> deleteDevice(deviceItem) }
            ///showToast("Has tocado: ${deviceItem.name}")
        )

        /*adapter = BluetoothAdapterRecycler(devices) { deviceItem ->
            connectToDevice(deviceItem)
        }*/
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        viewModel.devices.observe(viewLifecycleOwner) {
            adapter.updateList(it)
        }

        // Solicitar permisos y cargar dispositivos
        requestBluetoothPermissionAndUpdate()

        return binding.root
    }

    //-----------------------------
    // PERMISOS
    //-----------------------------
    private fun requestBluetoothPermissionAndUpdate() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Manifest.permission.BLUETOOTH_CONNECT
        } else {
            Manifest.permission.ACCESS_FINE_LOCATION
        }

        if (ContextCompat.checkSelfPermission(requireContext(), permission) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                requireActivity(),
                arrayOf(permission),
                REQUEST_CODE_BLUETOOTH
            )
        } else {
            // Permiso concedido, cargar dispositivos
            loadBluetoothDevices()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        if (requestCode == REQUEST_CODE_BLUETOOTH) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                loadBluetoothDevices()
            } else {
                showToast("Permiso necesario para acceder a Bluetooth")
            }
        } else {
            super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        }
    }

    //-----------------------------
    // CARGA DE DISPOSITIVOS
    //-----------------------------
    @SuppressLint("MissingPermission")
    private fun loadBluetoothDevices() {
        val btAdapter = BluetoothAdapter.getDefaultAdapter()
        if (btAdapter == null) {
            showToast("Bluetooth no disponible")
            return
        }
        if (!btAdapter.isEnabled) {
            showToast("Bluetooth apagado")
            return
        }

        val list = mutableListOf<BluetoothDeviceItem>()
        //aqui podemos conectar a cualquier dispositivo (solo es de prueba esto)
        btAdapter.bondedDevices.forEach { device ->
            list.add(BluetoothDeviceItem(device.name ?: "Desconocido", device.address))



        }
        //aqui configuramos nuestro spe recoerdad eliminar lo de arriba
        /*btAdapter.bondedDevices.forEach { device ->
        //     if (device.name?.contains("ESP32") == true) {
        //         list.add(BluetoothDeviceItem(device.name ?: "ESP32", device.address))
        //     }
        // }
        }*/

        viewModel.setDevices(list)
    }

    private fun showToast(message: String) {
        if (isAdded) {
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
        }
    }

    //-----------------------------
    // CONEXIÓN BLE
    //-----------------------------
    @SuppressLint("MissingPermission")
    private fun connectToDevice(deviceItem: BluetoothDeviceItem) {
        val btAdapter = BluetoothAdapter.getDefaultAdapter()
        if (btAdapter == null || !btAdapter.isEnabled) {
            showToast("Bluetooth no disponible o apagado")
            return
        }

        val device: BluetoothDevice = try {
            btAdapter.getRemoteDevice(deviceItem.address)
        } catch (e: IllegalArgumentException) {
            showToast("Dirección inválida")
            return
        }

        showBLEDialog(device)
    }
    private fun showBLEDialog(device: BluetoothDevice) {
        bleDialog = BLEconnDialog(requireContext(), device, this)
        //agrgarle que si conecta  llame a onConectionSucces
        bleDialog?.apply {
            setCancelable(false)
            setOnCancelListener { onConnectionCancelled()}
            show()
        }
    }

    //-----------------------------
    // Funciones MAC
    //-----------------------------

    //funcion que guarda su dirección MAC usando SharedPreferences
    private fun saveDeviceMAc(mac: String){
        val sharedPreferences = requireContext()
            .getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)

        sharedPreferences.edit()
            .putString("DEVICE_MAC", mac)
            .apply()
    }
    //funcion para leer mac
    private fun getSavedDeviceMac(): String? {
        val sharedPreferences = requireContext()
            .getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)

        return sharedPreferences.getString("DEVICE_MAC", null)
    }
    //funcion para comprobar Mac guardada que usaremos para boton de ullada
    private fun hasSavedDevice(): Boolean {
        val prefs = requireContext()
            .getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)

        return prefs.contains("DEVICE_MAC")
    }
    // -----------------------------
    // ELIMINAR DISPOSITIVO DE LA LISTA
    // -----------------------------
    private fun deleteSavedDeviceMac() {
        val prefs = requireContext().getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)
        prefs.edit().remove("DEVICE_MAC").apply()
        showToast("Dispositivo eliminado")
    }

    // -------------------------------
    // ELIMINAR DISPOSITIVO DE LA LISTA
    // -------------------------------
    private fun deleteDevice(deviceItem: BluetoothDeviceItem) {
        // Si la MAC es la guardada como receptor, la borramos
        if (getSavedDeviceMac() == deviceItem.address) {
            deleteSavedDeviceMac()
        }

        // Lo eliminamos de la lista y actualizamos RecyclerView
        devices.remove(deviceItem)
        adapter.updateList(devices)
        viewModel.setDevices(devices) // mantener ViewModel sincronizado
    }
    //-----------------------------
    // CALLBACKS BLEconnDialog
    //-----------------------------
    override fun onConnectionSuccess(gatt: BluetoothGatt) {
        activity?.runOnUiThread {
            showToast("Conectado con éxito!")
            saveDeviceMAc(gatt.device.address)
            bleDialog?.dismiss()
            bleDialog = null

            // configurado para espe32
            /*activity?.runOnUiThread {
        showToast("Conectado con éxito!")
        saveDeviceMac(gatt.device.address)
        bleDialog?.dismiss()
        bleDialog = null*/
        }
    }

    override fun onConnectionFailed(error: String) {
        activity?.runOnUiThread {
            showToast("Error de conexión: $error")
            bleDialog?.dismiss()
            bleDialog = null
        }
    }

    override fun onConnectionCancelled() {
        activity?.runOnUiThread {
            showToast("Conexión cancelada")
            bleDialog?.dismiss()
            bleDialog = null
        }
    }

    override fun onReceivedImage(file: File) {
        activity?.runOnUiThread {
            try {
                // Guardar la imagen en filesDir como "ultima_imagen.jpg"
                val savedFile = File(requireContext().filesDir, "ultima_imagen.jpg")
                file.copyTo(savedFile, overwrite = true)
                showToast("Imagen recibida y guardada: ${file.name}")
            } catch (e: Exception) {
                showToast("Error al guardar imagen: ${e.message}")
            }
            bleDialog?.dismiss()
            bleDialog = null
        }
    }


    //-----------------------------
    // LIMPIEZA
    //-----------------------------
    override fun onDestroyView() {
        super.onDestroyView()
        bleDialog?.dismiss()
        _binding = null
    }
}
