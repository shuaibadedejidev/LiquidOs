package com.liquidos

import android.content.Intent
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.content.Context
import android.net.Uri
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

data class LauncherApp(
    val label: String,
    val packageName: String,
    val icon: Bitmap
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                1001
            )
        }
        setContent {
            LiquidLauncherRoot()
        }
    }
}

@Composable
private fun LiquidLauncherRoot() {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences("liquidos", Context.MODE_PRIVATE)
    }
    var apps by remember { mutableStateOf<List<LauncherApp>>(emptyList()) }
    var searchOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var lightGlass by remember {
        mutableStateOf(preferences.getBoolean("light_glass", false))
    }
    var glassTestMode by remember { mutableStateOf(false) }
    var wallpaperIndex by remember {
        mutableIntStateOf(preferences.getInt("wallpaper_index", 0))
    }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var controlOpen by remember { mutableStateOf(false) }
    var notificationsOpen by remember { mutableStateOf(false) }
    var customWallpaper by remember { mutableStateOf<Bitmap?>(null) }
    var editMode by remember { mutableStateOf(false) }
    val notifications by LiquidNotificationService.notifications.collectAsState()
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val bitmap = BitmapFactory.decodeStream(stream)
                    if (bitmap != null) customWallpaper = bitmap
                }
                preferences.edit()
                    .putString("wallpaper_uri", uri.toString())
                    .apply()
            }
        }
    }

    LaunchedEffect(Unit) {
        preferences.getString("wallpaper_uri", null)?.let { savedUri ->
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(savedUri))?.use { stream ->
                    customWallpaper = BitmapFactory.decodeStream(stream)
                }
            }
        }
    }

    val theme = if (lightGlass) LiquidFrostLightGlass else LiquidDarkGlass
    val batteryPct = remember { readBatteryPercent(context) }
    val today = remember { LocalDate.now() }

    LaunchedEffect(Unit) {
        val loadedApps = withContext(Dispatchers.IO) {
            loadInstalledApps(context.packageManager)
        }
        val savedOrder = preferences.getString("app_order", null)
            ?.split("|")
            ?.filter { it.isNotBlank() }
            .orEmpty()
        apps = if (savedOrder.isEmpty()) {
            loadedApps
        } else {
            val byPackage = loadedApps.associateBy { it.packageName }
            savedOrder.mapNotNull { byPackage[it] } +
                loadedApps.filterNot { savedOrder.contains(it.packageName) }
        }
    }

    val filteredApps = remember(apps, query) {
        if (query.isBlank()) apps
        else apps.filter { it.label.contains(query.trim(), ignoreCase = true) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LiquidRibbonWallpaper(
            presetIndex = wallpaperIndex,
            customWallpaper = customWallpaper,
            modifier = Modifier.fillMaxSize()
        )

        if (notifications.isNotEmpty()) {
            LiquidGlassSurface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 8.dp)
                    .height(38.dp),
                cornerRadius = 19.dp,
                theme = LiquidDarkGlass,
                enableBlur = false,
                onClick = { notificationsOpen = true }
            ) {
                Text(
                    text = "${notifications.size} notification${if (notifications.size == 1) "" else "s"}",
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                )
            }
        }

        if (glassTestMode) {
            GlassBenchmarkView(
                theme = theme,
                batteryPct = batteryPct,
                onToggleTheme = { lightGlass = !lightGlass },
                onNextWallpaper = { wallpaperIndex = (wallpaperIndex + 1) % 3 },
                onExitTest = { glassTestMode = false }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                TopBar(
                    theme = theme,
                    statusMessage = statusMessage,
                    onCycleWallpaper = {
                        wallpaperIndex = (wallpaperIndex + 1) % 3
                        preferences.edit().putInt("wallpaper_index", wallpaperIndex).apply()
                        customWallpaper = null
                        preferences.edit().remove("wallpaper_uri").apply()
                    },
                    onToggleTheme = {
                        lightGlass = !lightGlass
                        preferences.edit().putBoolean("light_glass", lightGlass).apply()
                    },
                    onOpenGlassTest = { glassTestMode = true },
                    onOpenControl = { controlOpen = true },
                    onOpenNotifications = { notificationsOpen = true },
                    onChoosePhoto = { photoPicker.launch(arrayOf("image/*")) },
                    onOpenFloating = {
                        if (Settings.canDrawOverlays(context)) {
                            context.startService(Intent(context, LiquidFloatingService::class.java))
                            statusMessage = "Floating button started"
                        } else {
                            context.startActivity(
                                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
                                    .setData(android.net.Uri.parse("package:${context.packageName}"))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LiquidGlassSurface(
                        modifier = Modifier
                            .weight(1f)
                            .height(136.dp),
                        cornerRadius = 28.dp,
                        theme = theme,
                        enableBlur = false
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = today.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                                color = theme.subtleColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = today.dayOfMonth.toString(),
                                color = theme.textColor,
                                fontSize = 54.sp,
                                fontWeight = FontWeight.Light
                            )
                        }
                    }

                    LiquidGlassSurface(
                        modifier = Modifier
                            .weight(1f)
                            .height(136.dp),
                        cornerRadius = 28.dp,
                        theme = theme,
                        enableBlur = false
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Battery",
                                color = theme.subtleColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "$batteryPct%",
                                color = theme.textColor,
                                fontSize = 44.sp,
                                fontWeight = FontWeight.Light
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0x33FFFFFF))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(batteryPct.coerceIn(0, 100) / 100f)
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFF4ADE80))
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        AppIconTile(
                            app = app,
                            theme = theme,
                            editMode = editMode,
                            onClick = {
                                if (editMode) {
                                    apps = (apps - app) + app
                                    preferences.edit()
                                        .putString("app_order", apps.joinToString("|") { it.packageName })
                                        .apply()
                                    statusMessage = "${app.label} moved to the end"
                                } else {
                                    statusMessage = launchApp(context, app)
                                }
                            },
                            onLongClick = {
                                editMode = !editMode
                                statusMessage = if (editMode) "Icon arrangement mode" else "Arrangement saved"
                            }
                        )
                    }
                }

                SearchPill(
                    theme = theme,
                    onClick = { searchOpen = true }
                )

                Spacer(modifier = Modifier.height(10.dp))

                DockRow(
                    apps = apps,
                    theme = theme,
                    onLaunch = { app -> statusMessage = launchApp(context, app) }
                )
            }

            if (searchOpen) {
                AppSearchOverlay(
                    query = query,
                    onQueryChange = { query = it },
                    apps = filteredApps,
                    theme = theme,
                    onClose = {
                        searchOpen = false
                        query = ""
                    },
                    onLaunch = { app ->
                        searchOpen = false
                        query = ""
                        statusMessage = launchApp(context, app)
                    }
                )
            }

            if (controlOpen) {
                LiquidControlCentre(
                    theme = theme,
                    batteryPct = batteryPct,
                    onClose = { controlOpen = false },
                    onOpenNotifications = {
                        controlOpen = false
                        notificationsOpen = true
                    }
                )
            }

            if (notificationsOpen) {
                LiquidNotificationOverlay(
                    theme = theme,
                    notifications = notifications,
                    onClose = { notificationsOpen = false }
                )
            }
        }
    }
}

