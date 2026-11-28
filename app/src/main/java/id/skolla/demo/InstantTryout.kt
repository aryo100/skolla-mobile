package id.skolla.demo

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable fun InstantTryoutSetup(model: StudentModel, state: Session) {
    val exam = model.catalog.exams.firstOrNull { it.kind == "instant" && it.status == "published" }
    if (exam == null) {
        EmptyState("Tryout Instan belum tersedia", "Pilih simulasi lain dari daftar tryout.")
        Secondary("Lihat daftar tryout") { model.open("exams") }
        return
    }
    val preferences = state.instantTryoutPreferences ?: TryoutPreferences(TryoutTrack.IPA, emptyList())
    val chosen = preferences.programIds
    val universities = model.catalog.universities
    val choices = universities.filter { it.id !in chosen }
    var expanded by rememberSaveable { mutableStateOf(false) }

    Heading("Atur target tryout", "Pilih jurusan dan program studi sebelum membuka simulasi.")
    Panel {
        SectionTitle("Tingkat belajar")
        Pill("SMA / UTBK")
        SectionTitle("Pilih jurusan")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TryoutTrack.entries.forEach { track ->
                FilterChip(
                    selected = preferences.track == track,
                    onClick = { model.saveInstantTryoutPreferences(track, chosen) },
                    label = { Text(track.name) }
                )
            }
        }
    }
    Panel {
        SectionTitle("Pilih prodi")
        Text("${chosen.size}/$maxTryoutPrograms program studi dipilih", color = Slate)
        Box(Modifier.fillMaxWidth()) {
            Secondary("Pilih prodi kamu", choices.isNotEmpty() && chosen.size < maxTryoutPrograms) { expanded = true }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                choices.forEach { university ->
                    DropdownMenuItem(
                        text = { Text("${university.program} · ${university.name}") },
                        onClick = {
                            model.saveInstantTryoutPreferences(preferences.track, chosen + university.id)
                            expanded = false
                        }
                    )
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            chosen.mapNotNull { id -> universities.firstOrNull { it.id == id } }.forEach { university ->
                InputChip(
                    selected = true,
                    onClick = { model.saveInstantTryoutPreferences(preferences.track, chosen - university.id) },
                    label = { Text(university.program) },
                    modifier = Modifier.semantics { contentDescription = "Hapus ${university.program}" },
                    trailingIcon = { Icon(Icons.Default.Close, null, Modifier.size(InputChipDefaults.IconSize)) }
                )
            }
        }
    }
    Primary("Lanjutkan Tryout") {
        model.saveInstantTryoutPreferences(preferences.track, chosen)
        model.open("exam/${exam.id}")
    }
}

@Composable fun TryoutTargetSummary(
    catalog: Catalog, preferences: TryoutPreferences, title: String = "Target Tryout Instan"
) {
    Panel(tint = Pale) {
        SectionTitle(title)
        Pill("Jurusan ${preferences.track.name}")
        preferences.programIds.forEach { id ->
            val target = catalog.universities.firstOrNull { it.id == id }
            if (target != null) Text("${target.program} · ${target.name}", color = Slate)
        }
    }
}
