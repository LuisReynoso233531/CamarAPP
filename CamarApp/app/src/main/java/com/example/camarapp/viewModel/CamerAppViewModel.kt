package com.example.miccamgps

import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

class CamerAppViewModel : ViewModel() {

    private val _isRecording = MutableLiveData(false)
    val isRecording: LiveData<Boolean> = _isRecording

    private val _audioPath = MutableLiveData<String?>()
    val audioPath: LiveData<String?> = _audioPath

    private val _photoUri = MutableLiveData<Uri?>()
    val photoUri: LiveData<Uri?> = _photoUri

    private val _latLngText = MutableLiveData<String>("Ubicacion: ")
    val latLngText: LiveData<String> = _latLngText

    fun setRecording(value: Boolean) { _isRecording.value = value }
    fun setAudioPath(path: String?) { _audioPath.value = path }
    fun setPhotoUri(uri: Uri?) { _photoUri.value = uri }
    fun setLatLngText(text: String) { _latLngText.value = text }
}
