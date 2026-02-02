package com.example.uixia.ui.ajustos

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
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
    private var bleDialog: BLEconnDialog? = null

    private val REQUEST_CODE_BLUETOOTH = 100

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAjustosBinding.inflate(inflater, container, false)
        viewModel = ViewModelProvider(this)[AjustosViewModel::class.java]

        setupRecyclerView()

        // Observamos el ViewModel: cuando cambien los datos, el adapter se actualiza solo
        viewModel.devices.observe(viewLifecycleOwner) { lista ->
            adapter.updateList(lista)
        }

        // Iniciar flujo de permisos y carga
        checkPermissionsAndLoad()

        return binding.root
    }

    private fun setupRecyclerView() {
        adapter = BluetoothAdapterRecycler(mutableListOf(),
            onClick = { deviceItem -> connectToDevice(deviceItem) },
            onDelete = { deviceItem -> deleteDevice(deviceItem) }
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter
    }

    // --- GESTIÓN DE PERMISOS ---
    private fun checkPermissionsAndLoad() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Manifest.permission.BLUETOOTH_CONNECT
        } else {
            Manifest.permission.BLUETOOTH
        }

        if (ContextCompat.checkSelfPermission(requireContext(), permission) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(permission), REQUEST_CODE_BLUETOOTH)
        } else {
            updatePairedDevices()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CODE_BLUETOOTH && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            updatePairedDevices()
        } else {
            showToast("Permiso necesario para usar Bluetooth")
        }
    }

    // --- LÓGICA DE DATOS ---
    @SuppressLint("MissingPermission")
    private fun updatePairedDevices() {
        val btAdapter = BluetoothAdapter.getDefaultAdapter() ?: return
        if (!btAdapter.isEnabled) {
            showToast("Por favor, activa el Bluetooth")
            return
        }

        val list = btAdapter.bondedDevices.map {
            BluetoothDeviceItem(it.name ?: "Desconocido", it.address)
        }
        viewModel.setDevices(list)
    }

    private fun connectToDevice(deviceItem: BluetoothDeviceItem) {
        val btAdapter = BluetoothAdapter.getDefaultAdapter()
        val device = btAdapter.getRemoteDevice(deviceItem.address)

        // Lanzar el Dialog de conexión
        bleDialog = BLEconnDialog(requireContext(), device, this)
        bleDialog?.show()
    }

    // --- PERSISTENCIA (SHAREDPREFS) ---
    private fun saveDeviceMac(mac: String) {
        requireContext().getSharedPreferences("settings", Context.MODE_PRIVATE)
            .edit()
            .putString("DEVICE_MAC", mac)
            .apply()
    }

    private fun deleteDevice(deviceItem: BluetoothDeviceItem) {
        // 1. Si es la MAC guardada, la borramos de la memoria
        val prefs = requireContext().getSharedPreferences("settings", Context.MODE_PRIVATE)
        if (prefs.getString("DEVICE_MAC", "") == deviceItem.address) {
            prefs.edit().remove("DEVICE_MAC").apply()
        }

        // 2. Actualizamos el ViewModel para que la lista visual cambie
        val currentList = viewModel.devices.value?.toMutableList() ?: mutableListOf()
        currentList.removeAll { it.address == deviceItem.address }
        viewModel.setDevices(currentList)

        showToast("Dispositivo desvinculado")
    }

    // --- CALLBACKS DEL DIALOG ---
    override fun onConnectionSuccess(gatt: BluetoothGatt) {
        activity?.runOnUiThread {
            saveDeviceMac(gatt.device.address)
            showToast("¡Conectado y MAC guardada!")
            bleDialog?.dismiss()
        }
    }

    override fun onConnectionFailed(error: String) {
        activity?.runOnUiThread {
            showToast("Fallo: $error")
            bleDialog?.dismiss()
        }
    }

    override fun onConnectionCancelled() {
        activity?.runOnUiThread { showToast("Conexión cancelada") }
    }

    override fun onReceivedImage(file: File) {
        activity?.runOnUiThread { showToast("Imagen recibida: ${file.name}") }
    }

    private fun showToast(message: String) {
        if (isAdded) Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        bleDialog?.dismiss()
        _binding = null
    }
}