package com.example.aplikasi_positioning_kamera

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.Path
import android.media.ExifInterface
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.provider.MediaStore
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams
import android.widget.ImageView
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path as ComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.min
import kotlin.math.roundToInt

private val Ink = Color(0xFF111419)
private val Panel = Color(0xFF1D2229)
private val Accent = Color(0xFFD7F36A)
private val Muted = Color(0xFF9BA3AE)

private enum class ShootMode(val label: String) { PHOTO("Foto"), VIDEO("Video") }
private enum class FrameRatio(val label: String, val value: Float) {
    RATIO_4_3("4:3", 4f / 3f), SQUARE("1:1", 1f), WIDE("16:9", 16f / 9f)
}
private enum class BuiltInGrid(val title: String) {
    NONE("Tanpa grid"), THIRDS("Rule of Thirds"), GOLDEN("Golden Ratio"),
    SPIRAL("Golden Spiral"), TRIANGLE("Triangle"), CENTER("Lingkaran Tengah")
}
private data class CustomGrid(val title: String, val file: String)

class MainActivity : ComponentActivity() {
    private val cameraExecutor: ExecutorService by lazy { Executors.newSingleThreadExecutor() }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(17, 20, 25)
        window.navigationBarColor = android.graphics.Color.rgb(17, 20, 25)
        setContent { LensaGridApp(cameraExecutor) }
    }
    override fun onDestroy() {
        cameraExecutor.shutdown()
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LensaGridApp(cameraExecutor: ExecutorService) {
    val context = LocalContext.current
    val activity = context as ComponentActivity
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasPermission by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasPermission = it }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var mode by remember { mutableStateOf(ShootMode.PHOTO) }
    var grid by remember { mutableStateOf(BuiltInGrid.THIRDS) }
    var customGrids by remember { mutableStateOf(loadCustomGrids(context)) }
    var selectedCustom by remember { mutableStateOf<CustomGrid?>(null) }
    var ratio by remember { mutableStateOf(FrameRatio.RATIO_4_3) }
    var flashOn by remember { mutableStateOf(false) }
    var timerSeconds by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(0) }
    var recording by remember { mutableStateOf<Recording?>(null) }
    var recordingOn by remember { mutableStateOf(false) }
    var showGridMenu by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(false) }
    var showTimerMenu by remember { mutableStateOf(false) }
    var pendingGridUri by remember { mutableStateOf<Uri?>(null) }
    var gridName by remember { mutableStateOf("") }
    var selectedMedia by remember { mutableStateOf<Uri?>(null) }
    var toastMessage by remember { mutableStateOf<String?>(null) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var exposure by remember { mutableFloatStateOf(0f) }
    val isLandscape = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) selectedMedia = uri
    }
    val gridPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val type = context.contentResolver.getType(uri)
            if (type != "image/png") toastMessage = "Grid harus berupa PNG transparan."
            else { pendingGridUri = uri; gridName = "Grid kustom" }
        }
    }

    LaunchedEffect(toastMessage) {
        val message = toastMessage ?: return@LaunchedEffect
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        toastMessage = null
    }
    LaunchedEffect(countdown) {
        if (countdown > 0) {
            delay(1000)
            countdown -= 1
            if (countdown == 0) takePhoto(imageCapture, cameraExecutor, context, ratio) { toastMessage = it }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Accent, onPrimary = Ink, background = Ink, surface = Panel,
        onSurface = Color.White, secondary = Accent
    )) {
        if (!hasPermission) {
            Column(Modifier.fillMaxSize().background(Ink).padding(28.dp), verticalArrangement = Arrangement.Center) {
                Text("LensaGrid", color = Accent, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Text("Izin kamera diperlukan untuk menampilkan preview dan mengambil gambar.", color = Color.White)
                Spacer(Modifier.height(20.dp))
                Button(onClick = { permission.launch(Manifest.permission.CAMERA) }) { Text("Izinkan kamera") }
            }
        } else if (isLandscape) {
            LandscapeCameraLayout(
                context = context, lifecycleOwner = lifecycleOwner, mode = mode, onMode = { if (!recordingOn) mode = it },
                grid = grid, selectedCustom = selectedCustom, customGrids = customGrids,
                onBuiltInGrid = { grid = it; selectedCustom = null }, onCustomGrid = { selectedCustom = it; grid = BuiltInGrid.NONE },
                onAddGrid = { gridPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                onDeleteGrid = { chosen -> customGrids = customGrids.filterNot { it == chosen }; File(context.filesDir, chosen.file).delete(); saveCustomGrids(context, customGrids); selectedCustom = null },
                ratio = ratio, onRatio = { ratio = it }, flashOn = flashOn,
                onFlash = { val active = camera; if (active?.cameraInfo?.hasFlashUnit() != true) toastMessage = "Flash tidak didukung perangkat ini" else { flashOn = !flashOn; active.cameraControl.enableTorch(flashOn) } },
                onControls = { showControls = true }, onGallery = { mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                onShutter = {
                    if (mode == ShootMode.VIDEO) {
                        if (recordingOn) { recording?.stop(); recording = null; recordingOn = false }
                        else startVideo(videoCapture, context, cameraExecutor) { rec, message -> recording = rec; recordingOn = rec != null; toastMessage = message }
                    } else if (countdown == 0) { if (timerSeconds > 0) countdown = timerSeconds else takePhoto(imageCapture, cameraExecutor, context, ratio) { toastMessage = it } }
                }, timerSeconds = timerSeconds, onTimer = { timerSeconds = it }, countdown = countdown,
                onCancelCountdown = { countdown = 0 }, recordingOn = recordingOn,
                zoom = zoom, exposure = exposure,
                onCamera = { camera = it }, onCapture = { imageCapture = it }, onVideo = { videoCapture = it }, onError = { toastMessage = it }
            )
        } else {
            Column(Modifier.fillMaxSize().background(Ink).safeDrawingPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("LensaGrid", color = Accent, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        Text("Bingkai ceritamu", color = Muted, fontSize = 12.sp)
                    }
                    HeaderButton(if (flashOn) Icons.Default.FlashOn else Icons.Default.FlashOff, if (flashOn) "Flash aktif" else "Flash mati") {
                        val active = camera
                        if (active?.cameraInfo?.hasFlashUnit() != true) toastMessage = "Flash tidak didukung perangkat ini"
                        else { flashOn = !flashOn; active.cameraControl.enableTorch(flashOn) }
                    }
                    Spacer(Modifier.width(6.dp))
                    HeaderButton(Icons.Default.Tune, "Kontrol") { showControls = !showControls }
                }

                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(50), color = Panel) {
                        Row(Modifier.padding(4.dp)) {
                            ShootMode.entries.forEach { option ->
                                Text(option.label, modifier = Modifier.clip(RoundedCornerShape(50)).background(if (option == mode) Accent else Color.Transparent).clickable { mode = option }.padding(horizontal = 18.dp, vertical = 9.dp), color = if (option == mode) Ink else Muted, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Box {
                        Text("▦  ${selectedCustom?.title ?: grid.title}  ▾", color = Color.White, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(50)).background(Panel).clickable { showGridMenu = true }.padding(horizontal = 13.dp, vertical = 10.dp))
                        DropdownMenu(expanded = showGridMenu, onDismissRequest = { showGridMenu = false }, modifier = Modifier.background(Panel)) {
                            BuiltInGrid.entries.forEach { item -> DropdownMenuItem(text = { Text(item.title) }, onClick = { grid = item; selectedCustom = null; showGridMenu = false }) }
                            customGrids.forEach { item -> DropdownMenuItem(text = { Text("✦ ${item.title}") }, onClick = { selectedCustom = item; grid = BuiltInGrid.NONE; showGridMenu = false }) }
                            DropdownMenuItem(leadingIcon = { Icon(Icons.Default.Add, null) }, text = { Text("Tambah grid PNG") }, onClick = { showGridMenu = false; gridPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) })
                            selectedCustom?.let { chosen -> DropdownMenuItem(leadingIcon = { Icon(Icons.Default.Close, null) }, text = { Text("Hapus grid ini") }, onClick = { customGrids = customGrids.filterNot { it == chosen }; File(context.filesDir, chosen.file).delete(); saveCustomGrids(context, customGrids); selectedCustom = null }) }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                CameraPreviewPanel(
                    modifier = Modifier.fillMaxWidth().weight(1f), context = context, lifecycleOwner = lifecycleOwner,
                    mode = mode, ratio = ratio, grid = grid, customGrid = selectedCustom, countdown = countdown,
                    recordingOn = recordingOn, flashOn = flashOn, zoom = zoom, exposure = exposure,
                    onCamera = { camera = it }, onCapture = { imageCapture = it }, onVideo = { videoCapture = it },
                    onError = { toastMessage = it }
                )

                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("RASIO", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    FrameRatio.entries.forEach { option ->
                        Text(option.label, modifier = Modifier.padding(end = 5.dp).clip(RoundedCornerShape(40)).background(if (option == ratio) Accent else Panel).clickable { ratio = option }.padding(horizontal = 11.dp, vertical = 7.dp), color = if (option == ratio) Ink else Color.White, fontSize = 12.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    Text(if (recordingOn) "Ketuk untuk berhenti" else if (mode == ShootMode.VIDEO) "Video" else "Countdown", color = Muted, fontSize = 11.sp)
                }

                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth().height(78.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Surface(onClick = { mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }, shape = CircleShape, color = Panel, modifier = Modifier.size(52.dp)) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.PhotoLibrary, "Buka galeri", tint = Color.White) } }
                    Surface(onClick = {
                        Log.d("LensaGrid", "Shutter pressed mode=$mode timer=$timerSeconds countdown=$countdown recording=$recordingOn")
                        if (mode == ShootMode.VIDEO) {
                            if (recordingOn) { recording?.stop(); recording = null; recordingOn = false }
                            else startVideo(videoCapture, context, cameraExecutor) { rec, message -> recording = rec; recordingOn = rec != null; toastMessage = message }
                        } else if (countdown == 0) {
                            if (timerSeconds > 0) countdown = timerSeconds else takePhoto(imageCapture, cameraExecutor, context, ratio) { toastMessage = it }
                        }
                    }, shape = CircleShape, color = if (recordingOn) Color(0xFFE94B50) else Accent, modifier = Modifier.size(70.dp)) {
                        Box(Modifier.padding(if (recordingOn) 18.dp else 8.dp).fillMaxSize().clip(CircleShape).background(if (recordingOn) Color.White else Color.Transparent), contentAlignment = Alignment.Center) { if (mode == ShootMode.VIDEO && !recordingOn) Box(Modifier.size(23.dp).clip(CircleShape).background(Color(0xFFE94B50))) }
                    }
                    Box {
                        Surface(onClick = { showTimerMenu = true }, shape = CircleShape, color = Panel, modifier = Modifier.size(52.dp)) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Timer, "Countdown", tint = Color.White) } }
                        DropdownMenu(expanded = showTimerMenu, onDismissRequest = { showTimerMenu = false }, modifier = Modifier.background(Panel)) {
                            listOf(0, 3, 10).forEach { seconds -> DropdownMenuItem(text = { Text(if (seconds == 0) "Off" else "${seconds} detik") }, onClick = { timerSeconds = seconds; showTimerMenu = false }) }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Text("Timer", color = Muted, fontSize = 11.sp)
                    Spacer(Modifier.width(6.dp))
                    listOf(0, 3, 10).forEach { seconds ->
                        Text(if (seconds == 0) "Off" else "${seconds}s", modifier = Modifier.padding(horizontal = 3.dp).clip(RoundedCornerShape(40)).background(if (timerSeconds == seconds) Panel else Color.Transparent).clickable { timerSeconds = seconds }.padding(horizontal = 8.dp, vertical = 5.dp), color = if (timerSeconds == seconds) Accent else Muted, fontSize = 11.sp)
                    }
                    if (countdown > 0) TextButton(onClick = { countdown = 0 }) { Icon(Icons.Default.Cancel, null); Text("Batal") }
                }
            }
        }
    }

    if (showControls) {
        AlertDialog(
            onDismissRequest = { showControls = false },
            title = { Text("Kontrol kamera") },
            text = {
                Column {
                    val zoomState = camera?.cameraInfo?.zoomState?.value
                    if (zoomState != null && zoomState.maxZoomRatio > zoomState.minZoomRatio) {
                        val sliderZoom = zoom.coerceIn(zoomState.minZoomRatio, zoomState.maxZoomRatio)
                        ControlRow("Zoom", "${"%.1f".format(Locale.US, sliderZoom)}×", sliderZoom, zoomState.minZoomRatio, zoomState.maxZoomRatio) { value -> zoom = value; camera?.cameraControl?.setZoomRatio(value) }
                    } else Text("Zoom tidak didukung kamera ini", color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.height(12.dp))
                    val exposureState = camera?.cameraInfo?.exposureState
                    if (exposureState?.isExposureCompensationSupported == true) {
                        val step = exposureState.exposureCompensationStep.toFloat().coerceAtLeast(.01f)
                        val minEv = exposureState.exposureCompensationRange.lower * step
                        val maxEv = exposureState.exposureCompensationRange.upper * step
                        val currentEv = exposure.coerceIn(minEv, maxEv)
                        ControlRow("Cahaya", "${"%.1f".format(Locale.US, currentEv)} EV", currentEv, minEv, maxEv) { value -> exposure = value; camera?.cameraControl?.setExposureCompensationIndex((value / step).roundToInt()) }
                    }
                    else Text("Kompensasi cahaya tidak didukung kamera ini", color = Muted, fontSize = 13.sp)
                }
            },
            confirmButton = { TextButton(onClick = { showControls = false }) { Text("Selesai") } }
        )
    }

    if (pendingGridUri != null) AlertDialog(
        onDismissRequest = { pendingGridUri = null },
        title = { Text("Simpan template grid") },
        text = { Column {
            Text("PNG transparan akan ditampilkan di atas preview kamera dan tidak ikut tersimpan pada foto.", fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
            GridImportPreview(context, pendingGridUri!!, Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF30343B)))
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value = gridName, onValueChange = { gridName = it }, label = { Text("Nama grid") }, singleLine = true)
        } },
        confirmButton = { TextButton(onClick = {
            val uri = pendingGridUri ?: return@TextButton
            try {
                val fileName = "custom_grid_${System.currentTimeMillis()}.png"
                context.contentResolver.openInputStream(uri).use { input -> File(context.filesDir, fileName).outputStream().use { output -> input?.copyTo(output) } }
                val imported = BitmapFactory.decodeFile(File(context.filesDir, fileName).absolutePath)
                if (imported == null || !imported.hasAlpha() || !containsTransparentPixels(imported)) {
                    imported?.recycle()
                    File(context.filesDir, fileName).delete()
                    error("PNG harus memiliki bagian latar yang transparan")
                }
                imported.recycle()
                val item = CustomGrid(gridName.ifBlank { "Grid kustom" }, fileName)
                customGrids = customGrids + item
                saveCustomGrids(context, customGrids)
                selectedCustom = item
                grid = BuiltInGrid.NONE
                toastMessage = "Grid berhasil ditambahkan"
            } catch (error: Exception) { toastMessage = error.localizedMessage ?: "PNG grid gagal disimpan" }
            pendingGridUri = null
        }) { Text("Simpan") } },
        dismissButton = { TextButton(onClick = { pendingGridUri = null }) { Text("Batal") } }
    )
    selectedMedia?.let { uri ->
        val isVideo = context.contentResolver.getType(uri)?.startsWith("video/") == true
        Dialog(onDismissRequest = { selectedMedia = null }) {
            Surface(shape = RoundedCornerShape(20.dp), color = Panel, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (isVideo) "Video galeri" else "Foto galeri", color = Color.White, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    AndroidView(
                        factory = { viewContext ->
                            if (isVideo) VideoView(viewContext).apply {
                                setVideoURI(uri)
                                setMediaController(MediaController(viewContext).also { it.setAnchorView(this) })
                            } else ImageView(viewContext).apply {
                                scaleType = ImageView.ScaleType.FIT_CENTER
                                setImageURI(uri)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(300.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { selectedMedia = null }) { Text("Tutup") }
                }
            }
        }
    }
}

@Composable
private fun LandscapeCameraLayout(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    mode: ShootMode,
    onMode: (ShootMode) -> Unit,
    grid: BuiltInGrid,
    selectedCustom: CustomGrid?,
    customGrids: List<CustomGrid>,
    onBuiltInGrid: (BuiltInGrid) -> Unit,
    onCustomGrid: (CustomGrid) -> Unit,
    onAddGrid: () -> Unit,
    onDeleteGrid: (CustomGrid) -> Unit,
    ratio: FrameRatio,
    onRatio: (FrameRatio) -> Unit,
    flashOn: Boolean,
    onFlash: () -> Unit,
    onControls: () -> Unit,
    onGallery: () -> Unit,
    onShutter: () -> Unit,
    timerSeconds: Int,
    onTimer: (Int) -> Unit,
    countdown: Int,
    onCancelCountdown: () -> Unit,
    recordingOn: Boolean,
    zoom: Float,
    exposure: Float,
    onCamera: (Camera) -> Unit,
    onCapture: (ImageCapture) -> Unit,
    onVideo: (VideoCapture<Recorder>) -> Unit,
    onError: (String) -> Unit
) {
    var showGridMenu by remember { mutableStateOf(false) }
    var showTimerMenu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxSize().background(Ink).safeDrawingPadding().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        CameraPreviewPanel(
            modifier = Modifier.weight(1f).fillMaxHeight(), context = context, lifecycleOwner = lifecycleOwner,
            mode = mode, ratio = ratio, grid = grid, customGrid = selectedCustom, countdown = countdown,
            recordingOn = recordingOn, flashOn = flashOn, zoom = zoom, exposure = exposure,
            onCamera = onCamera, onCapture = onCapture, onVideo = onVideo, onError = onError
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.width(270.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("LensaGrid", color = Accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Bingkai ceritamu", color = Muted, fontSize = 10.sp)
                }
                HeaderButton(if (flashOn) Icons.Default.FlashOn else Icons.Default.FlashOff, "Flash") { onFlash() }
                Spacer(Modifier.width(6.dp))
                HeaderButton(Icons.Default.Tune, "Kontrol kamera") { onControls() }
            }
            Surface(shape = RoundedCornerShape(50), color = Panel) {
                Row(Modifier.fillMaxWidth().padding(3.dp), horizontalArrangement = Arrangement.Center) {
                    ShootMode.entries.forEach { option ->
                        Text(option.label, modifier = Modifier.clip(RoundedCornerShape(50)).background(if (option == mode) Accent else Color.Transparent).clickable(enabled = !recordingOn) { onMode(option) }.padding(horizontal = 26.dp, vertical = 8.dp), color = if (option == mode) Ink else Muted, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Box(Modifier.fillMaxWidth()) {
                Text("▦  ${selectedCustom?.title ?: grid.title}  ▾", color = Color.White, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(Panel).clickable { showGridMenu = true }.padding(horizontal = 12.dp, vertical = 9.dp))
                DropdownMenu(expanded = showGridMenu, onDismissRequest = { showGridMenu = false }, modifier = Modifier.background(Panel)) {
                    BuiltInGrid.entries.forEach { item -> DropdownMenuItem(text = { Text(item.title) }, onClick = { onBuiltInGrid(item); showGridMenu = false }) }
                    customGrids.forEach { item -> DropdownMenuItem(text = { Text("✦ ${item.title}") }, onClick = { onCustomGrid(item); showGridMenu = false }) }
                    DropdownMenuItem(leadingIcon = { Icon(Icons.Default.Add, null) }, text = { Text("Tambah grid PNG") }, onClick = { showGridMenu = false; onAddGrid() })
                    selectedCustom?.let { chosen -> DropdownMenuItem(leadingIcon = { Icon(Icons.Default.Close, null) }, text = { Text("Hapus grid ini") }, onClick = { onDeleteGrid(chosen); showGridMenu = false }) }
                }
            }
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("RASIO", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                FrameRatio.entries.forEach { option ->
                    Text(option.label, modifier = Modifier.clip(RoundedCornerShape(40)).background(if (option == ratio) Accent else Panel).clickable { onRatio(option) }.padding(horizontal = 10.dp, vertical = 7.dp), color = if (option == ratio) Ink else Color.White, fontSize = 12.sp)
                }
            }
            Row(Modifier.fillMaxWidth().height(68.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                Surface(onClick = onGallery, shape = CircleShape, color = Panel, modifier = Modifier.size(48.dp)) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.PhotoLibrary, "Buka galeri", tint = Color.White) } }
                Surface(onClick = onShutter, shape = CircleShape, color = if (recordingOn) Color(0xFFE94B50) else Accent, modifier = Modifier.size(62.dp)) {
                    Box(Modifier.padding(if (recordingOn) 16.dp else 7.dp).fillMaxSize().clip(CircleShape).background(if (recordingOn) Color.White else Color.Transparent), contentAlignment = Alignment.Center) { if (mode == ShootMode.VIDEO && !recordingOn) Box(Modifier.size(21.dp).clip(CircleShape).background(Color(0xFFE94B50))) }
                }
                Box {
                    Surface(onClick = { showTimerMenu = true }, shape = CircleShape, color = Panel, modifier = Modifier.size(48.dp)) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Timer, "Atur countdown", tint = Color.White) } }
                    DropdownMenu(expanded = showTimerMenu, onDismissRequest = { showTimerMenu = false }, modifier = Modifier.background(Panel)) {
                        listOf(0, 3, 10).forEach { seconds -> DropdownMenuItem(text = { Text(if (seconds == 0) "Off" else "${seconds} detik") }, onClick = { onTimer(seconds); showTimerMenu = false }) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                listOf(0, 3, 10).forEach { seconds ->
                    Text(if (seconds == 0) "Off" else "${seconds}s", modifier = Modifier.padding(horizontal = 3.dp).clip(RoundedCornerShape(40)).background(if (timerSeconds == seconds) Panel else Color.Transparent).clickable { onTimer(seconds) }.padding(horizontal = 10.dp, vertical = 5.dp), color = if (timerSeconds == seconds) Accent else Muted, fontSize = 11.sp)
                }
                if (countdown > 0) TextButton(onClick = onCancelCountdown) { Text("Batal") }
                else Text(if (recordingOn) "Rekam" else "Timer", color = Muted, fontSize = 10.sp, modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun CameraPreviewPanel(
    modifier: Modifier,
    context: Context,
    lifecycleOwner: LifecycleOwner,
    mode: ShootMode,
    ratio: FrameRatio,
    grid: BuiltInGrid,
    customGrid: CustomGrid?,
    countdown: Int,
    recordingOn: Boolean,
    flashOn: Boolean,
    zoom: Float,
    exposure: Float,
    onCamera: (Camera) -> Unit,
    onCapture: (ImageCapture) -> Unit,
    onVideo: (VideoCapture<Recorder>) -> Unit,
    onError: (String) -> Unit
) {
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val isPortrait = maxHeight > maxWidth
        val displayedRatio = if (isPortrait) 1f / ratio.value else ratio.value
        val isWide = maxWidth.value / maxHeight.value > displayedRatio
        val frameWidth = if (isWide) maxHeight * displayedRatio else maxWidth
        val frameHeight = if (isWide) maxHeight else maxWidth / displayedRatio
        Box(Modifier.width(frameWidth).height(frameHeight).clip(RoundedCornerShape(24.dp)).background(Color.Black)) {
            AndroidView(factory = { ctx ->
                PreviewView(ctx).apply { scaleType = PreviewView.ScaleType.FILL_CENTER; implementationMode = PreviewView.ImplementationMode.COMPATIBLE; previewView = this }
            }, modifier = Modifier.fillMaxSize(), update = { previewView = it })
            if (customGrid == null && grid != BuiltInGrid.NONE) GridCanvas(grid, Modifier.fillMaxSize())
            customGrid?.let { CustomGridCanvas(context, it, Modifier.fillMaxSize()) }
            if (countdown > 0) Box(Modifier.fillMaxSize().background(Color(0x55000000)), contentAlignment = Alignment.Center) { Text("$countdown", color = Color.White, fontSize = 96.sp, fontWeight = FontWeight.Bold) }
            if (recordingOn) Text("●  MEREKAM", Modifier.align(Alignment.TopStart).padding(14.dp).clip(RoundedCornerShape(50)).background(Color(0xCCB3261E)).padding(horizontal = 12.dp, vertical = 8.dp), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        LaunchedEffect(previewView, mode) {
            val view = previewView ?: return@LaunchedEffect
            val providerFuture = ProcessCameraProvider.getInstance(context)
            providerFuture.addListener({
                try {
                    val provider = providerFuture.get()
                    val preview = Preview.Builder().build().also { it.surfaceProvider = view.surfaceProvider }
                    val selector = CameraSelector.DEFAULT_BACK_CAMERA
                    val capture = ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).setTargetRotation(view.display.rotation).build()
                    val recorder = Recorder.Builder().setQualitySelector(QualitySelector.from(Quality.HD, FallbackStrategy.lowerQualityOrHigherThan(Quality.HD))).build()
                    val video = VideoCapture.withOutput(recorder)
                    provider.unbindAll()
                    val active = if (mode == ShootMode.PHOTO) provider.bindToLifecycle(lifecycleOwner, selector, preview, capture) else provider.bindToLifecycle(lifecycleOwner, selector, preview, video)
                    onCamera(active)
                    onCapture(capture)
                    onVideo(video)
                    active.cameraInfo.exposureState.let { state ->
                        if (state.isExposureCompensationSupported) {
                            val step = state.exposureCompensationStep.toFloat().coerceAtLeast(.01f)
                            val range = state.exposureCompensationRange
                            active.cameraControl.setExposureCompensationIndex((exposure / step).roundToInt().coerceIn(range.lower, range.upper))
                        }
                    }
                    active.cameraControl.setZoomRatio(zoom.coerceIn(active.cameraInfo.zoomState.value?.minZoomRatio ?: 1f, active.cameraInfo.zoomState.value?.maxZoomRatio ?: 1f))
                    active.cameraControl.enableTorch(flashOn)
                } catch (error: Exception) { onError("Kamera tidak dapat dibuka: ${error.localizedMessage ?: "coba lagi"}") }
            }, ContextCompat.getMainExecutor(context))
        }
    }
}

@Composable
private fun HeaderButton(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = CircleShape, color = Panel, modifier = Modifier.size(42.dp)) { Box(contentAlignment = Alignment.Center) { Icon(icon, description, tint = Color.White, modifier = Modifier.size(20.dp)) } }
}

@Composable
private fun ControlRow(label: String, valueText: String, value: Float, min: Float, max: Float, modifier: Modifier = Modifier, onValue: (Float) -> Unit) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White, fontSize = 12.sp, modifier = Modifier.width(54.dp))
        Slider(value = value.coerceIn(min, max), onValueChange = onValue, valueRange = min..max, modifier = Modifier.weight(1f))
        Text(valueText, color = Accent, fontSize = 11.sp, modifier = Modifier.width(40.dp))
    }
}

@Composable
private fun GridCanvas(grid: BuiltInGrid, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val color = Color.White.copy(alpha = .78f)
        val stroke = 1.4.dp.toPx()
        val w = size.width; val h = size.height
        when (grid) {
            BuiltInGrid.THIRDS -> { for (x in 1..2) drawLine(color, Offset(w * x / 3f, 0f), Offset(w * x / 3f, h), stroke); for (y in 1..2) drawLine(color, Offset(0f, h * y / 3f), Offset(w, h * y / 3f), stroke) }
            BuiltInGrid.GOLDEN -> { listOf(.382f, .618f).forEach { x -> drawLine(color, Offset(w * x, 0f), Offset(w * x, h), stroke); drawLine(color, Offset(0f, h * x), Offset(w, h * x), stroke) } }
            BuiltInGrid.TRIANGLE -> { drawLine(color, Offset(0f, h), Offset(w / 2f, 0f), stroke); drawLine(color, Offset(w / 2f, 0f), Offset(w, h), stroke); drawLine(color, Offset(0f, h), Offset(w, h), stroke); drawLine(color, Offset(w / 2f, 0f), Offset(w / 2f, h), stroke); drawLine(color, Offset(0f, h * .5f), Offset(w, h), stroke) }
            BuiltInGrid.CENTER -> { drawCircle(color, radius = min(w, h) * .28f, center = Offset(w / 2f, h / 2f), style = Stroke(stroke)); drawLine(color.copy(alpha = .45f), Offset(w / 2f, 0f), Offset(w / 2f, h), stroke); drawLine(color.copy(alpha = .45f), Offset(0f, h / 2f), Offset(w, h / 2f), stroke) }
            BuiltInGrid.SPIRAL -> {
                val path = ComposePath().apply { moveTo(w * .06f, h * .06f); cubicTo(w * .85f, -h * .08f, w * 1.05f, h * .75f, w * .38f, h * .76f); cubicTo(w * .12f, h * .76f, w * .18f, h * .28f, w * .52f, h * .28f); cubicTo(w * .70f, h * .28f, w * .67f, h * .56f, w * .49f, h * .56f); cubicTo(w * .37f, h * .56f, w * .39f, h * .40f, w * .50f, h * .40f) }
                drawPath(path, color, style = Stroke(stroke))
                drawLine(color.copy(alpha = .55f), Offset(w * .62f, 0f), Offset(w * .62f, h), stroke)
            }
            else -> Unit
        }
    }
}

@Composable
private fun CustomGridCanvas(context: Context, grid: CustomGrid, modifier: Modifier = Modifier) {
    val bitmap = remember(grid.file) { BitmapFactory.decodeFile(File(context.filesDir, grid.file).absolutePath) }
    Canvas(modifier) {
        if (bitmap != null) {
            val target = android.graphics.RectF(0f, 0f, size.width, size.height)
            val source = android.graphics.Rect(0, 0, bitmap.width, bitmap.height)
            drawContext.canvas.nativeCanvas.drawBitmap(bitmap, source, target, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG))
        }
    }
}

@Composable
private fun GridImportPreview(context: Context, uri: Uri, modifier: Modifier = Modifier) {
    val bitmap = remember(uri) { context.contentResolver.openInputStream(uri)?.use(BitmapFactory::decodeStream) }
    Canvas(modifier) {
        if (bitmap != null) {
            val scale = min(size.width / bitmap.width, size.height / bitmap.height)
            val width = bitmap.width * scale
            val height = bitmap.height * scale
            val target = android.graphics.RectF((size.width - width) / 2f, (size.height - height) / 2f, (size.width + width) / 2f, (size.height + height) / 2f)
            drawContext.canvas.nativeCanvas.drawBitmap(bitmap, null, target, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG))
        }
    }
}

private fun containsTransparentPixels(bitmap: Bitmap): Boolean {
    val stride = (maxOf(bitmap.width, bitmap.height) / 96).coerceAtLeast(1)
    for (y in 0 until bitmap.height step stride) {
        for (x in 0 until bitmap.width step stride) {
            if (android.graphics.Color.alpha(bitmap.getPixel(x, y)) < 250) return true
        }
    }
    return false
}

private fun takePhoto(capture: ImageCapture?, executor: ExecutorService, context: Context, ratio: FrameRatio, result: (String) -> Unit) {
    Log.d("LensaGrid", "takePhoto called. captureReady=${capture != null}")
    if (capture == null) { result("Kamera belum siap"); return }
    val raw = File(context.cacheDir, "capture_${System.currentTimeMillis()}.jpg")
    val options = ImageCapture.OutputFileOptions.Builder(raw).build()
    capture.flashMode = ImageCapture.FLASH_MODE_OFF // Torch is controlled by CameraControl; keeps still capture behavior predictable.
    capture.takePicture(options, executor, object : ImageCapture.OnImageSavedCallback {
        override fun onImageSaved(output: ImageCapture.OutputFileResults) {
            try {
                val bitmap = decodeUpright(raw) ?: error("Gambar tidak dapat dibaca")
                val isPortrait = context.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT
                val cropRatio = if (isPortrait) 1f / ratio.value else ratio.value
                val cropped = cropToRatio(bitmap, cropRatio)
                val name = "LensaGrid_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.jpg"
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, name)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/LensaGrid")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: error("Tidak dapat membuat file galeri")
                context.contentResolver.openOutputStream(uri)?.use { cropped.compress(Bitmap.CompressFormat.JPEG, 95, it) } ?: error("Gagal menulis galeri")
                values.clear(); values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                if (cropped !== bitmap) cropped.recycle()
                bitmap.recycle(); raw.delete()
                result("Foto tersimpan di Pictures/LensaGrid tanpa overlay grid")
            } catch (e: Exception) { Log.e("LensaGrid", "Photo processing failed", e); raw.delete(); result("Foto gagal disimpan: ${e.localizedMessage ?: "coba lagi"}") }
        }
        override fun onError(exception: ImageCaptureException) { Log.e("LensaGrid", "CameraX capture failed", exception); raw.delete(); result("Pengambilan foto gagal: ${exception.localizedMessage}") }
    })
}

