package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TaskItem
import com.example.ui.theme.*
import com.example.viewmodel.ApiConfig
import com.example.viewmodel.RatiblyViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RatiblyAppScreen(
    viewModel: RatiblyViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()

    // Dynamic brand colors shadowing to make the whole layout adapt to the user's custom accent choice
    val EditorialPurple = MaterialTheme.colorScheme.primary
    val EditorialPurpleLight = MaterialTheme.colorScheme.primaryContainer
    val EditorialPurpleContainer = MaterialTheme.colorScheme.primaryContainer
    val EditorialTextLight = MaterialTheme.colorScheme.onBackground
    val EditorialBgLight = MaterialTheme.colorScheme.background
    val EditorialBackgroundAlt = MaterialTheme.colorScheme.surface

    var isApiPanelExpanded by remember { mutableStateOf(false) }
    var isLogPanelExpanded by remember { mutableStateOf(false) }
    var showAddTaskDialog by remember { mutableStateOf(false) }

    // API Config Inputs
    var inputBaseUrl by remember(state.config.baseUrl) { mutableStateOf(state.config.baseUrl) }
    var inputToken by remember(state.config.apiToken) { mutableStateOf(state.config.apiToken) }
    var inputFetchEndpoint by remember(state.config.fetchTasksEndpoint) { mutableStateOf(state.config.fetchTasksEndpoint) }
    var inputCreateEndpoint by remember(state.config.createTaskEndpoint) { mutableStateOf(state.config.createTaskEndpoint) }
    var isAutoSyncEnabled by remember(state.config.autoSync) { mutableStateOf(state.config.autoSync) }

    // Selected filter, search & sort
    var selectedFilter by remember { mutableStateOf("All") } // All, Completed, Unsynced
    var selectedCategoryFilter by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var sortBy by remember { mutableStateOf("Default") } // Default, Priority, Date, Title
    var showSortMenu by remember { mutableStateOf(false) }
    var taskToEdit by remember { mutableStateOf<TaskItem?>(null) }

    // Advanced interactive configurations
    var isAnalyticsExpanded by remember { mutableStateOf(false) }
    var isFocusTimerExpanded by remember { mutableStateOf(false) }
    var focusTimerSeconds by remember { mutableStateOf(25 * 60) }
    var focusTimerActive by remember { mutableStateOf(false) }
    var focusTimerMaxSeconds by remember { mutableStateOf(25 * 60) }
    var selectedFocusTaskId by remember { mutableStateOf("") }
    var timerTypeSelected by remember { mutableStateOf("Work") }

    LaunchedEffect(focusTimerActive, focusTimerSeconds) {
        if (focusTimerActive && focusTimerSeconds > 0) {
            kotlinx.coroutines.delay(1000)
            focusTimerSeconds--
            if (focusTimerSeconds <= 0) {
                focusTimerActive = false
                val activeTask = state.tasks.find { it.id == selectedFocusTaskId }
                if (activeTask != null) {
                    val minutesCount = focusTimerMaxSeconds / 60
                    viewModel.addFocusMinutes(activeTask.id, if (minutesCount > 0) minutesCount else 1)
                }
                focusTimerSeconds = focusTimerMaxSeconds
            }
        }
    }

    val categoriesList = listOf(
        "💡 الكل" to "All",
        "💼 عمل" to "💼 عمل",
        "🏠 شخصي" to "🏠 شخصي",
        "🎓 دراسة" to "🎓 دراسة",
        "⚙️ تقني" to "⚙️ تقني",
        "🎯 أهداف" to "🎯 أهداف"
    )

    // Rotation animation for refreshing connection/syncing
    val infiniteTransition = rememberInfiniteTransition(label = "SyncRotate")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "RotationAngle"
    )

    // Force Arabic RTL layout for the Arabic app experience
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    text = { Text("إضافة مهام لرتبلي", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                    icon = { Icon(Icons.Default.Add, contentDescription = "إضافة مهمة", tint = Color.White) },
                    onClick = { showAddTaskDialog = true },
                    containerColor = EditorialPurple,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .testTag("add_task_fab")
                )
            },
            containerColor = EditorialBgLight
        ) { innerPadding ->
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 20.dp)
            ) {
                // Editorial design custom Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "RATIBLY ONLINE",
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = EditorialPurple,
                            style = TextStyle(letterSpacing = 1.5.sp)
                        )
                        Text(
                            text = "رتبلي",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Light,
                            fontStyle = FontStyle.Italic,
                            fontSize = 32.sp,
                            color = EditorialTextLight
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Refresh Button with animation rotation
                        IconButton(
                            onClick = { viewModel.syncWithServer() },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("global_sync_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "مزامنة الآن",
                                modifier = if (state.isSyncing) Modifier.rotate(rotation) else Modifier,
                                tint = EditorialPurple
                            )
                        }

                        // Settings Gear Button
                        IconButton(
                            onClick = { isApiPanelExpanded = !isApiPanelExpanded },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "إعدادات الربط",
                                tint = if (isApiPanelExpanded) EditorialAmber else EditorialTextLight.copy(alpha = 0.5f)
                            )
                        }

                        // User profile initials badge (Editorial Purple background)
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(EditorialPurpleLight)
                                .border(1.5.dp, EditorialPurple.copy(alpha = 0.3f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "أ",
                                color = Color(0xFF21005D),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Dynamic API configuration connection status bar
                ConnectionStatusBar(
                    config = state.config,
                    isSyncing = state.isSyncing,
                    unsyncedCount = state.tasks.count { !it.synced }
                )

                // Collapsible API Settings Panel
                AnimatedVisibility(
                    visible = isApiPanelExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                            .border(1.dp, EditorialPurple.copy(alpha = 0.2f), RoundedCornerShape(24.dp)),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = EditorialBackgroundAlt)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "🛠️ إعدادات ربط الـ API الخاص برتبلي",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                                color = EditorialPurple
                            )
                            Text(
                                text = "أدخل بيانات خادم رتبلي الخاص بك للاتصال والمزامنة الفورية",
                                style = MaterialTheme.typography.bodySmall,
                                color = EditorialTextLight.copy(alpha = 0.7f),
                                modifier = Modifier.padding(bottom = 12.dp)
                            )

                            // Base URL input
                            OutlinedTextField(
                                value = inputBaseUrl,
                                onValueChange = { inputBaseUrl = it },
                                label = { Text("عنوان الخادم الرئيسي (Base URL)") },
                                placeholder = { Text("https://my-ratibly.xyz/api/") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_base_url")
                                    .padding(bottom = 8.dp)
                            )

                            // Auth Token input
                            OutlinedTextField(
                                value = inputToken,
                                onValueChange = { inputToken = it },
                                label = { Text("مفتاح الترخيص أو التوكن (Bearer Token)") },
                                placeholder = { Text("أدخل رمز الحماية Token") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_api_token")
                                    .padding(bottom = 12.dp)
                            )

                            // Advanced Endpoints inside expandable row
                            var showEndpointsSetting by remember { mutableStateOf(false) }
                            Row(
                                modifier = Modifier
                                    .clickable { showEndpointsSetting = !showEndpointsSetting }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (showEndpointsSetting) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = EditorialPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "تخصيص المسارات الإضافية (Endpoints)",
                                    fontSize = 12.sp,
                                    color = EditorialPurple,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            AnimatedVisibility(visible = showEndpointsSetting) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = inputFetchEndpoint,
                                        onValueChange = { inputFetchEndpoint = it },
                                        label = { Text("جلب (Fetch)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = inputCreateEndpoint,
                                        onValueChange = { inputCreateEndpoint = it },
                                        label = { Text("إرسال (Create)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // Auto sync switch
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("المزامنة التلقائية فوراً", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = EditorialTextLight)
                                    Text("رفع المهام بمجرد إضافتها بالتطبيق", fontSize = 11.sp, color = EditorialTextLight.copy(alpha = 0.6f))
                                }
                                Switch(
                                    checked = isAutoSyncEnabled,
                                    onCheckedChange = { isAutoSyncEnabled = it },
                                    colors = SwitchDefaults.colors(checkedThumbColor = EditorialPurple)
                                )
                            }

                            // Customization settings
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp),
                                color = EditorialBorder.copy(alpha = 0.15f)
                            )

                            Text(
                                text = "🎨 تخصيص لون رتبلي ومظهره:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = EditorialPurple,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            // Theme Mode Buttons
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "المظهر:",
                                    fontSize = 11.sp,
                                    color = EditorialTextLight.copy(alpha = 0.7f),
                                    modifier = Modifier.width(60.dp)
                                )

                                val themeModes = listOf(
                                    "system" to "⚙️ تلقائي",
                                    "light" to "☀️ فاتح",
                                    "dark" to "🌙 داكن"
                                )

                                themeModes.forEach { (mode, label) ->
                                    val isSelected = state.darkThemeMode == mode
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (isSelected) EditorialPurple.copy(alpha = 0.15f)
                                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = if (isSelected) EditorialPurple else Color.Transparent,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable { viewModel.updateDarkThemeMode(mode) }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = EditorialTextLight
                                        )
                                    }
                                }
                            }

                            // Accent Colors list chooser
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "اللون مميز:",
                                    fontSize = 11.sp,
                                    color = EditorialTextLight.copy(alpha = 0.7f),
                                    modifier = Modifier.width(60.dp)
                                )

                                val colors = listOf(
                                    "purple" to Color(0xFF6750A4),
                                    "teal" to Color(0xFF00796B),
                                    "emerald" to Color(0xFF059669),
                                    "amber" to Color(0xFFD97706),
                                    "rose" to Color(0xFFDB2777)
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    colors.forEach { (key, colorValue) ->
                                        val isSelected = state.accentColorKey == key
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(colorValue)
                                                .border(
                                                    width = if (isSelected) 3.dp else 0.dp,
                                                    color = if (isSelected) EditorialTextLight else Color.Transparent,
                                                    shape = CircleShape
                                                )
                                                .clickable { viewModel.updateAccentColorKey(key) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Bottom actions inside panel
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        viewModel.updateConfig(
                                            ApiConfig(
                                                baseUrl = inputBaseUrl,
                                                apiToken = inputToken,
                                                fetchTasksEndpoint = inputFetchEndpoint,
                                                createTaskEndpoint = inputCreateEndpoint,
                                                autoSync = isAutoSyncEnabled
                                            )
                                        )
                                        viewModel.testApiConnection()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = EditorialPurple),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("test_conn_button"),
                                    enabled = !state.isTestingConnection
                                ) {
                                    if (state.isTestingConnection) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                                    } else {
                                        Text("حفظ واختبار الربط", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        isApiPanelExpanded = false
                                    },
                                    modifier = Modifier.weight(0.40f)
                                ) {
                                    Text("إغلاق", color = EditorialTextLight)
                                }
                            }

                            // Dynamic test status message feedback
                            state.testConnectionMessage?.let { msg ->
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (state.isTestConnectionSuccess == true) EditorialPurple.copy(alpha = 0.15f)
                                            else Color.Red.copy(alpha = 0.1f)
                                        )
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (state.isTestConnectionSuccess == true) Icons.Default.CheckCircle else Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = if (state.isTestConnectionSuccess == true) EditorialPurple else Color.Red,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = msg,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (state.isTestConnectionSuccess == true) EditorialPurple else Color.Red
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Editorial accomplishments stats hero card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .padding(vertical = 8.dp)
                        .clickable { isAnalyticsExpanded = !isAnalyticsExpanded },
                    shape = RoundedCornerShape(32.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        EditorialPurple,
                                        Color(0xFF8B73D7)
                                    )
                                )
                            )
                            .padding(18.dp)
                    ) {
                        // Curved decor circles inside background
                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.05f),
                                radius = size.minDimension * 0.7f,
                                center = androidx.compose.ui.geometry.Offset(size.width * 0.95f, size.height * 0.1f)
                            )
                        }

                        val completedTasks = state.tasks.count { it.isCompleted }
                        val totalTasks = state.tasks.size
                        val percent = if (totalTasks > 0) (completedTasks * 100) / totalTasks else 0

                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1.2f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "إنجازات اليوم",
                                            color = Color.White.copy(alpha = 0.8f),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = if (isAnalyticsExpanded) "• اضغط للتصغير 📉" else "• اضغط للتفاصيل 📈",
                                            color = Color.White.copy(alpha = 0.6f),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Normal
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "$percent%",
                                        color = Color.White,
                                        fontSize = 38.sp,
                                        fontWeight = FontWeight.Light
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (totalTasks - completedTasks > 0) {
                                            "باقي ${totalTasks - completedTasks} مهام لتنتهي من جدولك"
                                        } else if (totalTasks == 0) {
                                            "الانتقال إلى وضع المزامنة والجدولة"
                                        } else {
                                            "رائع! تم إنجاز خطتك بالكامل اليوم 🎉"
                                        },
                                        color = Color.White.copy(alpha = 0.95f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Normal
                                    )
                                }

                                // Interactive Animated Circular Indicator Ring
                                Box(
                                    modifier = Modifier
                                        .size(76.dp)
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val targetProg = if (totalTasks > 0) completedTasks.toFloat() / totalTasks else 0f
                                    val animatedProgress by animateFloatAsState(
                                        targetValue = targetProg,
                                        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
                                        label = "SweepRingProgress"
                                    )

                                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                        // Background gray stroke
                                        drawCircle(
                                            color = Color.White.copy(alpha = 0.15f),
                                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 6.dp.toPx())
                                        )
                                        // Foreground green/amber sweeping arc
                                        drawArc(
                                            color = if (percent >= 100) EditorialAmber else EditorialPurpleLight,
                                            startAngle = -90f,
                                            sweepAngle = 360f * animatedProgress,
                                            useCenter = false,
                                            style = androidx.compose.ui.graphics.drawscope.Stroke(
                                                width = 6.dp.toPx(),
                                                cap = androidx.compose.ui.graphics.StrokeCap.Round
                                            )
                                        )
                                    }
                                    Text(
                                        text = "$completedTasks/$totalTasks",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                // Detailed logger quick activation triggers
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Color.White.copy(alpha = 0.15f))
                                        .clickable { isLogPanelExpanded = !isLogPanelExpanded }
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "تفاصيل الاتصال بالـ API",
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = if (isLogPanelExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }

                                // Interactive overlapping avatars
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy((-8).dp)
                                ) {
                                    listOf(Color(0xFFFFCC80), Color(0xFF9FA8DA), Color(0xFFEF9A9A)).forEach { col ->
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(col)
                                                .border(1.5.dp, EditorialPurple, CircleShape)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2b. Expandable Detailed Analytics Dashboard
                AnimatedVisibility(
                    visible = isAnalyticsExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .border(1.dp, EditorialPurple.copy(alpha = 0.15f), RoundedCornerShape(24.dp)),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = EditorialBackgroundAlt)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "📊 تحليلات وإحصاءات رتبلي الذكية:",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                                color = EditorialPurple,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            
                            // 1. Total focus time logged
                            val grandTotalFocus = state.tasks.sumOf { it.totalFocusMinutes }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(EditorialAmber.copy(alpha = 0.08f))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("مجموع دقائق التركيز الفعّال", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = EditorialTextLight)
                                    Text("الوقت التراكمي المخصص لمهام رتبلي", fontSize = 9.sp, color = EditorialTextLight.copy(alpha = 0.5f))
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(EditorialAmber)
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text("$grandTotalFocus دقيقة", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // 2. Suggestion motivational quotes in Arabic
                            val completedTasksCount = state.tasks.count { it.isCompleted }
                            val totalTasksCount = state.tasks.size
                            val pct = if (totalTasksCount > 0) (completedTasksCount * 100) / totalTasksCount else 0
                            val arabicCoachMessage = when {
                                pct == 100 && totalTasksCount > 0 -> "🏆 الانتصار اليوم حليفك! رتبلي يفخر بقدرتك العالية على الالتزام وإنجاز المهام."
                                pct >= 50 -> "💪 إنتاجية رائعة اليوم! لقد أنجزت أكثر من نصف خطتك، واصل للوصول لمتلازمة النجاح الكاملة."
                                totalTasksCount > 0 -> "🍃 بداية مبشرة. تنظيم وجدولة مهام رتبلي هي أولى خطوات تسلق سلم العبقرية الفردية."
                                else -> "🎯 رتبلي بانتظار مهامك الأولى! ابدأ بجدولة نشاطاتك ومزامنتها الفورية مع لوحة التحكم."
                            }

                            Text(
                                text = "💡 توجيه رتبلي الذكي:",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = EditorialPurple,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                            Text(
                                text = arabicCoachMessage,
                                fontSize = 11.sp,
                                color = EditorialTextLight.copy(alpha = 0.8f),
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )

                            // 3. Categories progress bars
                            Text(
                                text = "🎯 الإنجاز حسب تصنيف المهام:",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = EditorialPurple,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )

                            val catsList = listOf("💼 عمل", "🏠 شخصي", "🎓 دراسة", "⚙️ تقني", "🎯 أهداف")
                            var hasDisplayedCategory = false
                            catsList.forEach { cat ->
                                val catTasks = state.tasks.filter { it.safeCategory() == cat }
                                val cTotal = catTasks.size
                                if (cTotal > 0) {
                                    hasDisplayedCategory = true
                                    val cCompleted = catTasks.count { it.isCompleted }
                                    val cPct = (cCompleted.toFloat() / cTotal.toFloat())
                                    
                                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(cat, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = EditorialTextLight)
                                            Text("$cCompleted/$cTotal مكتمل (${(cPct * 100).toInt()}%)", fontSize = 9.sp, color = Color.Gray)
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        LinearProgressIndicator(
                                            progress = cPct,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp)),
                                            color = EditorialPurple,
                                            trackColor = EditorialPurpleLight.copy(alpha = 0.2f)
                                        )
                                    }
                                }
                            }
                            if (!hasDisplayedCategory) {
                                Text("لا توجد مهام مصنفة حالياً لعرضها.", fontSize = 11.sp, color = Color.Gray)
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // 4. Priority breakdown logs
                            Text(
                                text = "🔥 توزيع الأولويات والاستعجال:",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = EditorialPurple,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    Triple("High", "عالي 🔥", Color.Red),
                                    Triple("Medium", "متوسط ⚡", EditorialAmber),
                                    Triple("Low", "منخفض 🍃", EditorialTeal)
                                ).forEach { (priorityKey, priorityLabel, colorVal) ->
                                    val pCount = state.tasks.count { it.priority == priorityKey }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colorVal.copy(alpha = 0.08f))
                                            .border(0.5.dp, colorVal.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                            .padding(8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(priorityLabel, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = colorVal)
                                            Text("$pCount مهمة", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = EditorialTextLight)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2c. Beautiful Expandable Pomodoro Focus Timer Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .border(1.dp, EditorialPurple.copy(alpha = 0.15f), RoundedCornerShape(24.dp)),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = EditorialBackgroundAlt)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isFocusTimerExpanded = !isFocusTimerExpanded },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(if (focusTimerActive) EditorialAmber.copy(alpha = 0.15f) else EditorialPurple.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = if (focusTimerActive) EditorialAmber else EditorialPurple,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "⏱️ مؤقت التركيز البومودورو (Pomodoro)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = EditorialPurple
                                    )
                                    Text(
                                        text = if (focusTimerActive) "جاري تشغيل جلسة التركيز الآن... رتب وقتك!" else "اضغط هنا لتهيئة جلسة تركيز وربطها بمهامك",
                                        fontSize = 10.sp,
                                        color = EditorialTextLight.copy(alpha = 0.5f)
                                    )
                                }
                            }
                            
                            Icon(
                                imageVector = if (isFocusTimerExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = EditorialPurple
                            )
                        }

                        AnimatedVisibility(
                            visible = isFocusTimerExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                HorizontalDivider(color = EditorialBorder.copy(alpha = 0.1f), modifier = Modifier.padding(bottom = 12.dp))

                                // Select Task to associate with focus minutes
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "ربط الجلسة بمهمة رتبلي:",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = EditorialTextLight
                                    )

                                    val activeTasksForTimer = state.tasks.filter { !it.isCompleted }
                                    if (activeTasksForTimer.isEmpty()) {
                                        Text(
                                            text = "يرجى إضافة مهمة لإلحاقها بالجلسة ⚠️",
                                            fontSize = 10.sp,
                                            color = EditorialAmber,
                                            fontWeight = FontWeight.Bold
                                        )
                                    } else {
                                        if (selectedFocusTaskId.isBlank() || !state.tasks.any { it.id == selectedFocusTaskId }) {
                                            selectedFocusTaskId = activeTasksForTimer.first().id
                                        }
                                        
                                        var showTaskSelectionDropdown by remember { mutableStateOf(false) }
                                        val activeTaskName = state.tasks.find { it.id == selectedFocusTaskId }?.title ?: "اختر المهمة"
                                        
                                        Box {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(EditorialPurple.copy(alpha = 0.08f))
                                                    .clickable { showTaskSelectionDropdown = true }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(
                                                        text = activeTaskName,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = EditorialPurple,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.widthIn(max = 140.dp)
                                                    )
                                                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = EditorialPurple, modifier = Modifier.size(12.dp))
                                                }
                                            }

                                            DropdownMenu(
                                                expanded = showTaskSelectionDropdown,
                                                onDismissRequest = { showTaskSelectionDropdown = false },
                                                modifier = Modifier.background(EditorialBackgroundAlt)
                                            ) {
                                                activeTasksForTimer.forEach { task ->
                                                    DropdownMenuItem(
                                                        text = { Text(task.title, fontSize = 11.sp) },
                                                        onClick = {
                                                            selectedFocusTaskId = task.id
                                                            showTaskSelectionDropdown = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Clock design
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(120.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val progressFraction = focusTimerSeconds.toFloat() / focusTimerMaxSeconds
                                        val animatedTimerProg by animateFloatAsState(
                                            targetValue = progressFraction,
                                            animationSpec = tween(500, easing = LinearOutSlowInEasing),
                                            label = "FocusTimerCircle"
                                        )

                                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawCircle(
                                                color = EditorialPurple.copy(alpha = 0.08f),
                                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 8.dp.toPx())
                                            )
                                            drawArc(
                                                color = if (focusTimerActive) EditorialAmber else EditorialPurple,
                                                startAngle = -90f,
                                                sweepAngle = 360f * animatedTimerProg,
                                                useCenter = false,
                                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                                    width = 8.dp.toPx(),
                                                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                                                )
                                            )
                                        }

                                        val minutesStr = String.format("%02d", focusTimerSeconds / 60)
                                        val secondsStr = String.format("%02d", focusTimerSeconds % 60)
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "$minutesStr:$secondsStr",
                                                fontSize = 24.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace,
                                                color = EditorialTextLight
                                            )
                                            Text(
                                                text = if (focusTimerActive) "⚡ جاري التركيز" else "🍃 مستعد للبدء",
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (focusTimerActive) EditorialAmber else EditorialPurple
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(20.dp))

                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        horizontalAlignment = Alignment.Start
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            listOf(
                                                Triple("Work", "25 د", 25 * 60),
                                                Triple("Break", "5 د", 5 * 60),
                                                Triple("Demo", "تجربة", 10)
                                            ).forEach { (typeKey, typeLabel, secondsVal) ->
                                                val isSelected = timerTypeSelected == typeKey
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(
                                                            if (isSelected) EditorialPurple.copy(alpha = 0.15f)
                                                            else EditorialBorder.copy(alpha = 0.05f)
                                                        )
                                                        .clickable {
                                                            if (!focusTimerActive) {
                                                                timerTypeSelected = typeKey
                                                                focusTimerSeconds = secondsVal
                                                                focusTimerMaxSeconds = secondsVal
                                                            }
                                                        }
                                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = typeLabel,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSelected) EditorialPurple else EditorialTextLight.copy(alpha = 0.6f)
                                                    )
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.padding(top = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = { focusTimerActive = !focusTimerActive },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (focusTimerActive) EditorialAmber else EditorialPurple
                                                ),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.height(36.dp)
                                            ) {
                                                Text(
                                                    text = if (focusTimerActive) "إيقاف مؤقت" else "بدء التركيز",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                            }

                                            OutlinedButton(
                                                onClick = {
                                                    focusTimerActive = false
                                                    focusTimerSeconds = focusTimerMaxSeconds
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.height(36.dp)
                                            ) {
                                                Text("إعادة تعيين", fontSize = 11.sp, color = EditorialTextLight)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Dual Box Grid items
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Card 1
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, Color(0xFFD0BCFF).copy(alpha = 0.4f), RoundedCornerShape(24.dp)),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = EditorialPurpleContainer)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(EditorialPurple),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("📅", fontSize = 16.sp)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "المواعيد والآجال",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = EditorialTextLight
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${state.tasks.count { !it.isCompleted && it.dueDate.isNotBlank() }} مواعيد قادمة",
                                fontSize = 10.sp,
                                color = Color(0xFF49454F)
                            )
                        }
                    }

                    // Card 2
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, EditorialBorder.copy(alpha = 0.2f), RoundedCornerShape(24.dp)),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = EditorialBackgroundAlt)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(EditorialPurpleLight),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("📝", fontSize = 16.sp)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "الاتصالات البرمجية",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = EditorialTextLight
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${state.logs.size} استفسارات مؤرشفة",
                                fontSize = 10.sp,
                                color = Color(0xFF49454F)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Collapsible active logs console
                AnimatedVisibility(
                    visible = isLogPanelExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 140.dp)
                            .padding(bottom = 10.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF141218))
                            .border(1.dp, Color(0xFFCAC4D0).copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "[API Live Log Console]",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = Color.Gray,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "مسح",
                                fontSize = 11.sp,
                                color = EditorialAmber,
                                modifier = Modifier
                                    .clickable { viewModel.clearLogs() }
                                    .padding(horizontal = 4.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        if (state.logs.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "بانتظار تنفيذ مهام شبكة رتبلي...\n(افتح الربط البرمجي لتجربة المزامنة)",
                                    textAlign = TextAlign.Center,
                                    color = Color.LightGray.copy(alpha = 0.5f),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(state.logs) { log ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color.White.copy(alpha = 0.02f))
                                            .padding(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "[${log.timestamp}] ${log.method} ${log.status}",
                                                color = if (log.status.contains("SUCCESS") || log.status.contains("20")) EditorialPurpleLight else Color.Red,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (log.durationMs > 0) {
                                                Text(
                                                    text = "${log.durationMs}ms",
                                                    color = Color.Gray,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 10.sp
                                                )
                                            }
                                        }
                                        Text(
                                            text = log.url,
                                            color = Color.LightGray.copy(alpha = 0.5f),
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 9.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = log.bodySnippet,
                                            color = Color.White.copy(alpha = 0.8f),
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 9.sp,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Search & Sort bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("ابحث في رتبلي (اسم أو وصف)...", fontSize = 11.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "بحث", tint = EditorialPurple, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "مسح البحث", tint = Color.Gray, modifier = Modifier.size(18.dp))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        textStyle = TextStyle(fontSize = 12.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EditorialPurple,
                            unfocusedBorderColor = EditorialBorder.copy(alpha = 0.5f),
                            focusedContainerColor = EditorialBackgroundAlt,
                            unfocusedContainerColor = EditorialBackgroundAlt.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    )

                    // Sort trigger
                    Box {
                        IconButton(
                            onClick = { showSortMenu = !showSortMenu },
                            modifier = Modifier
                                .size(44.dp)
                                .background(EditorialBackgroundAlt, RoundedCornerShape(14.dp))
                                .border(1.dp, EditorialBorder.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Default.List,
                                contentDescription = "ترتيب المهام",
                                tint = EditorialPurple,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false },
                            modifier = Modifier.background(EditorialBackgroundAlt)
                        ) {
                            DropdownMenuItem(
                                text = { Text("الأصلي (وقت الإضافة)", fontSize = 12.sp) },
                                onClick = {
                                    sortBy = "Default"
                                    showSortMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("حسب الأولوية والاستعجال", fontSize = 12.sp) },
                                onClick = {
                                    sortBy = "Priority"
                                    showSortMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("حسب التاريخ المستهدف", fontSize = 12.sp) },
                                onClick = {
                                    sortBy = "Date"
                                    showSortMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("أبجدياً حسب العنوان", fontSize = 12.sp) },
                                onClick = {
                                    sortBy = "Title"
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Modern horizontal category scrollable row selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    categoriesList.forEach { (label, value) ->
                        val isSelected = selectedCategoryFilter == value
                        val count = if (value == "All") {
                            state.tasks.count { !it.isCompleted }
                        } else {
                            state.tasks.count { it.safeCategory() == value && !it.isCompleted }
                        }

                        Card(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { selectedCategoryFilter = value }
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) EditorialPurple else EditorialBorder.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(16.dp)
                                ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) EditorialPurpleLight.copy(alpha = 0.4f) else EditorialBackgroundAlt
                            ),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = EditorialTextLight
                                )
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(
                                            if (isSelected) EditorialPurple else Color.LightGray.copy(alpha = 0.4f),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$count",
                                        color = if (isSelected) Color.White else EditorialTextLight,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // 4. Priorities List header title
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الأولويات القصوى",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Serif,
                        color = EditorialTextLight
                    )

                    // Quick filters row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            "All" to "الكل",
                            "Unsynced" to "محلي",
                            "Completed" to "مكتمل"
                        ).forEach { (key, titleText) ->
                            val isSelected = selectedFilter == key
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) EditorialPurple.copy(alpha = 0.15f)
                                        else Color.Transparent
                                    )
                                    .clickable { selectedFilter = key }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = titleText,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) EditorialPurple else EditorialTextLight.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }

                // Filtered List item cards rendering
                var filteredTasks = when (selectedFilter) {
                    "Completed" -> state.tasks.filter { it.isCompleted }
                    "Unsynced" -> state.tasks.filter { !it.synced }
                    else -> state.tasks
                }

                if (selectedCategoryFilter != "All") {
                    filteredTasks = filteredTasks.filter { it.safeCategory() == selectedCategoryFilter }
                }

                if (searchQuery.isNotBlank()) {
                    filteredTasks = filteredTasks.filter {
                        it.title.contains(searchQuery, ignoreCase = true) ||
                        it.description.contains(searchQuery, ignoreCase = true)
                    }
                }

                filteredTasks = when (sortBy) {
                    "Priority" -> filteredTasks.sortedWith(compareBy {
                        when (it.priority) {
                            "High" -> 1
                            "Medium" -> 2
                            else -> 3
                        }
                    })
                    "Date" -> filteredTasks.sortedBy { it.dueDate }
                    "Title" -> filteredTasks.sortedBy { it.title }
                    else -> filteredTasks
                }

                if (filteredTasks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(EditorialBackgroundAlt),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("✨", fontSize = 28.sp)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (searchQuery.isNotBlank()) "لا توجد نتائج للبحث المحدّد" else "جدول رتبلي فارغ حالياً",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = EditorialTextLight
                            )
                            Text(
                                text = if (searchQuery.isNotBlank()) "تفقد كتابة الكلمات المفتاحية وجرب مجدداً" else "ابدأ بتنظيم جدولك أو اختر من أولويات رتبلي المقترحة أدناه:",
                                fontSize = 11.sp,
                                color = EditorialTextLight.copy(alpha = 0.5f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
                            )

                            if (searchQuery.isBlank()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, EditorialPurple.copy(alpha = 0.1f), RoundedCornerShape(20.dp)),
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = EditorialBackgroundAlt.copy(alpha = 0.5f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "💡 مقترحات رتبلي السريعة للتنظيم والمراجعة:",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = EditorialPurple,
                                            modifier = Modifier.align(Alignment.Start)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        
                                        val presets = listOf(
                                            Triple("مراجعة جدول الرواتب الشهري 💰", "تدقيق واتساق الرواتب الأسبوعية بموقع رتبلي", "High"),
                                            Triple("تنظيم ملفات الأرشيف والبيانات 📂", "ترتيب ملفات الخادم والمشروع محلياً", "Medium"),
                                            Triple("ورد القراءة والتثقف اليومي 📖", "قراءة كتاب تقني أو التثقف بمهارات الإدارة", "Low"),
                                            Triple("جلسة المزامنة الفنية للـ API ⚡", "تأكيد اتصال ومزامنة البيانات في رتبلي", "High")
                                        )

                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            presets.forEach { (pTitle, pDesc, pPriority) ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(Color.White)
                                                        .border(0.5.dp, EditorialBorder.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                                        .clickable { viewModel.addTask(pTitle, pDesc, pPriority, "") }
                                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(pTitle, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = EditorialTextLight)
                                                        Text(pDesc, fontSize = 9.sp, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .background(
                                                                when(pPriority) {
                                                                    "High" -> Color.Red.copy(alpha = 0.1f)
                                                                    "Medium" -> EditorialAmber.copy(alpha = 0.1f)
                                                                    else -> EditorialTeal.copy(alpha = 0.1f)
                                                                }
                                                            )
                                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(
                                                            text = when(pPriority) {
                                                                "High" -> "عالي"
                                                                "Medium" -> "متوسط"
                                                                else -> "منخفض"
                                                            },
                                                            fontSize = 8.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = when(pPriority) {
                                                                "High" -> Color.Red
                                                                "Medium" -> EditorialAmber
                                                                else -> EditorialTeal
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 90.dp)
                    ) {
                        items(filteredTasks, key = { it.id }) { task ->
                            TaskItemCard(
                                task = task,
                                onCheckedChange = { viewModel.toggleTaskCompletion(task.id) },
                                onEditClick = { taskToEdit = task },
                                onDelete = { viewModel.deleteTask(task.id) },
                                onAddSubTask = { subText -> viewModel.addSubTask(task.id, subText) },
                                onToggleSubTask = { subId -> viewModel.toggleSubTask(task.id, subId) },
                                onDeleteSubTask = { subId -> viewModel.deleteSubTask(task.id, subId) }
                            )
                        }
                    }
                }
            }
        }

        // Add Task Dialog Popup Form
        if (showAddTaskDialog) {
            AddEditTaskDialog(
                task = null,
                onDismiss = { showAddTaskDialog = false },
                onConfirm = { title, desc, priority, category, date ->
                    viewModel.addTask(title, desc, priority, category, date)
                    showAddTaskDialog = false
                }
            )
        }

        // Edit Task Dialog Popup Form
        taskToEdit?.let { task ->
            AddEditTaskDialog(
                task = task,
                onDismiss = { taskToEdit = null },
                onConfirm = { title, desc, priority, category, date ->
                    viewModel.editTask(task.id, title, desc, priority, category, date)
                    taskToEdit = null
                }
            )
        }
    }
}

@Composable
fun ConnectionStatusBar(
    config: ApiConfig,
    isSyncing: Boolean,
    unsyncedCount: Int
) {
    val EditorialPurple = MaterialTheme.colorScheme.primary
    val EditorialTextLight = MaterialTheme.colorScheme.onBackground
    val EditorialBackgroundAlt = MaterialTheme.colorScheme.surface
    val EditorialBorder = MaterialTheme.colorScheme.outline
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(EditorialBackgroundAlt)
            .border(1.dp, EditorialBorder.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (config.baseUrl.isNotBlank() && config.baseUrl.contains("http")) EditorialPurple
                            else Color.Gray
                        )
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (config.baseUrl.isNotBlank() && config.baseUrl.contains("http")) "خادم رتبلي نشط" else "الربط غير مهيأ (وضع محلي)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = EditorialTextLight
                )
            }
            Text(
                text = if (config.baseUrl.isNotBlank()) config.baseUrl else "https://api.ratibly.online/v1/",
                fontSize = 10.sp,
                color = EditorialTextLight.copy(alpha = 0.5f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 180.dp)
            )
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (unsyncedCount > 0) EditorialAmber.copy(alpha = 0.15f)
                    else EditorialPurple.copy(alpha = 0.15f)
                )
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = if (unsyncedCount > 0) "$unsyncedCount مهام محلياً" else "متزامن بنسبة 100% ✅",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (unsyncedCount > 0) EditorialAmber else EditorialPurple
            )
        }
    }
}

