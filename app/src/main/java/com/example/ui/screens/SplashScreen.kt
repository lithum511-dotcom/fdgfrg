package com.example.ui.screens

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.AppStrings
import com.example.ui.components.BluePayBrandMark
import com.example.ui.components.OfflineErrorScreen
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryGray
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.delay

fun isNetworkAvailable(context: Context): Boolean {
    return try {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (_: Exception) {
        true
    }
}

@Composable
fun SplashScreen(
    strings: AppStrings,
    onReady: () -> Unit
) {
    val context = LocalContext.current
    var isOffline by remember { mutableStateOf(false) }
    var checkAttempt by remember { mutableStateOf(0) }
    val logoScale = remember { Animatable(0.75f) }
    val logoAlpha = remember { Animatable(0f) }

    val particleTransition = rememberInfiniteTransition(label = "particles")
    val drift by particleTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "drift"
    )

    LaunchedEffect(checkAttempt) {
        isOffline = false
        logoAlpha.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        logoScale.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        delay(1050)
        if (isNetworkAvailable(context)) {
            onReady()
        } else {
            isOffline = true
        }
    }

    if (isOffline) {
        OfflineErrorScreen(
            strings = strings,
            onRetry = { checkAttempt += 1 }
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_splash_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.72f)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MidnightNavy.copy(alpha = 0.55f),
                            Color.Transparent,
                            MidnightNavy.copy(alpha = 0.90f)
                        )
                    )
                )
        )

        // Subtle animated blue ambient particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val seeds = listOf(0.14f, 0.28f, 0.42f, 0.58f, 0.72f, 0.85f, 0.22f, 0.66f, 0.49f)
            seeds.forEachIndexed { idx, xFrac ->
                val phase = (drift + idx * 0.13f) % 1f
                val y = size.height * (1f - phase)
                val x = size.width * xFrac + kotlin.math.sin(phase * 6.28f + idx) * 18f
                drawCircle(
                    color = if (idx % 2 == 0) NeonBlue.copy(alpha = 0.45f * (1f - phase))
                    else ElectricBlue.copy(alpha = 0.35f * (1f - phase)),
                    radius = (3f + (idx % 3) * 1.5f),
                    center = Offset(x, y)
                )
            }
        }

        Column(
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .alpha(logoAlpha.value)
                .scale(logoScale.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BluePayBrandMark(size = 92.dp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "BLUE PAY",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 36.sp,
                letterSpacing = 4.sp,
                color = PureWhite
            )
            Text(
                text = "THE ULTIMATE SPORTS EXPERIENCE",
                style = MaterialTheme.typography.labelMedium,
                letterSpacing = 1.8.sp,
                color = NeonBlue,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(22.dp))
            LinearProgressIndicator(
                modifier = Modifier
                    .width(160.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = NeonBlue,
                trackColor = ElectricBlue.copy(alpha = 0.22f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Initializing secure stream engine...",
                style = MaterialTheme.typography.bodySmall,
                color = SecondaryGray
            )
        }
    }
}
