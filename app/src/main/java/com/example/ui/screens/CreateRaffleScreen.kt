package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateRaffleScreen(
    viewModel: MiqraViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val primaryColorHex by viewModel.primaryColor.collectAsState()
    val brandColor = try {
        Color(android.graphics.Color.parseColor(primaryColorHex))
    } catch (e: Exception) {
        MaterialTheme.colorScheme.primary
    }

    var title by remember { mutableStateOf("") }
    var prizeName by remember { mutableStateOf("") }
    var prizeImagePath by remember { mutableStateOf<String?>(null) }
    var description by remember { mutableStateOf("") }
    var winnersCount by remember { mutableStateOf(1) }
    var maxParticipantsInput by remember { mutableStateOf("") }

    // Date Time states
    val calendar = remember { Calendar.getInstance() }
    var selectedTimestamp by remember { mutableStateOf(calendar.timeInMillis) }
    
    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    var dateTimeText by remember { mutableStateOf(sdf.format(calendar.time)) }

    // Rules
    var excludePreviousWinners by remember { mutableStateOf(true) }
    var preventDoubleWinning by remember { mutableStateOf(true) }
    var restrictByPhone by remember { mutableStateOf(false) }
    var restrictByEmail by remember { mutableStateOf(false) }

    fun showDatePicker() {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                calendar.set(Calendar.YEAR, year)
                calendar.set(Calendar.MONTH, month)
                calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                
                // Show Time Picker next
                TimePickerDialog(
                    context,
                    { _, hourOfDay, minute ->
                        calendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
                        calendar.set(Calendar.MINUTE, minute)
                        calendar.set(Calendar.SECOND, 0)
                        
                        selectedTimestamp = calendar.timeInMillis
                        dateTimeText = sdf.format(calendar.time)
                    },
                    calendar.get(Calendar.HOUR_OF_DAY),
                    calendar.get(Calendar.MINUTE),
                    false
                ).show()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("إنشاء سحب جديد", fontWeight = FontWeight.Bold) },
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

            // Title
            item {
                CreatePremiumTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "عنوان السحب (مثال: سحب العيد الكبرى)",
                    leadingIcon = Icons.Default.Title,
                    testTag = "raffle_title_input"
                )
            }

            // Prize Name
            item {
                CreatePremiumTextField(
                    value = prizeName,
                    onValueChange = { prizeName = it },
                    label = "اسم الجائزة (مثال: هاتف iPhone 15 Pro)",
                    leadingIcon = Icons.Default.CardGiftcard
                )
            }

            // Prize Image Picker
            item {
                PrizeImagePicker(
                    selectedImagePath = prizeImagePath,
                    onImageSelected = { prizeImagePath = it },
                    brandColor = brandColor
                )
            }

            // Description
            item {
                CreatePremiumTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = "الوصف وشروط الاشتراك العامة",
                    leadingIcon = Icons.Default.Description,
                    singleLine = false,
                    minLines = 3
                )
            }

            // Date and Time Glass Card
            item {
                CreateGlassCard(brandColor = brandColor) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("موعد السحب والقرعة علناً:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(dateTimeText, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyLarge)
                            Button(
                                onClick = { showDatePicker() },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = brandColor)
                            ) {
                                Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تغيير الموعد", color = Color.White)
                            }
                        }
                    }
                }
            }

            // Winners Count and Max Participants Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Winners Count Selection Box
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF1E293B).copy(alpha = 0.4f)
                                else Color(0xFFF1F5F9)
                            )
                            .padding(12.dp)
                    ) {
                        Column {
                            Text("عدد الفائزين المطلوب:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                IconButton(onClick = { if (winnersCount > 1) winnersCount-- }) {
                                    Icon(Icons.Default.RemoveCircleOutline, contentDescription = "تقليل")
                                }
                                Text("$winnersCount", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                IconButton(onClick = { winnersCount++ }) {
                                    Icon(Icons.Default.AddCircleOutline, contentDescription = "زيادة")
                                }
                            }
                        }
                    }

                    // Max Participants input field
                    CreatePremiumTextField(
                        value = maxParticipantsInput,
                        onValueChange = { maxParticipantsInput = it },
                        label = "الحد الأقصى للمشاركين (اختياري)",
                        leadingIcon = Icons.Default.Groups,
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1.1f)
                    )
                }
            }

            // Integrity Rules Glass Card
            item {
                CreateGlassCard(brandColor = brandColor) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("قواعد وضوابط النزاهة والفرز الذكي:", fontWeight = FontWeight.Bold, color = brandColor, style = MaterialTheme.typography.titleSmall)
                        
                        // Rule 1: Exclude previous
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("استبعاد الفائزين السابقين", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                Text("تجنب فوز عميل فاز مسبقاً لضمان تكافؤ الفرص", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = excludePreviousWinners, onCheckedChange = { excludePreviousWinners = it })
                        }
                        
                        Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

                        // Rule 2: Prevent double
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("منع تكرار الفوز للعميل", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                Text("منع فوز نفس الشخص بأكثر من مركز في هذا السحب", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = preventDoubleWinning, onCheckedChange = { preventDoubleWinning = it })
                        }
                        
                        Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

                        // Rule 3: restrict phone
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("تصفية مكررات أرقام الهواتف", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                Text("استبعاد التكرار المعتمد على رقم هاتف العميل", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = restrictByPhone, onCheckedChange = { restrictByPhone = it })
                        }
                        
                        Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

                        // Rule 4: restrict email
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("تصفية مكررات البريد الإلكتروني", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                Text("استبعاد التكرار المعتمد على البريد الإلكتروني للعميل", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = restrictByEmail, onCheckedChange = { restrictByEmail = it })
                        }
                    }
                }
            }

            // Confirmation button
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        if (title.trim().isEmpty() || prizeName.trim().isEmpty()) {
                            Toast.makeText(context, "الرجاء تعبئة حقل الاسم والجائزة", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        viewModel.createRaffle(
                            title = title.trim(),
                            prizeName = prizeName.trim(),
                            prizeImagePath = prizeImagePath,
                            drawDateTime = selectedTimestamp,
                            timeZoneId = TimeZone.getDefault().id,
                            winnersCount = winnersCount,
                            maxParticipants = maxParticipantsInput.toIntOrNull(),
                            description = description.trim(),
                            excludePrevious = excludePreviousWinners,
                            preventDouble = preventDoubleWinning,
                            restrictPhone = restrictByPhone,
                            restrictEmail = restrictByEmail,
                            onSuccess = {
                                Toast.makeText(context, "تمت جدولة القرعة بنجاح 🛡️", Toast.LENGTH_SHORT).show()
                                onNavigateBack()
                            }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("save_raffle_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = brandColor),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                ) {
                    Text("جدولة وتأكيد القرعة علناً 🛡️", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun CreateGlassCard(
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
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePremiumTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    minLines: Int = 1,
    testTag: String? = null,
    modifier: Modifier = Modifier
) {
    val appliedModifier = if (testTag != null) modifier.testTag(testTag) else modifier

    TextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = { Icon(leadingIcon, contentDescription = null) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = singleLine,
        minLines = minLines,
        shape = RoundedCornerShape(16.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF1E293B).copy(alpha = 0.5f) else Color(0xFFF1F5F9),
            unfocusedContainerColor = if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF1E293B).copy(alpha = 0.25f) else Color(0xFFF8FAFC),
            disabledContainerColor = if (androidx.compose.foundation.isSystemInDarkTheme()) Color(0xFF1E293B).copy(alpha = 0.1f) else Color(0xFFF1F5F9),
            focusedIndicatorColor = MaterialTheme.colorScheme.primary,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent
        ),
        modifier = appliedModifier.fillMaxWidth()
    )
}
