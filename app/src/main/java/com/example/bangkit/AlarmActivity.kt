package com.example.bangkit

import android.app.KeyguardManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

private val BgDarkAlarm = Color(0xFF0A0A0C)
private val CardDarkAlarm = Color(0xFF141418)
private val DividerDarkAlarm = Color(0xFF222228)
private val AccentRedAlarm = Color(0xFFFF4B4B)
private val TextPrimaryAlarm = Color(0xFFF4F4F6)
private val TextSecondaryAlarm = Color(0xFF8A8A96)

private val NunitoFont = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_medium, FontWeight.Medium),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold)
)

private val AlarmTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = NunitoFont,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        fontFeatureSettings = "tnum"
    ),
    titleLarge = TextStyle(
        fontFamily = NunitoFont,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp
    ),
    titleMedium = TextStyle(
        fontFamily = NunitoFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = NunitoFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = NunitoFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp
    )
)

private val AlarmColors = darkColorScheme(
    primary = AccentRedAlarm,
    background = BgDarkAlarm,
    surface = CardDarkAlarm,
    onPrimary = Color.White,
    onBackground = TextPrimaryAlarm,
    onSurface = TextPrimaryAlarm
)

class AlarmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        AlarmState.aktif = true

        // Nyalakan layar & tampil di atas lockscreen
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        keyguardManager.requestDismissKeyguard(this, null)

        // Blokir tombol Back
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Sengaja dikosongkan agar tidak bisa keluar sebelum misi selesai
            }
        })

        setContent {
            val currentDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = currentDensity.density,
                    fontScale = 1f
                )
            ) {
                MaterialTheme(
                    colorScheme = AlarmColors,
                    typography = AlarmTypography
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = BgDarkAlarm
                    ) {
                        AlarmMissionRouter(onSelesai = { matikanAlarm() })
                    }
                }
            }
        }
    }

    // Blokir tombol Volume Naik & Turun
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        return when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP,
            KeyEvent.KEYCODE_VOLUME_DOWN,
            KeyEvent.KEYCODE_VOLUME_MUTE -> true
            else -> super.dispatchKeyEvent(event)
        }
    }

    // Tarik balik ke depan jika kehilangan fokus
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus && AlarmState.aktif) {
            bukaUlangDiriSendiri()
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (AlarmState.aktif) {
            bukaUlangDiriSendiri()
        }
    }

    override fun onStop() {
        super.onStop()
        if (AlarmState.aktif) {
            bukaUlangDiriSendiri()
        }
    }

    private fun bukaUlangDiriSendiri() {
        val intent = Intent(this, AlarmActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }

        // Jalankan via PendingIntent agar tidak kena delay background launch biasa
        try {
            val pi = PendingIntent.getActivity(
                this,
                888888,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            pi.send()
        } catch (_: Exception) {
            startActivity(intent)
        }
    }

    private fun matikanAlarm() {
        AlarmState.aktif = false
        AlarmState.progres = 0

        startService(
            Intent(this, AlarmService::class.java).setAction(AlarmService.AKSI_STOP)
        )
        finish()
    }
}

@Composable
private fun AlarmMissionRouter(onSelesai: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("bangkit_prefs", Context.MODE_PRIVATE) }

    val daftarMisi = remember {
        val poolMisi = buildList {
            if (prefs.getBoolean("misi_pushup", true)) add("PUSH_UP")
            if (prefs.getBoolean("misi_squat", true)) add("SQUAT")
            if (prefs.getBoolean("misi_plank", true)) add("PLANK")
            if (prefs.getBoolean("misi_jumping_jack", false)) add("JUMPING_JACK")
            if (prefs.getBoolean("misi_soal", true)) add("SOAL")
        }

        if (poolMisi.isEmpty()) {
            emptyList()
        } else {
            // Selalu isi tepat 5 misi dengan memutar dari pool yang aktif
            List(5) { i -> poolMisi[i % poolMisi.size] }
        }
    }

    var indexMisi by remember { mutableIntStateOf(0) }

    if (daftarMisi.isEmpty()) {
        LayarMatikanLangsung(onSelesai = onSelesai)
        return
    }

    val misiSekarang = daftarMisi.getOrNull(indexMisi)
    if (misiSekarang == null) {
        onSelesai()
        return
    }

    val lanjut = {
        if (indexMisi + 1 >= daftarMisi.size) {
            onSelesai()
        } else {
            indexMisi += 1
        }
    }

    when (misiSekarang) {
        "SOAL" -> LayarSoalAcak(
            stepKey = indexMisi,
            urutan = "${indexMisi + 1} / ${daftarMisi.size}",
            onSelesai = lanjut
        )
        else -> {
            PushUpCameraScreen(onSelesai = lanjut)
        }
    }
}

@Composable
private fun LayarMatikanLangsung(onSelesai: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDarkAlarm)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Waktunya Bangun!",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimaryAlarm
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Tidak ada misi yang aktif di tab Tugas.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondaryAlarm,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onSelesai,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentRedAlarm)
        ) {
            Text("Matikan Alarm", style = MaterialTheme.typography.titleMedium, color = Color.White)
        }
    }
}

private data class SoalItem(
    val kategori: String,
    val pertanyaan: String,
    val jawaban: String,
    val hanyaAngka: Boolean = false
)