private fun cropToRatio(source: Bitmap, ratio: Float): Bitmap {
    val sourceRatio = source.width.toFloat() / source.height
    val width: Int; val height: Int
    if (sourceRatio > ratio) { height = source.height; width = (height * ratio).toInt() }
    else { width = source.width; height = (width / ratio).toInt() }
    return Bitmap.createBitmap(source, (source.width - width) / 2, (source.height - height) / 2, width, height)
}

private fun decodeUpright(file: File): Bitmap? {
    val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return null
    val orientation = runCatching { ExifInterface(file.absolutePath).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    val matrix = Matrix().apply {
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { preScale(-1f, 1f); postRotate(270f) }
            ExifInterface.ORIENTATION_TRANSVERSE -> { preScale(-1f, 1f); postRotate(90f) }
        }
    }
    if (matrix.isIdentity) return bitmap
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also { if (it !== bitmap) bitmap.recycle() }
}

private fun startVideo(capture: VideoCapture<Recorder>?, context: Context, executor: ExecutorService, callback: (Recording?, String) -> Unit) {
    Log.d("LensaGrid", "startVideo called. captureReady=${capture != null}")
    if (capture == null) { callback(null, "Kamera video belum siap"); return }
    val name = "LensaGrid_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.mp4"
    val values = ContentValues().apply { put(MediaStore.Video.Media.DISPLAY_NAME, name); put(MediaStore.Video.Media.MIME_TYPE, "video/mp4"); put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/LensaGrid") }
    val output = MediaStoreOutputOptions.Builder(context.contentResolver, MediaStore.Video.Media.EXTERNAL_CONTENT_URI).setContentValues(values).build()
    try {
        val active = capture.output.prepareRecording(context, output).start(ContextCompat.getMainExecutor(context)) { event ->
            if (event is VideoRecordEvent.Finalize) {
                callback(null, if (event.hasError()) "Video gagal disimpan" else "Video tersimpan di Movies/LensaGrid")
            }
        }
        callback(active, "Perekaman dimulai")
    } catch (e: Exception) { callback(null, "Video gagal dimulai: ${e.localizedMessage ?: "coba lagi"}") }
}

private fun loadCustomGrids(context: Context): List<CustomGrid> = try {
    val array = JSONArray(context.getSharedPreferences("lensagrid", Context.MODE_PRIVATE).getString("custom_grids", "[]"))
    (0 until array.length()).mapNotNull { index -> array.optJSONObject(index)?.let { CustomGrid(it.optString("title"), it.optString("file")) } }.filter { File(context.filesDir, it.file).exists() }
} catch (_: Exception) { emptyList() }

private fun saveCustomGrids(context: Context, grids: List<CustomGrid>) {
    val array = JSONArray()
    grids.forEach { array.put(JSONObject().put("title", it.title).put("file", it.file)) }
    context.getSharedPreferences("lensagrid", Context.MODE_PRIVATE).edit().putString("custom_grids", array.toString()).apply()
}
