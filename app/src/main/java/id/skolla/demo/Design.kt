package id.skolla.demo

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Navy = Color(0xFF17324D)
val Slate = Color(0xFF586E82)
val Cyan = Color(0xFF087FA9)
val Bright = Color(0xFF55B7D8)
val Pale = Color(0xFFEAF4FA)
val Base = Color(0xFFF4F7FB)
val Line = Color(0xFFDCE6EE)
val Green = Color(0xFF08785F)
val Gold = Color(0xFF915700)
val Red = Color(0xFFB43B4C)
val White = Color.White
val Ink = Color(0xFF22364D)
val Violet = Color(0xFF485F9E)
val Coral = Color(0xFFD47788)
val DividerSurface = Color(0xFFF4F7FB)
object AppSpacing {
    val Screen = 22.dp
    val Card = 20.dp
    val Section = 20.dp
    val Content = 12.dp
}

val Rounded = RoundedCornerShape(20.dp)
val SmallRounded = RoundedCornerShape(14.dp)

@OptIn(ExperimentalTextApi::class)
@Composable fun SkollaTheme(content: @Composable () -> Unit) {
    val rubik = FontFamily(
        Font(R.font.rubik, weight = FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
        Font(R.font.rubik, weight = FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
        Font(R.font.rubik, weight = FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
        Font(R.font.rubik, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700)))
    )
    val base = Typography()
    val typography = base.copy(
        displaySmall = base.displaySmall.copy(fontFamily = rubik, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 38.sp),
        headlineLarge = base.headlineLarge.copy(fontFamily = rubik, fontWeight = FontWeight.Bold, fontSize = 27.sp, lineHeight = 32.sp),
        headlineMedium = base.headlineMedium.copy(fontFamily = rubik, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 28.sp),
        headlineSmall = base.headlineSmall.copy(fontFamily = rubik, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 25.sp),
        titleLarge = base.titleLarge.copy(fontFamily = rubik, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 23.sp),
        titleMedium = base.titleMedium.copy(fontFamily = rubik, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
        titleSmall = base.titleSmall.copy(fontFamily = rubik, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
        bodyLarge = base.bodyLarge.copy(fontFamily = rubik, fontSize = 14.sp, lineHeight = 21.sp),
        bodyMedium = base.bodyMedium.copy(fontFamily = rubik, fontSize = 13.sp, lineHeight = 19.sp),
        bodySmall = base.bodySmall.copy(fontFamily = rubik, fontSize = 12.sp, lineHeight = 17.sp),
        labelLarge = base.labelLarge.copy(fontFamily = rubik, fontWeight = FontWeight.Medium),
        labelMedium = base.labelMedium.copy(fontFamily = rubik, fontWeight = FontWeight.Medium),
        labelSmall = base.labelSmall.copy(fontFamily = rubik, fontWeight = FontWeight.Medium)
    )
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Cyan, onPrimary = White, primaryContainer = Pale, onPrimaryContainer = Navy,
            secondary = Slate, secondaryContainer = Color(0xFFE8F0FF), onSecondaryContainer = Navy,
            background = Base, onBackground = Navy, surface = White, onSurface = Ink,
            onSurfaceVariant = Slate, surfaceVariant = Pale, outline = Color(0xFFD8E0E6),
            outlineVariant = Line, error = Red
        ),
        shapes = Shapes(extraSmall = RoundedCornerShape(8.dp), small = SmallRounded, medium = Rounded, large = RoundedCornerShape(24.dp), extraLarge = RoundedCornerShape(28.dp)),
        typography = typography,
        content = content
    )
}

@Composable fun Brand(compact: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Image(
            painterResource(R.drawable.skolla_icon), null,
            Modifier.size(if (compact) 29.dp else 44.dp).clip(RoundedCornerShape(11.dp))
        )
        Text("Skolla", color = Navy, style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium)
    }
}

@Composable fun Heading(title: String, body: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium, color = Navy)
        if (body != null) Text(body, color = Slate, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable fun SectionTitle(title: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = Navy, modifier = Modifier.weight(1f))
        if (action != null) TextButton(onClick = onAction) { Text(action) }
    }
}

@Composable fun Panel(
    modifier: Modifier = Modifier,
    tint: Color = White,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier.fillMaxWidth().shadow(if (tint == White) 2.dp else 0.dp, Rounded, ambientColor = Navy.copy(alpha = .07f), spotColor = Navy.copy(alpha = .07f)).clip(Rounded).background(tint).border(1.dp, if (tint == White) Line else tint, Rounded).padding(AppSpacing.Card),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.Content),
        content = content
    )
}

@Composable fun Pill(label: String, tint: Color = Pale, textColor: Color = Cyan) {
    Text(
        label, Modifier.clip(RoundedCornerShape(50)).background(tint).padding(horizontal = 8.dp, vertical = 3.dp),
        color = textColor, style = MaterialTheme.typography.labelMedium
    )
}

@Composable fun IconTile(icon: ImageVector, foreground: Color, background: Color, size: Int = 38) {
    Box(Modifier.size(size.dp).clip(androidx.compose.foundation.shape.CircleShape).background(background), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = foreground, modifier = Modifier.size((size / 2).dp))
    }
}

