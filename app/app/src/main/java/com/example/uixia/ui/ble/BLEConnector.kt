package com.example.uixia.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Handler
import android.os.Looper

class BLEConnector(
    private val context: Context,
    private val device: BluetoothDevice,
    private val callback: BLEConnectionCallback
) {

    interface BLEConnectionCallback {
        fun onConnected()
        fun onConnectionFailed(error: String)
    }

    private var bluetoothGatt: BluetoothGatt? = null
    private val handler = Handler(Looper.getMainLooper())
    private var isConnecting = false
    private val CONNECTION_TIMEOUT = 10000L // 10 segundos

    private val timeoutRunnable = Runnable {
        if (isConnecting) {
            disconnect()
            callback.onConnectionFailed("Timeout de conexión")
        }
    }

    @SuppressLint("MissingPermission")
    fun connect() {
        if (isConnecting) return
        isConnecting = true
        handler.postDelayed(timeoutRunnable, CONNECTION_TIMEOUT)

        bluetoothGatt = device.connectGatt(context.applicationContext, false, gattCallback)
    }

    @SuppressLint("MissingPermission")
    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            handler.post {
                isConnecting = false
                handler.removeCallbacks(timeoutRunnable)

                when (newState) {
                    BluetoothProfile.STATE_CONNECTED -> callback.onConnected()
                    BluetoothProfile.STATE_DISCONNECTED -> callback.onConnectionFailed("Desconectat")
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        bluetoothGatt?.disconnect()
        bluetoothGatt?.close()
        bluetoothGatt = null
        isConnecting = false
    }
}
