package com.archisha.visualaid

import android.speech.tts.TextToSpeech
import java.util.Locale
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.archisha.visualaid.ui.theme.VisualAidTheme
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions
import com.google.mlkit.vision.common.InputImage
import androidx.camera.core.CameraSelector
import androidx.lifecycle.LifecycleOwner
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ExperimentalGetImage




class MainActivity : ComponentActivity() {
    private lateinit var textToSpeech: TextToSpeech
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()


        if (ContextCompat.checkSelfPermission(
                this,
                android.Manifest.permission.CAMERA
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(android.Manifest.permission.CAMERA),
                100
            )
        }

        textToSpeech = TextToSpeech(this) { status ->
            if (status != TextToSpeech.ERROR) {
                textToSpeech.language = Locale.US
            }
        }



        setContent {
            VisualAidTheme {
                CameraScreen(textToSpeech)

            }
        }
    }

}
@OptIn(androidx.camera.core.ExperimentalGetImage::class)
@Composable
fun CameraScreen(textToSpeech: TextToSpeech) {

    val context = LocalContext.current

    // cooldown timer
    var lastSpokenTime = 0L

    AndroidView(
        factory = { ctx ->

            val previewView = androidx.camera.view.PreviewView(ctx)

            val cameraProviderFuture =
                androidx.camera.lifecycle.ProcessCameraProvider.getInstance(ctx)

            cameraProviderFuture.addListener({

                val cameraProvider = cameraProviderFuture.get()

                val preview =
                    androidx.camera.core.Preview.Builder().build()

                preview.setSurfaceProvider(previewView.surfaceProvider)

                val cameraSelector =
                    androidx.camera.core.CameraSelector.DEFAULT_BACK_CAMERA

                val imageAnalysis =
                    androidx.camera.core.ImageAnalysis.Builder()
                        .setBackpressureStrategy(
                            androidx.camera.core.ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
                        )
                        .build()

                val options =
                    ObjectDetectorOptions.Builder()
                        .setDetectorMode(ObjectDetectorOptions.STREAM_MODE)
                        .enableClassification()
                        .build()

                val objectDetector =
                    ObjectDetection.getClient(options)

                imageAnalysis.setAnalyzer(
                    ContextCompat.getMainExecutor(ctx)
                ) { imageProxy ->

                    val mediaImage = imageProxy.image

                    if (mediaImage != null) {

                        val image = InputImage.fromMediaImage(
                            mediaImage,
                            imageProxy.imageInfo.rotationDegrees
                        )

                        objectDetector.process(image)
                            .addOnSuccessListener { objects ->

                                if (objects.isNotEmpty()) {

                                    val currentTime = System.currentTimeMillis()

                                    if (currentTime - lastSpokenTime > 3000) {
                                        lastSpokenTime = currentTime

                                        textToSpeech.speak(
                                            "Object detected",
                                            TextToSpeech.QUEUE_FLUSH,
                                            null,
                                            null
                                        )
                                    }
                                }
                            }
                            .addOnCompleteListener {
                                imageProxy.close()
                            }

                    } else {
                        imageProxy.close()
                    }
                }

                cameraProvider.unbindAll()

                cameraProvider.bindToLifecycle(
                    context as LifecycleOwner,
                    cameraSelector,
                    preview,
                    imageAnalysis
                )

            }, ContextCompat.getMainExecutor(ctx))

            previewView
        },
        modifier = Modifier.fillMaxSize()
    )
}





@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    VisualAidTheme {
        Greeting("Android")
    }
}