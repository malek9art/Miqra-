package com.example.ui.screens

import android.app.AlertDialog
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.features.MiqraViewModel
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.GoldAccent
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: MiqraViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val storeName by viewModel.storeName.collectAsState()
    val storeLogo by viewModel.storeLogo.collectAsState()
    val contactPhone by viewModel.contactPhone.collectAsState()
    val contactEmail by viewModel.contactEmail.collectAsState()
    val contactWebsite by viewModel.contactWebsite.collectAsState()
    val primaryColorHex by viewModel.primaryColor.collectAsState()
    val appTheme by viewModel.themeMode.collectAsState()
    val appPin by viewModel.appPin.collectAsState()
    val biometricsEnabled by viewModel.biometricsEnabled.collectAsState()

    var nameInput by remember { mutableStateOf(storeName) }
    var logoInput by remember { mutableStateOf(storeLogo) }
    var phoneInput by remember { mutableStateOf(contactPhone) }
    var emailInput by remember { mutableStateOf(contactEmail) }
    var websiteInput by remember { mutableStateOf(contactWebsite) }
    var colorInput by remember { mutableStateOf(primaryColorHex) }
    var themeInput by remember { mutableStateOf(appTheme) }

    LaunchedEffect(storeLogo) {
        logoInput = storeLogo
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        if (uri != null) {
            val copiedPath = com.example.utils.ImageUtils.copyImageToInternalStorage(context, uri)
            if (copiedPath != null) {
                logoInput = copiedPath
                Toast.makeText(context, "تم تحديث الشعار بنجاح 🎨", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "فشل حفظ صورة الشعار", Toast.LENGTH_SHORT).show()
            }
        }
    }

    var isPinDialogOpen by remember { mutableStateOf(false) }
    var newPinInput by remember { mutableStateOf("") }

    val brandColor = try {
        Color(android.graphics.Color.parseColor(colorInput))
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

    // JSON Backup pick launcher
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                try {
                    context.contentResolver.openInputStream(uri)?.use { inputStream ->
                        val reader = BufferedReader(InputStreamReader(inputStream))
                        val backupJson = reader.readText()
                        scope.launch {
                            val success = viewModel.restoreFromBackup(backupJson)
                            if (success) {
                                Toast.makeText(context, "تمت استعادة النسخة الاحتياطية بنجاح 🛡️", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "فشل فك تشفير أو فحص النسخة الاحتياطية", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                } catch (e: Exception) {
                    Toast.makeText(context, "خطأ أثناء قراءة ملف النسخ الاحتياطي", Toast.LENGTH_SHORT).show()
                }
            }
        }
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("إعدادات مِقْرَاع", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "رجوع")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Spacer(modifier = Modifier.height(8.dp)) }

            // Title: Store profile
            item {
                Text(
                    "ملف العلامة التجارية أو المتجر:",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = brandColor
                )
            }

            // Logo Picker Component
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                if (logoInput.isNotEmpty()) Color.Transparent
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
                        if (logoInput.isNotEmpty()) {
                            androidx.compose.foundation.Image(
                                painter = coil.compose.rememberAsyncImagePainter(model = logoInput),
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
                SettingsPremiumTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = "اسم المتجر أو المؤسسة",
                    leadingIcon = Icons.Default.Store
                )
            }

            // Contact Phone
            item {
                SettingsPremiumTextField(
                    value = phoneInput,
                    onValueChange = { phoneInput = it },
                    label = "رقم هاتف التواصل",
                    leadingIcon = Icons.Default.Phone,
                    keyboardType = KeyboardType.Phone
                )
            }

            // Contact Email
            item {
                SettingsPremiumTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    label = "البريد الإلكتروني للعملاء",
                    leadingIcon = Icons.Default.Email,
                    keyboardType = KeyboardType.Email
                )
            }

            // Contact Website
            item {
                SettingsPremiumTextField(
                    value = websiteInput,
                    onValueChange = { websiteInput = it },
                    label = "موقع الويب أو رابط التواصل",
                    leadingIcon = Icons.Default.Link
                )
            }

            // Theme selector
            item {
                Text("مظهر التطبيق المفضل:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    listOf("LIGHT" to "مضيء", "DARK" to "داكن", "SYSTEM" to "تلقائي").forEach { (mode, label) ->
                        val isSelected = themeInput == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isSelected) brandColor.copy(alpha = 0.12f)
                                    else if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF1E293B).copy(alpha = 0.3f)
                                    else Color(0xFFF1F5F9)
                                )
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) brandColor else Color.Transparent,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable { themeInput = mode }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) brandColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            // Identity Color Selector
            item {
                Text("لون الهوية والسمة المخصصة:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    presetColors.forEach { (hex, name) ->
                        val parsedColor = Color(android.graphics.Color.parseColor(hex))
                        val isSelected = colorInput == hex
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
                                .clickable { colorInput = hex }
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

            // Save Settings Profile Button
            item {
                Button(
                    onClick = {
                        if (nameInput.trim().isEmpty()) return@Button
                        viewModel.saveStoreProfile(
                            name = nameInput.trim(),
                            logo = logoInput,
                            phone = phoneInput.trim(),
                            email = emailInput.trim(),
                            website = websiteInput.trim(),
                            primaryHex = colorInput,
                            theme = themeInput
                        )
                        Toast.makeText(context, "تم حفظ إعدادات المتجر والمظهر بنجاح 💾", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = brandColor),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                ) {
                    Text("حفظ وتحديث ملف الهوية 💾", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }

            // Title: Security and Privacy
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "الحماية والقفل الآمن للبيانات 🛡️",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = brandColor
                )
            }

            // Security Card Panel
            item {
                SettingsGlassCard(brandColor = brandColor) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("تأمين التطبيق برمز PIN", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("تفعيل قفل الشاشة التلقائي لحماية سحوباتك محلياً", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = appPin.isNotEmpty(),
                                onCheckedChange = { isChecked ->
                                    if (isChecked) {
                                        isPinDialogOpen = true
                                    } else {
                                        viewModel.updateSecuritySettings(biometricsEnabled, "")
                                    }
                                }
                            )
                        }

                        if (appPin.isNotEmpty()) {
                            Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("تفعيل القفل الحيوي (البصمة)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("تسجيل دخول سريع وآمن باستخدام بصمة الهاتف", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = biometricsEnabled,
                                    onCheckedChange = { viewModel.updateSecuritySettings(it, appPin) }
                                )
                            }
                        }
                    }
                }
            }

            // Title: Data Backup
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "حساب المنظم والمزامنة 👤",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = brandColor
                )
            }

            item {
                SettingsGlassCard(brandColor = brandColor) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("الحساب النشط", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                val currentUserEmail = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.email ?: "حساب محلي / غير معروف"
                                Text(currentUserEmail, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(
                                onClick = {
                                    AlertDialog.Builder(context)
                                        .setTitle("تسجيل الخروج 👤")
                                        .setMessage("هل تريد تسجيل الخروج كمنظم؟ سيتم إخراجك للواجهة الآمنة وقفل لوحة التحكم.")
                                        .setPositiveButton("خروج") { _, _ ->
                                            viewModel.signOutOrganizer()
                                        }
                                        .setNegativeButton("إلغاء", null)
                                        .show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text("تسجيل الخروج", color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // Title: Data Backup
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "إدارة البيانات والنسخ الاحتياطي والأمان ⚙️",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = CrimsonAccent
                )
            }

            // Backup Controls
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Button(
                        onClick = {
                            scope.launch {
                                val jsonBackup = viewModel.createLocalBackup()
                                val shareIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_TEXT, jsonBackup)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "تصدير نسخة احتياطية مِقْرَاع"))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تصدير نسخة", color = Color.White)
                    }

                    Button(
                        onClick = { filePickerLauncher.launch(arrayOf("*/*")) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) {
                        Icon(Icons.Default.Upload, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("استيراد نسخة", color = Color.White)
                    }
                }
            }

            // Danger WIPE Button
            item {
                Button(
                    onClick = {
                        AlertDialog.Builder(context)
                            .setTitle("تنبيه أمني بالغ الخطورة ⚠️")
                            .setMessage("هل أنت متأكد تماماً من حذف كافة البيانات السجلية، والمشاركين، والسحوبات والقرعات محلياً وإعادتها لوضع المصنع نهائياً؟ لا يمكن التراجع عن هذا الإجراء.")
                            .setPositiveButton("حذف كامل لقاعدة البيانات 🗑️") { _, _ ->
                                viewModel.wipeAllLocalData()
                                Toast.makeText(context, "تم تطهير وتصفير قاعدة البيانات محلياً بنجاح", Toast.LENGTH_SHORT).show()
                            }
                            .setNegativeButton("إلغاء", null)
                            .show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("nuke_data_btn")
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("مسح كامل وتصفير قاعدة البيانات محلياً", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                Spacer(modifier = Modifier.height(48.dp))
            }
        }

        // Dialog: Create PIN PIN Lock
        if (isPinDialogOpen) {
            AlertDialog(
                onDismissRequest = { isPinDialogOpen = false },
                shape = RoundedCornerShape(16.dp),
                title = { Text("تأمين التطبيق برمز PIN") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("يرجى إدخال رمز قفل مكون من 4 أرقام:")
                        OutlinedTextField(
                            value = newPinInput,
                            onValueChange = { if (it.length <= 4 && it.all { char -> char.isDigit() }) newPinInput = it },
                            label = { Text("رمز PIN القفل") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(16.dp),
                            singleLine = true
                        )
                    }
                },
                confirmButton = {
                    Button(
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = brandColor),
                        onClick = {
                            if (newPinInput.length != 4) {
                                Toast.makeText(context, "يجب أن يتكون الرمز من 4 أرقام تماماً", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            viewModel.updateSecuritySettings(biometricsEnabled, newPinInput)
                            newPinInput = ""
                            isPinDialogOpen = false
                        }
                    ) {
                        Text("تعيين وتفعيل", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { isPinDialogOpen = false }) {
                        Text("إلغاء", color = brandColor)
                    }
                }
            )
        }
    }
}

@Composable
fun SettingsGlassCard(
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsPremiumTextField(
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
