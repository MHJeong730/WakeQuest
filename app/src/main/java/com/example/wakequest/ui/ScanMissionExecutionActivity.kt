package com.example.wakequest.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.example.wakequest.R
import com.example.wakequest.databinding.ActivityScanMissionExecutionBinding
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class ScanMissionExecutionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityScanMissionExecutionBinding

    private var isMissionCompleted = false
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var cameraExecutor: ExecutorService
    private val scanner: BarcodeScanner by lazy { BarcodeScanning.getClient() }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            binding.textPermissionDenied.visibility = View.GONE
            startCamera()
        } else {
            showPermissionDeniedUI()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        turnOnScreenAndShowOnLock()
        binding = ActivityScanMissionExecutionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        cameraExecutor = Executors.newSingleThreadExecutor()

        checkCameraPermission()
    }

    private fun checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            binding.textPermissionDenied.visibility = View.GONE
            startCamera()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()

                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(binding.previewView.surfaceProvider)
                }

                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                    processImageProxy(imageProxy)
                }

                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageAnalysis)
            } catch (e: Exception) {
                binding.textPermissionDenied.visibility = View.VISIBLE
                binding.textPermissionDenied.text = "Failed to initialize camera: ${e.localizedMessage}"
            }
        }, ContextCompat.getMainExecutor(this))
    }

    @OptIn(ExperimentalGetImage::class)
    private fun processImageProxy(imageProxy: ImageProxy) {
        if (isMissionCompleted) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    if (isMissionCompleted) return@addOnSuccessListener
                    for (barcode in barcodes) {
                        val rawValue = barcode.rawValue
                        if (rawValue == getTargetBarcode()) {
                            onMissionComplete()
                            break
                        }
                    }
                }
                .addOnFailureListener {
                    // Ignore frame analysis errors
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
        }
    }

    /**
     * Target barcode value to match for mission completion.
     * Checks RingSession's scanCode first, falls back to "WAKEQUEST-1234" if null/empty.
     */
    private fun getTargetBarcode(): String {
        val scanCode = com.example.wakequest.ring.RingSession.state.value.scanCode
        return if (!scanCode.isNullOrEmpty()) scanCode else "WAKEQUEST-1234"
    }

    private fun onMissionComplete() {
        if (isMissionCompleted) return
        isMissionCompleted = true

        runOnUiThread {
            binding.textInstruction.text = "Mission complete"
            binding.textInstruction.setTextColor(ContextCompat.getColor(this, R.color.wakequest_orange))
        }

        handler.postDelayed({
            val intent = Intent(this, SuccessActivity::class.java)
            startActivity(intent)
            finish()
        }, 1500L)
    }

    private fun showPermissionDeniedUI() {
        binding.textPermissionDenied.visibility = View.VISIBLE
        binding.textInstruction.text = "Camera permission is required for the scan mission."
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        cameraExecutor.shutdown()
        scanner.close()
    }
}
