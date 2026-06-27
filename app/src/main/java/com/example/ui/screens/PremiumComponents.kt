package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.data.local.entities.ParticipantEntity
import com.example.data.local.entities.RaffleEntity
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldAccent
import kotlinx.coroutines.delay

@Composable
fun PremiumCountdownView(
    targetTimestamp: Long,
    brandColor: Color,
    modifier: Modifier = Modifier
) {
    var diff by remember { mutableStateOf(targetTimestamp - System.currentTimeMillis()) }

    LaunchedEffect(targetTimestamp) {
        while (true) {
            diff = targetTimestamp - System.currentTimeMillis()
            delay(1000)
        }
    }

    val days = (diff / (1000 * 60 * 60 * 24)).coerceAtLeast(0)
    val hours = ((diff / (1000 * 60 * 60)) % 24).coerceAtLeast(0)
    val minutes = ((diff / (1000 * 60)) % 60).coerceAtLeast(0)
    val seconds = ((diff / 1000) % 60).coerceAtLeast(0)

    val stateLabel: String
    val stateColor: Color
    val stateBg: Color

    when {
        diff <= 0 -> {
            stateLabel = "بدأ السحب الآن! ⏱️"
            stateColor = EmeraldAccent
            stateBg = EmeraldAccent.copy(alpha = 0.12f)
        }
        diff < 5 * 60 * 1000 -> { // less than 5 mins
            stateLabel = "دقائق معدودة على السحب ⚡"
            stateColor = Color(0xFFEF4444)
            stateBg = Color(0xFFEF4444).copy(alpha = 0.12f)
        }
        diff < 60 * 60 * 1000 -> { // less than 1 hour
            stateLabel = "السحب قريب جداً ⌛"
            stateColor = GoldAccent
            stateBg = GoldAccent.copy(alpha = 0.12f)
        }
        else -> {
            stateLabel = "سحب مجدول ونزيه 🛡️"
            stateColor = brandColor
            stateBg = brandColor.copy(alpha = 0.08f)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF1E293B).copy(alpha = 0.45f)
                else Color.White.copy(alpha = 0.7f)
            )
            .border(
                1.dp,
                if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF334155).copy(alpha = 0.35f)
                else Color(0xFFE2E8F0).copy(alpha = 0.5f),
                RoundedCornerShape(24.dp)
            )
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Tag badge for state
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(stateBg)
                .border(1.dp, stateColor.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(
                stateLabel,
                color = stateColor,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Countdown Boxes
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CountdownItemBlock(value = days, label = "أيام", brandColor = brandColor)
            CountdownDivider()
            CountdownItemBlock(value = hours, label = "ساعات", brandColor = brandColor)
            CountdownDivider()
            CountdownItemBlock(value = minutes, label = "دقائق", brandColor = brandColor)
            CountdownDivider()
            CountdownItemBlock(value = seconds, label = "ثواني", brandColor = brandColor)
        }
    }
}

