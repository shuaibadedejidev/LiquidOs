package com.liquidos

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.widget.TextClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class App(val name: String, val pkg: String, val activity: String, val icon: ImageBitmap)

// PackageManager: Android's list of installed apps, with their real icons
fun loadApps(context: Context): List<App> {
    val pm = context.packageManager
    val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(main, 0)
        .filter { it.activityInfo.packageName != context.packageName }
        .map { App(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.activityInfo.name,
            it.loadIcon(pm).toBitmap(144, 144).asImageBitmap()) }
        .sortedBy { it.name.lowercase() }
}

fun Context.open(app: App) = runCatching {
    startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        .setClassName(app.pkg, app.activity).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

private val white = TextStyle(color = Color.White, fontSize = 12.sp)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Icon(app: App, label: Boolean = true) {
    val context = LocalContext.current
    Column(Modifier.combinedClickable(
        onClick = { context.open(app) },
        onLongClick = { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.pkg}"))) }
    ), horizontalAlignment = Alignment.CenterHorizontally) {
        Image(app.icon, app.name, Modifier.size(60.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp)))
        if (label) BasicText(app.name, Modifier.padding(top = 4.dp), white, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun Home() {
    val context = LocalContext.current
    var apps by remember { mutableStateOf(emptyList<App>()) }
    var search by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { apps = withContext(Dispatchers.IO) { loadApps(context) } }
    BackHandler { search = "" }

    // Dock: whatever apps your phone uses for calls, texts, web and camera
    val dock = remember(apps) {
        listOf(Intent(Intent.ACTION_DIAL), Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")), Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
            .mapNotNull { i -> val p = context.packageManager.resolveActivity(i, 0)?.activityInfo?.packageName
                apps.firstOrNull { it.pkg == p } }
    }

    Column(Modifier.fillMaxSize().systemBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Glass(Modifier.fillMaxWidth().height(130.dp), 34.dp) {
            AndroidView({ TextClock(it).apply {
                format12Hour = "h:mm"; format24Hour = "HH:mm"; textSize = 64f
                setTextColor(android.graphics.Color.WHITE)
            } })
        }
        Glass(Modifier.fillMaxWidth().height(48.dp)) {
            BasicTextField(search, { search = it }, Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                singleLine = true, textStyle = white.copy(fontSize = 16.sp), cursorBrush = SolidColor(Color.White),
                decorationBox = { field -> if (search.isEmpty()) BasicText("Search apps", style = white.copy(fontSize = 16.sp)); field() })
        }
        LazyVerticalGrid(GridCells.Fixed(4), Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            items(apps.filter { it.name.contains(search, ignoreCase = true) }) { Icon(it) }
        }
        Glass(Modifier.fillMaxWidth().height(90.dp), 34.dp) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) { dock.forEach { Icon(it, label = false) } }
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val w = constraints.maxWidth
                val h = constraints.maxHeight
                val wall = remember(w, h) { paintWallpaper(w, h) }
                Image(wall.asImageBitmap(), null, Modifier.fillMaxSize())
                CompositionLocalProvider(LocalWallpaper provides wall) { Home() }
            }
        }
    }
}
