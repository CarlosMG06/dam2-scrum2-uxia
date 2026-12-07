package com.example.uixia.ui.ajustos.utils

import android.content.Context

object BluetoothUtils {
    fun getSavedDeviceMac(context: Context): String? {
        val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        return prefs.getString("DEVICE_MAC", null)
    }
}
