package com.example.uixia.ui.ajustos

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.content.Context
import android.content.Intent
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
import com.example.uixia.autentificacio.AutentificacioActivity
import com.example.uixia.autentificacio.SessionManager
import com.example.uixia.ble.BLEConnector
import com.example.uixia.databinding.FragmentAjustosBinding
import com.example.uixia.ui.ajustos.adapters.BluetoothAdapterRecycler
import com.example.uixia.ui.classes.BluetoothDeviceItem
import com.example.uixia.ui.ble.BLEconnDialog
import java.io.File

class AjustosFragment : Fragment(){

    private var _binding: FragmentAjustosBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: AjustosViewModel
    private lateinit var adapter: BluetoothAdapterRecycler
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
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Buscamos el botón usando binding (más limpio que findViewById)
        binding.btnCerrarSesion.setOnClickListener {
            cerrarSesion()
        }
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
            showToast("Si us plau, activa el Bluetooth")
            return
        }

        val list = btAdapter.bondedDevices.map {
            BluetoothDeviceItem(it.name ?: "Desconegut", it.address)
        }
        viewModel.setDevices(list)
    }

    private fun connectToDevice(deviceItem: BluetoothDeviceItem) {
        val btAdapter = BluetoothAdapter.getDefaultAdapter()
        val device = btAdapter.getRemoteDevice(deviceItem.address)
        val connector =
            BLEConnector(requireContext(), device, object : BLEConnector.BLEConnectionCallback {
                override fun onConnected() {
                    saveDeviceMac(device.address)
                    showToast("Conectat a ${deviceItem.name}")
                }

                override fun onConnectionFailed(error: String) {
                    showToast("❌ Error: $error")
                }
            })
        connector.connect()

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

        showToast("Dispositiu desvinculat")
    }



    private fun showToast(message: String) {
        if (isAdded) Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }
    private fun cerrarSesion() {
        // 1. Borrar la API KEY usando tu SessionManager
        val session = SessionManager(requireContext())
        session.clearSession()

        // 2. Feedback al usuario
        showToast("Sessió tancada correctament")

        // 3. Redirigir al formulario de Registro/Login
        val intent = Intent(requireContext(), AutentificacioActivity::class.java)

        // Limpiamos el historial para que no pueda volver atrás con el botón del móvil
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)

        // Cerramos la Activity actual (MainActivity)
        requireActivity().finish()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}