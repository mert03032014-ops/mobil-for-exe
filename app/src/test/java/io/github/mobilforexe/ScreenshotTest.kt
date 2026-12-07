package io.github.mobilforexe

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.mobilforexe.engine.*
import io.github.mobilforexe.ui.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class ScreenshotTest {
    @get:Rule val rule = createComposeRule()

    private val entries = listOf(
        ExeEntry("1", "Notepad++.exe", PeInfo.Valid(Arch.X64, true)),
        ExeEntry("2", "OyunDeneme.exe", PeInfo.Valid(Arch.ARM64, true)),
        ExeEntry("3", "araç.exe", PeInfo.Valid(Arch.X86, false)),
        ExeEntry("4", "belge.exe", PeInfo.Invalid("Windows programı değil (MZ imzası yok)")),
    )

    private fun shot(name: String, content: @Composable () -> Unit) {
        rule.setContent { MaterialTheme(colorScheme = AppColors) { content() } }
        rule.onRoot().captureRoboImage("../screenshots/$name.png")
    }

    @Test fun library() = shot("1-kutuphane") { LibraryScreen(entries, {}, {}) }

    @Test fun prepare() = shot("2-hazirlaniyor") {
        PrepareScreen("OyunDeneme.exe", listOf(
            PrepStep("Dosya analiz edildi (64 bit)", PrepStep.State.DONE), PrepStep("Wine ortamı kuruluyor", PrepStep.State.DONE),
            PrepStep("DirectX / VC++ ekleniyor", PrepStep.State.RUNNING), PrepStep("Telefon ayarı uygulanıyor", PrepStep.State.WAITING),
            PrepStep("Test açılışı", PrepStep.State.WAITING)), {})
    }

    @Test fun run() = shot("3-calistir") { RunScreen("OyunDeneme.exe") {} }
}
