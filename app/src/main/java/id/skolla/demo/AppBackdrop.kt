package id.skolla.demo

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource

@Composable fun AppBackdrop(authentication: Boolean, modifier: Modifier = Modifier) {
    Box(modifier.background(Base)) {
        if (authentication) {
            Image(painterResource(R.drawable.login_background), null,
                Modifier.fillMaxSize().testTag("login-background-image"), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(
                Color.White.copy(alpha = .08f), Color.White.copy(alpha = .24f), Color.Transparent
            ))))
        } else {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFEAF3FA), Base, Base))))
        }
    }
}
