package io.github.mobilforexe

import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import io.github.mobilforexe.engine.*
import io.github.mobilforexe.ui.*

private sealed interface Screen {
    data object Library : Screen
    data class Prepare(val entry: ExeEntry) : Screen
    data class Run(val entry: ExeEntry) : Screen
}

class MainActivity : ComponentActivity() {
    private val engine: ExeEngine = FakeExeEngine()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = AppColors) { App() } }
    }

    @Composable
    private fun App() {
        val entries = remember { mutableStateListOf<ExeEntry>() }
        var screen by remember { mutableStateOf<Screen>(Screen.Library) }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { importExe(it) }?.let { entries.add(it) }
        }
        when (val s = screen) {
            Screen.Library -> LibraryScreen(entries, onAdd = { picker.launch(arrayOf("*/*")) },
                onOpen = { screen = Screen.Prepare(it) })
            is Screen.Prepare -> {
                val steps by remember(s.entry.id) { engine.prepare(s.entry) }.collectAsState(emptyList())
                LaunchedEffect(steps) {
                    if (steps.isNotEmpty() && steps.all { it.state == PrepStep.State.DONE }) screen = Screen.Run(s.entry)
                }
                PrepareScreen(s.entry.name, steps, onCancel = { screen = Screen.Library })
            }
            is Screen.Run -> RunScreen(s.entry.name, onExit = { screen = Screen.Library })
        }
    }

    private fun importExe(uri: Uri): ExeEntry? {
        val name = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        } ?: uri.lastPathSegment ?: "program.exe"
        val info = contentResolver.openInputStream(uri)?.use(PeAnalyzer::analyze) ?: return null
        return ExeEntry(uri.toString(), name, info)
    }
}
