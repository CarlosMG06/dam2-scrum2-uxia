package com.example.uixia.ui.ajustos

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.uixia.ui.classes.BluetoothDeviceItem

class AjustosViewModel : ViewModel() {

    private val _devices = MutableLiveData<List<BluetoothDeviceItem>>()
    val devices: LiveData<List<BluetoothDeviceItem>> = _devices

    // Actualiza la lista
    fun setDevices(list: List<BluetoothDeviceItem>) {
        _devices.value = list
    }
}