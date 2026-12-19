package com.example.bangkit

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.atan2

enum class JenisOlahraga(val nama: String, val target: Int, val satuan: String) {
    PUSH_UP("PUSH-UP", 10, "kali"),
    SQUAT("SQUAT", 10, "kali"),
    PLANK("PLANK", 60, "detik"),
    JUMPING_JACK("JUMPING JACK", 15, "kali")
}

// Disesuaikan sedikit lebih toleran agar tetap terbaca di ruangan redup
private const val MIN_CONFIDENCE = 0.55f

@OptIn(ExperimentalGetImage::class)
@Composable
fun PushUpCameraScreen(
    jenis: JenisOlahraga = JenisOlahraga.PUSH_UP,
    onSelesai: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var izinKamera by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
        )
    }

    val launcherIzin = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> izinKamera = granted }

    LaunchedEffect(Unit) {
        if (!izinKamera) {
            launcherIzin.launch(Manifest.permission.CAMERA)
        }
    }

    var progres by remember(jenis) { mutableIntStateOf(0) }
    var sedangTurun by remember(jenis) { mutableStateOf(false) }
    var plankMulaiMs by remember(jenis) { mutableLongStateOf(0L) }
    var posisiValid by remember(jenis) { mutableStateOf(false) }

    var poseSaatIni by remember(jenis) { mutableStateOf<Pose?>(null) }
    var frameWidth by remember { mutableIntStateOf(1) }
    var frameHeight by remember { mutableIntStateOf(1) }
    val titikHalus = remember(jenis) { mutableMapOf<Int, Offset>() }

    var statusTeks by remember(jenis) {
        mutableStateOf(
            when (jenis) {
                JenisOlahraga.PUSH_UP -> "Posisikan seluruh lengan & bahu dari samping"
                JenisOlahraga.SQUAT -> "Mundur hingga pinggul, lutut & kaki terlihat"
                JenisOlahraga.PLANK -> "Posisikan tubuh mendatar (horizontal) dari samping"
                JenisOlahraga.JUMPING_JACK -> "Mundur agar seluruh badan terlihat"
            }
        )
    }

    if (!izinKamera) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF121214))
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Izin Kamera Diperlukan",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { launcherIzin.launch(Manifest.permission.CAMERA) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5252))
            ) {
                Text("Izinkan Kamera")
            }
        }
        return
    }

    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val poseDetector = remember {
        val options = PoseDetectorOptions.Builder()
            .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
            .build()
        PoseDetection.getClient(options)
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                ProcessCameraProvider.getInstance(context).get().unbindAll()
            } catch (_: Exception) {
            }
            poseDetector.close()
            cameraExecutor.shutdown()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }

                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()

                    imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                        val mediaImage = imageProxy.image
                        if (mediaImage != null) {
                            val rotasi = imageProxy.imageInfo.rotationDegrees
                            if (rotasi == 90 || rotasi == 270) {
                                frameWidth = imageProxy.height
                                frameHeight = imageProxy.width
                            } else {
                                frameWidth = imageProxy.width
                                frameHeight = imageProxy.height
                            }

                            val image = InputImage.fromMediaImage(mediaImage, rotasi)
                            poseDetector.process(image)
                                .addOnSuccessListener { pose ->
                                    poseSaatIni = pose

                                    when (jenis) {
                                        JenisOlahraga.PUSH_UP -> {
                                            val bahu = ambilLandmarkValid(pose, PoseLandmark.LEFT_SHOULDER, PoseLandmark.RIGHT_SHOULDER)
                                            val siku = ambilLandmarkValid(pose, PoseLandmark.LEFT_ELBOW, PoseLandmark.RIGHT_ELBOW)
                                            val pergelangan = ambilLandmarkValid(pose, PoseLandmark.LEFT_WRIST, PoseLandmark.RIGHT_WRIST)
                                            val pinggul = ambilLandmarkValid(pose, PoseLandmark.LEFT_HIP, PoseLandmark.RIGHT_HIP)

                                            if (bahu != null && siku != null && pergelangan != null && pinggul != null) {
                                                val tubuhMendatar = abs(bahu.position.y - pinggul.position.y) <
                                                        abs(bahu.position.x - pinggul.position.x) * 1.4f

                                                if (!tubuhMendatar) {
                                                    posisiValid = false
                                                    statusTeks = "Posisikan badan mendatar seperti push-up"
                                                } else {
                                                    posisiValid = true
                                                    val sudut = hitungSudut(
                                                        bahu.position.x, bahu.position.y,
                                                        siku.position.x, siku.position.y,
                                                        pergelangan.position.x, pergelangan.position.y
                                                    )
                                                    if (sudut < 95.0) {
                                                        sedangTurun = true
                                                        statusTeks = "Bagus! Dorong NAIK"
                                                    } else if (sudut > 155.0 && sedangTurun) {
                                                        sedangTurun = false
                                                        progres += 1
                                                        statusTeks = "Mantap! Lanjut push-up"
                                                        if (progres >= jenis.target) onSelesai()
                                                    } else if (!sedangTurun) {
                                                        statusTeks = "Turunkan badan (sudut siku: ${sudut.toInt()}°)"
                                                    }
                                                }
                                            } else {
                                                posisiValid = false
                                                statusTeks = "Pastikan bahu, siku, tangan & pinggul terlihat jelas"
                                            }
                                        }

                                        JenisOlahraga.SQUAT -> {
                                            val pinggul = ambilLandmarkValid(pose, PoseLandmark.LEFT_HIP, PoseLandmark.RIGHT_HIP)
                                            val lutut = ambilLandmarkValid(pose, PoseLandmark.LEFT_KNEE, PoseLandmark.RIGHT_KNEE)
                                            val kaki = ambilLandmarkValid(pose, PoseLandmark.LEFT_ANKLE, PoseLandmark.RIGHT_ANKLE)

                                            if (pinggul != null && lutut != null && kaki != null) {
                                                posisiValid = true
                                                val sudut = hitungSudut(
                                                    pinggul.position.x, pinggul.position.y,
                                                    lutut.position.x, lutut.position.y,
                                                    kaki.position.x, kaki.position.y
                                                )
                                                if (sudut < 100.0) {
                                                    sedangTurun = true
                                                    statusTeks = "Bagus! Berdiri / lompat NAIK"
                                                } else if (sudut > 160.0 && sedangTurun) {
                                                    sedangTurun = false
                                                    progres += 1
                                                    statusTeks = "Mantap! Lanjut squat"
                                                    if (progres >= jenis.target) onSelesai()
                                                } else if (!sedangTurun) {
                                                    statusTeks = "Tekuk lutut (sudut: ${sudut.toInt()}°)"
                                                }
                                            } else {
                                                posisiValid = false
                                                statusTeks = "Mundur sedikit agar pinggul, lutut & kaki terlihat"
                                            }
                                        }

                                        JenisOlahraga.PLANK -> {
                                            val bahu = ambilLandmarkValid(pose, PoseLandmark.LEFT_SHOULDER, PoseLandmark.RIGHT_SHOULDER)
                                            val pinggul = ambilLandmarkValid(pose, PoseLandmark.LEFT_HIP, PoseLandmark.RIGHT_HIP)
                                            val kaki = ambilLandmarkValid(pose, PoseLandmark.LEFT_ANKLE, PoseLandmark.RIGHT_ANKLE)

                                            if (bahu != null && pinggul != null && kaki != null) {
                                                val sudutTubuh = hitungSudut(
                                                    bahu.position.x, bahu.position.y,
                                                    pinggul.position.x, pinggul.position.y,
                                                    kaki.position.x, kaki.position.y
                                                )
                                                val tubuhMendatar = abs(bahu.position.y - pinggul.position.y) <
                                                        abs(bahu.position.x - pinggul.position.x) * 0.6f

                                                if (!tubuhMendatar) {
                                                    plankMulaiMs = 0L
                                                    posisiValid = false
                                                    statusTeks = "Jangan berdiri/muka saja! Tubuh harus mendatar"
                                                } else if (sudutTubuh in 150.0..185.0) {
                                                    posisiValid = true
                                                    val sekarang = System.currentTimeMillis()
                                                    if (plankMulaiMs == 0L) {
                                                        plankMulaiMs = sekarang
                                                    } else {
                                                        val detik = ((sekarang - plankMulaiMs) / 1000L).toInt()
                                                        progres = detik.coerceAtMost(jenis.target)
                                                        statusTeks = "Posisi plank mantap! Tahan terus"
                                                        if (progres >= jenis.target) onSelesai()
                                                    }
                                                } else {
                                                    plankMulaiMs = 0L
                                                    posisiValid = false
                                                    statusTeks = "Luruskan punggung & pinggul (${sudutTubuh.toInt()}°)"
                                                }
                                            } else {
                                                plankMulaiMs = 0L
                                                posisiValid = false
                                                statusTeks = "Posisikan HP agar bahu, pinggul & kaki terlihat"
                                            }
                                        }

                                        JenisOlahraga.JUMPING_JACK -> {
                                            val bahu = ambilLandmarkValid(pose, PoseLandmark.LEFT_SHOULDER, PoseLandmark.RIGHT_SHOULDER)
                                            val tangan = ambilLandmarkValid(pose, PoseLandmark.LEFT_WRIST, PoseLandmark.RIGHT_WRIST)
                                            val kakiKiri = pose.getPoseLandmark(PoseLandmark.LEFT_ANKLE)
                                            val kakiKanan = pose.getPoseLandmark(PoseLandmark.RIGHT_ANKLE)

                                            if (bahu != null && tangan != null && kakiKiri != null && kakiKanan != null &&
                                                kakiKiri.inFrameLikelihood >= MIN_CONFIDENCE &&
                                                kakiKanan.inFrameLikelihood >= MIN_CONFIDENCE
                                            ) {
                                                posisiValid = true
                                                val tanganDiAtas = tangan.position.y < bahu.position.y
                                                val kakiTerbuka = abs(kakiKiri.position.x - kakiKanan.position.x) > 120f

                                                if (tanganDiAtas && kakiTerbuka) {
                                                    sedangTurun = true
                                                    statusTeks = "Bagus! Rapatkan kembali"
                                                } else if (!tanganDiAtas && sedangTurun) {
                                                    sedangTurun = false
                                                    progres += 1
                                                    statusTeks = "Mantap! Lanjut jumping jack"
                                                    if (progres >= jenis.target) onSelesai()
                                                } else if (!sedangTurun) {
                                                    statusTeks = "Lompat & angkat tangan di atas kepala"
                                                }
                                            } else {
                                                posisiValid = false
                                                statusTeks = "Mundur agar seluruh badan terlihat"
                                            }
                                        }
                                    }
                                }
                                .addOnFailureListener { e ->
                                    Log.e("OlahragaCamera", "Pose error", e)
                                }
                                .addOnCompleteListener {
                                    imageProxy.close()
                                }
                        } else {
                            imageProxy.close()
                        }
                    }

                    try {
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_FRONT_CAMERA,
                            preview,
                            imageAnalysis
                        )
                    } catch (e: Exception) {
                        Log.e("OlahragaCamera", "Camera bind failed", e)
                    }
                }, ContextCompat.getMainExecutor(ctx))

                previewView
            }
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val pose = poseSaatIni ?: return@Canvas
            if (frameWidth <= 1 || frameHeight <= 1) return@Canvas

            val warnaGaris = if (posisiValid) Color(0xFF69F0AE) else Color(0xFFFF5252)
            val warnaTitik = if (posisiValid) Color(0xFF00E676) else Color(0xFFFFB74D)

            fun keLayar(tipe: Int, landmark: PoseLandmark): Offset {
                val scaleX = size.width / frameWidth.toFloat()
                val scaleY = size.height / frameHeight.toFloat()
                val targetX = size.width - (landmark.position.x * scaleX)
                val targetY = landmark.position.y * scaleY

                val lama = titikHalus[tipe]
                val halus = if (lama == null) {
                    Offset(targetX, targetY)
                } else {
                    Offset(
                        lama.x * 0.65f + targetX * 0.35f,
                        lama.y * 0.65f + targetY * 0.35f
                    )
                }
                titikHalus[tipe] = halus
                return halus
            }

            fun gambarGaris(tipeA: Int, tipeB: Int) {
                val a = pose.getPoseLandmark(tipeA)
                val b = pose.getPoseLandmark(tipeB)
                if (a != null && b != null &&
                    a.inFrameLikelihood >= MIN_CONFIDENCE &&
                    b.inFrameLikelihood >= MIN_CONFIDENCE
                ) {
                    drawLine(
                        color = warnaGaris,
                        start = keLayar(tipeA, a),
                        end = keLayar(tipeB, b),
                        strokeWidth = 8f,
                        cap = StrokeCap.Round
                    )
                }
            }

            gambarGaris(PoseLandmark.LEFT_SHOULDER, PoseLandmark.RIGHT_SHOULDER)
            gambarGaris(PoseLandmark.LEFT_HIP, PoseLandmark.RIGHT_HIP)
            gambarGaris(PoseLandmark.LEFT_SHOULDER, PoseLandmark.LEFT_HIP)
            gambarGaris(PoseLandmark.RIGHT_SHOULDER, PoseLandmark.RIGHT_HIP)
            gambarGaris(PoseLandmark.LEFT_SHOULDER, PoseLandmark.LEFT_ELBOW)
            gambarGaris(PoseLandmark.LEFT_ELBOW, PoseLandmark.LEFT_WRIST)
            gambarGaris(PoseLandmark.RIGHT_SHOULDER, PoseLandmark.RIGHT_ELBOW)
            gambarGaris(PoseLandmark.RIGHT_ELBOW, PoseLandmark.RIGHT_WRIST)
            gambarGaris(PoseLandmark.LEFT_HIP, PoseLandmark.LEFT_KNEE)
            gambarGaris(PoseLandmark.LEFT_KNEE, PoseLandmark.LEFT_ANKLE)
            gambarGaris(PoseLandmark.RIGHT_HIP, PoseLandmark.RIGHT_KNEE)
            gambarGaris(PoseLandmark.RIGHT_KNEE, PoseLandmark.RIGHT_ANKLE)

            val daftarSendi = listOf(
                PoseLandmark.LEFT_SHOULDER, PoseLandmark.RIGHT_SHOULDER,
                PoseLandmark.LEFT_ELBOW, PoseLandmark.RIGHT_ELBOW,
                PoseLandmark.LEFT_WRIST, PoseLandmark.RIGHT_WRIST,
                PoseLandmark.LEFT_HIP, PoseLandmark.RIGHT_HIP,
                PoseLandmark.LEFT_KNEE, PoseLandmark.RIGHT_KNEE,
                PoseLandmark.LEFT_ANKLE, PoseLandmark.RIGHT_ANKLE
            )
            daftarSendi.forEach { tipe ->
                val lm = pose.getPoseLandmark(tipe)
                if (lm != null && lm.inFrameLikelihood >= MIN_CONFIDENCE) {
                    drawCircle(color = warnaTitik, radius = 12f, center = keLayar(tipe, lm))
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(20.dp)
                .background(Color(0xCC121214), RoundedCornerShape(18.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "${jenis.nama}: $progres / ${jenis.target} ${jenis.satuan}",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (progres.toFloat() / jenis.target.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (posisiValid) Color(0xFF69F0AE) else Color(0xFFFF5252),
                trackColor = Color(0xFF2C2C32)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = statusTeks,
                fontSize = 14.sp,
                color = if (posisiValid) Color(0xFF69F0AE) else Color(0xFFFFB74D),
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun ambilLandmarkValid(
    pose: Pose,
    kiri: Int,
    kanan: Int
): PoseLandmark? {
    val lmKiri = pose.getPoseLandmark(kiri)
    val lmKanan = pose.getPoseLandmark(kanan)
    val kiriValid = lmKiri != null && lmKiri.inFrameLikelihood >= MIN_CONFIDENCE
    val kananValid = lmKanan != null && lmKanan.inFrameLikelihood >= MIN_CONFIDENCE
    return when {
        kiriValid && kananValid -> if (lmKiri!!.inFrameLikelihood >= lmKanan!!.inFrameLikelihood) lmKiri else lmKanan
        kiriValid -> lmKiri
        kananValid -> lmKanan
        else -> null
    }
}

private fun hitungSudut(
    ax: Float, ay: Float,
    bx: Float, by: Float,
    cx: Float, cy: Float
): Double {
    val rad = atan2((cy - by).toDouble(), (cx - bx).toDouble()) -
            atan2((ay - by).toDouble(), (ax - bx).toDouble())
    var deg = abs(Math.toDegrees(rad))
    if (deg > 180.0) deg = 360.0 - deg
    return deg
}