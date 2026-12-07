package io.github.mobilforexe.engine

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

data class ExeEntry(val id: String, val name: String, val info: PeInfo)

enum class Compatibility(val label: String) { GOOD("iyi"), MEDIUM("orta"), POOR("zayıf") }

fun ExeEntry.compatibility(): Compatibility = when (val i = info) {
    is PeInfo.Invalid -> Compatibility.POOR
    is PeInfo.Valid -> when (i.arch) {
        Arch.X86, Arch.X64 -> if (i.isGui) Compatibility.GOOD else Compatibility.MEDIUM
        Arch.ARM64 -> Compatibility.MEDIUM
        Arch.UNKNOWN -> Compatibility.POOR
    }
}

data class PrepStep(val title: String, val state: State) {
    enum class State { DONE, RUNNING, WAITING }
}

/** Prepares an executable to run on the phone. The real implementation will drive Wine + Box64. */
interface ExeEngine {
    fun prepare(entry: ExeEntry): Flow<List<PrepStep>>
}

/** Placeholder that walks through the preparation steps without running Wine yet. */
class FakeExeEngine(private val stepDelayMs: Long = 900) : ExeEngine {
    override fun prepare(entry: ExeEntry): Flow<List<PrepStep>> = flow {
        val arch = (entry.info as? PeInfo.Valid)?.arch?.label ?: "?"
        val titles = listOf(
            "Dosya analiz edildi ($arch)",
            "Wine ortamı kuruluyor",
            "DirectX / VC++ ekleniyor",
            "Telefon ayarı uygulanıyor",
            "Test açılışı",
        )
        for (current in 0..titles.size) {
            emit(titles.mapIndexed { i, t ->
                PrepStep(t, when {
                    i < current -> PrepStep.State.DONE
                    i == current -> PrepStep.State.RUNNING
                    else -> PrepStep.State.WAITING
                })
            })
            if (current < titles.size) delay(stepDelayMs)
        }
    }
}