@Composable
private fun TopBar(
    theme: GlassTheme,
    statusMessage: String?,
    onCycleWallpaper: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenGlassTest: () -> Unit,
    onOpenControl: () -> Unit,
    onOpenNotifications: () -> Unit,
    onChoosePhoto: () -> Unit,
    onOpenFloating: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = statusMessage ?: "LiquidOS",
            color = theme.textColor,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LiquidGlassSurface(cornerRadius = 16.dp, theme = theme, enableBlur = false, onClick = onOpenFloating) {
                Text("Float", color = theme.textColor, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
            }
            LiquidGlassSurface(cornerRadius = 16.dp, theme = theme, enableBlur = false, onClick = onOpenControl) {
                Text("Control", color = theme.textColor, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
            }
            LiquidGlassSurface(cornerRadius = 16.dp, theme = theme, enableBlur = false, onClick = onOpenNotifications) {
                Text("Alerts", color = theme.textColor, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
            }
            LiquidGlassSurface(cornerRadius = 16.dp, theme = theme, enableBlur = false, onClick = onCycleWallpaper) {
                Text("Wall", color = theme.textColor, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
            }
            LiquidGlassSurface(cornerRadius = 16.dp, theme = theme, enableBlur = false, onClick = onChoosePhoto) {
                Text("Photo", color = theme.textColor, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
            }
            LiquidGlassSurface(cornerRadius = 16.dp, theme = theme, enableBlur = false, onClick = onToggleTheme) {
                Text("Glass", color = theme.textColor, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
            }
            LiquidGlassSurface(cornerRadius = 16.dp, theme = theme, enableBlur = false, onClick = onOpenGlassTest) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Glass test",
                    tint = theme.textColor,
                    modifier = Modifier.padding(8.dp).size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun LiquidControlCentre(
    theme: GlassTheme,
    batteryPct: Int,
    onClose: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    val context = LocalContext.current
    var flashlightOn by remember { mutableStateOf(false) }
    val audio = remember { context.getSystemService(AudioManager::class.java) }
    val maxVolume = remember(audio) { audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 1 }
    var volume by remember(audio) {
        mutableIntStateOf(audio?.getStreamVolume(AudioManager.STREAM_MUSIC)?.coerceIn(0, maxVolume) ?: 0)
    }
    var brightness by remember {
        mutableIntStateOf(
            try {
                Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
                    .coerceIn(1, 255)
            } catch (_: Settings.SettingNotFoundException) {
                128
            }
        )
    }

    fun openSettings(action: String) {
        runCatching {
            context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun toggleFlashlight() {
        runCatching {
            val cameraManager = context.getSystemService(CameraManager::class.java)
            val cameraId = cameraManager?.cameraIdList?.firstOrNull()
            if (cameraId != null) {
                flashlightOn = !flashlightOn
                cameraManager.setTorchMode(cameraId, flashlightOn)
            }
        }.onFailure {
            flashlightOn = false
        }
    }

    fun sendMediaKey(keyCode: Int) {
        val down = KeyEvent(KeyEvent.ACTION_DOWN, keyCode)
        val up = KeyEvent(KeyEvent.ACTION_UP, keyCode)
        audio?.dispatchMediaKeyEvent(down)
        audio?.dispatchMediaKeyEvent(up)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99070A12))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(18.dp)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onClose() },
        contentAlignment = Alignment.TopCenter
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) { },
            cornerRadius = 34.dp,
            theme = theme,
            enableBlur = true
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Control Centre", color = theme.textColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("$batteryPct%", color = theme.subtleColor, fontSize = 13.sp)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(
                        "Wi-Fi" to Settings.ACTION_WIFI_SETTINGS,
                        "Bluetooth" to Settings.ACTION_BLUETOOTH_SETTINGS,
                        "Data" to Settings.ACTION_DATA_ROAMING_SETTINGS,
                        "Do Not Disturb" to Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS
                    ).forEach { (label, action) ->
                        LiquidGlassSurface(
                            modifier = Modifier.weight(1f).height(58.dp),
                            cornerRadius = 18.dp,
                            theme = theme,
                            enableBlur = false,
                            onClick = { openSettings(action) }
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(label, color = theme.textColor, fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiquidGlassSurface(
                        modifier = Modifier.weight(1f).height(58.dp),
                        cornerRadius = 18.dp,
                        theme = theme,
                        enableBlur = false,
                        onClick = ::toggleFlashlight
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                if (flashlightOn) "Flashlight On" else "Flashlight",
                                color = theme.textColor,
                                fontSize = 12.sp
                            )
                        }
                    }
                    LiquidGlassSurface(
                        modifier = Modifier.weight(1f).height(58.dp),
                        cornerRadius = 18.dp,
                        theme = theme,
                        enableBlur = false,
                        onClick = { openSettings(Settings.ACTION_SECURITY_SETTINGS) }
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Lock Screen", color = theme.textColor, fontSize = 12.sp)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(
                        "Previous" to KeyEvent.KEYCODE_MEDIA_PREVIOUS,
                        "Play/Pause" to KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                        "Next" to KeyEvent.KEYCODE_MEDIA_NEXT
                    ).forEach { (label, keyCode) ->
                        LiquidGlassSurface(
                            modifier = Modifier.weight(1f).height(48.dp),
                            cornerRadius = 16.dp,
                            theme = theme,
                            enableBlur = false,
                            onClick = { sendMediaKey(keyCode) }
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(label, color = theme.textColor, fontSize = 11.sp)
                            }
                        }
                    }
                }

                Text("Brightness", color = theme.subtleColor, fontSize = 12.sp)
                Slider(
                    value = brightness / 255f,
                    onValueChange = { value ->
                        brightness = (value * 255f).toInt().coerceIn(1, 255)
                        val activity = context as? ComponentActivity
                        activity?.window?.attributes = activity.window.attributes.apply {
                            screenBrightness = brightness / 255f
                        }
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color(0xFFFFB900)
                    )
                )

                Text("Volume", color = theme.subtleColor, fontSize = 12.sp)
                Slider(
                    value = volume / maxVolume.toFloat(),
                    onValueChange = { value ->
                        volume = (value * maxVolume).toInt().coerceIn(0, maxVolume)
                        audio?.setStreamVolume(AudioManager.STREAM_MUSIC, volume, 0)
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color(0xFF42A5F5)
                    )
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiquidGlassSurface(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 18.dp,
                        theme = theme,
                        enableBlur = false,
                        onClick = { openSettings(Settings.ACTION_SOUND_SETTINGS) }
                    ) {
                        Text("Sound", color = theme.textColor, modifier = Modifier.padding(12.dp), fontSize = 13.sp)
                    }
                    LiquidGlassSurface(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 18.dp,
                        theme = theme,
                        enableBlur = false,
                        onClick = onOpenNotifications
                    ) {
                        Text("Notifications", color = theme.textColor, modifier = Modifier.padding(12.dp), fontSize = 13.sp)
                    }
                    LiquidGlassSurface(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 18.dp,
                        theme = theme,
                        enableBlur = false,
                        onClick = onClose
                    ) {
                        Text("Close", color = theme.textColor, modifier = Modifier.padding(12.dp), fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun LiquidNotificationOverlay(
    theme: GlassTheme,
    notifications: List<LiquidNotification>,
    onClose: () -> Unit
) {
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC070A12))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(18.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Notifications", color = theme.textColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (notifications.isNotEmpty()) {
                        LiquidGlassSurface(
                            cornerRadius = 16.dp,
                            theme = theme,
                            enableBlur = false,
                            onClick = LiquidNotificationService::clearAll
                        ) {
                            Text("Clear", color = theme.textColor, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), fontSize = 12.sp)
                        }
                    }
                    LiquidGlassSurface(
                        cornerRadius = 16.dp,
                        theme = theme,
                        enableBlur = false,
                        onClick = onClose
                    ) {
                        Text("Close", color = theme.textColor, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), fontSize = 12.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            if (notifications.isEmpty()) {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    theme = theme,
                    enableBlur = false,
                    onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("No readable notifications", color = theme.textColor, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Tap to enable LiquidOS notification access in Android settings.",
                            color = theme.subtleColor,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(notifications, key = { it.key }) { notification ->
                        LiquidGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 24.dp,
                            theme = theme,
                            enableBlur = false,
                            onClick = { LiquidNotificationService.dismiss(notification.key) }
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    notification.appName,
                                    color = theme.subtleColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(notification.title, color = theme.textColor, fontWeight = FontWeight.SemiBold)
                                if (notification.text.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(notification.text, color = theme.subtleColor, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun AppIconTile(
    app: LauncherApp,
    theme: GlassTheme,
    editMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0x28FFFFFF)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = app.icon.asImageBitmap(),
                contentDescription = app.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
                    .clip(RoundedCornerShape(13.dp))
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = app.label,
            color = theme.textColor,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SearchPill(theme: GlassTheme, onClick: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        LiquidGlassSurface(
            cornerRadius = 20.dp,
            theme = theme,
            enableBlur = false,
            onClick = onClick
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = theme.textColor,
                    modifier = Modifier.size(16.dp)
                )
                Text("Search", color = theme.textColor, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun DockRow(
    apps: List<LauncherApp>,
    theme: GlassTheme,
    onLaunch: (LauncherApp) -> Unit
) {
    val dockApps = remember(apps) { apps.take(4) }
    LiquidGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .height(86.dp),
        cornerRadius = 30.dp,
        theme = theme,
        enableBlur = false
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            dockApps.forEach { app ->
                Image(
                    bitmap = app.icon.asImageBitmap(),
                    contentDescription = app.label,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .clickable { onLaunch(app) }
                )
            }
        }
    }
}

@Composable
private fun AppSearchOverlay(
    query: String,
    onQueryChange: (String) -> Unit,
    apps: List<LauncherApp>,
    theme: GlassTheme,
    onClose: () -> Unit,
    onLaunch: (LauncherApp) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB8090C14))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Search installed apps") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0x88FFFFFF),
                        unfocusedBorderColor = Color(0x44FFFFFF)
                    ),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(apps, key = { it.packageName }) { app ->
                    LiquidGlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        theme = theme,
                        enableBlur = false,
                        onClick = { onLaunch(app) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                bitmap = app.icon.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(app.label, color = theme.textColor, fontSize = 15.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassBenchmarkView(
    theme: GlassTheme,
    batteryPct: Int,
    onToggleTheme: () -> Unit,
    onNextWallpaper: () -> Unit,
    onExitTest: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(270.dp),
            cornerRadius = 36.dp,
            theme = theme,
            enableBlur = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Stage 1 Glass Test", color = theme.textColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Single blurred glass card over ribbon wallpaper. Battery: $batteryPct%.",
                        color = theme.subtleColor,
                        fontSize = 14.sp
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiquidGlassSurface(cornerRadius = 16.dp, theme = theme, enableBlur = false, onClick = onToggleTheme) {
                        Text("Theme", color = theme.textColor, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                    }
                    LiquidGlassSurface(cornerRadius = 16.dp, theme = theme, enableBlur = false, onClick = onNextWallpaper) {
                        Text("Ribbon", color = theme.textColor, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                    }
                    LiquidGlassSurface(cornerRadius = 16.dp, theme = theme, enableBlur = false, onClick = onExitTest) {
                        Text("Home", color = theme.textColor, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun LiquidRibbonWallpaper(
    presetIndex: Int,
    customWallpaper: Bitmap?,
    modifier: Modifier = Modifier
) {
    val palettes = listOf(
        listOf(Color(0xFF1746D1), Color(0xFFFF5FA2), Color(0xFFFFC15E), Color(0xFF07061A)),
        listOf(Color(0xFF06243D), Color(0xFF27E0C0), Color(0xFF5B7CFF), Color(0xFF050A18)),
        listOf(Color(0xFF3B0A45), Color(0xFFFF7A45), Color(0xFFC44DFF), Color(0xFF0D0514))
    )
    val p = palettes[presetIndex % palettes.size]

    Canvas(modifier = modifier) {
        if (customWallpaper != null) {
            val image = customWallpaper.asImageBitmap()
            val scale = maxOf(size.width / image.width, size.height / image.height)
            val width = image.width * scale
            val height = image.height * scale
            drawImage(
                image = image,
                dstOffset = androidx.compose.ui.unit.IntOffset(
                    ((size.width - width) / 2f).toInt(),
                    ((size.height - height) / 2f).toInt()
                ),
                dstSize = androidx.compose.ui.unit.IntSize(width.toInt(), height.toInt())
            )
            return@Canvas
        }
        drawRect(
            brush = Brush.verticalGradient(listOf(p[0], p[3]))
        )
        val ribbons = listOf(
            Triple(0.24f, p[1], p[2]),
            Triple(0.46f, p[2], p[0]),
            Triple(0.68f, p[1], p[3])
        )
        ribbons.forEach { (yFrac, c1, c2) ->
            val path = Path().apply {
                val y = size.height * yFrac
                moveTo(-40f, y)
                cubicTo(
                    size.width * 0.28f, y - 140f,
                    size.width * 0.65f, y + 180f,
                    size.width + 40f, y + 40f
                )
            }
            drawPath(
                path = path,
                brush = Brush.linearGradient(listOf(c1.copy(alpha = 0.72f), c2.copy(alpha = 0.55f))),
                style = Stroke(width = 130f, cap = StrokeCap.Round)
            )
            drawPath(
                path = path,
                color = Color.White.copy(alpha = 0.26f),
                style = Stroke(width = 3f, cap = StrokeCap.Round)
            )
        }
        drawCircle(
            color = Color.White.copy(alpha = 0.08f),
            radius = size.minDimension * 0.35f,
            center = Offset(size.width * 0.8f, size.height * 0.18f)
        )
    }
}

private fun loadInstalledApps(pm: PackageManager): List<LauncherApp> {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val resolved = pm.queryIntentActivities(intent, 0)
    return resolved
        .mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            val label = info.loadLabel(pm)?.toString().orEmpty()
            val icon = drawableToBitmap(info.loadIcon(pm), 128)
            LauncherApp(label = label, packageName = pkg, icon = icon)
        }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase(Locale.getDefault()) }
}

private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, sizePx, sizePx)
    drawable.draw(canvas)
    return bmp
}

private fun launchApp(context: android.content.Context, app: LauncherApp): String {
    val launchIntent = context.packageManager.getLaunchIntentForPackage(app.packageName)
        ?: return "Cannot open ${app.label}"
    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching {
        context.startActivity(launchIntent)
        "Opened ${app.label}"
    }.getOrElse {
        "Blocked by Android 14"
    }
}

private fun readBatteryPercent(context: android.content.Context): Int {
    val bm = context.getSystemService(BatteryManager::class.java)
    val level = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 82
    return if (level in 0..100) level else 82
}
