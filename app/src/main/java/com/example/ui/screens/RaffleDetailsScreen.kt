package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entities.ParticipantEntity
import com.example.features.MiqraViewModel
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldAccent
import com.example.utils.ExportUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RaffleDetailsScreen(
    viewModel: MiqraViewModel,
    raffleId: Long,
    onNavigateToDraw: (Long) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val storeName by viewModel.storeName.collectAsState()
    val raffles by viewModel.raffles.collectAsState()
    val primaryColorHex by viewModel.primaryColor.collectAsState()

    val brandColor = try {
        Color(android.graphics.Color.parseColor(primaryColorHex))
    } catch (e: Exception) {
        MaterialTheme.colorScheme.primary
    }

    val raffle = raffles.find { it.id == raffleId }
    val participants by viewModel.currentRaffleParticipants.collectAsState()
    val winners by viewModel.currentRaffleWinners.collectAsState()
    val isDetailsLoading by viewModel.isDetailsLoading.collectAsState()

    // Dialog controllers
    var isAddManualOpen by remember { mutableStateOf(false) }
    var isPasteOpen by remember { mutableStateOf(false) }

    var manualName by remember { mutableStateOf("") }
    var manualPhone by remember { mutableStateOf("") }
    var manualEmail by remember { mutableStateOf("") }
    var pasteText by remember { mutableStateOf("") }

    // Public Landing Page Simulator states
    var landingName by remember { mutableStateOf("") }
    var landingPhone by remember { mutableStateOf("") }
    var landingEmail by remember { mutableStateOf("") }
    var landingAgree by remember { mutableStateOf(false) }
    var isLandingSimulatorOpen by remember { mutableStateOf(false) }

    var countdownText by remember { mutableStateOf("") }

    LaunchedEffect(raffleId) {
        viewModel.loadRaffleDetails(raffleId)
    }

    LaunchedEffect(raffle) {
        if (raffle != null && raffle.status == "SCHEDULED") {
            while (true) {
                val diff = raffle.drawDateTime - System.currentTimeMillis()
                if (diff <= 0) {
                    countdownText = "حان موعد السحب الفعلي! ⏱️"
                } else {
                    val days = diff / (1000 * 60 * 60 * 24)
                    val hours = (diff / (1000 * 60 * 60)) % 24
                    val mins = (diff / (1000 * 60)) % 60
                    val secs = (diff / 1000) % 60
                    countdownText = "متبقي: $days يوم، $hours ساعة، $mins دقيقة، $secs ثانية"
                }
                delay(1000)
            }
        }
    }

    // CSV File Importer callback
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                try {
                    context.contentResolver.openInputStream(uri)?.use { inputStream ->
                        val reader = BufferedReader(InputStreamReader(inputStream))
                        val csvContent = reader.readText()
                        viewModel.importParticipantsFromText(raffleId, csvContent, ",")
                        Toast.makeText(context, "تم استيراد قائمة المشاركين بنجاح", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(context, "فشل قراءة ملف CSV", Toast.LENGTH_SHORT).show()
                }
            }
        }
    )

    if (raffle == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("لم يتم العثور على السحب المطلوب")
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(raffle.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val shareIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, ExportUtils.generateShareSummaryText(raffle, winners, storeName))
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "مشاركة نتائج القرعة"))
                        }
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "مشاركة")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { innerPadding ->
        if (isDetailsLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 24.dp)
            ) {
                RaffleDetailSkeleton()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            item { Spacer(modifier = Modifier.height(8.dp)) }

            // ==================== 1. PREMIUM PRIZE HERO BANNER ====================
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .shadow(4.dp, RoundedCornerShape(24.dp)),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (!raffle.prizeImagePath.isNullOrEmpty()) {
                            androidx.compose.foundation.Image(
                                painter = coil.compose.rememberAsyncImagePainter(model = raffle.prizeImagePath),
                                contentDescription = "صورة الجائزة",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                            )
                            // Elegant Dark Overlay
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        androidx.compose.ui.graphics.Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Black.copy(alpha = 0.2f),
                                                Color.Black.copy(alpha = 0.75f)
                                            )
                                        )
                                    )
                            )
                        } else {
                            // Falling back to custom premium color gradient matching theme
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        androidx.compose.ui.graphics.Brush.verticalGradient(
                                            colors = listOf(
                                                brandColor.copy(alpha = 0.65f),
                                                brandColor.copy(alpha = 0.95f)
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        Icons.Default.CardGiftcard,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.8f),
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "مسابقة السحب الموثق",
                                        color = Color.White.copy(alpha = 0.7f),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Banner Info Text & status badge overlay
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.Black.copy(alpha = 0.5f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        "ID: #${raffle.id}",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                val isCompleted = raffle.status == "COMPLETED"
                                val statusLabel = if (isCompleted) "مكتمل وموثق 🎉" else "بانتظار السحب ⏳"
                                val badgeColor = if (isCompleted) EmeraldAccent else GoldAccent

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(badgeColor)
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        statusLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.Black
                                    )
                                }
                            }

                            Column {
                                Text(
                                    raffle.title,
                                    color = Color.White,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "الجائزة المرصودة: ${raffle.prizeName}",
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // ==================== DESCRIPTION BLOCK ====================
            if (raffle.description.isNotEmpty()) {
                item {
                    DetailsGlassCard(brandColor = brandColor) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = brandColor, modifier = Modifier.size(16.dp))
                                Text("تفاصيل المسابقة وشروط المنظم:", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Text(
                                raffle.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
            }

            // ==================== 2. PREMIUM LIVE COUNTDOWN VIEW ====================
            if (raffle.status == "SCHEDULED") {
                item {
                    PremiumCountdownView(
                        targetTimestamp = raffle.drawDateTime,
                        brandColor = brandColor
                    )
                }
            }

            // ==================== 3. PUBLIC LANDING & REGISTRATION SIMULATOR ====================
            if (raffle.status == "SCHEDULED") {
                item {
                    val mockLandingUrl = "https://aistudio-miqradraw.github.io/index.html?contestId=${raffle.id}"
                    
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF1E293B).copy(alpha = 0.45f)
                            else Color(0xFFF8FAFC)
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isLandingSimulatorOpen) brandColor.copy(alpha = 0.4f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Section Header with mock link copy
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.Language, contentDescription = null, tint = brandColor, modifier = Modifier.size(20.dp))
                                    Text(
                                        "رابط صفحة الهبوط والتسجيل العام 🌐",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                                
                                Button(
                                    onClick = { isLandingSimulatorOpen = !isLandingSimulatorOpen },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isLandingSimulatorOpen) brandColor else brandColor.copy(alpha = 0.12f),
                                        contentColor = if (isLandingSimulatorOpen) Color.White else brandColor
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text(
                                        if (isLandingSimulatorOpen) "إغلاق المعاينة" else "المحاكي 📱",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Quick Link Card
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF0F172A).copy(alpha = 0.5f)
                                        else Color(0xFFF1F5F9)
                                    )
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    mockLandingUrl,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = brandColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                IconButton(
                                    onClick = {
                                        clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(mockLandingUrl))
                                        Toast.makeText(context, "تم نسخ رابط التسجيل العام لمشاركته مع عملائك 🔗", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Default.ContentCopy,
                                        contentDescription = "نسخ",
                                        tint = brandColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            // Simulator content
                            if (isLandingSimulatorOpen) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
                                Spacer(modifier = Modifier.height(4.dp))

                                // Simulator Box framing a realistic customer landing view
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF0F172A)
                                            else Color.White
                                        )
                                        .border(2.dp, brandColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                        .padding(14.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        // Header brand inside simulator
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clip(CircleShape)
                                                        .background(brandColor),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Default.Casino, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                                }
                                                Text(
                                                    storeName.ifEmpty { "المتجر المنظم" },
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(EmeraldAccent.copy(alpha = 0.12f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text("اتصال آمن 🔒", fontSize = 8.sp, color = EmeraldAccent, fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.05f))

                                        Text(
                                            "بوابة تسجيل المشتركين الرسمية 🎫",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 15.sp,
                                            color = brandColor,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )

                                        Text(
                                            "أهلاً بك! يرجى إدخال معلوماتك الشخصية الصحيحة أدناه للانضمام إلى سحب القرعة الرقمي الموثق والنزيه على الجائزة: (${raffle.prizeName}).",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            lineHeight = 16.sp,
                                            textAlign = TextAlign.Center
                                        )

                                        // Subscriber Inputs inside simulator
                                        DetailsPremiumTextField(
                                            value = landingName,
                                            onValueChange = { landingName = it },
                                            label = "الاسم الكامل (مطلوب)",
                                            leadingIcon = Icons.Default.Person
                                        )

                                        DetailsPremiumTextField(
                                            value = landingPhone,
                                            onValueChange = { landingPhone = it },
                                            label = "رقم الجوال (مثال: 05xxxxxxx)",
                                            leadingIcon = Icons.Default.Phone,
                                            keyboardType = KeyboardType.Phone
                                        )

                                        DetailsPremiumTextField(
                                            value = landingEmail,
                                            onValueChange = { landingEmail = it },
                                            label = "البريد الإلكتروني (اختياري)",
                                            leadingIcon = Icons.Default.Email,
                                            keyboardType = KeyboardType.Email
                                        )

                                        // MANDATORY Agreement Checkbox
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (landingAgree) EmeraldAccent.copy(alpha = 0.05f)
                                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                                )
                                                .clickable { landingAgree = !landingAgree }
                                                .padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Checkbox(
                                                checked = landingAgree,
                                                onCheckedChange = { landingAgree = it },
                                                colors = CheckboxDefaults.colors(checkedColor = EmeraldAccent)
                                            )
                                            Text(
                                                "أؤكد صحة بياناتي وأوافق على شروط المسابقة وإعلان اسمي في قائمة المشاركين بالشفافية والنزاهة الرقمية ⚖️",
                                                fontSize = 9.sp,
                                                lineHeight = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }

                                        // Subscriber Confirm Button (Disabled unless landingAgree is active)
                                        Button(
                                            onClick = {
                                                if (landingName.trim().isEmpty()) {
                                                    Toast.makeText(context, "يرجى كتابة الاسم بالكامل", Toast.LENGTH_SHORT).show()
                                                    return@Button
                                                }
                                                // Save participant into DB functionally!
                                                viewModel.addSingleParticipant(
                                                    raffleId = raffleId,
                                                    name = landingName.trim(),
                                                    phone = landingPhone.trim(),
                                                    email = landingEmail.trim()
                                                )
                                                Toast.makeText(context, "تم تسجيل اشتراكك بنجاح في السحب! 🎉", Toast.LENGTH_SHORT).show()
                                                // Clear states
                                                landingName = ""
                                                landingPhone = ""
                                                landingEmail = ""
                                                landingAgree = false
                                            },
                                            enabled = landingAgree,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = EmeraldAccent,
                                                disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = Color.White)
                                                Text("تأكيد تسجيل اشتراكي في القرعة 🎫", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ==================== 4. PREMIUM TERMS ACCORDION ====================
            item {
                RaffleTermsAccordion(raffle = raffle, brandColor = brandColor)
            }

            // ==================== 5. ACTIONS SECTION (START DRAW) ====================
            if (raffle.status == "SCHEDULED") {
                item {
                    val hasEnoughParticipants = participants.count { !it.isDisqualified } >= raffle.winnersCount
                    Button(
                        onClick = {
                            if (participants.isEmpty()) {
                                Toast.makeText(context, "لا يمكن السحب بدون وجود مشتركين!", Toast.LENGTH_SHORT).show()
                            } else {
                                onNavigateToDraw(raffleId)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = brandColor),
                        shape = RoundedCornerShape(16.dp),
                        enabled = hasEnoughParticipants,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .shadow(4.dp, RoundedCornerShape(16.dp))
                            .testTag("start_draw_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                            Text(
                                "بدء عملية السحب التفاعلية 🏆",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // ==================== 6. VERIFICATION PROOF (COMPLETED DRAWINGS) ====================
            if (raffle.status == "COMPLETED") {
                item {
                    DetailsGlassCard(brandColor = EmeraldAccent) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Verified, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(18.dp))
                                Text(
                                    "إثبات النزاهة الرياضي الرقمي (Cryptographic Proof)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("مفتاح السحب العشوائي (Seed Value):", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        raffle.seedHash,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                            .padding(8.dp)
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("توقيع السلسلة المشفرة (Verification Hash):", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        raffle.verificationHash,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        color = EmeraldAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(EmeraldAccent.copy(alpha = 0.05f))
                                            .padding(8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ==================== 7. WINNERS GRID SHOWCASE (COMPLETED) ====================
            if (raffle.status == "COMPLETED") {
                item {
                    Text(
                        "الفائزون المعتمدون بالقرعة 🏆",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (winners.isEmpty()) {
                    item {
                        Text(
                            "بانتظار إجراء السحب لتتويج الفائزين.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(winners) { winner ->
                        WinnerCelebrationCard(
                            winner = winner,
                            raffle = raffle,
                            storeName = storeName,
                            brandColor = brandColor
                        )
                    }
                }
            }

            // ==================== 8. PARTICIPANTS MANAGEMENT SECTION ====================
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (raffle.status == "COMPLETED") "قائمة جميع المشاركين المسجلين" else "المشاركون المسجلون في السحب",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(brandColor.copy(alpha = 0.12f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "${participants.size} مشترك",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = brandColor
                        )
                    }
                }
            }

            // Inline management actions (Manual add / import csv)
            if (raffle.status == "SCHEDULED") {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Manual Add
                        Button(
                            onClick = { isAddManualOpen = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("add_participant_manual_btn")
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إضافة يدوي", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                        }

                        // Paste List
                        Button(
                            onClick = { isPasteOpen = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("add_participant_paste_btn")
                        ) {
                            Icon(Icons.Default.ContentPaste, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("لصق قائمة", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                        }

                        // Import CSV
                        Button(
                            onClick = { filePickerLauncher.launch(arrayOf("text/*", "application/octet-stream")) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("add_participant_csv_btn")
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("استيراد CSV", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Participants List Render
            if (participants.isEmpty()) {
                item {
                    DetailsGlassCard(brandColor = brandColor) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.Group,
                                contentDescription = null,
                                modifier = Modifier.size(36.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "لا يوجد مشتركين مسجلين بعد.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "شارك رابط صفحة الهبوط أو أضف المشتركين لبدء القرعة.",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            } else {
                items(participants) { participant ->
                    ParticipantDetailsRow(
                        participant = participant,
                        isCompletedRaffle = raffle.status == "COMPLETED",
                        onDisqualify = { viewModel.disqualifyParticipant(participant) },
                        brandColor = brandColor
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(80.dp)) }
        }
        }

    // Dialogs & helper composables

        // Dialog: Add Manual Participant
        if (isAddManualOpen) {
            AlertDialog(
                onDismissRequest = { isAddManualOpen = false },
                shape = RoundedCornerShape(16.dp),
                title = { Text("إضافة مشارك يدوياً") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DetailsPremiumTextField(
                            value = manualName,
                            onValueChange = { manualName = it },
                            label = "الاسم الكامل",
                            leadingIcon = Icons.Default.Person
                        )
                        DetailsPremiumTextField(
                            value = manualPhone,
                            onValueChange = { manualPhone = it },
                            label = "رقم الهاتف (اختياري)",
                            leadingIcon = Icons.Default.Phone,
                            keyboardType = KeyboardType.Phone
                        )
                        DetailsPremiumTextField(
                            value = manualEmail,
                            onValueChange = { manualEmail = it },
                            label = "البريد الإلكتروني (اختياري)",
                            leadingIcon = Icons.Default.Email,
                            keyboardType = KeyboardType.Email
                        )
                    }
                },
                confirmButton = {
                    Button(
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = brandColor),
                        onClick = {
                            if (manualName.trim().isEmpty()) {
                                Toast.makeText(context, "الرجاء كتابة الاسم على الأقل", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            viewModel.addSingleParticipant(raffleId, manualName.trim(), manualPhone.trim(), manualEmail.trim())
                            manualName = ""
                            manualPhone = ""
                            manualEmail = ""
                            isAddManualOpen = false
                        }
                    ) {
                        Text("إضافة", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { isAddManualOpen = false }) {
                        Text("إلغاء", color = brandColor)
                    }
                }
            )
        }

        // Dialog: Paste List
        if (isPasteOpen) {
            AlertDialog(
                onDismissRequest = { isPasteOpen = false },
                shape = RoundedCornerShape(16.dp),
                title = { Text("لصق قائمة أسماء") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "الصيغة لكل سطر: الاسم, الهاتف, البريد الإلكتروني\nأو ببساطة الصق الأسماء سطر بعد سطر.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 18.sp
                        )
                        OutlinedTextField(
                            value = pasteText,
                            onValueChange = { pasteText = it },
                            placeholder = { Text("الصق قائمتك هنا...") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            shape = RoundedCornerShape(16.dp),
                            maxLines = 15
                        )
                    }
                },
                confirmButton = {
                    Button(
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = brandColor),
                        onClick = {
                            if (pasteText.trim().isEmpty()) {
                                return@Button
                            }
                            viewModel.importParticipantsFromText(raffleId, pasteText.trim())
                            pasteText = ""
                            isPasteOpen = false
                        }
                    ) {
                        Text("استيراد وتأكيد 💾", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { isPasteOpen = false }) {
                        Text("إلغاء", color = brandColor)
                    }
                }
            )
        }
    }
}

@Composable
fun DetailsGlassCard(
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
            .shadow(1.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerBg),
        border = BorderStroke(1.dp, outlineBorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
fun ParticipantDetailsRow(
    participant: ParticipantEntity,
    isCompletedRaffle: Boolean,
    onDisqualify: () -> Unit,
    brandColor: Color
) {
    val containerBg = if (participant.isWinner) {
        GoldAccent.copy(alpha = 0.12f)
    } else if (participant.isDisqualified) {
        CrimsonAccent.copy(alpha = 0.06f)
    } else {
        if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF1E293B).copy(alpha = 0.3f)
        else Color(0xFFF1F5F9).copy(alpha = 0.5f)
    }

    val outlineBorderColor = if (participant.isWinner) {
        GoldAccent.copy(alpha = 0.35f)
    } else if (participant.isDisqualified) {
        CrimsonAccent.copy(alpha = 0.2f)
    } else {
        Color.Transparent
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerBg),
        border = BorderStroke(1.dp, outlineBorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (participant.isWinner) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(20.dp), tint = GoldAccent)
                    }
                    Text(
                        participant.name,
                        fontWeight = if (participant.isWinner) FontWeight.Bold else FontWeight.SemiBold,
                        style = if (participant.isWinner) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                        textDecoration = if (participant.isDisqualified) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
                        color = if (participant.isDisqualified) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurface
                    )
                }
                
                if (participant.phone.isNotEmpty() || participant.email.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (participant.phone.isNotEmpty()) {
                            Text("📱 ${participant.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (participant.email.isNotEmpty()) {
                            Text("✉️ ${participant.email}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                if (participant.isWinner) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "توقيع الفوز الفريد: ${participant.winningSeedHash?.take(16).orEmpty()}...",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = GoldAccent
                    )
                }
            }

            if (!isCompletedRaffle) {
                IconButton(onClick = onDisqualify) {
                    if (participant.isDisqualified) {
                        Icon(Icons.Default.SettingsBackupRestore, contentDescription = "تفعيل", tint = EmeraldAccent, modifier = Modifier.size(22.dp))
                    } else {
                        Icon(Icons.Default.Block, contentDescription = "استبعاد", tint = CrimsonAccent, modifier = Modifier.size(22.dp))
                    }
                }
            } else if (participant.isWinner) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(GoldAccent)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        "المركز ${participant.winnerRank}",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Black
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsPremiumTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = { Icon(leadingIcon, contentDescription = null) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF1E293B).copy(alpha = 0.5f) else Color(0xFFF1F5F9),
            unfocusedContainerColor = if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF1E293B).copy(alpha = 0.25f) else Color(0xFFF8FAFC),
            disabledContainerColor = if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF1E293B).copy(alpha = 0.1f) else Color(0xFFF1F5F9),
            focusedIndicatorColor = MaterialTheme.colorScheme.primary,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent
        ),
        modifier = Modifier.fillMaxWidth()
    )
}
