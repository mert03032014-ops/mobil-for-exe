package io.github.mobilforexe

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import com.winlator.XServerDisplayActivity
import io.github.mobilforexe.engine.*
import io.github.mobilforexe.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed interface Screen {
    data object Library : Screen
    data class Prepare(val entry: ExeEntry) : Screen
}

class MainActivity : ComponentActivity() {
    private lateinit var store: LibraryStore
    private lateinit var engine: ExeEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = LibraryStore(this)
        engine = WinlatorEngine(this)
        setContent { MaterialTheme(colorScheme = AppColors) { App() } }
    }

    @Composable
    private fun App() {
        val entries = remember { mutableStateListOf<ExeEntry>().apply { addAll(store.load()) } }
        var screen by remember { mutableStateOf<Screen>(Screen.Library) }
        val scope = rememberCoroutineScope()
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) scope.launch {
                val entry = withContext(Dispatchers.IO) { store.import(uri) } ?: return@launch
                entries.add(entry)
                store.save(entries)
            }
        }

        when (val s = screen) {
            Screen.Library -> LibraryScreen(entries, onAdd = { picker.launch(arrayOf("*/*")) },
                onOpen = { screen = Screen.Prepare(it) })
            is Screen.Prepare -> {
                BackHandler { screen = Screen.Library }
                val update by remember(s.entry.id) { engine.prepare(s.entry) }.collectAsState(null)
                LaunchedEffect(update) {
                    val ready = update as? PrepUpdate.Ready ?: return@LaunchedEffect
                    val i = entries.indexOfFirst { it.id == ready.entry.id }
                    if (i >= 0) { entries[i] = ready.entry; store.save(entries) }
                    launch(ready.target)
                    screen = Screen.Library
                }
                PrepareScreen(s.entry.name, update, onCancel = { screen = Screen.Library })
            }
        }
    }

    private fun launch(target: LaunchTarget) {
        startActivity(Intent(this, XServerDisplayActivity::class.java)
            .putExtra("container_id", target.containerId)
            .putExtra("exec_path", target.execPath))
    }
}
