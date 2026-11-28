package id.skolla.demo

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.concurrent.ConcurrentHashMap

private val referenceBitmaps = ConcurrentHashMap<Int, ImageBitmap>()

@Composable private fun ReferenceCrop(@DrawableRes resource: Int, x: Int, y: Int, width: Int, height: Int, modifier: Modifier) {
    val resources = LocalContext.current.resources
    val bitmap = remember(resources, resource) { referenceBitmaps.getOrPut(resource) { ImageBitmap.imageResource(resources, resource) } }
    Canvas(modifier) {
        drawImage(bitmap, srcOffset = IntOffset(x, y), srcSize = IntSize(width, height), dstSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)))
    }
}

@Composable fun SubjectArtwork(id: String, modifier: Modifier = Modifier.size(54.dp)) {
    val rect = when (id) {
        "indo" -> listOf(58, 774, 155, 148)
        "english" -> listOf(337, 768, 153, 158)
        "biology" -> listOf(604, 772, 145, 157)
        "physics", "science" -> listOf(873, 773, 151, 153)
        "chemistry" -> listOf(74, 1100, 128, 145)
        else -> listOf(337, 1100, 151, 150)
    }
    ReferenceCrop(R.drawable.home_style_reference, rect[0], rect[1], rect[2], rect[3], modifier)
}

@Composable fun LiveReferenceHero() {
    ReferenceCrop(R.drawable.live_style_reference, 0, 0, 1080, 490, Modifier.fillMaxWidth().aspectRatio(1080f / 490f).testTag("live-reference-hero"))
}

@Composable fun SectionDivider() { Spacer(Modifier.fillMaxWidth().height(10.dp).background(DividerSurface)) }

private data class BottomDestination(val route: String, val label: String, val icon: ImageVector)
private val bottomDestinations = listOf(
    BottomDestination("home", "Beranda", Icons.Outlined.Home),
    BottomDestination("exams", "Tryout", Icons.Outlined.EditNote),
    BottomDestination("live", "Live Class", Icons.Outlined.LiveTv),
    BottomDestination("consult", "Konsul", Icons.Outlined.AssignmentInd),
    BottomDestination("profile", "Profil", Icons.Outlined.PersonOutline)
)

@Composable fun ReferenceBottomBar(selected: String, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().shadow(4.dp, clip = false).background(White).navigationBarsPadding().height(76.dp)) {
        bottomDestinations.forEach { item ->
            val active = selected == item.route
            Box(Modifier.weight(1f).fillMaxHeight().selectable(active, role = Role.Tab, onClick = { onSelect(item.route) }).testTag("nav-${item.route}")) {
                if (item.route == "live") {
                    Box(Modifier.align(Alignment.TopCenter).offset(y = (-12).dp).size(60.dp).clip(CircleShape).background(White).padding(4.dp)) {
                        Box(Modifier.fillMaxSize().clip(CircleShape).background(Cyan), contentAlignment = Alignment.Center) {
                            Image(painterResource(R.drawable.skolla_live_mark), null, Modifier.size(48.dp))
                        }
                    }
                } else {
                    Box(Modifier.align(Alignment.TopCenter).padding(top = 7.dp).size(width = 54.dp, height = 36.dp).clip(RoundedCornerShape(14.dp)).background(if (active) Pale else Color.Transparent))
                    Icon(item.icon, null, Modifier.align(Alignment.TopCenter).padding(top = 13.dp).size(25.dp), tint = if (active) Cyan else Slate)
                }
                Text(item.label, Modifier.align(Alignment.BottomCenter).padding(bottom = 9.dp), color = if (active) Navy else Slate, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1)
            }
        }
    }
}