@Composable fun LinkRow(
    text: String, detail: String, icon: ImageVector,
    tint: Color = Cyan, modifier: Modifier = Modifier, action: () -> Unit
) {
    Row(
        modifier.fillMaxWidth().clip(Rounded).background(White).border(1.dp, Line, Rounded).heightIn(min = 64.dp).clickable(onClick = action).padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(icon, tint, tint.copy(alpha = 0.1f))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(text, style = MaterialTheme.typography.titleMedium, color = Ink)
            if (detail.isNotBlank()) Text(detail, color = Slate, style = MaterialTheme.typography.bodySmall)
        }
        Icon(Icons.Default.ChevronRight, null, tint = Slate)
    }
}

@Composable fun Primary(label: String, enabled: Boolean = true, modifier: Modifier = Modifier, action: () -> Unit) {
    Button(onClick = action, enabled = enabled, modifier = modifier.fillMaxWidth().heightIn(min = 48.dp), shape = SmallRounded) {
        Text(label)
    }
}

@Composable fun Secondary(label: String, enabled: Boolean = true, modifier: Modifier = Modifier, action: () -> Unit) {
    OutlinedButton(onClick = action, enabled = enabled, modifier = modifier.fillMaxWidth().heightIn(min = 48.dp), shape = SmallRounded, colors = ButtonDefaults.outlinedButtonColors(contentColor = Navy), border = BorderStroke(1.dp, Line)) {
        Text(label)
    }
}

@Composable fun EmptyState(title: String, body: String, icon: ImageVector = Icons.Default.Inbox) {
    Panel {
        IconTile(icon, Cyan, Pale)
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(body, color = Slate, style = MaterialTheme.typography.bodyMedium)
    }
}

fun subjectIcon(id: String): ImageVector = when (id) {
    "math" -> Icons.Default.Calculate
    "indo" -> Icons.Default.AutoStories
    "biology" -> Icons.Default.Biotech
    "physics" -> Icons.Default.Science
    "chemistry" -> Icons.Default.Science
    "english" -> Icons.Default.Translate
    else -> Icons.Default.Science
}

fun subjectColor(id: String): Color = when (id) {
    "math" -> Color(0xFF5C48BC)
    "indo" -> Color(0xFFAD5422)
    "biology" -> Color(0xFF35B9C9)
    "physics" -> Color(0xFF416B9A)
    "chemistry" -> Color(0xFF32B9D2)
    "english" -> Color(0xFF007C90)
    else -> Color(0xFF0B806A)
}

@Composable fun SubjectTile(subject: Subject, subtitle: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier.heightIn(min = 126.dp).clip(SmallRounded).background(White).border(1.dp, Line, SmallRounded).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        SubjectArtwork(subject.id, Modifier.size(54.dp))
        Text(subject.title, style = MaterialTheme.typography.bodyMedium, fontSize = if (subject.id == "math") 12.sp else 13.sp, maxLines = 2, color = Ink, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Slate, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}
@Composable fun LearningHero(title: String, text: String) {
    Row(
        Modifier.fillMaxWidth().clip(Rounded).background(Pale).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = Navy)
            Text(text, color = Slate, style = MaterialTheme.typography.bodyMedium)
        }
        BookArtwork(Modifier.width(68.dp).height(66.dp))
    }
}
@Composable private fun BookArtwork(modifier: Modifier) {
    Canvas(modifier) {
        val unit = size.width / 120f
        fun x(v: Float) = v * unit
        val cy = size.height / 2f
        drawCircle(Color(0xFF48C7E5).copy(alpha = 0.22f), x(45f), Offset(x(62f), cy))
        drawCircle(Color(0xFF69DBF0).copy(alpha = 0.22f), x(36f), Offset(x(62f), cy))
        rotate(-10f, Offset(x(61f), cy)) {
            drawRoundRect(Color(0xFF58D8E9), Offset(x(23f), cy - x(19f)), Size(x(77f), x(48f)), CornerRadius(x(6f)))
            val leftPage = Path().apply {
                moveTo(x(27f), cy - x(26f))
                quadraticTo(x(41f), cy - x(33f), x(61f), cy - x(18f))
                lineTo(x(61f), cy + x(20f))
                quadraticTo(x(40f), cy + x(9f), x(27f), cy + x(16f))
                close()
            }
            val rightPage = Path().apply {
                moveTo(x(61f), cy - x(18f))
                quadraticTo(x(76f), cy - x(30f), x(96f), cy - x(26f))
                lineTo(x(96f), cy + x(16f))
                quadraticTo(x(76f), cy + x(11f), x(61f), cy + x(20f))
                close()
            }
            drawPath(leftPage, White)
            drawPath(rightPage, Color(0xFFE0F8FE))
            for (row in 0..2) {
                val y = cy - x(13f) + x(row * 8f)
                drawLine(Color(0xFF72BCD7), Offset(x(35f), y - x(2f)), Offset(x(53f), y + x(2f)), x(2f))
                drawLine(Color(0xFF72BCD7), Offset(x(69f), y + x(2f)), Offset(x(88f), y - x(2f)), x(2f))
            }
        }
        listOf(Offset(x(19f), cy - x(30f)), Offset(x(101f), cy - x(25f)), Offset(x(101f), cy + x(34f))).forEach {
            drawLine(Color(0xFFFFCC71), it.copy(x = it.x - x(4f)), it.copy(x = it.x + x(4f)), x(2f))
            drawLine(Color(0xFFFFCC71), it.copy(y = it.y - x(4f)), it.copy(y = it.y + x(4f)), x(2f))
        }
    }
}