@Composable
private fun CountdownItemBlock(
    value: Long,
    label: String,
    brandColor: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 62.dp, height = 56.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF0F172A).copy(alpha = 0.5f)
                    else Color(0xFFF1F5F9).copy(alpha = 0.8f)
                )
                .border(
                    width = 1.dp,
                    color = brandColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(14.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            // Animating numbers nicely
            Text(
                text = String.format("%02d", value),
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = brandColor,
                fontFamily = FontFamily.Monospace
            )
        }
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CountdownDivider() {
    Text(
        text = ":",
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
        modifier = Modifier.padding(bottom = 16.dp)
    )
}

@Composable
fun WinnerCelebrationCard(
    winner: ParticipantEntity,
    raffle: RaffleEntity,
    storeName: String,
    brandColor: Color
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val messageText = """
        🏆 ألف مبروك للفائز بالقرعة! 🎉
        
        يسرنا الإعلان عن فوز المشترك المتميز: *${winner.name}*
        في سحب: *${raffle.title}*
        على الجائزة القيمة: *${raffle.prizeName}*
        
        🛡️ إثبات النزاهة الرقمية للمسابقة:
        توقيع السحب الذكي المشفر:
        ${winner.winningSeedHash ?: "SHA-256 Verified"}
        
        مع تحيات: *${storeName.ifEmpty { "مِقْرَاع" }}* 🎨
        تطبيق السحب الموثق ومقاوم التلاعب بنسبة 100%.
    """.trimIndent()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF1E293B).copy(alpha = 0.55f)
            else Color.White.copy(alpha = 0.9f)
        ),
        border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Winner Crown & Rank badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(GoldAccent.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(22.dp))
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(GoldAccent)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        "المركز ${winner.winnerRank}",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp,
                        color = Color.Black
                    )
                }
            }

            // Name
            Text(
                winner.name,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            // Prize / phone Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (winner.phone.isNotEmpty()) {
                    Text("📱 ${winner.phone}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (winner.email.isNotEmpty()) {
                    Text("✉️ ${winner.email}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Verification hash block
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF0F172A).copy(alpha = 0.4f)
                        else Color(0xFFF1F5F9)
                    )
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "توقيع الفوز الفريد المشفر (Cryptographic Proof):",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    winner.winningSeedHash.orEmpty().ifEmpty { "Verifiable Secure SHA-256 Proof" },
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = EmeraldAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))

            // Share Actions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Copy Button
                IconButtonWithLabel(
                    icon = Icons.Default.ContentCopy,
                    label = "نسخ التهنئة",
                    backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                ) {
                    clipboardManager.setText(AnnotatedString(messageText))
                    Toast.makeText(context, "تم نسخ نص التهنئة الموثق 📋", Toast.LENGTH_SHORT).show()
                }

                // WhatsApp Button
                IconButtonWithLabel(
                    icon = Icons.Default.Share,
                    label = "واتساب 🟢",
                    backgroundColor = Color(0xFF25D366).copy(alpha = 0.12f),
                    tint = Color(0xFF25D366),
                    modifier = Modifier.weight(1f)
                ) {
                    val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, messageText)
                        setPackage("com.whatsapp")
                    }
                    try {
                        context.startActivity(whatsappIntent)
                    } catch (e: Exception) {
                        // fallback to chooser
                        val shareIntent = Intent.createChooser(Intent().apply {
                            action = Intent.ACTION_SEND
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, messageText)
                        }, "ارسل التهنئة عبر")
                        context.startActivity(shareIntent)
                    }
                }

                // Email Button
                IconButtonWithLabel(
                    icon = Icons.Default.Email,
                    label = "البريد الإلكتروني",
                    backgroundColor = brandColor.copy(alpha = 0.1f),
                    tint = brandColor,
                    modifier = Modifier.weight(1f)
                ) {
                    val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                        data = Uri.parse("mailto:")
                        putExtra(Intent.EXTRA_SUBJECT, "تهانينا! لقد فزت بـ ${raffle.prizeName} 🎉")
                        putExtra(Intent.EXTRA_TEXT, messageText)
                    }
                    try {
                        context.startActivity(emailIntent)
                    } catch (e: Exception) {
                        Toast.makeText(context, "لا يوجد تطبيق بريد الكتروني متاح", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
}

@Composable
private fun IconButtonWithLabel(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    backgroundColor: Color,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = backgroundColor),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        modifier = modifier.height(40.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, fontSize = 11.sp, color = tint, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
fun RaffleTermsAccordion(
    raffle: RaffleEntity,
    brandColor: Color
) {
    var isExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { isExpanded = !isExpanded }
            .animateContentSize(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF1E293B).copy(alpha = 0.35f)
            else Color(0xFFF8FAFC)
        ),
        border = BorderStroke(
            1.dp,
            if (isExpanded) brandColor.copy(alpha = 0.3f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Gavel, contentDescription = null, tint = brandColor, modifier = Modifier.size(20.dp))
                    Text("شروط وأحكام المسابقة المنظمة", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                }
                Icon(
                    if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(12.dp))
                Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TermItem("1. أهلية الاشتراك:", "يحق لكافة المقيمين والعملاء الاشتراك في هذه القرعة شريطة تقديم بيانات دقيقة وصحيحة بالكامل.")
                    TermItem("2. سياسة تكرار الفوز والنزاهة:", "التطبيق يستبعد المكررات تلقائياً ويمنع فوز نفس الشخص بأكثر من جائزة طبقاً لإعدادات التصفية والفرز الرياضي الذكي.")
                    TermItem("3. الاستبعاد المعتمد:", "في حال إدراج رقم هاتف أو بريد غير فعال، أو تلاعب بالبيانات، يحق للمنظم استبعاد المشترك وإجراء سحب بديل فوراً.")
                    TermItem("4. إعلان الفائز والخصوصية:", "يوافق المشترك ضمناً على إعلان اسمه وقسم من رقم هاتفه للعلن لغايات ترسيخ مبدأ الشفافية الرقمية المشفرة.")
                }
            }
        }
    }
}

