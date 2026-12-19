package com.example.bangkit

import androidx.compose.ui.text.font.Font
import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

private val BgDark = Color(0xFF0A0A0C)
private val CardDark = Color(0xFF141418)
private val CardInactive = Color(0xFF101013)
private val DividerDark = Color(0xFF222228)
private val AccentRed = Color(0xFFFF4B4B)
private val TextPrimary = Color(0xFFF4F4F6)
private val TextSecondary = Color(0xFF8A8A96)

private val BangkitFont = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_medium, FontWeight.Medium),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold)
)

private val BangkitColors = darkColorScheme(
    primary = AccentRed,
    background = BgDark,
    surface = CardDark,
    onPrimary = Color.White,
    onBackground = TextPrimary,
    onSurface = TextPrimary
)

private val BangkitTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = BangkitFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 44.sp,
        letterSpacing = (-1.5).sp,
        fontFeatureSettings = "tnum"
    ),
    titleLarge = TextStyle(
        fontFamily = BangkitFont,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = BangkitFont,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = BangkitFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = BangkitFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.6.sp
    )
)

data class AlarmItem(
    val id: Int,
    val label: String,
    val jam: Int,
    val menit: Int,
    val hari: Set<Int>,
    val aktif: Boolean
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // Mengunci skala font agar tidak berubah mengikuti pengaturan ukuran teks di HP
            val currentDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = currentDensity.density,
                    fontScale = 1f
                )
            ) {
                MaterialTheme(
                    colorScheme = BangkitColors,
                    typography = BangkitTypography
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = BgDark
                    ) {
                        BangkitApp()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BangkitApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("bangkit_prefs", Context.MODE_PRIVATE) }

    var selectedTab by remember { mutableIntStateOf(0) }
    val daftarAlarm = remember {
        mutableStateListOf<AlarmItem>().apply {
            addAll(muatDaftarAlarm(prefs))
        }
    }
    var tampilDialogTambah by remember { mutableStateOf(false) }

    val izinAwal = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }
    LaunchedEffect(Unit) {
        val daftarIzin = mutableListOf(Manifest.permission.CAMERA)
        if (Build.VERSION.SDK_INT >= 33) {
            daftarIzin.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        izinAwal.launch(daftarIzin.toTypedArray())
    }

    val judulTopBar = when (selectedTab) {
        0 -> "Bangkit"
        1 -> "Misi Bangun"
        else -> "Pengaturan"
    }

    Scaffold(
        containerColor = BgDark,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_bangkit_logo),
                            contentDescription = "Logo Bangkit",
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            judulTopBar,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BgDark,
                    titleContentColor = TextPrimary
                )
            )
        },
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = { tampilDialogTambah = true },
                    containerColor = AccentRed,
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Tambah Alarm")
                }
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = DividerDark, thickness = 0.5.dp)
                NavigationBar(
                    containerColor = BgDark,
                    tonalElevation = 0.dp
                ) {
                    val items = listOf(
                        Triple("Alarm", Icons.Filled.Alarm, 0),
                        Triple("Tugas", Icons.Filled.FitnessCenter, 1),
                        Triple("Pengaturan", Icons.Filled.Settings, 2)
                    )
                    items.forEach { (label, icon, index) ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = {
                                Icon(
                                    icon,
                                    contentDescription = label,
                                    modifier = Modifier.size(22.dp)
                                )
                            },
                            label = {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AccentRed,
                                selectedTextColor = TextPrimary,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary,
                                indicatorColor = Color.Transparent
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
        ) {
            when (selectedTab) {
                0 -> AlarmTab(
                    daftarAlarm = daftarAlarm,
                    onToggleAlarm = { item, aktif ->
                        val idx = daftarAlarm.indexOfFirst { it.id == item.id }
                        if (idx >= 0) {
                            val baru = item.copy(aktif = aktif)
                            daftarAlarm[idx] = baru
                            simpanDaftarAlarm(prefs, daftarAlarm)
                            if (aktif) {
                                jadwalkanAlarmItem(context, baru)
                            } else {
                                batalkanAlarmItem(context, baru.id)
                            }
                        }
                    },
                    onHapusAlarm = { item ->
                        batalkanAlarmItem(context, item.id)
                        daftarAlarm.removeAll { it.id == item.id }
                        simpanDaftarAlarm(prefs, daftarAlarm)
                    },
                    onTesCepat = { setAlarm(context, 10) }
                )

                1 -> TugasTab()

                else -> PengaturanTab(
                    onBukaOverlay = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                        )
                    },
                    onAktifkanDeviceAdmin = {
                        val compName = ComponentName(context, BangkitDeviceAdmin::class.java)
                        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, compName)
                            putExtra(
                                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                                "Aktifkan agar aplikasi Bangkit tidak bisa dihapus saat alarm berbunyi."
                            )
                        }
                        context.startActivity(intent)
                    }
                )
            }
        }
    }

    if (tampilDialogTambah) {
        DialogTambahAlarm(
            onDismiss = { tampilDialogTambah = false },
            onSimpan = { label, jam, menit, hari ->
                val idBaru = (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
                val itemBaru = AlarmItem(
                    id = idBaru,
                    label = label.ifBlank { "Alarm" },
                    jam = jam,
                    menit = menit,
                    hari = hari,
                    aktif = true
                )
                daftarAlarm.add(itemBaru)
                simpanDaftarAlarm(prefs, daftarAlarm)
                jadwalkanAlarmItem(context, itemBaru)
                tampilDialogTambah = false
            }
        )
    }
}

