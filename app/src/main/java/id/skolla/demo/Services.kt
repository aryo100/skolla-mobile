package id.skolla.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val idLocale = Locale.forLanguageTag("id-ID")
fun rupiah(amount: Int) = "Rp${NumberFormat.getIntegerInstance(idLocale).format(amount)}"
fun lessonDate(value: String) = runCatching {
    LocalDate.parse(value).format(DateTimeFormatter.ofPattern("d MMMM yyyy", idLocale))
}.getOrDefault(value)

@Composable fun ClassroomLink(model: StudentModel, state: Session, classroom: Classroom) {
    LinkRow(
        classroom.title,
        if (classroom.id in state.enrolled) "Terdaftar · Buka ruang kelas" else "${lessonDate(classroom.date)} · ${classroom.time}",
        Icons.Default.LiveTv, subjectColor(classroom.subjectId)
    ) { model.open("class/${classroom.id}") }
}

@Composable fun ClassroomScreen(model: StudentModel, state: Session, id: String) {
    val session = model.catalog.sessions.firstOrNull { it.id == id } ?: return
    val joined = id in state.enrolled
    LearningHero(session.title, session.description)
    Panel {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Pill("${session.durationMinutes} menit")
            if (joined) Pill("Terdaftar", Green.copy(alpha = .13f), Green)
        }
        Text("${lessonDate(session.date)} · ${session.time}", style = MaterialTheme.typography.titleMedium)
        Text("Ruang kelas demo menyediakan rekaman dan balasan percakapan otomatis.", color = Slate)
        if (!joined) Primary("Daftar kelas") { model.enroll(id) }
    }
    if (joined) {
        SectionTitle("Rekaman kelas")
        LessonPlayer(session.subjectId)
        SectionTitle("Percakapan kelas")
        DemoChat(model, state, "live-$id", "Ruang kelas")
    }
}

private val consultTopics = listOf("Strategi belajar", "Persiapan tryout", "Rencana studi")
private val consultSlots = listOf("Senin · 16.00 WIB", "Rabu · 17.00 WIB", "Sabtu · 10.00 WIB")

@OptIn(ExperimentalLayoutApi::class)
@Composable fun ConsultScreen(model: StudentModel, state: Session) {
    var topic by rememberSaveable { mutableStateOf(consultTopics.first()) }
    var slot by rememberSaveable { mutableStateOf("") }
    Heading("Konsultasi belajar", "Pilih topik dan jadwal contoh untuk memulai sesi.")
    Panel {
        SectionTitle("Topik")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            consultTopics.forEach { value -> FilterChip(value == topic, { topic = value }, { Text(value) }) }
        }
        SectionTitle("Jadwal")
        consultSlots.forEach { value ->
            val booked = state.bookings.any { it.time == value }
            FilterChip(slot == value && !booked, { slot = value }, { Text(if (booked) "$value · Terisi" else value) }, enabled = !booked)
        }
        Primary("Pesan konsultasi", slot.isNotEmpty() && state.bookings.none { it.time == slot }) {
            model.book(topic, slot)
            slot = ""
        }
    }
    SectionTitle("Pemesanan saya")
    if (state.bookings.isEmpty()) EmptyState("Belum ada sesi", "Pemesanan akan muncul di sini.", Icons.Default.Event)
    state.bookings.forEach { booking ->
        LinkRow(booking.topic, booking.time, Icons.AutoMirrored.Filled.Chat) { model.open("chat/${booking.id}") }
    }
}

@Composable fun ChatScreen(model: StudentModel, state: Session, id: String) {
    val booking = state.bookings.firstOrNull { it.id == id } ?: return
    var cancel by rememberSaveable { mutableStateOf(false) }
    Heading(booking.topic, booking.time)
    DemoChat(model, state, id, "Asisten belajar")
    Secondary("Batalkan pemesanan") { cancel = true }
    if (cancel) AlertDialog(
        onDismissRequest = { cancel = false },
        title = { Text("Batalkan konsultasi?") },
        text = { Text("Jadwal dapat dipilih lagi setelah pemesanan dibatalkan.") },
        confirmButton = { TextButton(onClick = { model.cancelBooking(id); model.back() }) { Text("Batalkan pemesanan") } },
        dismissButton = { TextButton(onClick = { cancel = false }) { Text("Pertahankan jadwal") } }
    )
}

