package io.github.mobilforexe.engine

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * An imported executable. [localPath] is our private copy of the file; [containerId] is the
 * Wine container prepared for it (0 until the first preparation).
 */
data class ExeEntry(
    val id: String,
    val name: String,
    val info: PeInfo,
    val localPath: String = "",
    val containerId: Int = 0,
)

enum class Compatibility(val label: String) { GOOD("iyi"), MEDIUM("orta"), POOR("zayıf") }

fun ExeEntry.compatibility(): Compatibility = when (val i = info) {
    is PeInfo.Invalid -> Compatibility.POOR
    is PeInfo.Valid -> when (i.arch) {
        Arch.X86, Arch.X64 -> if (i.isGui) Compatibility.GOOD else Compatibility.MEDIUM
        // Box64 only translates x86 code, so ARM64 Windows binaries cannot run.
        Arch.ARM64, Arch.UNKNOWN -> Compatibility.POOR
    }
}

data class PrepStep(val title: String, val state: State, val detail: String? = null) {
    enum class State { DONE, RUNNING, WAITING, FAILED }
}

/** What to hand to the display activity once preparation has finished. */
data class LaunchTarget(val containerId: Int, val execPath: String)

sealed interface PrepUpdate {
    val steps: List<PrepStep>
    data class Progress(override val steps: List<PrepStep>) : PrepUpdate
    data class Ready(override val steps: List<PrepStep>, val target: LaunchTarget, val entry: ExeEntry) : PrepUpdate
    data class Failed(override val steps: List<PrepStep>, val message: String) : PrepUpdate
}

/** Prepares an executable to run on the phone. */
interface ExeEngine {
    fun prepare(entry: ExeEntry): Flow<PrepUpdate>
}

/** Tracks step states while a preparation runs and turns them into [PrepUpdate]s. */
class StepTracker(titles: List<String>) {
    private val steps = titles.map { PrepStep(it, PrepStep.State.WAITING) }.toMutableList()
    fun start(i: Int, detail: String? = null) = set(i, PrepStep.State.RUNNING, detail)
    fun done(i: Int, detail: String? = null) = set(i, PrepStep.State.DONE, detail)
    fun fail(i: Int, detail: String? = null) = set(i, PrepStep.State.FAILED, detail)
    fun rename(i: Int, title: String) { steps[i] = steps[i].copy(title = title) }
    private fun set(i: Int, s: PrepStep.State, detail: String?) { steps[i] = steps[i].copy(state = s, detail = detail) }
    fun progress() = PrepUpdate.Progress(steps.toList())
    fun snapshot() = steps.toList()
}

/** Walks through the steps without running Wine; used for previews and tests. */
class FakeExeEngine(private val stepDelayMs: Long = 900) : ExeEngine {
    override fun prepare(entry: ExeEntry): Flow<PrepUpdate> = flow {
        val t = StepTracker(PREP_TITLES)
        for (i in PREP_TITLES.indices) {
            t.start(i); emit(t.progress()); delay(stepDelayMs); t.done(i)
        }
        emit(PrepUpdate.Ready(t.snapshot(), LaunchTarget(1, entry.localPath), entry))
    }
}

val PREP_TITLES = listOf(
    "Dosya analiz ediliyor",
    "Sistem dosyaları kuruluyor",
    "Wine ortamı hazırlanıyor",
    "Program konteynere kopyalanıyor",
    "Telefon ayarı uygulanıyor",
)
