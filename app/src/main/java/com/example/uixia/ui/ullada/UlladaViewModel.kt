package com.example.uixia.ui.ullada

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

class UlladaViewModel : ViewModel() {

    private val _text = MutableLiveData<String>().apply {
        value = "This is UlladaFragment"
    }
    val text: LiveData<String> = _text
}