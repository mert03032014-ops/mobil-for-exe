package io.github.mobilforexe.engine

import android.content.Context
import com.winlator.box64.Box64Preset
import com.winlator.container.Container
import com.winlator.container.ContainerManager
import com.winlator.core.TarCompressorUtils
import com.winlator.xenvironment.RootFS
import com.winlator.xenvironment.RootFSInstaller
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.util.concurrent.atomic.AtomicLong

/** Prepares executables with the Winlator engine (Wine + Box64) bundled from third_party/winlator-app. */
class WinlatorEngine(context: Context) : ExeEngine {
    private val ctx = context.applicationContext

    override fun prepare(entry: ExeEntry): Flow<PrepUpdate> = callbackFlow {
        val t = StepTracker(PREP_TITLES)
        launch(Dispatchers.IO) {
            var step = 0
            try {
                // 1. Analysis: already done when the file was imported.
                val info = entry.info
                if (info !is PeInfo.Valid) { t.fail(0, (info as PeInfo.Invalid).reason); send(PrepUpdate.Failed(t.snapshot(), info.reason)); return@launch }
                if (entry.compatibility() == Compatibility.POOR) {
                    val msg = "${info.arch.label} programlar bu motorda çalışmıyor (yalnızca x86 / x64)."
                    t.fail(0, msg); send(PrepUpdate.Failed(t.snapshot(), msg)); return@launch
                }
                t.done(0, "${info.arch.label} · ${if (info.isGui) "pencereli" else "konsol"}"); send(t.progress())

                // 2. Linux root filesystem with Wine and Box64 (first run only, ~1-3 min).
                step = 1
                val rootFS = RootFS.find(ctx)
                if (!rootFS.isValid || rootFS.version < RootFSInstaller.LATEST_VERSION) {
                    t.start(1, "%0 · ilk seferde birkaç dakika sürer"); send(t.progress())
                    if (!installRootFS(rootFS) { pct -> t.start(1, "%$pct · ilk seferde birkaç dakika sürer"); trySend(t.progress()) }) {
                        fail(t, 1, "Sistem dosyaları açılamadı. Depolama alanı yeterli mi?"); return@launch
                    }
                    t.done(1)
                } else t.done(1, "zaten kurulu")
                send(t.progress())

                // 3. A Wine container dedicated to this program.
                step = 2; t.start(2); send(t.progress())
                val manager = ContainerManager(ctx)
                var container = manager.getContainerById(entry.containerId)
                if (container == null) {
                    container = createContainer(manager, entry.name)
                        ?: run { fail(t, 2, "Wine ortamı oluşturulamadı."); return@launch }
                    t.done(2, "yeni ortam #${container.id}")
                } else t.done(2, "ortam #${container.id} hazır")
                send(t.progress())

                // 4. Copy the program into the container's C: drive.
                step = 3; t.start(3); send(t.progress())
                val dest = File(container.rootDir, ".wine/drive_c/MobilForExe/${entry.name}")
                dest.parentFile?.mkdirs()
                File(entry.localPath).copyTo(dest, overwrite = true)
                t.done(3, "C:\\MobilForExe\\${entry.name}"); send(t.progress())

                // 5. Phone-specific tuning.
                step = 4; t.start(4); send(t.progress())
                val (size, preset) = tuneForPhone(entry)
                container.setScreenSize(size)
                container.setBox64Preset(preset)
                container.saveData()
                t.done(4, "$size · Box64 ${preset.lowercase()}")

                send(PrepUpdate.Ready(t.snapshot(), LaunchTarget(container.id, dest.absolutePath),
                    entry.copy(containerId = container.id)))
            } catch (e: Exception) {
                fail(t, step, e.message ?: e.javaClass.simpleName)
            }
        }
        awaitClose()
    }.flowOn(Dispatchers.IO)

    private suspend fun kotlinx.coroutines.channels.ProducerScope<PrepUpdate>.fail(t: StepTracker, i: Int, msg: String) {
        t.fail(i, msg); send(PrepUpdate.Failed(t.snapshot(), msg))
    }

    /** Same work as RootFSInstaller.install, without its dependency on Winlator's MainActivity. */
    private fun installRootFS(rootFS: RootFS, onProgress: (Int) -> Unit): Boolean {
        val rootDir = rootFS.rootDir
        // Keep user data (home: containers) and installed Wine versions (opt) on upgrades.
        rootDir.listFiles()?.forEach { if (it.name != "home" && it.name != "opt") it.deleteRecursively() }
        rootDir.mkdirs()
        val file = RootFSInstaller.FILENAME
        val total = TarCompressorUtils.getContentLength(TarCompressorUtils.Type.ZSTD, ctx, file, rootDir).coerceAtLeast(1)
        val done = AtomicLong()
        var last = -1
        val ok = TarCompressorUtils.extract(TarCompressorUtils.Type.ZSTD, ctx, file, rootDir) { f, size ->
            if (size > 0) {
                val pct = (done.addAndGet(size) * 100 / total).toInt().coerceAtMost(100)
                if (pct != last) { last = pct; onProgress(pct) }
            }
            f
        }
        if (ok) rootFS.createRFSVersionFile(RootFSInstaller.LATEST_VERSION.toInt())
        return ok
    }

    private fun createContainer(manager: ContainerManager, name: String): Container? {
        val lock = Object()
        var result: Container? = null
        var finished = false
        // createContainerAsync posts its callback through a Handler, so it must run on a Looper thread.
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            manager.createContainerAsync(JSONObject().put("name", name.removeSuffix(".exe"))) { c ->
                synchronized(lock) { result = c; finished = true; lock.notifyAll() }
            }
        }
        synchronized(lock) { while (!finished) lock.wait() }
        return result
    }

    /** Picks a resolution that fits the phone and a Box64 preset that fits the program. */
    private fun tuneForPhone(entry: ExeEntry): Pair<String, String> {
        val dm = ctx.resources.displayMetrics
        val longSide = maxOf(dm.widthPixels, dm.heightPixels)
        val size = if (longSide >= 1920) "1280x720" else "800x600"
        val preset = if (entry.compatibility() == Compatibility.GOOD) Box64Preset.PERFORMANCE else Box64Preset.INTERMEDIATE
        return size to preset
    }
}
