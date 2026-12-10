
package com.virtualcam.app

import android.Manifest
import android.content.Intent
import android.content.ClipData
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.VideoView
import android.widget.MediaController
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {

    private lateinit var previewView: PreviewView
    private lateinit var imageView: ImageView
    private lateinit var videoView: VideoView

    private var selectedUri: Uri? = null
    private var selectedMimeType: String = "image/*"

    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) startCamera()
        }

    private val mediaPicker =
        registerForActivityResult(
            ActivityResultContracts.PickVisualMedia()
        ) { uri: Uri? ->

            if (uri != null) {
                selectedUri = uri
                selectedMimeType =
                    contentResolver.getType(uri) ?: "image/*"

                previewView.visibility = View.GONE

                if (selectedMimeType.startsWith("video/")) {
                    imageView.visibility = View.GONE
                    videoView.visibility = View.VISIBLE
                    videoView.setVideoURI(uri)
                } else {
                    videoView.stopPlayback()
                    videoView.visibility = View.GONE
                    imageView.visibility = View.VISIBLE
                    imageView.setImageURI(uri)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
        }

        val title = TextView(this).apply {
            text = "VirtualCam"
            textSize = 28f
        }

        previewView = PreviewView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        imageView = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            scaleType = ImageView.ScaleType.FIT_CENTER
            visibility = View.GONE
        }

        videoView = VideoView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            visibility = View.GONE

            val controller = MediaController(this@MainActivity)
            controller.setAnchorView(this)
            setMediaController(controller)

            setOnPreparedListener { mediaPlayer ->
                mediaPlayer.start()
            }
        }

        val galleryButton = Button(this).apply {
            text = "Escolher foto ou vídeo"
            setOnClickListener {
                mediaPicker.launch(
                    PickVisualMediaRequest(
                        ActivityResultContracts.PickVisualMedia.ImageAndVideo
                    )
                )
            }
        }

        val shareButton = Button(this).apply {
            text = "Compartilhar mídia"
            setOnClickListener {
                val uri = selectedUri

                if (uri != null) {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = selectedMimeType
                        putExtra(Intent.EXTRA_STREAM, uri)
                        clipData = ClipData.newUri(
                            contentResolver,
                            "Mídia VirtualCam",
                            uri
                        )
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }

                    startActivity(
                        Intent.createChooser(
                            intent,
                            "Compartilhar com"
                        )
                    )
                }
            }
        }

        val cameraButton = Button(this).apply {
            text = "Voltar para câmera"
            setOnClickListener {
                videoView.stopPlayback()
                imageView.visibility = View.GONE
                videoView.visibility = View.GONE
                previewView.visibility = View.VISIBLE
                checkCameraPermission()
            }
        }

        layout.addView(title)
        layout.addView(previewView)
        layout.addView(imageView)
        layout.addView(videoView)
        layout.addView(galleryButton)
        layout.addView(shareButton)
        layout.addView(cameraButton)

        setContentView(layout)

        checkCameraPermission()
    }

    private fun checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun startCamera() {
        val cameraProviderFuture =
            ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build()

            preview.setSurfaceProvider(previewView.surfaceProvider)

            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                this,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview
            )
        }, ContextCompat.getMainExecutor(this))
    }
}
