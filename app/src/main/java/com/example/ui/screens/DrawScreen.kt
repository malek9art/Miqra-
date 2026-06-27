package com.example.ui.screens

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.features.MiqraViewModel
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.CrimsonAccent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrawScreen(
    viewModel: MiqraViewModel,
    raffleId: Long,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val raffles by viewModel.raffles.collectAsState()
    val raffle = raffles.find { it.id == raffleId }

    val participants by viewModel.currentRaffleParticipants.collectAsState()
    val winners by viewModel.currentRaffleWinners.collectAsState()

    val drawState by viewModel.drawState.collectAsState()
    val currentlyRollingName by viewModel.currentlyRollingParticipantName.collectAsState()
    val primaryColorHex by viewModel.primaryColor.collectAsState()

    val brandColor = try {
        Color(android.graphics.Color.parseColor(primaryColorHex))
    } catch (e: Exception) {
        MaterialTheme.colorScheme.primary
    }

    val candidates = remember(participants) {
        participants.filter { !it.isDisqualified }
    }

    // Infinite transition for immersive animations
    val infiniteTransition = rememberInfiniteTransition(label = "draw_infinite")
    
    // Rotating angles and scales for a living UI
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_rotation"
    )

    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    val buttonPulse by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "btn_pulse"
    )

    // Vibration helper
    fun triggerEffects() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vibratorManager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator.vibrate(200L)
        } catch (e: Exception) {
            // Ignore if vibration hardware missing
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.resetDrawState()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("فرز وإعلان نتائج القرعة", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "رجوع")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.radialGradient(
                        colors = if (androidx.compose.foundation.isSystemInDarkTheme()) {
                            listOf(brandColor.copy(alpha = 0.12f), Color(0xFF0F172A))
                        } else {
                            listOf(brandColor.copy(alpha = 0.05f), Color.White)
                        }
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                if (raffle == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("السحب المطلوب غير متوفر")
                    }
                    return@Column
                }

                // ==================== HEADER DETAILS ====================
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        raffle.title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = brandColor,
                        textAlign = TextAlign.Center
                    )
                    
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(brandColor.copy(alpha = 0.08f))
                            .border(1.dp, brandColor.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp), tint = brandColor)
                            Text(
                                "الجائزة: ${raffle.prizeName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = brandColor
                            )
                        }
                    }
                }

                // ==================== DYNAMIC GRAPHIC STAGE ====================
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when (drawState) {
                        "IDLE" -> {
                            DrawGlassCard(brandColor = brandColor) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    // Orbiting glow and visual rings
                                    Box(
                                        modifier = Modifier
                                            .size(160.dp)
                                            .graphicsLayer {
                                                scaleX = glowPulse
                                                scaleY = glowPulse
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        // Rotating Outer Ring
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .rotate(rotationAngle)
                                                .border(
                                                    2.dp,
                                                    Brush.sweepGradient(
                                                        listOf(brandColor, Color.Transparent, brandColor.copy(alpha = 0.3f), brandColor)
                                                    ),
                                                    CircleShape
                                                )
                                        )

                                        // Solid inner circle
                                        Box(
                                            modifier = Modifier
                                                .size(110.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(brandColor.copy(alpha = 0.25f), brandColor.copy(alpha = 0.05f))
                                                    )
                                                )
                                                .border(1.dp, brandColor.copy(alpha = 0.3f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.Casino,
                                                contentDescription = null,
                                                modifier = Modifier.size(56.dp),
                                                tint = brandColor
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(24.dp))

                                    Text(
                                        "جاهز لبدء السحب التفاعلي الموثق 🏆",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(brandColor.copy(alpha = 0.12f))
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                "${candidates.size} مشترك مؤهل",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = brandColor
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(GoldAccent.copy(alpha = 0.15f))
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                "${raffle.winnersCount} فائزين مطلوبين",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = GoldAccent
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Text(
                                        "يقوم النظام بالفرز العشوائي المشفر بمفتاح رياضي مستقل لإثبات سلامة القرعة وشفافيتها.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                        textAlign = TextAlign.Center,
                                        lineHeight = 16.sp,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            }
                        }

                        "ROLLING" -> {
                            DrawGlassCard(brandColor = brandColor) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    // Custom Neon Orbit Sweep
                                    Box(
                                        modifier = Modifier.size(110.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .rotate(rotationAngle * 1.5f),
                                            color = brandColor,
                                            strokeWidth = 3.dp
                                        )
                                        Icon(
                                            Icons.Default.VpnKey,
                                            contentDescription = null,
                                            tint = brandColor.copy(alpha = 0.8f),
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(24.dp))

                                    Text(
                                        "جاري فرز وقرعة الأسماء رياضياً...",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                                    )

                                    Spacer(modifier = Modifier.height(16.dp))

                                    // Glowing Billboard for rolling names
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .graphicsLayer {
                                                scaleX = glowPulse
                                                scaleY = glowPulse
                                            }
                                            .clip(RoundedCornerShape(24.dp))
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(brandColor.copy(alpha = 0.15f), brandColor.copy(alpha = 0.02f))
                                                )
                                            )
                                            .border(2.dp, brandColor, RoundedCornerShape(24.dp))
                                            .padding(vertical = 36.dp, horizontal = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            currentlyRollingName.ifEmpty { "..." },
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = brandColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        "COMPLETE" -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Coronation header with glowing bounce
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.graphicsLayer {
                                        scaleY = glowPulse
                                    }
                                ) {
                                    Icon(
                                        Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = GoldAccent,
                                        modifier = Modifier.size(52.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "تهانينا الحارة للفائزين المعتمدين! 🎉",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = EmeraldAccent,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                // Winners list with gold medal styling
                                LazyColumn(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(winners) { winner ->
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF1E293B).copy(alpha = 0.8f)
                                                else Color.White.copy(alpha = 0.9f)
                                            ),
                                            shape = RoundedCornerShape(20.dp),
                                            border = BorderStroke(2.dp, GoldAccent.copy(alpha = 0.65f))
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(40.dp)
                                                            .clip(CircleShape)
                                                            .background(GoldAccent.copy(alpha = 0.15f))
                                                            .border(1.dp, GoldAccent, CircleShape),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text("👑", fontSize = 18.sp)
                                                    }

                                                    Column {
                                                        Text(
                                                            winner.name,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                        if (winner.phone.isNotEmpty()) {
                                                            Text(
                                                                "📱 ${winner.phone}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                }

                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(GoldAccent)
                                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        "المركز ${winner.winnerRank}",
                                                        fontWeight = FontWeight.ExtraBold,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.Black
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Cryptographic integrity hash footer block
                                if (raffle.verificationHash.isNotEmpty()) {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = EmeraldAccent.copy(alpha = 0.05f)
                                        ),
                                        border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.2f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Icon(Icons.Default.Verified, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(16.dp))
                                                Text(
                                                    "رمز إثبات النزاهة والتحقق الرقمي (Hash Value):",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = EmeraldAccent
                                                )
                                            }
                                            Text(
                                                raffle.verificationHash,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = FontFamily.Monospace,
                                                color = EmeraldAccent,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                                    .padding(6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ==================== ACTIONS FOOTER BUTTON ====================
                if (drawState == "IDLE") {
                    Button(
                        onClick = {
                            viewModel.executeVerifiableDraw(raffleId) {
                                triggerEffects()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .graphicsLayer {
                                scaleX = buttonPulse
                                scaleY = buttonPulse
                            }
                            .shadow(8.dp, RoundedCornerShape(16.dp))
                            .testTag("execute_draw_trigger_btn"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = brandColor),
                        enabled = candidates.size >= raffle.winnersCount,
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Casino, contentDescription = null, tint = Color.White)
                            Text("بدء فرز وإجراء السحب الآن 🎲", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Color.White)
                        }
                    }
                } else if (drawState == "COMPLETE") {
                    Button(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .shadow(4.dp, RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = brandColor)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White)
                            Text("اعتماد وإغلاق السحب 💾", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                        }
                    }
                }
            }

            // Confetti Celebration Overlay
            if (drawState == "COMPLETE") {
                ConfettiEffect()
            }
        }
    }
}

@Composable
fun DrawGlassCard(
    modifier: Modifier = Modifier,
    brandColor: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    val containerBg = if (androidx.compose.foundation.isSystemInDarkTheme()) {
        Color(0xFF1E293B).copy(alpha = 0.55f)
    } else {
        Color.White.copy(alpha = 0.75f)
    }
    val outlineBorderColor = if (androidx.compose.foundation.isSystemInDarkTheme()) {
        Color(0xFF334155).copy(alpha = 0.35f)
    } else {
        Color(0xFFE2E8F0).copy(alpha = 0.55f)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerBg),
        border = BorderStroke(1.dp, outlineBorderColor)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            content()
        }
    }
}
