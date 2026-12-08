package com.arc.app.ui.startup

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arc.app.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ArcStartup(restored: Boolean, content: @Composable () -> Unit) {
    var visible by rememberSaveable { mutableStateOf(!restored) }
    val opacity = remember { Animatable(0f) }
    val scale = remember { Animatable(0.88f) }
    LaunchedEffect(visible) {
        if (visible) {
            launch { opacity.animateTo(1f, tween(450)) }
            scale.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
            delay(350)
            visible = false
        }
    }
    Box(Modifier.fillMaxSize()) {
        content()
        AnimatedVisibility(visible = visible, exit = fadeOut(tween(250))) {
            Box(Modifier.fillMaxSize().background(Color(0xFF09021F)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    modifier = Modifier.alpha(opacity.value).scale(scale.value)) {
                    Image(painterResource(R.drawable.arc_logo), contentDescription = null, modifier = Modifier.size(220.dp))
                    Text("ARC", color = Color(0xFFF0E9FF), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold, letterSpacing = 7.sp)
                    Text("OWN YOUR TIME", color = Color(0xFFBCAEDC), style = MaterialTheme.typography.labelSmall, letterSpacing = 2.sp)
                }
            }
        }
    }
}