@Composable
fun TaskItemCard(
    task: TaskItem,
    onCheckedChange: () -> Unit,
    onEditClick: () -> Unit,
    onDelete: () -> Unit,
    onAddSubTask: (String) -> Unit,
    onToggleSubTask: (String) -> Unit,
    onDeleteSubTask: (String) -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }
    
    val EditorialPurple = MaterialTheme.colorScheme.primary
    val EditorialPurpleLight = MaterialTheme.colorScheme.primaryContainer
    val EditorialTextLight = MaterialTheme.colorScheme.onBackground
    val EditorialBackgroundAlt = MaterialTheme.colorScheme.surface
    val EditorialBorder = MaterialTheme.colorScheme.outline

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { isExpanded = !isExpanded }
            .testTag("task_card_${task.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (task.isCompleted) EditorialBackgroundAlt.copy(alpha = 0.7f) else Color(0xFFFEF7FF)
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE8DEF8))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Elegant Editorial left/right marker strip
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(36.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            when (task.priority) {
                                "High" -> Color(0xFFF2B8B5) // Soft Red
                                "Medium" -> EditorialAmber
                                else -> EditorialTeal
                            }
                        )
                )

                Spacer(modifier = Modifier.width(12.dp))

                // Body Details
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = task.title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = if (task.isCompleted) EditorialTextLight.copy(alpha = 0.5f) else EditorialTextLight
                        )

                        // Compact Category Pill Badge with dynamic color depending on category contents
                        val catText = task.safeCategory()
                        val catColor = when {
                            catText.contains("عمل") || catText.contains("💼") -> Color(0xFF00796B) // Teal
                            catText.contains("شخصي") || catText.contains("🏠") -> Color(0xFFC2185B) // Rose
                            catText.contains("دراسة") || catText.contains("🎓") -> Color(0xFF7B1FA2) // Purple/Indigo
                            catText.contains("تقني") || catText.contains("⚙️") -> Color(0xFFD97706) // Amber/Orange
                            catText.contains("أهداف") || catText.contains("🎯") -> Color(0xFF2563EB) // Blue
                            else -> EditorialPurple
                        }
                        val catBgColor = catColor.copy(alpha = 0.12f)

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(catBgColor)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = catText,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = catColor
                            )
                        }
                    }

                    if (task.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = task.description,
                            fontSize = 11.sp,
                            color = Color(0xFF49454F),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "📅 ${task.dueDate}",
                            fontSize = 10.sp,
                            color = Color(0xFF49454F).copy(alpha = 0.8f)
                        )

                        // Synchronization details
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (task.synced) Icons.Default.Check else Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (task.synced) EditorialPurple else EditorialAmber,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = if (task.synced) "متزامن" else "محلي",
                                fontSize = 10.sp,
                                color = if (task.synced) EditorialPurple else EditorialAmber
                            )
                        }
                    }
                }

                // Square check box container
                IconButton(
                    onClick = onCheckedChange,
                    modifier = Modifier.testTag("checkbox_${task.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (task.isCompleted) EditorialPurple else Color.Transparent)
                            .border(2.dp, EditorialPurple, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (task.isCompleted) {
                            Text(
                                text = "✓",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.testTag("edit_${task.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "تعديل المهمة",
                        tint = EditorialPurple.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_${task.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "حذف المهمة",
                        tint = Color.Red.copy(alpha = 0.5f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(EditorialPurple.copy(alpha = 0.03f))
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    HorizontalDivider(color = EditorialBorder.copy(alpha = 0.1f), modifier = Modifier.padding(bottom = 8.dp))
                    
                    // Checklist title
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "📝 خطة العمل الفرعية لهذه المهمة:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = EditorialPurple
                        )
                        
                        val completedCount = task.subtasks.count { it.isCompleted }
                        val totalCount = task.subtasks.size
                        Text(
                            text = if (totalCount > 0) "$completedCount من $totalCount خطوة" else "لا توجد خطوات فرعية",
                            fontSize = 11.sp,
                            color = EditorialTextLight.copy(alpha = 0.6f)
                        )
                    }

                    // Progress bar for subtasks
                    if (task.subtasks.isNotEmpty()) {
                        val progress = task.subtasks.count { it.isCompleted }.toFloat() / task.subtasks.size
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = progress,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = EditorialPurple,
                            trackColor = EditorialPurpleLight.copy(alpha = 0.3f)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Subtask items list
                    task.subtasks.forEach { sub ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (sub.isCompleted) EditorialPurple else Color.Transparent)
                                        .border(1.5.dp, EditorialPurple, RoundedCornerShape(4.dp))
                                        .clickable { onToggleSubTask(sub.id) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (sub.isCompleted) {
                                        Text("✓", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = sub.title,
                                    fontSize = 12.sp,
                                    color = if (sub.isCompleted) EditorialTextLight.copy(alpha = 0.5f) else EditorialTextLight
                                )
                            }

                            IconButton(
                                onClick = { onDeleteSubTask(sub.id) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "حذف الخطوة",
                                    tint = Color.Red.copy(alpha = 0.5f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    // Add subtask input field
                    var newSubTitle by remember { mutableStateOf("") }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = newSubTitle,
                            onValueChange = { newSubTitle = it },
                            placeholder = { Text("أضف خطوة عمل فرعية...", fontSize = 10.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EditorialPurple,
                                unfocusedBorderColor = EditorialBorder.copy(alpha = 0.3f),
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent
                            ),
                            textStyle = TextStyle(fontSize = 11.sp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        )

                        IconButton(
                            onClick = {
                                if (newSubTitle.isNotBlank()) {
                                    onAddSubTask(newSubTitle)
                                    newSubTitle = ""
                                }
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .background(EditorialPurple, RoundedCornerShape(8.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "حفظ الخطوة فرعية",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    
                    // Display accumulated focus session time for this task
                    if (task.totalFocusMinutes > 0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(EditorialAmber.copy(alpha = 0.12f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "⏱️ إجمالي فترات التركيز النشط لهذه المهمة: ",
                                fontSize = 10.sp,
                                color = EditorialAmber,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${task.totalFocusMinutes} دقيقة",
                                fontSize = 10.sp,
                                color = EditorialAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddEditTaskDialog(
    task: TaskItem? = null,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf(task?.title ?: "") }
    var description by remember { mutableStateOf(task?.description ?: "") }
    var priority by remember { mutableStateOf(task?.priority ?: "Medium") } // High, Medium, Low
    var category by remember { mutableStateOf(task?.safeCategory() ?: "💡 عام") }
    var dueDate by remember { mutableStateOf(task?.dueDate ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (task != null) "✏️ تعديل مهمة رتبلي" else "➕ إضافة مهمة جديدة لرتبلي",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = EditorialPurple
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان النشاط *") },
                    placeholder = { Text("مثال: رفع جدول الرواتب الشهري") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("وصف النشاط (اختياري)") },
                    placeholder = { Text("تفاصيل أو إشعار لمساعدتك...") },
                    modifier = Modifier.fillMaxWidth()
                )

                // Category selection row
                Column {
                    Text("مسار التصنيف في رتبلي:", fontSize = 12.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            "💡 عام",
                            "💼 عمل",
                            "🏠 شخصي",
                            "🎓 دراسة",
                            "⚙️ تقني",
                            "🎯 أهداف"
                        ).forEach { catOption ->
                            val isSelected = category == catOption
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) EditorialPurple.copy(alpha = 0.15f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) EditorialPurple else Color.Transparent,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { category = catOption }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = catOption,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = EditorialTextLight
                                )
                            }
                        }
                    }
                }

                // Priority levels
                Column {
                    Text("مسار الأولوية والاستعجال:", fontSize = 12.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "High" to "عالي 🔥",
                            "Medium" to "متوسط ⚡",
                            "Low" to "منخفض 🍃"
                        ).forEach { (key, label) ->
                            val isSelected = priority == key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSelected) {
                                            when (key) {
                                                "High" -> Color.Red.copy(alpha = 0.15f)
                                                "Medium" -> EditorialAmber.copy(alpha = 0.15f)
                                                else -> EditorialTeal.copy(alpha = 0.15f)
                                            }
                                        } else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) {
                                            when (key) {
                                                "High" -> Color.Red
                                                "Medium" -> EditorialAmber
                                                else -> EditorialTeal
                                            }
                                        } else Color.Transparent,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { priority = key }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) {
                                        when (key) {
                                            "High" -> Color.Red
                                            "Medium" -> EditorialAmber
                                            else -> EditorialTeal
                                        }
                                    } else EditorialTextLight.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    label = { Text("التاريخ المستهدف") },
                    placeholder = { Text("مثال: الغد، أو 15 يونيو") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onConfirm(title, description, priority, category, dueDate)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EditorialPurple),
                enabled = title.isNotBlank()
            ) {
                Text(
                    text = if (task != null) "تعديل وحفظ" else "إضافة وحفظ",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = EditorialTextLight)
            }
        }
    )
}