@Composable
fun AlarmTab(
    daftarAlarm: List<AlarmItem>,
    onToggleAlarm: (AlarmItem, Boolean) -> Unit,
    onHapusAlarm: (AlarmItem) -> Unit,
    onTesCepat: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Spacer(Modifier.height(4.dp))

        if (daftarAlarm.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 48.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Belum ada alarm",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Ketuk tombol + untuk menambahkan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            daftarAlarm.forEach { item ->
                val teksJam = String.format(Locale.getDefault(), "%02d:%02d", item.jam, item.menit)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (item.aktif) CardDark else CardInactive
                    ),
                    border = BorderStroke(0.8.dp, if (item.aktif) Color(0xFF2B2223) else DividerDark)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = teksJam,
                                style = MaterialTheme.typography.displayLarge,
                                color = if (item.aktif) TextPrimary else Color(0xFF555560)
                            )
                            Text(
                                text = "${item.label}  ·  ${formatHari(item.hari)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (item.aktif) TextSecondary else Color(0xFF45454E)
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onHapusAlarm(item) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Filled.DeleteOutline,
                                    contentDescription = "Hapus",
                                    tint = Color(0xFF5C5C68),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            Switch(
                                checked = item.aktif,
                                onCheckedChange = { onToggleAlarm(item, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = AccentRed,
                                    uncheckedThumbColor = Color(0xFF70707C),
                                    uncheckedTrackColor = Color(0xFF1F1F25),
                                    uncheckedBorderColor = Color.Transparent
                                )
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        OutlinedButton(
            onClick = onTesCepat,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, DividerDark)
        ) {
            Icon(
                Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = AccentRed,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "Tes Alarm (10 detik)",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
        }

        Spacer(Modifier.height(84.dp))
    }
}

@Composable
fun DialogTambahAlarm(
    onDismiss: () -> Unit,
    onSimpan: (String, Int, Int, Set<Int>) -> Unit
) {
    val context = LocalContext.current
    var label by remember { mutableStateOf("") }
    var jam by remember { mutableIntStateOf(4) }
    var menit by remember { mutableIntStateOf(30) }
    var hariDipilih by remember {
        mutableStateOf(
            setOf(
                Calendar.MONDAY,
                Calendar.TUESDAY,
                Calendar.WEDNESDAY,
                Calendar.THURSDAY,
                Calendar.FRIDAY
            )
        )
    }

    val urutanHari = listOf(
        "Sen" to Calendar.MONDAY,
        "Sel" to Calendar.TUESDAY,
        "Rab" to Calendar.WEDNESDAY,
        "Kam" to Calendar.THURSDAY,
        "Jum" to Calendar.FRIDAY,
        "Sab" to Calendar.SATURDAY,
        "Min" to Calendar.SUNDAY
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardDark,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                "Alarm Baru",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(BgDark)
                        .clickable {
                            TimePickerDialog(
                                context,
                                { _, j, m ->
                                    jam = j
                                    menit = m
                                },
                                jam,
                                menit,
                                true
                            ).show()
                        }
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        String.format(Locale.getDefault(), "%02d:%02d", jam, menit),
                        style = MaterialTheme.typography.displayLarge,
                        color = TextPrimary
                    )
                }

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Label") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentRed,
                        unfocusedBorderColor = DividerDark,
                        focusedLabelColor = AccentRed,
                        unfocusedLabelColor = TextSecondary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    urutanHari.forEach { (nama, calDay) ->
                        val aktif = hariDipilih.contains(calDay)
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (aktif) AccentRed else Color(0xFF1F1F25))
                                .clickable {
                                    hariDipilih = if (aktif) {
                                        hariDipilih - calDay
                                    } else {
                                        hariDipilih + calDay
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                nama.take(1),
                                color = if (aktif) Color.White else TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSimpan(label, jam, menit, hariDipilih) },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentRed)
            ) {
                Text("Simpan", fontWeight = FontWeight.Medium)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = TextSecondary)
            }
        }
    )
}