@Composable private fun DemoChat(model: StudentModel, state: Session, id: String, assistant: String) {
    var entry by rememberSaveable { mutableStateOf("") }
    Panel {
        Text("Balasan otomatis demo", color = Slate, style = MaterialTheme.typography.labelMedium)
        val messages = state.chats[id].orEmpty()
        if (messages.isEmpty()) Text("Tulis pesan untuk memulai percakapan.", color = Slate)
        messages.forEach { message ->
            Bubble("Kamu", message.sent, Modifier.align(Alignment.End), Pale)
            Bubble(assistant, message.reply, Modifier.align(Alignment.Start), Base)
        }
        OutlinedTextField(entry, { entry = it.take(240) }, label = { Text("Pesan") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
        Primary("Kirim pesan", entry.isNotBlank()) {
            model.send(id, entry)
            entry = ""
        }
    }
}

@Composable private fun Bubble(speaker: String, text: String, modifier: Modifier, color: androidx.compose.ui.graphics.Color) {
    Column(modifier.widthIn(max = 340.dp).clip(SmallRounded).background(color).padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(speaker, color = Cyan, style = MaterialTheme.typography.labelMedium)
        Text(text, color = Navy)
    }
}

@Composable fun PlansScreen(model: StudentModel, state: Session) {
    LearningHero("Paket belajar", "Pilih akses materi dan tryout premium.")
    if (state.premium) Pill("Akses premium aktif", ColorPremium, Gold)
    model.catalog.packages.forEach { plan ->
        val purchased = state.orders.any { it.planId == plan.id }
        Panel {
            Pill("${plan.months} bulan")
            Text(plan.title, style = MaterialTheme.typography.titleLarge)
            Text(rupiah(plan.price), style = MaterialTheme.typography.headlineSmall, color = Cyan)
            Text(plan.description, color = Slate)
            plan.benefits.forEach { detail ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Icon(Icons.Default.CheckCircle, null, tint = Green, modifier = Modifier.size(17.dp))
                    Text(detail)
                }
            }
            if (purchased) Secondary("Lihat rincian pesanan") { model.open("receipt/${plan.id}") }
            else Primary("Pilih paket") { model.open("checkout/${plan.id}") }
        }
    }
    LinkRow("Ajak teman", "Dapatkan koin dengan kode referral", Icons.Default.Redeem, Gold) { model.open("referral") }
}

@Composable fun CheckoutScreen(model: StudentModel, state: Session, id: String) {
    val plan = model.catalog.packages.firstOrNull { it.id == id } ?: return
    var code by rememberSaveable { mutableStateOf("") }
    var applied by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf(false) }
    val quote = model.rules.quote(id, applied) ?: return
    Heading(plan.title, "Akses ${plan.months} bulan · Pembelian demo")
    Panel {
        SectionTitle("Kode voucher")
        OutlinedTextField(code, { code = it.take(30); error = "" }, label = { Text("Voucher") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Text("Coba kode SKOLLA20 untuk potongan 20%.", color = Slate, style = MaterialTheme.typography.bodySmall)
        if (error.isNotEmpty()) Text(error, color = Red)
        Secondary("Terapkan voucher", code.isNotBlank()) {
            if (model.rules.quote(id, code) != null) {
                applied = code.trim().uppercase()
                error = ""
            } else error = "Voucher tidak aktif atau kode belum dikenal."
        }
        if (applied.isNotBlank()) {
            Pill("$applied diterapkan", Green.copy(alpha = .13f), Green)
            TextButton(onClick = { applied = ""; code = ""; error = "" }) { Text("Hapus voucher") }
        }
    }
    Panel {
        CostRow("Harga paket", rupiah(quote.base))
        CostRow("Potongan", rupiah(quote.discount))
        HorizontalDivider(color = Line)
        CostRow("Total", rupiah(quote.total))
    }
    Text("Konfirmasi mengaktifkan premium di sesi ini. Transaksi ini tidak menagih pembayaran.", color = Slate, style = MaterialTheme.typography.bodySmall)
    val purchased = state.orders.any { it.planId == id }
    Primary(if (purchased) "Paket sudah aktif" else "Konfirmasi pesanan demo", !purchased) { confirm = true }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Aktifkan ${plan.title}?") },
        text = { Text("Total demo ${rupiah(quote.total)}. Akses premium langsung terbuka setelah konfirmasi.") },
        confirmButton = { TextButton(onClick = { confirm = false; model.checkout(id, applied) }) { Text("Aktifkan paket") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Batal") } }
    )
}

@Composable private fun CostRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Slate)
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable fun ReceiptScreen(model: StudentModel, state: Session, id: String) {
    val order = state.orders.firstOrNull { it.planId == id } ?: return
    val plan = model.catalog.packages.firstOrNull { it.id == id } ?: return
    Panel(tint = Pale) {
        IconTile(Icons.Default.CheckCircle, Green, Green.copy(alpha = .12f))
        Heading("Paket aktif", plan.title)
        CostRow("Total demo", rupiah(order.total))
        if (order.voucher.isNotBlank()) CostRow("Voucher", order.voucher)
    }
    Primary("Buka materi belajar") { model.tab("study") }
    Secondary("Lihat tryout premium") { model.tab("exams") }
}

@Suppress("DEPRECATION")
@Composable fun ReferralScreen(model: StudentModel, state: Session) {
    val clipboard = LocalClipboardManager.current
    var code by rememberSaveable { mutableStateOf("") }
    var copied by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf("") }
    val ownCode = "SKOLLA-" + state.profile?.name.orEmpty().filter(Char::isLetterOrDigit).take(8).uppercase()
    Heading("Ajak teman", "Salin kode undangan dan coba hadiah referral dalam sesi demo.")
    Panel {
        SectionTitle("Kode undanganmu")
        Text(ownCode, style = MaterialTheme.typography.headlineSmall, color = Cyan)
        Secondary(if (copied) "Kode disalin" else "Salin kode undangan") {
            clipboard.setText(AnnotatedString(ownCode))
            copied = true
        }
    }
    Panel {
        SectionTitle("Tukar kode teman")
        if (state.referral.isNotEmpty()) {
            Pill("25 koin ditambahkan", Green.copy(alpha = .13f), Green)
            Text("Kode ${state.referral} sudah ditukar.")
        } else {
            OutlinedTextField(code, { code = it.take(30); error = "" }, label = { Text("Kode referral") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text("Kode demo TEMAN25", color = Slate)
            if (error.isNotBlank()) Text(error, color = Red)
            Primary("Tukar kode", code.isNotBlank()) {
                if (code.trim().equals("TEMAN25", ignoreCase = true)) model.referral(code)
                else error = "Kode referral belum dikenal."
            }
        }
    }
}
