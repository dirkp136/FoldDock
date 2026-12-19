package de.penne.folddock

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

/** Setup and settings: switch the service on, pick and order the apps, a few options. */
class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = DockPrefs(this)
        val apps = Apps(this)
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { Surface { Screen(prefs, apps) } } }
    }

    private fun serviceOn(): Boolean =
        getSystemService(AccessibilityManager::class.java)
            .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { it.resolveInfo.serviceInfo.packageName == packageName }

    @Composable
    private fun Screen(prefs: DockPrefs, apps: Apps) {
        var on by remember { mutableStateOf(serviceOn()) }
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { on = serviceOn() }
        val all = remember { apps.all() }
        val byKey = remember(all) { all.associateBy { it.key } }
        var selected by remember { mutableStateOf(prefs.apps.filter { it in byKey }) }
        var onlyHome by remember { mutableStateOf(prefs.onlyHome) }
        var onlyUnfolded by remember { mutableStateOf(prefs.onlyUnfolded) }
        var position by remember { mutableFloatStateOf(prefs.position.toFloat()) }
        var iconDp by remember { mutableFloatStateOf(prefs.iconDp.toFloat()) }
        fun save(v: List<String>) { selected = v; prefs.apps = v }

        LazyColumn(Modifier.fillMaxSize().systemBarsPadding(), contentPadding = PaddingValues(bottom = 32.dp)) {
            item { Text("FoldDock", fontSize = 28.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(24.dp, 24.dp, 24.dp, 8.dp)) }
            item {
                Card(Modifier.fillMaxWidth().padding(16.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(if (on) "Dienst ist an" else "Dienst ist aus", fontWeight = FontWeight.Medium, fontSize = 17.sp)
                        if (!on) {
                            Text(
                                "1. Falls der Schalter grau ist: App-Info öffnen › ⋮ oben rechts › „Eingeschränkte Einstellungen zulassen“.\n" +
                                    "2. Dann unter Bedienungshilfen › Installierte Apps „FoldDock“ einschalten.",
                                fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp),
                            )
                            Row(Modifier.padding(top = 8.dp)) {
                                TextButton(onClick = {
                                    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
                                }) { Text("App-Info") }
                                TextButton(onClick = { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) { Text("Bedienungshilfen") }
                            }
                        }
                    }
                }
            }
            item { Option("Nur auf dem Startbildschirm", "Ausgeschaltet liegt das Dock auch über anderen Apps", onlyHome) { onlyHome = it; prefs.onlyHome = it } }
            item { Option("Nur aufgeklappt", "Auf dem Außendisplay ausblenden", onlyUnfolded) { onlyUnfolded = it; prefs.onlyUnfolded = it } }
            item {
                Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
                    Text("Höhe am Rand: ${position.toInt()} %", fontSize = 15.sp)
                    Slider(position, { position = it }, valueRange = 0f..100f, onValueChangeFinished = { prefs.position = position.toInt() })
                    Text("Symbolgröße: ${iconDp.toInt()} dp", fontSize = 15.sp)
                    Slider(iconDp, { iconDp = it }, valueRange = 32f..64f, steps = 7, onValueChangeFinished = { prefs.iconDp = iconDp.toInt() })
                }
            }
            item { Header("Im Dock (${selected.size} von ${DockPrefs.MAX_APPS})") }
            if (selected.isEmpty()) item { Hint("Noch leer. Unten Apps antippen, um sie hinzuzufügen.") }
            itemsIndexed(selected, key = { _, k -> "s:$k" }) { i, key ->
                val app = byKey[key] ?: return@itemsIndexed
                AppLine(apps, app) {
                    TextButton(onClick = { save(DockLogic.move(selected, i, i - 1)) }, enabled = i > 0) { Text("▲") }
                    TextButton(onClick = { save(DockLogic.move(selected, i, i + 1)) }, enabled = i < selected.lastIndex) { Text("▼") }
                    TextButton(onClick = { save(selected - key) }) { Text("✕") }
                }
            }
            item { Header("Apps") }
            items(all.filter { it.key !in selected }, key = { "a:" + it.key }) { app ->
                AppLine(apps, app) {
                    TextButton(onClick = { save(DockLogic.toggle(selected, app.key, DockPrefs.MAX_APPS)) }, enabled = selected.size < DockPrefs.MAX_APPS) { Text("+") }
                }
            }
        }
    }

    @Composable
    private fun Option(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 16.sp)
                Text(sub, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked, onChange)
        }
    }

    @Composable
    private fun Header(t: String) = Text(t, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(24.dp, 16.dp, 24.dp, 4.dp))

    @Composable
    private fun Hint(t: String) = Text(t, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp))

    @Composable
    private fun AppLine(apps: Apps, app: DockApp, actions: @Composable RowScope.() -> Unit) {
        val icon = remember(app.key) { apps.icon(app)?.toBitmap(96, 96)?.asImageBitmap() }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 2.dp, bottom = 2.dp)) {
            if (icon != null) Image(icon, null, Modifier.size(32.dp)) else Spacer(Modifier.size(32.dp))
            Spacer(Modifier.width(14.dp))
            Text(app.label, fontSize = 16.sp, modifier = Modifier.weight(1f))
            actions()
        }
    }
}