@Composable
fun TugasTab() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("bangkit_prefs", Context.MODE_PRIVATE) }

    var pushUp by remember { mutableStateOf(prefs.getBoolean("misi_pushup", true)) }
    var squat by remember { mutableStateOf(prefs.getBoolean("misi_squat", true)) }
    var plank by remember { mutableStateOf(prefs.getBoolean("misi_plank", true)) }
    var jumpingJack by remember { mutableStateOf(prefs.getBoolean("misi_jumping_jack", false)) }
    var soal by remember { mutableStateOf(prefs.getBoolean("misi_soal", true)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            "Aktifkan misi wajib untuk mematikan alarm.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Spacer(Modifier.height(4.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CardDark),
            border = BorderStroke(0.8.dp, DividerDark)
        ) {
            Column {
                TugasRow(
                    judul = "Push-Up",
                    deskripsi = "10 kali · Deteksi kamera",
                    aktif = pushUp,
                    icon = Icons.Filled.FitnessCenter,
                    onToggle = {
                        pushUp = it
                        prefs.edit().putBoolean("misi_pushup", it).apply()
                    }
                )
                HorizontalDivider(color = DividerDark, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                TugasRow(
                    judul = "Squat",
                    deskripsi = "10 kali · Deteksi kamera",
                    aktif = squat,
                    icon = Icons.Filled.FitnessCenter,
                    onToggle = {
                        squat = it
                        prefs.edit().putBoolean("misi_squat", it).apply()
                    }
                )
                HorizontalDivider(color = DividerDark, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                TugasRow(
                    judul = "Plank",
                    deskripsi = "60 detik · Posisi horizontal",
                    aktif = plank,
                    icon = Icons.Filled.FitnessCenter,
                    onToggle = {
                        plank = it
                        prefs.edit().putBoolean("misi_plank", it).apply()
                    }
                )
                HorizontalDivider(color = DividerDark, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                TugasRow(
                    judul = "Jumping Jack",
                    deskripsi = "15 kali · Deteksi kamera",
                    aktif = jumpingJack,
                    icon = Icons.Filled.FitnessCenter,
                    onToggle = {
                        jumpingJack = it
                        prefs.edit().putBoolean("misi_jumping_jack", it).apply()
                    }
                )
                HorizontalDivider(color = DividerDark, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                TugasRow(
                    judul = "Soal Acak",
                    deskripsi = "Matematika & pengetahuan umum",
                    aktif = soal,
                    icon = Icons.Filled.CheckCircle,
                    onToggle = {
                        soal = it
                        prefs.edit().putBoolean("misi_soal", it).apply()
                    }
                )
            }
        }
    }
}

@Composable
fun TugasRow(
    judul: String,
    deskripsi: String,
    aktif: Boolean,
    icon: ImageVector,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (aktif) AccentRed else TextSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(judul, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(deskripsi, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        Switch(
            checked = aktif,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AccentRed,
                uncheckedThumbColor = Color(0xFF70707C),
                uncheckedTrackColor = Color(0xFF1F1F25),
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
fun PengaturanTab(
    onBukaOverlay: () -> Unit,
    onAktifkanDeviceAdmin: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("bangkit_prefs", Context.MODE_PRIVATE) }
    var volumePersen by remember { mutableIntStateOf(prefs.getInt("volume_alarm_persen", 30)) }

    val dpm = remember {
        context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    }
    val compName = remember { ComponentName(context, BangkitDeviceAdmin::class.java) }
    var adminAktif by remember { mutableStateOf(dpm.isAdminActive(compName)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(Modifier.height(2.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CardDark),
            border = BorderStroke(0.8.dp, DividerDark)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Volume Alarm",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        "$volumePersen%",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = AccentRed
                    )
                }
                Spacer(Modifier.height(6.dp))
                Slider(
                    value = volumePersen.toFloat(),
                    onValueChange = { baru ->
                        volumePersen = baru.toInt()
                        prefs.edit().putInt("volume_alarm_persen", volumePersen).apply()
                    },
                    valueRange = 5f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = AccentRed,
                        activeTrackColor = AccentRed,
                        inactiveTrackColor = DividerDark
                    )
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CardDark),
            border = BorderStroke(0.8.dp, DividerDark)
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onBukaOverlay() }
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Tampil di Atas Aplikasi Lain",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            "Wajib agar layar alarm muncul penuh.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    Text("Atur", color = AccentRed, style = MaterialTheme.typography.titleMedium)
                }

                HorizontalDivider(color = DividerDark, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 18.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (adminAktif) {
                                dpm.removeActiveAdmin(compName)
                                adminAktif = false
                                Toast.makeText(context, "Anti-Uninstall dinonaktifkan", Toast.LENGTH_SHORT).show()
                            } else {
                                onAktifkanDeviceAdmin()
                            }
                        }
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Shield,
                                contentDescription = null,
                                tint = if (adminAktif) Color(0xFF4ADE80) else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Anti-Uninstall",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        Text(
                            if (adminAktif) "Aktif · Aplikasi terkunci" else "Nonaktif · Ketuk untuk aktifkan",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (adminAktif) Color(0xFF4ADE80) else TextSecondary
                        )
                    }
                    Text(
                        if (adminAktif) "Matikan" else "Aktifkan",
                        color = if (adminAktif) TextSecondary else AccentRed,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

private fun formatHari(hari: Set<Int>): String {
    if (hari.isEmpty()) return "Sekali"
    if (hari.size == 7) return "Setiap hari"
    val kerja = setOf(Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY)
    val libur = setOf(Calendar.SATURDAY, Calendar.SUNDAY)
    if (hari == kerja) return "Sen – Jum"
    if (hari == libur) return "Sab – Min"
    val map = mapOf(
        Calendar.MONDAY to "Sen",
        Calendar.TUESDAY to "Sel",
        Calendar.WEDNESDAY to "Rab",
        Calendar.THURSDAY to "Kam",
        Calendar.FRIDAY to "Jum",
        Calendar.SATURDAY to "Sab",
        Calendar.SUNDAY to "Min"
    )
    return listOf(
        Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
        Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY
    ).filter { hari.contains(it) }.mapNotNull { map[it] }.joinToString(", ")
}

private fun simpanDaftarAlarm(prefs: android.content.SharedPreferences, daftar: List<AlarmItem>) {
    val arr = JSONArray()
    daftar.forEach { item ->
        val obj = JSONObject()
        obj.put("id", item.id)
        obj.put("label", item.label)
        obj.put("jam", item.jam)
        obj.put("menit", item.menit)
        obj.put("aktif", item.aktif)
        val hariArr = JSONArray()
        item.hari.forEach { hariArr.put(it) }
        obj.put("hari", hariArr)
        arr.put(obj)
    }
    prefs.edit().putString("daftar_alarm", arr.toString()).apply()
}

private fun muatDaftarAlarm(prefs: android.content.SharedPreferences): List<AlarmItem> {
    val raw = prefs.getString("daftar_alarm", null) ?: return listOf(
        AlarmItem(
            id = 1001,
            label = "Subuh",
            jam = 4,
            menit = 30,
            hari = setOf(
                Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
                Calendar.THURSDAY, Calendar.FRIDAY
            ),
            aktif = false
        )
    )
    return try {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val hariArr = obj.getJSONArray("hari")
                val hariSet = mutableSetOf<Int>()
                for (j in 0 until hariArr.length()) {
                    hariSet.add(hariArr.getInt(j))
                }
                add(
                    AlarmItem(
                        id = obj.getInt("id"),
                        label = obj.getString("label"),
                        jam = obj.getInt("jam"),
                        menit = obj.getInt("menit"),
                        hari = hariSet,
                        aktif = obj.getBoolean("aktif")
                    )
                )
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}

fun jadwalkanAlarmItem(context: Context, item: AlarmItem) {
    try {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val kalender = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, item.jam)
            set(Calendar.MINUTE, item.menit)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val alarmIntent = PendingIntent.getBroadcast(
            context,
            item.id,
            Intent(context, AlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val showIntent = PendingIntent.getActivity(
            context,
            item.id + 10000,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAlarmClock(
            AlarmManager.AlarmClockInfo(kalender.timeInMillis, showIntent),
            alarmIntent
        )
        val teks = String.format(Locale.getDefault(), "%02d:%02d", item.jam, item.menit)
        Toast.makeText(context, "${item.label} diset jam $teks", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(context, "Gagal: ${e.message}", Toast.LENGTH_LONG).show()
    }
}

fun batalkanAlarmItem(context: Context, id: Int) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val alarmIntent = PendingIntent.getBroadcast(
        context,
        id,
        Intent(context, AlarmReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    alarmManager.cancel(alarmIntent)
}

fun setAlarm(context: Context, detikLagi: Int) {
    try {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val alarmIntent = PendingIntent.getBroadcast(
            context,
            999999,
            Intent(context, AlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val showIntent = PendingIntent.getActivity(
            context,
            999998,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val waktuBunyi = System.currentTimeMillis() + detikLagi * 1000L
        alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(waktuBunyi, showIntent), alarmIntent)
        Toast.makeText(context, "Alarm tes diset, bunyi $detikLagi detik lagi", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(context, "Gagal: ${e.message}", Toast.LENGTH_LONG).show()
    }
}