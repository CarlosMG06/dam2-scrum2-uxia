package com.example.uixia.ui.ajustos.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.uixia.R
import com.example.uixia.ui.classes.BluetoothDeviceItem

class BluetoothAdapterRecycler(
    private val devices: MutableList<BluetoothDeviceItem>,
    private val onClick: (BluetoothDeviceItem) -> Unit,
    private val onDelete: (BluetoothDeviceItem) -> Unit
) : RecyclerView.Adapter<BluetoothAdapterRecycler.ViewHolder>() {

    //vista de cada fila del Recycler
    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(R.id.deviceName)
        val mac: TextView = view.findViewById(R.id.deviceDetails)
        val deleteBtn: ImageButton = view.findViewById(R.id.buttonDelete)
    }

    //inflamos el xml del item
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_device, parent, false)
        return ViewHolder(view)
    }


    //rellenamos con datos
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val device = devices[position]
        holder.name.text = device.name ?: "Dispositiu sense nom"
        holder.mac.text = device.address

        holder.itemView.setOnClickListener {
            onClick(device)
        }
        //elimino dispositivo
        holder.deleteBtn.setOnClickListener {
            onDelete(device)
        }
    }

    override fun getItemCount() = devices.size

    /// Se llama cuando llegan nuevos dispositivos
    fun updateList(newList: List<BluetoothDeviceItem>) {
        devices.clear()
        devices.addAll(newList)
        notifyDataSetChanged()
    }
}