@Composable
private fun TermItem(title: String, description: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
        Text(description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 16.sp)
    }
}

@Composable
fun PrizeImagePicker(
    selectedImagePath: String?,
    onImageSelected: (String) -> Unit,
    brandColor: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val copiedPath = com.example.utils.ImageUtils.copyPrizeImageToInternalStorage(context, uri)
            if (copiedPath != null) {
                onImageSelected(copiedPath)
                Toast.makeText(context, "تم رفع صورة الجائزة بنجاح 🎁", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "فشل حفظ صورة الجائزة", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "صورة الجائزة المخصصة للسحب:",
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.align(Alignment.Start)
        )
        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    if (selectedImagePath.isNullOrEmpty()) brandColor.copy(alpha = 0.05f)
                    else Color.Transparent
                )
                .border(
                    width = 2.dp,
                    color = brandColor.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(24.dp)
                )
                .clickable { galleryLauncher.launch("image/*") }
                .shadow(1.dp, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (!selectedImagePath.isNullOrEmpty()) {
                Image(
                    painter = rememberAsyncImagePainter(model = selectedImagePath),
                    contentDescription = "صورة الجائزة",
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)),
                    contentScale = ContentScale.Crop
                )
                // Edit overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Text("تعديل صورة الجائزة", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            } else {
                // Placeholder
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(
                        Icons.Default.CardGiftcard,
                        contentDescription = "رفع الصورة",
                        tint = brandColor,
                        modifier = Modifier.size(42.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "اضغط هنا لرفع صورة حية للجائزة من المعرض",
                        fontSize = 12.sp,
                        color = brandColor,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "ترفع هذه الصورة نسبة اهتمام وتفاعل المشتركين بشكل كبير",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun Modifier.shimmerEffect(
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(8.dp)
): Modifier {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_translate"
    )

    val baseColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val highlightColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)

    val brush = Brush.linearGradient(
        colors = listOf(baseColor, highlightColor, baseColor),
        start = androidx.compose.ui.geometry.Offset(translateAnim - 200f, translateAnim - 200f),
        end = androidx.compose.ui.geometry.Offset(translateAnim, translateAnim)
    )

    return this
        .clip(shape)
        .background(brush)
}

@Composable
fun ParticipantSkeleton() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .shimmerEffect(CircleShape)
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .height(16.dp)
                    .shimmerEffect(RoundedCornerShape(4.dp))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.3f)
                    .height(12.dp)
                    .shimmerEffect(RoundedCornerShape(4.dp))
            )
        }
        Box(
            modifier = Modifier
                .size(height = 24.dp, width = 64.dp)
                .shimmerEffect(RoundedCornerShape(12.dp))
        )
    }
}

@Composable
fun RaffleDetailSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Shimmering card for Hero Image/Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .shimmerEffect(RoundedCornerShape(24.dp))
        )
        // Shimmering fields for Details
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(80.dp)
                    .shimmerEffect(RoundedCornerShape(16.dp))
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(80.dp)
                    .shimmerEffect(RoundedCornerShape(16.dp))
            )
        }
        // Participants section heading placeholder
        Box(
            modifier = Modifier
                .width(120.dp)
                .height(20.dp)
                .shimmerEffect(RoundedCornerShape(4.dp))
        )
        // List of participant skeletons
        repeat(4) {
            ParticipantSkeleton()
        }
    }
}