private val bankSoalUmum = listOf(
    SoalItem("PENGETAHUAN UMUM", "Ibukota Provinsi Jawa Barat?", "bandung"),
    SoalItem("PENGETAHUAN UMUM", "Planet terbesar di tata surya?", "jupiter"),
    SoalItem("PENGETAHUAN UMUM", "Berapa jumlah hari dalam 1 minggu?", "7", hanyaAngka = true),
    SoalItem("PENGETAHUAN UMUM", "Berapa jumlah provinsi di Indonesia saat ini?", "38", hanyaAngka = true),
    SoalItem("PENGETAHUAN UMUM", "Benua terkecil di dunia?", "australia"),
    SoalItem("PENGETAHUAN UMUM", "Negara asal makanan sushi?", "jepang"),
    SoalItem("PENGETAHUAN UMUM", "Mata uang negara Jepang?", "yen"),
    SoalItem("PENGETAHUAN UMUM", "Lambang kimia untuk air?", "h2o"),
    SoalItem("PENGETAHUAN UMUM", "Hewan tercepat di darat?", "cheetah"),
    SoalItem("PENGETAHUAN UMUM", "Alat untuk mengukur suhu tubuh?", "termometer"),
    SoalItem("PENGETAHUAN UMUM", "Berapa jumlah bulan dalam 1 tahun?", "12", hanyaAngka = true),
    SoalItem("PENGETAHUAN UMUM", "Samudra terluas di dunia?", "pasifik"),
    SoalItem("PENGETAHUAN UMUM", "Gunung tertinggi di Pulau Jawa?", "semeru"),
    SoalItem("PENGETAHUAN UMUM", "Ibu kota negara Indonesia?", "jakarta"),
    SoalItem("PENGETAHUAN UMUM", "Organ tubuh yang memompa darah?", "jantung"),
    SoalItem("PENGETAHUAN UMUM", "Gas yang dibutuhkan manusia untuk bernapas?", "oksigen"),
    SoalItem("PENGETAHUAN UMUM", "Berapa sudut siku-siku dalam derajat?", "90", hanyaAngka = true),
    SoalItem("PENGETAHUAN UMUM", "Jumlah sisi pada bangun datar segi enam?", "6", hanyaAngka = true),
    SoalItem("PENGETAHUAN UMUM", "Bahasa resmi negara Brasil?", "portugis"),
    SoalItem("PENGETAHUAN UMUM", "Warna primer selain merah dan kuning?", "biru")
)

private fun buatSoalAcak(): SoalItem {
    val jenis = Random.nextInt(5)
    return when (jenis) {
        0 -> {
            val a = Random.nextInt(15, 79)
            val b = Random.nextInt(11, 49)
            SoalItem("MATEMATIKA", "Berapa hasil dari $a + $b ?", (a + b).toString(), hanyaAngka = true)
        }
        1 -> {
            val a = Random.nextInt(40, 99)
            val b = Random.nextInt(12, a - 5)
            SoalItem("MATEMATIKA", "Berapa hasil dari $a - $b ?", (a - b).toString(), hanyaAngka = true)
        }
        2 -> {
            val a = Random.nextInt(6, 15)
            val b = Random.nextInt(3, 12)
            SoalItem("MATEMATIKA", "Berapa hasil dari $a × $b ?", (a * b).toString(), hanyaAngka = true)
        }
        3 -> {
            val pembagi = Random.nextInt(3, 12)
            val hasil = Random.nextInt(4, 15)
            val total = pembagi * hasil
            SoalItem("MATEMATIKA", "Berapa hasil dari $total ÷ $pembagi ?", hasil.toString(), hanyaAngka = true)
        }
        else -> bankSoalUmum.random()
    }
}

@Composable
private fun LayarSoalAcak(
    stepKey: Int,
    urutan: String,
    onSelesai: () -> Unit
) {
    val soalItem = remember(stepKey) { buatSoalAcak() }
    var input by remember(stepKey) { mutableStateOf("") }
    var salah by remember(stepKey) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDarkAlarm)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "MISI $urutan · ${soalItem.kategori}",
            style = MaterialTheme.typography.labelMedium,
            color = AccentRedAlarm
        )
        Spacer(Modifier.height(12.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardDarkAlarm),
            border = BorderStroke(1.dp, DividerDarkAlarm)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    soalItem.pertanyaan,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimaryAlarm,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = if (soalItem.hanyaAngka) {
                            it.filter { ch -> ch.isDigit() }
                        } else {
                            it
                        }
                        salah = false
                    },
                    label = { Text("Jawaban") },
                    singleLine = true,
                    isError = salah,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentRedAlarm,
                        unfocusedBorderColor = DividerDarkAlarm,
                        focusedLabelColor = AccentRedAlarm,
                        unfocusedLabelColor = TextSecondaryAlarm,
                        focusedTextColor = TextPrimaryAlarm,
                        unfocusedTextColor = TextPrimaryAlarm
                    )
                )
                if (salah) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Jawaban belum tepat, coba lagi.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AccentRedAlarm
                    )
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        if (input.trim().equals(soalItem.jawaban, ignoreCase = true)) {
                            onSelesai()
                        } else {
                            salah = true
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRedAlarm)
                ) {
                    Text("Kirim Jawaban", style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
            }
        }
    }
}