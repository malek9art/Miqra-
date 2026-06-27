package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.features.MiqraViewModel
import com.example.ui.theme.GoldAccent
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    viewModel: MiqraViewModel,
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showSetupForm by remember { mutableStateOf(false) }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var backupJsonInput by remember { mutableStateOf("") }

    // Setup input states
    var storeName by remember { mutableStateOf("") }
    var logoPath by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf("") }
    var contactEmail by remember { mutableStateOf("") }
    var contactWebsite by remember { mutableStateOf("") }
    var selectedTheme by remember { mutableStateOf("SYSTEM") }
    var selectedColorHex by remember { mutableStateOf("#4C1D95") }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        if (uri != null) {
            val copiedPath = com.example.utils.ImageUtils.copyImageToInternalStorage(context, uri)
            if (copiedPath != null) {
                logoPath = copiedPath
                Toast.makeText(context, "تم رفع الشعار بنجاح 🎨", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "فشل حفظ صورة الشعار", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val brandColor = try {
        Color(android.graphics.Color.parseColor(selectedColorHex))
    } catch (e: Exception) {
        MaterialTheme.colorScheme.primary
    }

    val presetColors = listOf(
        "#4C1D95" to "البنفسجي الفاخر",
        "#0D9488" to "التركوازي الحديث",
        "#1D4ED8" to "الأزرق الاحترافي",
        "#059669" to "الأخضر الموثوق",
        "#B45309" to "الذهبي الملكي"
    )

    // Animations for elements in Splash
    var logoVisible by remember { mutableStateOf(false) }
    var textVisible by remember { mutableStateOf(false) }
    var buttonsVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        logoVisible = true
        kotlinx.coroutines.delay(300)
        textVisible = true
        kotlinx.coroutines.delay(300)
        buttonsVisible = true
    }

    // Dynamic gradient background combining deep slate & dark velvet purple or customized theme
    val backgroundBrush = if (androidx.compose.foundation.isSystemInDarkTheme()) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0B0F19), // Extra deep slate
                Color(0xFF1E1B4B), // Very dark Indigo
                Color(0xFF0F172A)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFF8FAFC), // Slate 50
                Color(0xFFEEF2F6), // Cool light grey
                Color(0xFFE2E8F0)
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
    ) {
        if (!showSetupForm) {
            // ==================== SPLASH SCREEN (واجهة البداية) ====================
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top area (spacer)
                Spacer(modifier = Modifier.height(16.dp))

                // Center area: Logo + Title + Description
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.weight(1f)
                ) {
                    AnimatedVisibility(
                        visible = logoVisible,
                        enter = scaleIn(animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn()
                    ) {
                        ElegantOnboardingLogo(brandColor = brandColor)
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    AnimatedVisibility(
                        visible = textVisible,
                        enter = slideInVertically { it / 2 } + fadeIn()
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "مِقْرَاع",
                                fontSize = 48.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (androidx.compose.foundation.isSystemInDarkTheme()) Color.White else Color(0xFF0F172A),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "المنصة الاحترافية لتنظيم سحوبات علنية نزيهة ومشفرة بالكامل",
                                fontSize = 16.sp,
                                color = if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF94A3B8) else Color(0xFF475569),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp),
                                lineHeight = 24.sp
                            )
                        }
                    }
                }

                // Bottom area: Buttons & Developer signature
                AnimatedVisibility(
                    visible = buttonsVisible,
                    enter = slideInVertically { it / 2 } + fadeIn()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Create account Button
                        Button(
                            onClick = { showSetupForm = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("btn_create_account"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = brandColor),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                        ) {
                            Text(
                                "إنشاء حساب",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Restore / Sign in Link
                        Text(
                            "لديك حساب بالفعل؟ تسجيل الدخول",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = brandColor,
                            modifier = Modifier
                                .clickable { showRestoreDialog = true }
                                .padding(8.dp)
                        )

                        Spacer(modifier = Modifier.height(32.dp))

                        // Developer Signature
                        Text(
                            "Developed by",
                            fontSize = 11.sp,
                            color = if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF64748B) else Color(0xFF94A3B8)
                        )
                        Text(
                            "Malek Art",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldAccent
                        )
                    }
                }
            }
        } else {
            // ==================== SETUP FORM (واجهة إدخال البيانات) ====================
            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
                    TopAppBar(
                        title = { Text("تأسيس ملف مِقْرَاع", fontWeight = FontWeight.Bold) },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                        navigationIcon = {
                            IconButton(onClick = { showSetupForm = false }) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "رجوع")
                            }
                        }
                    )
                }
            ) { innerPadding ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        // Glassmorphic intro card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF1E293B).copy(alpha = 0.55f)
                                    else Color.White.copy(alpha = 0.75f)
                                )
                                .border(
                                    1.dp,
                                    if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF334155).copy(alpha = 0.35f)
                                    else Color(0xFFE2E8F0).copy(alpha = 0.55f),
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(16.dp)
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Casino, contentDescription = null, tint = GoldAccent)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "مرحباً بك في مِقْرَاع 🏆",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = brandColor
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "يرجى إدخال معلومات علامتك التجارية أو متجرك لتضمينها ببطاقات الفوز، تقارير النتائج الشفافة وقاعدة البيانات الموثقة.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    lineHeight = 22.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }

                    // Logo Picker Component
                    item {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            Text(
                                "شعار المتجر أو الهوية البصرية:",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.align(Alignment.Start)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            Box(
                                modifier = Modifier
                                    .size(100.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(
                                        if (logoPath.isNotEmpty()) Color.Transparent
                                        else brandColor.copy(alpha = 0.08f)
                                    )
                                    .border(
                                        width = 2.dp,
                                        color = brandColor.copy(alpha = 0.35f),
                                        shape = RoundedCornerShape(24.dp)
                                    )
                                    .clickable { galleryLauncher.launch("image/*") }
                                    .shadow(1.dp, RoundedCornerShape(24.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (logoPath.isNotEmpty()) {
                                    androidx.compose.foundation.Image(
                                        painter = coil.compose.rememberAsyncImagePainter(model = logoPath),
                                        contentDescription = "شعار المتجر",
                                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.35f))
                                            .clip(RoundedCornerShape(24.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = "تعديل الشعار",
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                } else {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Image,
                                            contentDescription = "رفع الشعار",
                                            tint = brandColor,
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            "رفع شعار",
                                            fontSize = 11.sp,
                                            color = brandColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Store Name
                    item {
                        PremiumFilledTextField(
                            value = storeName,
                            onValueChange = { storeName = it },
                            label = "اسم المتجر أو المؤسسة",
                            leadingIcon = Icons.Default.Store,
                            testTag = "store_name_input"
                        )
                    }

                    // Contact Phone
                    item {
                        PremiumFilledTextField(
                            value = contactPhone,
                            onValueChange = { contactPhone = it },
                            label = "رقم هاتف التواصل",
                            leadingIcon = Icons.Default.Phone,
                            keyboardType = KeyboardType.Phone
                        )
                    }

                    // Contact Email
                    item {
                        PremiumFilledTextField(
                            value = contactEmail,
                            onValueChange = { contactEmail = it },
                            label = "البريد الإلكتروني",
                            leadingIcon = Icons.Default.Email,
                            keyboardType = KeyboardType.Email
                        )
                    }

                    // Contact Website
                    item {
                        PremiumFilledTextField(
                            value = contactWebsite,
                            onValueChange = { contactWebsite = it },
                            label = "موقع الويب أو حساب التواصل",
                            leadingIcon = Icons.Default.Link
                        )
                    }

                    // Color selection
                    item {
                        Text(
                            "اختر لون الهوية الأساسي المفضل:",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            presetColors.forEach { (hex, name) ->
                                val parsedColor = Color(android.graphics.Color.parseColor(hex))
                                val isSelected = selectedColorHex == hex
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(parsedColor)
                                        .border(
                                            width = if (isSelected) 3.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { selectedColorHex = hex }
                                        .shadow(if (isSelected) 4.dp else 1.dp, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White)
                                    }
                                }
                            }
                        }
                    }

                    // Theme selector
                    item {
                        Text(
                            "مظهر التطبيق المفضل:",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            listOf("LIGHT" to "وضع مضيء", "DARK" to "وضع داكن", "SYSTEM" to "تلقائي").forEach { (mode, label) ->
                                val isSelected = selectedTheme == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (isSelected) brandColor.copy(alpha = 0.15f)
                                            else if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF1E293B).copy(alpha = 0.3f)
                                            else Color.White.copy(alpha = 0.5f)
                                        )
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) brandColor else Color.Transparent,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .clickable { selectedTheme = mode }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        label,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) brandColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }

                    // Submit button
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                if (storeName.trim().isEmpty()) {
                                    return@Button
                                }
                                viewModel.saveStoreProfile(
                                    name = storeName.trim(),
                                    logo = logoPath,
                                    phone = contactPhone.trim(),
                                    email = contactEmail.trim(),
                                    website = contactWebsite.trim(),
                                    primaryHex = selectedColorHex,
                                    theme = selectedTheme
                                )
                                onComplete()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("submit_setup_button"),
                            enabled = storeName.trim().isNotEmpty(),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = brandColor)
                        ) {
                            Text("تأكيد وحفظ البيانات 💾", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                        }
                    }
                }
            }
        }
    }

    // Restore Backup Dialog
    if (showRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            shape = RoundedCornerShape(16.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.SettingsBackupRestore, contentDescription = null, tint = brandColor)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("تسجيل الدخول / استعادة البيانات")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "لأن مِقْرَاع تطبيق مستقل تماماً (Offline-First)، يمكنك تسجيل الدخول ببساطة عن طريق لصق رمز النسخة الاحتياطية المشفرة الخاصة بك أدناه لتستعيد كامل السحوبات والمشاركين فوراً:",
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 20.sp
                    )
                    OutlinedTextField(
                        value = backupJsonInput,
                        onValueChange = { backupJsonInput = it },
                        label = { Text("رمز النسخة الاحتياطية (JSON)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = brandColor),
                    onClick = {
                        if (backupJsonInput.trim().isEmpty()) {
                            Toast.makeText(context, "الرجاء إدخال الرمز المنسوخ أولاً", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        scope.launch {
                            val success = viewModel.restoreFromBackup(backupJsonInput.trim())
                            if (success) {
                                Toast.makeText(context, "تمت استعادة حسابك بنجاح 🛡️", Toast.LENGTH_SHORT).show()
                                showRestoreDialog = false
                                onComplete()
                            } else {
                                Toast.makeText(context, "رمز النسخة الاحتياطية غير صالح أو تالف", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                ) {
                    Text("استعادة الآن", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreDialog = false }) {
                    Text("إلغاء", color = brandColor)
                }
            }
        )
    }
}

/**
 * Premium elegant logo with glowing background and rotation animation
 */
@Composable
fun ElegantOnboardingLogo(brandColor: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "logo_glow")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(
        modifier = Modifier
            .size(160.dp)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(brandColor.copy(alpha = 0.35f * pulseScale), Color.Transparent),
                        center = center,
                        radius = size.width * 0.75f
                    )
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Double rotating thin circles
        Box(
            modifier = Modifier
                .size(130.dp)
                .border(
                    width = 2.dp,
                    brush = Brush.sweepGradient(
                        colors = listOf(brandColor, GoldAccent, brandColor)
                    ),
                    shape = CircleShape
                )
        )
        Box(
            modifier = Modifier
                .size(105.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.15f),
                            Color.White.copy(alpha = 0.02f)
                        )
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                contentDescription = "Logo",
                modifier = Modifier.size(80.dp)
            )
        }
    }
}

/**
 * Modern premium filled text field with rounded corners (16dp) and subtle outline border only on focus
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PremiumFilledTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    keyboardType: KeyboardType = KeyboardType.Text,
    testTag: String? = null
) {
    val modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier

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
        modifier = modifier.fillMaxWidth()
    )
}
