package com.example.camarapp

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresPermission
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import com.example.miccamgps.CamerAppViewModel
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale


class MainActivity : AppCompatActivity() {

    private lateinit var vm: CamerAppViewModel
    private var recorder: MediaRecorder? = null
    private lateinit var fused: FusedLocationProviderClient

    private lateinit var btnRecord: Button
    private lateinit var btnStop: Button
    private lateinit var btnTakePhoto: Button
    private lateinit var tvRecording: TextView
    private lateinit var tvLocation: TextView
    private lateinit var tvAudioPath: TextView
    private lateinit var ivPhoto: ImageView

    private lateinit var multiplePermLauncher: ActivityResultLauncher<Array<String>>
    private lateinit var takePictureLauncher: ActivityResultLauncher<Uri>

    private var photoUri: Uri? = null
    private var currentAudioPath: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        initComponents()
        initObservers()
        initListeners()
        initPerms()
    }
    private fun initComponents(){
        vm = ViewModelProvider(this)[CamerAppViewModel::class.java]
        fused = LocationServices.getFusedLocationProviderClient(this)
        btnRecord = findViewById(R.id.btnRecord)
        btnStop = findViewById(R.id.btnStop)
        btnTakePhoto = findViewById(R.id.btnTakePhoto)
        tvRecording = findViewById(R.id.tvRecording)
        tvLocation = findViewById(R.id.tvLocation)
        tvAudioPath = findViewById(R.id.tvAudioPath)
        ivPhoto = findViewById(R.id.ivPhoto)
    }
    private fun initObservers(){
        vm.isRecording.observe(this) { tvRecording.visibility = if (it) android.view.View.VISIBLE else android.view.View.GONE }
        vm.audioPath.observe(this) { tvAudioPath.text = "Ruta del archivo: ${it ?: "-"}" }
        vm.photoUri.observe(this) { uri -> uri?.let { ivPhoto.setImageURI(it) } }
        vm.latLngText.observe(this) { tvLocation.text = it }
    }
    @SuppressLint("MissingPermission")
    private fun initListeners(){
        btnRecord.setOnClickListener { startRecordingFlow() }
        btnStop.setOnClickListener { stopRecordingFlow() }
        btnTakePhoto.setOnClickListener { takePhotoFlow() }
        takePictureLauncher = registerForActivityResult(
            ActivityResultContracts.TakePicture()
        ) { success ->
            if (success) {
                vm.setPhotoUri(photoUri)
            }
        }
    }

    private fun initPerms(){
        multiplePermLauncher = registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { granted ->
        }

    }
    private fun startRecordingFlow() {
        if (!hasPermissions(arrayOf(Manifest.permission.RECORD_AUDIO))) {
            multiplePermLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
            return
        }
        startRecording()
    }

    private fun startRecording() {
        val time = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(System.currentTimeMillis())
        val audioFile = File(externalCacheDir, "rec_$time.3gp")
        currentAudioPath = audioFile.absolutePath
        vm.setAudioPath(currentAudioPath)

        recorder = MediaRecorder().apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP)
            setOutputFile(currentAudioPath)
            setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB)
            prepare()
            start()
        }
        vm.setRecording(true)
    }

    @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    private fun stopRecordingFlow() {
        stopRecording()
        requestLocationOnce()
    }

    private fun stopRecording() {
        try {
            recorder?.apply {
                stop()
                release()
            }
        } catch (_: Exception) {
        }
        recorder = null
        vm.setRecording(false)
    }
    @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    private fun requestLocationOnce() {
        if (!hasPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION))) {
            multiplePermLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION))
            return
        }
        fused.lastLocation.addOnSuccessListener { loc ->
            val text = if (loc != null) {
                "Ubicacion GPS: ${loc.latitude}, ${loc.longitude}"
            } else {
                "Ubicacion GPS: (no disponible)"
            }
            vm.setLatLngText(text)
        }.addOnFailureListener {
            vm.setLatLngText("Ubicacion GPS: (error)")
        }
    }
    private fun takePhotoFlow() {
        val needPerms = buildList {
            add(Manifest.permission.CAMERA)
            if (Build.VERSION.SDK_INT <= 28) add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }.toTypedArray()

        if (!hasPermissions(needPerms)) {
            multiplePermLauncher.launch(needPerms)
            return
        }
        photoUri = createImageUri()
        photoUri?.let { takePictureLauncher.launch(it) }
    }

    private fun createImageUri(): Uri? {
        val imagesDir = File(cacheDir, "images").apply { if (!exists()) mkdirs() }
        val time = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(System.currentTimeMillis())
        val imageFile = File(imagesDir, "photo_$time.jpg")
        return FileProvider.getUriForFile(this, "$packageName.fileprovider", imageFile)
    }
    private fun hasPermissions(perms: Array<String>): Boolean =
        perms.all { ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }

    override fun onStop() {
        super.onStop()
        if (vm.isRecording.value == true) {
            stopRecording()
        }
    }

}