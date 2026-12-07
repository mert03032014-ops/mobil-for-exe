package io.github.mobilforexe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mobilforexe.engine.*

private val Bg = Color(0xFF0D1117)
private val CardBg = Color(0xFF21262D)
private val Muted = Color(0xFF8B949E)
private val Green = Color(0xFF238636)
private val GreenText = Color(0xFF3FB950)
private val Blue = Color(0xFF388BFD)
private val Amber = Color(0xFFD29922)
private val Line = Color(0xFF30363D)

val AppColors = darkColorScheme(background = Bg, surface = Bg, primary = Blue)

@Composable
fun LibraryScreen(entries: List<ExeEntry>, onAdd: () -> Unit, onOpen: (ExeEntry) -> Unit) {
    Column(Modifier.fillMaxSize().background(Bg).padding(20.dp)) {
        Text("EXE Kütüphanem", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text("Dosya ekle, gerisini bize bırak", color = Muted, fontSize = 14.sp)
        Spacer(Modifier.height(16.dp))
        if (entries.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Henüz .exe yok.\nAşağıdan bir tane ekle.", color = Muted)
            }
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(entries, key = { it.id }) { ExeCard(it) { onOpen(it) } }
            }
        }
        Button(onAdd, Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Color.White)) {
            Text("+ .exe Ekle", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ExeCard(entry: ExeEntry, onClick: () -> Unit) {
    val compat = entry.compatibility()
    val detail = when (val i = entry.info) {
        is PeInfo.Valid -> "${i.arch.label} · ${if (i.isGui) "pencereli" else "konsol"}"
        is PeInfo.Invalid -> i.reason
    }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(CardBg)
        .clickable(enabled = entry.info is PeInfo.Valid, onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(Blue), contentAlignment = Alignment.Center) {
            Text("EXE", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(entry.name, color = Color.White, fontWeight = FontWeight.Medium)
            Text(detail, color = Muted, fontSize = 12.sp)
        }
        val c = when (compat) { Compatibility.GOOD -> GreenText; Compatibility.MEDIUM -> Amber; Compatibility.POOR -> Color(0xFFDA3633) }
        Text(compat.label, color = c, fontSize = 12.sp, modifier = Modifier.clip(RoundedCornerShape(8.dp))
            .background(c.copy(alpha = 0.18f)).padding(horizontal = 8.dp, vertical = 3.dp))
    }
}

@Composable
fun PrepareScreen(name: String, steps: List<PrepStep>, onCancel: () -> Unit) {
    val done = steps.count { it.state == PrepStep.State.DONE }
    Column(Modifier.fillMaxSize().background(Bg).padding(20.dp)) {
        Text("Hazırlanıyor…", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text("$name · birkaç dakika sürebilir", color = Muted, fontSize = 14.sp)
        Spacer(Modifier.height(18.dp))
        LinearProgressIndicator(
            progress = { if (steps.isEmpty()) 0f else done / steps.size.toFloat() },
            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
            color = Blue, trackColor = Line)
        Spacer(Modifier.height(14.dp))
        steps.forEach { s ->
            Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                val c = when (s.state) { PrepStep.State.DONE -> Green; PrepStep.State.RUNNING -> Amber; PrepStep.State.WAITING -> Line }
                Box(Modifier.size(18.dp).clip(CircleShape).background(c))
                Spacer(Modifier.width(12.dp))
                Text(s.title, color = if (s.state == PrepStep.State.WAITING) Muted else Color.White)
            }
        }
        Spacer(Modifier.weight(1f))
        OutlinedButton(onCancel, Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(14.dp)) {
            Text("İptal", color = Color.White)
        }
    }
}

@Composable
fun RunScreen(name: String, onExit: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Bg).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            TextButton(onExit) { Text("Kapat", color = Muted) }
        }
        // Placeholder for the Wine display surface (X server output will be drawn here).
        Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(10.dp)).background(Color.White)) {
            Column {
                Text(name, color = Color.White, modifier = Modifier.fillMaxWidth().background(Color(0xFF0B5CAD)).padding(8.dp))
                Text("Program burada canlı çalışacak.\nDokunarak fareyi kullan.", color = Color(0xFF111111), modifier = Modifier.padding(10.dp))
            }
        }
        Text("Dokunmatik fare · Sanal klavye · Kontrol ayarı", color = Muted, fontSize = 13.sp,
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("⬅➡", "Klavye", "Sol tık", "Sağ tık").forEach {
                Box(Modifier.size(64.dp).clip(CircleShape).background(Line).clickable { }, contentAlignment = Alignment.Center) {
                    Text(it, color = Color.White, fontSize = 12.sp)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
