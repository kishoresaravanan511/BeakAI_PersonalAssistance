package com.beakai.app.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.beakai.app.data.*
import com.beakai.app.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private enum class HomePane { HOME, PLANNER, DSA, SYSTEM_DESIGN, CHAT, NOTIFICATIONS }
private enum class DailyHubMode { MENU, SET, VIEW }

// ── DSA Checklist Data ────────────────────────────────────────────────────────

private data class ChecklistTopic(
    val id: String,
    val heading: String,
    val subTopics: List<String>
)

private val DSA_CHECKLIST = listOf(
    ChecklistTopic(
        "dsa-arrays",
        "Arrays, Strings & Hashing",
        listOf("Prefix Sum", "Two Pointers", "Sliding Window", "Frequency Map / Set", "Cyclic Sort", "Merge Intervals")
    ),
    ChecklistTopic(
        "dsa-linkedlists",
        "Linked Lists & In-Place Reversal",
        listOf("Fast & Slow Pointers", "In-Place Reversal", "Dummy Node & Pointer Wiring")
    ),
    ChecklistTopic(
        "dsa-stacks",
        "Stacks, Queues & Heaps",
        listOf("Monotonic Stack", "Expression / Parsing", "Top K Elements / Heap", "Two Heaps", "K-Way Merge")
    ),
    ChecklistTopic(
        "dsa-binarysearch",
        "Binary Search",
        listOf("Classic / Boundary Search", "Binary Search on Answer")
    ),
    ChecklistTopic(
        "dsa-trees",
        "Trees & Graphs",
        listOf(
            "Tree DFS - Pre/In/Post",
            "Tree BFS - Level Order",
            "Trie / Prefix Tree",
            "Graph BFS / Shortest Path",
            "Graph DFS / Connected Components",
            "Topological Sort / Kahn's Algorithm",
            "Union-Find / DSU",
            "Weighted Shortest Path"
        )
    ),
    ChecklistTopic(
        "dsa-dp",
        "Recursion, Backtracking & Dynamic Programming",
        listOf(
            "Subsets / Permutations",
            "Grid / Constraint Backtracking",
            "1D DP",
            "0/1 & Unbounded Knapsack",
            "2D / Grid & String DP",
            "LIS / Interval DP"
        )
    ),
    ChecklistTopic(
        "dsa-greedy",
        "Greedy & Bit Manipulation",
        listOf("Greedy Algorithms", "Bit Manipulation")
    )
)

private val SYSTEM_DESIGN_CHECKLIST = listOf(
    ChecklistTopic(
        "sd-core",
        "Core Building Blocks & Fundamentals",
        listOf(
            "Networking", "API Protocols", "Scaling", "Load Balancing",
            "Consistent Hashing", "Caching Layers", "Caching Strategies",
            "Cache Eviction & Failures", "Relational DBs", "DB Scaling",
            "NoSQL DBs", "Blob / Object Storage", "Distributed Systems Theory",
            "Consistency Models", "Consensus & Coordination", "Distributed Transactions",
            "Async Processing", "Queue Reliability", "Rate Limiting Algorithms",
            "Resilience Patterns", "Observability"
        )
    ),
    ChecklistTopic(
        "sd-hld",
        "High-Level Design (HLD) Architectural Patterns",
        listOf(
            "Read-Heavy Fan-out Pattern",
            "Write-Heavy / Ingestion Pattern",
            "Real-Time Bidirectional Pattern",
            "Concurrency & Locking Pattern",
            "Geo-Spatial & Proximity Pattern",
            "Blob & Media Processing Pattern"
        )
    ),
    ChecklistTopic(
        "sd-lld",
        "Low-Level Design (LLD) & Machine Coding",
        listOf(
            "SOLID Principles", "Creational Patterns", "Structural Patterns",
            "Behavioral Patterns", "Concurrency in Code",
            "LLD Practice: Parking Lot", "LLD Practice: Splitwise",
            "LLD Practice: Snake & Ladder", "LLD Practice: Elevator System",
            "LLD Practice: Rate Limiter", "LLD Practice: LRU Cache",
            "LLD Practice: BookMyShow", "LLD Practice: Logger Framework"
        )
    ),
    ChecklistTopic(
        "sd-framework",
        "HLD Interview Framework",
        listOf(
            "Step 1: Requirements & Back-of-the-Envelope Estimations",
            "Step 2: API Design & Data Model",
            "Step 3: Core High-Level Architecture Diagram",
            "Step 4: Deep Dives, Bottlenecks & Failure Modes"
        )
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskScreen(
    viewModel: TaskViewModel,
    userEmail: String?,
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit,
    onLogout: () -> Unit,
    initialPane: String? = null
) {
    val tasks by viewModel.tasks.collectAsState()
    val chatMessages by viewModel.chatMessages.collectAsState()
    val isAILoading by viewModel.isAILoading.collectAsState()
    val dsaPatterns by viewModel.dsaPatterns.collectAsState()
    val questions by viewModel.questions.collectAsState()
    val geminiApiKey by viewModel.geminiApiKey.collectAsState()
    val isAIKeyConfigured = geminiApiKey.isNotBlank()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    var pane by remember {
        mutableStateOf(
            if (initialPane == "notifications") HomePane.NOTIFICATIONS else HomePane.HOME
        )
    }
    var selectedCategory by remember { mutableStateOf(TaskCategory.TASK) }
    var selectedFrequency by remember { mutableStateOf(TaskFrequency.ONCE) }
    var showDialog by remember { mutableStateOf(false) }
    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var taskToDelete by remember { mutableStateOf<Task?>(null) }
    var taskToComplete by remember { mutableStateOf<Task?>(null) }
    var dailyHubMode by remember { mutableStateOf<DailyHubMode?>(null) }
    // Checklist completion confirmation
    var checklistTopicToComplete by remember { mutableStateOf<String?>(null) }

    // Track completion state for checklist topics (persisted in memory per session)
    val dsaCompletedTopics = remember { mutableStateMapOf<String, Boolean>() }
    val sdCompletedTopics = remember { mutableStateMapOf<String, Boolean>() }

    val bg = if (isDarkTheme) PureBlack else Color.White
    val dateFormatter = remember { SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            currentTime = System.currentTimeMillis()
        }
    }

    var backArmed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(1200)
        backArmed = true
    }
    BackHandler(enabled = backArmed) {
        when {
            drawerState.isOpen -> scope.launch { drawerState.close() }
            pane != HomePane.HOME -> pane = HomePane.HOME
            else -> showExitConfirm = true
        }
    }

    val processedTasks = remember(tasks, currentTime, selectedCategory, selectedFrequency) {
        tasks.filter { it.category == selectedCategory && it.frequency == selectedFrequency }
            .groupBy { task ->
                task.firebaseId?.takeIf { it.isNotBlank() } ?: task.logicalKey()
            }
            .map { (_, group) -> group.maxBy { it.lastUpdated * 10L + it.id } }
            .map { task ->
                val status = TaskTimes.resolveStatus(task, currentTime)
                task.copy(status = status, scheduledTimestamp = TaskTimes.startMillis(task))
            }
            .sortedWith(
                compareBy<Task> {
                    when (it.status) {
                        TaskStatus.ACHIEVED -> 0
                        TaskStatus.ACTIVE -> 1
                        TaskStatus.EXPIRED -> 2
                    }
                }.thenBy { it.scheduledTimestamp }
            )
    }

    val urgentTask = processedTasks.firstOrNull { task ->
        if (task.status != TaskStatus.ACTIVE) false
        else {
            val start = TaskTimes.startMillis(task)
            val end = TaskTimes.endMillis(task)
            val toStart = start - currentTime
            val toEnd = end - currentTime
            (toStart in 1..TaskTimes.PRE_NOTIFY_MS) || (toEnd in 1..TaskTimes.PRE_NOTIFY_MS)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = bg,
                drawerShape = RoundedCornerShape(0.dp)
            ) {
                Column(Modifier.fillMaxSize().padding(16.dp)) {
                    Text("Menu", color = PostmanOrange, fontWeight = FontWeight.Black, fontSize = 24.sp)
                    Spacer(Modifier.height(20.dp))
                    DrawerItem("DSA checklist", Icons.Default.Code, pane == HomePane.DSA) {
                        pane = HomePane.DSA
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem("System Design checklist", Icons.Default.AccountTree, pane == HomePane.SYSTEM_DESIGN) {
                        pane = HomePane.SYSTEM_DESIGN
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem("Daily interview question", Icons.Default.Quiz, false) {
                        dailyHubMode = DailyHubMode.MENU
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem("Notifications", Icons.Default.Notifications, pane == HomePane.NOTIFICATIONS) {
                        pane = HomePane.NOTIFICATIONS
                        scope.launch { drawerState.close() }
                    }
                    Spacer(Modifier.height(20.dp))
                    Text("Current mail ID", color = Color.Gray, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(userEmail ?: "Not signed in", color = PostmanOrange, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    DrawerItem("Logout", Icons.AutoMirrored.Filled.ExitToApp, false) { showLogoutConfirm = true }
                    DrawerItem("Exit", Icons.Default.PowerSettingsNew, false) { showExitConfirm = true }
                    Spacer(Modifier.height(16.dp))
                    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                    Text(
                        "For any queries, contact administrator",
                        fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif,
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                    Text(
                        "ceo@kowz.in",
                        fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif,
                        color = PostmanOrange,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { uriHandler.openUri("mailto:ceo@kowz.in") }
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        "Powered By Kowz technologies",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    ) {
        Scaffold(
            containerColor = bg,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            when (pane) {
                                HomePane.HOME -> "Home"
                                HomePane.CHAT -> "BeakAI Chat"
                                HomePane.DSA -> "DSA Checklist"
                                HomePane.SYSTEM_DESIGN -> "System Design Checklist"
                                HomePane.PLANNER -> selectedCategory.name
                                HomePane.NOTIFICATIONS -> "Notifications"
                            },
                            fontWeight = FontWeight.Black,
                            color = PostmanOrange
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, "Menu", tint = PostmanOrange)
                        }
                    },
                    actions = {
                        IconButton(onClick = { pane = HomePane.NOTIFICATIONS }) {
                            Icon(
                                Icons.Default.Notifications,
                                contentDescription = "Notifications",
                                tint = PostmanOrange
                            )
                        }
                        IconButton(onClick = onThemeToggle) {
                            Icon(
                                if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                "Theme",
                                tint = PostmanOrange
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = bg)
                )
            },
            bottomBar = {
                if (pane != HomePane.CHAT && pane != HomePane.NOTIFICATIONS) {
                    NavigationBar(containerColor = bg, contentColor = PostmanOrange) {
                        NavigationBarItem(
                            selected = pane == HomePane.HOME,
                            onClick = { pane = HomePane.HOME },
                            icon = { Icon(Icons.Default.Home, "Home") },
                            label = { Text("Home") },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = PostmanOrange,
                                selectedTextColor = PostmanOrange,
                                indicatorColor = PostmanOrange.copy(alpha = 0.15f)
                            )
                        )
                        listOf(
                            TaskCategory.TASK to "Tasks" to Icons.Default.TaskAlt,
                            TaskCategory.STUDY to "Study" to Icons.AutoMirrored.Filled.MenuBook,
                            TaskCategory.MEETING to "Meeting" to Icons.Default.Groups
                        ).forEach { (pair, icon) ->
                            val (category, label) = pair
                            NavigationBarItem(
                                selected = pane == HomePane.PLANNER && selectedCategory == category,
                                onClick = {
                                    selectedCategory = category
                                    pane = HomePane.PLANNER
                                },
                                icon = { Icon(icon, label) },
                                label = { Text(label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = PostmanOrange,
                                    selectedTextColor = PostmanOrange,
                                    indicatorColor = PostmanOrange.copy(alpha = 0.15f)
                                )
                            )
                        }
                    }
                }
            }
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize()) {
                when (pane) {
                    HomePane.HOME -> HomeResumeScreen(
                        isDarkTheme = isDarkTheme,
                        hasApiKey = isAIKeyConfigured,
                        onSendPrompt = { prompt ->
                            pane = HomePane.CHAT
                            scope.launch {
                                kotlinx.coroutines.delay(80)
                                viewModel.askGemini(prompt)
                            }
                        },
                        onSetupApiKey = {
                            pane = HomePane.CHAT
                        }
                    )
                    HomePane.CHAT -> ChatView(viewModel, chatMessages, isAILoading, isDarkTheme, questions) {
                        dailyHubMode = DailyHubMode.MENU
                    }
                    HomePane.NOTIFICATIONS -> NotificationsView(
                        questions = questions,
                        isDarkTheme = isDarkTheme
                    )
                    HomePane.DSA -> ChecklistView(
                        title = "DSA (Data Structures & Algorithms)",
                        topics = DSA_CHECKLIST,
                        completedMap = dsaCompletedTopics,
                        isDarkTheme = isDarkTheme,
                        onHeadingCheck = { topicId, checked ->
                            if (checked) {
                                checklistTopicToComplete = topicId
                            } else {
                                dsaCompletedTopics[topicId] = false
                            }
                        }
                    )
                    HomePane.SYSTEM_DESIGN -> ChecklistView(
                        title = "System Design",
                        topics = SYSTEM_DESIGN_CHECKLIST,
                        completedMap = sdCompletedTopics,
                        isDarkTheme = isDarkTheme,
                        onHeadingCheck = { topicId, checked ->
                            if (checked) {
                                checklistTopicToComplete = "sd:$topicId"
                            } else {
                                sdCompletedTopics[topicId] = false
                            }
                        }
                    )
                    HomePane.PLANNER -> {
                        Column(Modifier.fillMaxSize()) {
                            FrequencyChips(
                                selected = selectedFrequency,
                                isDarkTheme = isDarkTheme,
                                onSelect = { selectedFrequency = it }
                            )
                            Text(
                                dateFormatter.format(Date(currentTime)),
                                color = Color.Gray,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                            urgentTask?.let { task ->
                                RemainingPopup(task, currentTime, isDarkTheme)
                            }
                            if (processedTasks.isEmpty()) {
                                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    Text("No ${selectedCategory.name.lowercase()} items for this filter.", color = Color.Gray)
                                }
                            } else {
                                LazyColumn(
                                    Modifier.weight(1f).fillMaxWidth(),
                                    contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(processedTasks, key = { it.id }) { task ->
                                        TaskItemRow(
                                            task = task,
                                            currentTime = currentTime,
                                            isDarkTheme = isDarkTheme,
                                            onDelete = { if (task.status == TaskStatus.ACTIVE) taskToDelete = task },
                                            onToggle = { checked ->
                                                val started = currentTime >= TaskTimes.startMillis(task)
                                                if (checked && task.status == TaskStatus.ACTIVE && started) {
                                                    taskToComplete = task
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ── Floating buttons row (Add Task + ChatBot) ────────────────
                // Shown on all panes except HOME, CHAT and NOTIFICATIONS
                if (pane != HomePane.HOME && pane != HomePane.CHAT && pane != HomePane.NOTIFICATIONS) {
                    // Draggable BeakAI FAB
                    var fabOffsetX by remember { mutableFloatStateOf(0f) }
                    var fabOffsetY by remember { mutableFloatStateOf(0f) }
                    var containerWidthPx by remember { mutableFloatStateOf(0f) }
                    var containerHeightPx by remember { mutableFloatStateOf(0f) }
                    val density = LocalDensity.current
                    val fabSizePx = with(density) { 48.dp.toPx() }
                    val paddingPx = with(density) { 16.dp.toPx() }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .onGloballyPositioned { coords ->
                                containerWidthPx = coords.size.width.toFloat()
                                containerHeightPx = coords.size.height.toFloat()
                            }
                    ) {
                        // For the add task FAB, keep it at bottom-end (non-draggable)
                        if (pane == HomePane.PLANNER) {
                            FloatingActionButton(
                                onClick = { showDialog = true },
                                containerColor = PostmanOrange,
                                contentColor = Color.White,
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 76.dp, bottom = 16.dp)
                            ) {
                                Icon(Icons.Default.Add, "Add")
                            }
                        }

                        // Draggable BeakAI chatbot FAB
                        FloatingActionButton(
                            onClick = { pane = HomePane.CHAT },
                            containerColor = if (isDarkTheme) DarkGrey else Color(0xFFFFF3EE),
                            contentColor = PostmanOrange,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(48.dp)
                                .offset {
                                    val defaultX = containerWidthPx - fabSizePx - paddingPx
                                    val defaultY = containerHeightPx - fabSizePx - paddingPx
                                    val clampedX = (defaultX + fabOffsetX).coerceIn(
                                        0f,
                                        (containerWidthPx - fabSizePx).coerceAtLeast(0f)
                                    )
                                    val clampedY = (defaultY + fabOffsetY).coerceIn(
                                        0f,
                                        (containerHeightPx - fabSizePx).coerceAtLeast(0f)
                                    )
                                    IntOffset(clampedX.roundToInt(), clampedY.roundToInt())
                                }
                                .pointerInput(Unit) {
                                    detectDragGestures { _, dragAmount ->
                                        fabOffsetX += dragAmount.x
                                        fabOffsetY += dragAmount.y
                                        // Clamp absolute position within container
                                        val defaultX = containerWidthPx - fabSizePx - paddingPx
                                        val defaultY = containerHeightPx - fabSizePx - paddingPx
                                        fabOffsetX = fabOffsetX.coerceIn(-defaultX, containerWidthPx - fabSizePx - defaultX)
                                        fabOffsetY = fabOffsetY.coerceIn(-defaultY, containerHeightPx - fabSizePx - defaultY)
                                    }
                                }
                        ) {
                            Icon(Icons.Default.SmartToy, "Open BeakAI Chat", modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        AddTaskDialog(
            onDismiss = { showDialog = false },
            onConfirm = { name, desc, h, m, eh, em, hasEnd, freq, cat, date ->
                viewModel.addTask(name, desc, freq, cat, h, m, eh, em, hasEnd, date)
                showDialog = false
            },
            initialCategory = selectedCategory,
            initialFrequency = selectedFrequency,
            isDarkTheme = isDarkTheme
        )
    }

    if (taskToDelete != null) {
        ConfirmDialog(
            title = "Delete",
            text = "Delete this active item? Achieved and expired items cannot be changed.",
            confirm = "DELETE",
            isDarkTheme = isDarkTheme,
            onDismiss = { taskToDelete = null },
            onConfirm = {
                viewModel.deleteTask(taskToDelete!!)
                taskToDelete = null
            }
        )
    }

    // Task completion confirmation with perfection check
    if (taskToComplete != null) {
        AlertDialog(
            onDismissRequest = { taskToComplete = null },
            containerColor = if (isDarkTheme) DarkGrey else Color.White,
            title = {
                Text("Well done! 🎉", color = ActiveGreen, fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text(
                        "Before you mark \"${taskToComplete?.title}\" as achieved, take a moment to reflect:",
                        color = if (isDarkTheme) Color.White else Color.Black,
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "✅  Have you completed this with full effort and attention to detail?",
                        color = if (isDarkTheme) Color.White else Color.Black,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "💡  Did you understand the concept deeply, not just finish the steps?",
                        color = if (isDarkTheme) Color.White else Color.Black,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "If yes, go ahead and mark it done — then start the next task right away and keep your momentum going! 🚀",
                        color = Color.Gray,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 18.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setTaskCompletion(taskToComplete!!, true)
                        taskToComplete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ActiveGreen)
                ) { Text("YES, ACHIEVED WITH PERFECTION!", color = Color.White, fontSize = 11.sp) }
            },
            dismissButton = {
                TextButton(onClick = { taskToComplete = null }) {
                    Text("Not yet, keep working", color = Color.Gray)
                }
            }
        )
    }

    // Checklist topic completion confirmation
    if (checklistTopicToComplete != null) {
        val rawId = checklistTopicToComplete!!
        val isSd = rawId.startsWith("sd:")
        val topicId = if (isSd) rawId.removePrefix("sd:") else rawId
        val topicHeading = if (isSd) {
            SYSTEM_DESIGN_CHECKLIST.find { it.id == topicId }?.heading ?: topicId
        } else {
            DSA_CHECKLIST.find { it.id == topicId }?.heading ?: topicId
        }
        AlertDialog(
            onDismissRequest = { checklistTopicToComplete = null },
            containerColor = if (isDarkTheme) DarkGrey else Color.White,
            title = {
                Text("Nicely done! 🎯", color = PostmanOrange, fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text(
                        "You are about to mark \"$topicHeading\" as completed.",
                        color = if (isDarkTheme) Color.White else Color.Black,
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "✅  Can you confidently solve problems in this area in an interview setting?",
                        color = if (isDarkTheme) Color.White else Color.Black,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "🧠  Have you practised enough problems that the patterns feel natural?",
                        color = if (isDarkTheme) Color.White else Color.Black,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "If you're confident, mark it complete and immediately move on to the next section. Momentum is everything! 🚀",
                        color = Color.Gray,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 18.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isSd) sdCompletedTopics[topicId] = true
                        else dsaCompletedTopics[topicId] = true
                        checklistTopicToComplete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PostmanOrange)
                ) { Text("YES, MASTERED IT! MOVING ON 🚀", color = Color.White, fontSize = 11.sp) }
            },
            dismissButton = {
                TextButton(onClick = { checklistTopicToComplete = null }) {
                    Text("Need more practice", color = Color.Gray)
                }
            }
        )
    }

    if (showLogoutConfirm) {
        ConfirmDialog(
            title = "Logout",
            text = "Logout from ${userEmail ?: "this account"}?",
            confirm = "LOGOUT",
            isDarkTheme = isDarkTheme,
            onDismiss = { showLogoutConfirm = false },
            onConfirm = {
                onLogout()
                showLogoutConfirm = false
            }
        )
    }

    if (showExitConfirm) {
        ConfirmDialog(
            title = "Exit",
            text = "Exit the app?",
            confirm = "EXIT",
            isDarkTheme = isDarkTheme,
            onDismiss = { showExitConfirm = false },
            onConfirm = {
                (context as? Activity)?.moveTaskToBack(true)
                showExitConfirm = false
            }
        )
    }

    if (dailyHubMode != null) {
        DailyInterviewHub(
            mode = dailyHubMode!!,
            viewModel = viewModel,
            isDarkTheme = isDarkTheme,
            onMode = { dailyHubMode = it },
            onDismiss = { dailyHubMode = null }
        )
    }
}

// ── DSA / System Design Checklist View ────────────────────────────────────────

@Composable
private fun ChecklistView(
    title: String,
    topics: List<ChecklistTopic>,
    completedMap: MutableMap<String, Boolean>,
    isDarkTheme: Boolean,
    onHeadingCheck: (topicId: String, checked: Boolean) -> Unit
) {
    val expandedMap = remember { mutableStateMapOf<String, Boolean>() }
    val ink = if (isDarkTheme) Color.White else Color.Black

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item {
            Text(
                title,
                color = PostmanOrange,
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                modifier = Modifier.padding(bottom = 12.dp, top = 8.dp)
            )
            Text(
                "Tap the ▶ arrow to see the patterns/topics inside each section. " +
                "Check a heading once you've fully mastered it.",
                color = Color.Gray,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }

        items(topics, key = { it.id }) { topic ->
            val isCompleted = completedMap[topic.id] == true
            val isExpanded = expandedMap[topic.id] == true

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        isCompleted -> ActiveGreen.copy(alpha = 0.12f)
                        isDarkTheme -> DarkGrey
                        else -> Color.White
                    }
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                border = BorderStroke(
                    1.dp,
                    if (isCompleted) ActiveGreen.copy(alpha = 0.4f)
                    else PostmanOrange.copy(alpha = 0.25f)
                )
            ) {
                Column(Modifier.fillMaxWidth()) {
                    // ── Heading row ──────────────────────────────────────────
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isCompleted,
                            onCheckedChange = { checked -> onHeadingCheck(topic.id, checked) },
                            colors = CheckboxDefaults.colors(
                                checkedColor = ActiveGreen,
                                uncheckedColor = PostmanOrange
                            )
                        )
                        Text(
                            topic.heading,
                            fontWeight = FontWeight.Bold,
                            color = if (isCompleted) ActiveGreen else ink,
                            fontSize = 14.sp,
                            textDecoration = if (isCompleted) TextDecoration.LineThrough else null,
                            modifier = Modifier.weight(1f)
                        )
                        // Expand / collapse toggle
                        IconButton(
                            onClick = { expandedMap[topic.id] = !isExpanded },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (isExpanded) "Collapse" else "Expand",
                                tint = PostmanOrange,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // ── Expandable sub-topics ────────────────────────────────
                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = expandVertically(),
                        exit = shrinkVertically()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                        ) {
                            HorizontalDivider(
                                color = PostmanOrange.copy(alpha = 0.2f),
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            topic.subTopics.forEach { sub ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .background(PostmanOrange, CircleShape)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        sub,
                                        color = if (isDarkTheme) Color.LightGray else Color(0xFF3A3A3A),
                                        fontSize = 13.sp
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

@Composable
private fun DailyInterviewHub(
    mode: DailyHubMode,
    viewModel: TaskViewModel,
    isDarkTheme: Boolean,
    onMode: (DailyHubMode) -> Unit,
    onDismiss: () -> Unit
) {
    when (mode) {
        DailyHubMode.MENU -> AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = if (isDarkTheme) DarkGrey else Color.White,
            title = { Text("Daily interview question", color = PostmanOrange, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        "Set a question yourself, or view today's BeakAI question and answer.",
                        color = Color.Gray,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onMode(DailyHubMode.SET) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = PostmanOrange)
                    ) { Text("Set question manually") }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onMode(DailyHubMode.VIEW) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PostmanOrange),
                        border = BorderStroke(1.dp, PostmanOrange)
                    ) { Text("View today's question & answer") }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = onDismiss) { Text("Close", color = Color.Gray) } }
        )
        DailyHubMode.SET -> DailyInterviewDialog(
            viewModel = viewModel,
            isDarkTheme = isDarkTheme,
            onDismiss = onDismiss
        )
        DailyHubMode.VIEW -> TodayInterviewDialog(
            viewModel = viewModel,
            isDarkTheme = isDarkTheme,
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun TodayInterviewDialog(
    viewModel: TaskViewModel,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit
) {
    val question by viewModel.todayQuestion.collectAsState()
    val answer by viewModel.todayAnswer.collectAsState()
    val loading by viewModel.todayLoading.collectAsState()
    val showAnswer by viewModel.todayAnswerVisible.collectAsState()
    val ink = if (isDarkTheme) Color.White else Color.Black

    LaunchedEffect(Unit) {
        viewModel.loadTodayInterview()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isDarkTheme) DarkGrey else Color.White,
        title = { Text("Today's interview", color = PostmanOrange, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (loading) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = PostmanOrange, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("BeakAI is preparing today's question...", color = Color.Gray, fontSize = 13.sp)
                    }
                } else {
                    Text("Question", color = PostmanOrange, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(question.ifBlank { "No question yet." }, color = ink, fontSize = 14.sp)
                    Spacer(Modifier.height(14.dp))
                    if (showAnswer) {
                        Text("Answer · BeakAI", color = PostmanOrange, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(answer.ifBlank { "BeakAI did not return an answer." }, color = ink, fontSize = 14.sp)
                    } else {
                        Text("Tap View answer to reveal BeakAI's answer.", color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            if (!loading && !showAnswer) {
                Button(
                    onClick = { viewModel.revealTodayAnswer() },
                    enabled = question.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = PostmanOrange)
                ) { Text("VIEW ANSWER") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close", color = Color.Gray) } }
    )
}

@Composable
private fun DailyInterviewDialog(
    viewModel: TaskViewModel,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit
) {
    val savedQ by viewModel.dailyQuestion.collectAsState()
    val savedA by viewModel.dailyAnswer.collectAsState()
    val savedCustom by viewModel.useCustomDaily.collectAsState()
    val saving by viewModel.isDailySaving.collectAsState()
    var question by remember { mutableStateOf(savedQ) }
    var useCustom by remember { mutableStateOf(savedCustom) }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        containerColor = if (isDarkTheme) DarkGrey else Color.White,
        title = { Text("Daily interview question", color = PostmanOrange, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = useCustom,
                        onCheckedChange = { if (!saving) useCustom = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = PostmanOrange)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Use my question at 6:00 AM", fontSize = 13.sp)
                }
                Text(
                    if (useCustom) "Enter the question. BeakAI generates the answer — you do not type the answer."
                    else "BeakAI will send a different interview question and answer each day at 6:00 AM.",
                    color = Color.Gray,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                if (useCustom) {
                    OutlinedTextField(
                        value = question,
                        onValueChange = { question = it },
                        label = { Text("Question") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !saving,
                        minLines = 2
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("BeakAI answer", color = PostmanOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    if (saving) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = PostmanOrange, strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("BeakAI is writing the answer...", color = Color.Gray, fontSize = 12.sp)
                        }
                    } else if (savedA.isNotBlank()) {
                        Text(savedA, color = if (isDarkTheme) Color.White else Color.Black, fontSize = 13.sp)
                    } else {
                        Text("Save to let BeakAI retrieve the answer.", color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { viewModel.saveDailyInterview(question, useCustom) },
                enabled = !saving && (!useCustom || question.isNotBlank()),
                colors = ButtonDefaults.buttonColors(containerColor = PostmanOrange)
            ) {
                Text(if (saving) "SAVING" else if (useCustom) "GENERATE & SAVE" else "SAVE")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !saving) { Text("Close", color = Color.Gray) } }
    )
}

@Composable
private fun FrequencyChips(
    selected: TaskFrequency,
    isDarkTheme: Boolean,
    onSelect: (TaskFrequency) -> Unit
) {
    val options = listOf(
        TaskFrequency.ONCE to "Once",
        TaskFrequency.DAILY to "Daily",
        TaskFrequency.WEEKLY to "Weekly",
        TaskFrequency.MONTHLY to "Monthly"
    )
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (freq, label) ->
            val on = selected == freq
            FilterChip(
                selected = on,
                onClick = { onSelect(freq) },
                label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = PostmanOrange,
                    selectedLabelColor = Color.White,
                    containerColor = if (isDarkTheme) DarkGrey else Color(0xFFFFF3EE)
                )
            )
        }
    }
}

@Composable
private fun RemainingPopup(task: Task, currentTime: Long, isDarkTheme: Boolean) {
    val start = TaskTimes.startMillis(task)
    val end = TaskTimes.endMillis(task)
    val beforeStart = start > currentTime
    val remaining = if (beforeStart) start - currentTime else end - currentTime
    val label = if (beforeStart) "Starts in" else "Ends in"
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = PostmanOrange),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text("Remaining time", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("${task.title} · $label ${TaskTimes.formatCountdown(remaining)}", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun DrawerItem(label: String, icon: ImageVector, isSelected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(48.dp).clickable { onClick() },
        color = if (isSelected) PostmanOrange.copy(alpha = 0.12f) else Color.Transparent,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = if (isSelected) PostmanOrange else Color.Gray, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(16.dp))
            Text(label, color = if (isSelected) PostmanOrange else Color.Gray, fontSize = 14.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
        }
    }
}

@Composable
fun TaskItemRow(
    task: Task,
    currentTime: Long,
    isDarkTheme: Boolean,
    onDelete: () -> Unit,
    onToggle: (Boolean) -> Unit
) {
    val achieved = task.status == TaskStatus.ACHIEVED
    val expired = task.status == TaskStatus.EXPIRED
    val active = task.status == TaskStatus.ACTIVE
    val strikeColor = when {
        achieved -> ActiveGreen
        expired -> ExpiredRed
        else -> if (isDarkTheme) Color.White else Color.Black
    }
    val start = TaskTimes.startMillis(task)
    val end = TaskTimes.endMillis(task)
    val started = currentTime >= start
    val canAchieve = active && started
    val remainingLabel = if (active) {
        if (!started) "Starts in ${TaskTimes.formatCountdown(start - currentTime)}"
        else "Ends in ${TaskTimes.formatCountdown(end - currentTime)}"
    } else null

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = if (isDarkTheme) DarkGrey else Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, PostmanOrange.copy(alpha = 0.25f))
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (expired) {
                Icon(Icons.Default.Close, "Expired", tint = ExpiredRed, modifier = Modifier.size(28.dp))
            } else {
                Checkbox(
                    checked = achieved,
                    onCheckedChange = if (canAchieve) onToggle else null,
                    enabled = canAchieve,
                    colors = CheckboxDefaults.colors(
                        checkedColor = ActiveGreen,
                        uncheckedColor = PostmanOrange,
                        disabledCheckedColor = ActiveGreen,
                        disabledUncheckedColor = Color.Gray
                    )
                )
            }
            Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                Text(
                    task.title,
                    fontWeight = FontWeight.Bold,
                    color = strikeColor,
                    textDecoration = if (active) null else TextDecoration.LineThrough
                )
                if (task.description.isNotBlank()) {
                    Text(
                        task.description,
                        color = strikeColor.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                        maxLines = 2,
                        textDecoration = if (active) null else TextDecoration.LineThrough
                    )
                }
                val timeLine = if (task.hasEndTime && task.category != TaskCategory.MEETING) {
                    "${TaskTimes.formatAmPm(task.hour, task.minute)} – ${TaskTimes.formatAmPm(task.endHour, task.endMinute)}"
                } else {
                    TaskTimes.formatAmPm(task.hour, task.minute)
                }
                Text(timeLine, color = Color.Gray, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                remainingLabel?.let {
                    Text(it, color = PostmanOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                if (active && !started) {
                    Text(
                        "Achieve is enabled only after start time",
                        color = Color.Gray,
                        fontSize = 10.sp
                    )
                }
                if (achieved) {
                    val completedAt = if (task.lastCompletedTimestamp > 0) {
                        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                            .format(Date(task.lastCompletedTimestamp))
                    } else {
                        "now"
                    }
                    Text("ACHIEVED", color = ActiveGreen, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    Text("Completed at $completedAt", color = ActiveGreen, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
                if (expired) Text("EXPIRED", color = ExpiredRed, fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
            if (active) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, "Delete", tint = Color.Gray, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTaskDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, Int, Int, Int, Int, Boolean, TaskFrequency, TaskCategory, Long) -> Unit,
    initialCategory: TaskCategory,
    initialFrequency: TaskFrequency,
    isDarkTheme: Boolean
) {
    val isMeeting = initialCategory == TaskCategory.MEETING
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var hour by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    var minute by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.MINUTE)) }
    var endHour by remember { mutableIntStateOf((hour + 1) % 24) }
    var endMinute by remember { mutableIntStateOf(minute) }
    var freq by remember { mutableStateOf(initialFrequency) }
    var selectedDate by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var pickingStart by remember { mutableStateOf(true) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDate)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    selectedDate = datePickerState.selectedDateMillis ?: selectedDate
                    showDatePicker = false
                }) { Text("OK", color = PostmanOrange) }
            }
        ) { DatePicker(state = datePickerState, colors = DatePickerDefaults.colors(selectedDayContainerColor = PostmanOrange)) }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = if (pickingStart) hour else endHour,
            initialMinute = if (pickingStart) minute else endMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    if (pickingStart) {
                        hour = timePickerState.hour
                        minute = timePickerState.minute
                    } else {
                        endHour = timePickerState.hour
                        endMinute = timePickerState.minute
                    }
                    showTimePicker = false
                }) { Text("SET", color = PostmanOrange) }
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(if (pickingStart) "Start time (AM/PM)" else "End time (AM/PM)", fontWeight = FontWeight.Bold, color = PostmanOrange)
                    TimePicker(timePickerState, colors = TimePickerDefaults.colors(selectorColor = PostmanOrange))
                }
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isDarkTheme) DarkGrey else Color.White,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Add ${initialCategory.name.lowercase()}", style = MaterialTheme.typography.titleLarge, color = PostmanOrange, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PostmanOrange, focusedLabelColor = PostmanOrange)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PostmanOrange, focusedLabelColor = PostmanOrange)
                )
                Spacer(Modifier.height(16.dp))
                Text("Repeat", fontWeight = FontWeight.Bold)
                Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(TaskFrequency.ONCE to "Once", TaskFrequency.DAILY to "Daily", TaskFrequency.WEEKLY to "Weekly", TaskFrequency.MONTHLY to "Monthly").forEach { (f, label) ->
                        Box(
                            Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(8.dp))
                                .background(if (freq == f) PostmanOrange else if (isDarkTheme) PureBlack else Color(0xFFFFF3EE))
                                .clickable { freq = f },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, color = if (freq == f) Color.White else Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Button(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = if (isDarkTheme) PureBlack else Color(0xFFFFF3EE)),
                    border = BorderStroke(1.dp, PostmanOrange.copy(alpha = 0.4f))
                ) {
                    val df = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                    Text("Date: ${df.format(Date(selectedDate))}", color = PostmanOrange)
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { pickingStart = true; showTimePicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = if (isDarkTheme) PureBlack else Color(0xFFFFF3EE)),
                    border = BorderStroke(1.dp, PostmanOrange.copy(alpha = 0.4f))
                ) {
                    Text(
                        if (isMeeting) "Meeting time: ${TaskTimes.formatAmPm(hour, minute)}"
                        else "Start time: ${TaskTimes.formatAmPm(hour, minute)}",
                        color = PostmanOrange
                    )
                }
                if (!isMeeting) {
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { pickingStart = false; showTimePicker = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = if (isDarkTheme) PureBlack else Color(0xFFFFF3EE)),
                        border = BorderStroke(1.dp, PostmanOrange.copy(alpha = 0.4f))
                    ) {
                        Text("End time: ${TaskTimes.formatAmPm(endHour, endMinute)}", color = PostmanOrange)
                    }
                    Text("Prenotify 5 minutes before start and before end.", color = Color.Gray, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                } else {
                    Text("Prenotify 5 minutes before the meeting. No end time.", color = Color.Gray, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                }
                error?.let { Text(it, color = ExpiredRed, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)) }
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onDismiss, Modifier.weight(1f)) { Text("CANCEL", color = Color.Gray) }
                    Button(
                        onClick = {
                            if (title.isBlank() || desc.isBlank()) {
                                error = "Name and description are required."
                                return@Button
                            }
                            val hasEnd = !isMeeting
                            if (hasEnd) {
                                val start = hour * 60 + minute
                                val end = endHour * 60 + endMinute
                                if (end <= start) {
                                    error = "End time must be after start time."
                                    return@Button
                                }
                            }
                            onConfirm(title, desc, hour, minute, endHour, endMinute, hasEnd, freq, initialCategory, selectedDate)
                        },
                        Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = PostmanOrange)
                    ) { Text("SAVE") }
                }
            }
        },
        confirmButton = {}
    )
}

@Composable
fun ChatView(
    vm: TaskViewModel,
    msgs: List<Pair<String, Boolean>>,
    isLoading: Boolean,
    isDarkTheme: Boolean,
    questions: List<Question>,
    onEditDaily: () -> Unit = {}
) {
    val apiKey by vm.geminiApiKey.collectAsState()
    val modelName by vm.geminiModelName.collectAsState()
    var text by remember { mutableStateOf("") }
    var showKeyDialog by remember { mutableStateOf(false) }
    var tempKey by remember { mutableStateOf(apiKey) }
    var tempModel by remember { mutableStateOf(modelName.ifBlank { GeminiService.CURRENT_FREE_MODEL }) }
    val listState = rememberLazyListState()
    val todayQuestion = questions.firstOrNull()

    LaunchedEffect(Unit) {
        if (apiKey.isBlank()) {
            tempKey = apiKey
            tempModel = modelName.ifBlank { GeminiService.CURRENT_FREE_MODEL }
            showKeyDialog = true
        }
    }
    LaunchedEffect(msgs.size) { if (msgs.isNotEmpty()) listState.animateScrollToItem(msgs.size - 1) }

    if (showKeyDialog) {
        AlertDialog(
            onDismissRequest = { showKeyDialog = false },
            containerColor = if (isDarkTheme) DarkGrey else Color.White,
            title = { Text("Connect BeakAI", color = PostmanOrange, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Your saved API key is used as-is. Model is set to the free-tier ${GeminiService.CURRENT_FREE_MODEL}.", fontSize = 13.sp)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = tempKey,
                        onValueChange = { tempKey = it },
                        label = { Text("API key") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = tempModel,
                        onValueChange = { tempModel = it },
                        label = { Text("Model name") },
                        placeholder = { Text(GeminiService.CURRENT_FREE_MODEL) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.updateGeminiSettings(tempKey, tempModel.ifBlank { GeminiService.CURRENT_FREE_MODEL })
                        showKeyDialog = false
                    },
                    enabled = tempKey.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = PostmanOrange)
                ) { Text("Activate") }
            },
            dismissButton = { TextButton(onClick = { showKeyDialog = false }) { Text("Later", color = Color.Gray) } }
        )
    }

    Column(Modifier.fillMaxSize().padding(16.dp).imePadding()) {
        // ── Header row: topic hint + model + Show Chats + Key & model ──────
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Placement prep · Java, Spring Boot, React, MySQL, DSA, System Design, Microservices", color = Color.Gray, fontSize = 12.sp)
                Text(modelName.ifBlank { GeminiService.CURRENT_FREE_MODEL }, color = PostmanOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            // Show Chats dropdown
            if (msgs.isNotEmpty()) {
                var showChatsMenu by remember { mutableStateOf(false) }
                Box {
                    TextButton(onClick = { showChatsMenu = true }) {
                        Text("Show Chats", color = PostmanOrange)
                    }
                    DropdownMenu(
                        expanded = showChatsMenu,
                        onDismissRequest = { showChatsMenu = false },
                        modifier = Modifier
                            .widthIn(max = 320.dp)
                            .heightIn(max = 400.dp)
                            .background(if (isDarkTheme) DarkGrey else Color.White)
                    ) {
                        Text(
                            "Chat history (${msgs.count { it.second }} messages)",
                            color = PostmanOrange,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                        HorizontalDivider(color = PostmanOrange.copy(alpha = 0.2f))
                        // Group into Q&A pairs: user msg followed by AI msg
                        val pairs = mutableListOf<Pair<String, String>>()
                        var i = 0
                        while (i < msgs.size) {
                            val (mText, isUser) = msgs[i]
                            if (isUser) {
                                val aiReply = msgs.getOrNull(i + 1)?.takeIf { !it.second }?.first ?: ""
                                pairs.add(mText to aiReply)
                                i += if (aiReply.isNotEmpty()) 2 else 1
                            } else {
                                i++
                            }
                        }
                        pairs.forEachIndexed { idx, (q, a) ->
                            DropdownMenuItem(
                                text = {
                                    Column(Modifier.padding(vertical = 4.dp)) {
                                        Text(
                                            "Q: ${q.take(80)}${if (q.length > 80) "…" else ""}",
                                            color = PostmanOrange,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (a.isNotBlank()) {
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                "A: ${a.take(100)}${if (a.length > 100) "…" else ""}",
                                                color = if (isDarkTheme) Color.LightGray else Color.DarkGray,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    text = q
                                    showChatsMenu = false
                                }
                            )
                            if (idx < pairs.size - 1) {
                                HorizontalDivider(color = Color.Gray.copy(alpha = 0.15f))
                            }
                        }
                    }
                }
            }
            TextButton(onClick = {
                tempKey = apiKey
                tempModel = modelName.ifBlank { GeminiService.CURRENT_FREE_MODEL }
                showKeyDialog = true
            }) { Text("Key & model", color = PostmanOrange) }
        }
        TextButton(onClick = onEditDaily) { Text("Edit 6:00 AM question", color = PostmanOrange) }
        todayQuestion?.let { q ->
            Text("6:00 AM drill: ${q.question}", color = Color.Gray, fontSize = 11.sp, modifier = Modifier.padding(vertical = 6.dp), maxLines = 2)
        }
        if (apiKey.isBlank()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Save your API key to activate the chatbot. Free model: ${GeminiService.CURRENT_FREE_MODEL}.", color = Color.Gray, textAlign = TextAlign.Center)
            }
        } else {
            LazyColumn(Modifier.weight(1f), state = listState, verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                items(msgs) { (m, user) ->
                    Box(Modifier.fillMaxWidth(), contentAlignment = if (user) Alignment.CenterEnd else Alignment.CenterStart) {
                        Surface(
                            color = if (user) PostmanOrange else if (isDarkTheme) DarkGrey else Color(0xFFFFF3EE),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.widthIn(max = 300.dp)
                        ) {
                            Text(m, modifier = Modifier.padding(10.dp), color = if (user) Color.White else if (isDarkTheme) Color.White else Color.Black, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = if (isLoading) 0.dp else 0.dp)
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.weight(1f),
                shape = CircleShape,
                placeholder = { Text("Ask a technical / interview question...") },
                enabled = apiKey.isNotBlank() && !isLoading,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PostmanOrange, cursorColor = PostmanOrange)
            )
            Spacer(Modifier.width(4.dp))
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(PostmanOrange, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    LoadingDotsIndicator()
                }
            } else {
                IconButton(
                    onClick = { if (text.isNotBlank()) { vm.askGemini(text); text = "" } },
                    enabled = apiKey.isNotBlank() && text.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            if (apiKey.isNotBlank() && text.isNotBlank()) PostmanOrange
                            else PostmanOrange.copy(alpha = 0.35f),
                            CircleShape
                        )
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
        }
        if (isLoading) {
            Text(
                "BeakAI is thinking...",
                color = PostmanOrange,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

/** Three animated dots shown inside the send button while AI is loading. */
@Composable
private fun LoadingDotsIndicator() {
    val dotCount = 3
    val infiniteTransition = rememberInfiniteTransition(label = "dots")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = dotCount.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until dotCount) {
            val scale by rememberInfiniteTransition(label = "dot$i").animateFloat(
                initialValue = 0.5f,
                targetValue = 1.2f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 500,
                        delayMillis = i * 150,
                        easing = FastOutSlowInEasing
                    ),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "dot${i}scale"
            )
            Box(
                modifier = androidx.compose.ui.Modifier
                    .size((6 * scale).dp)
                    .background(Color.White, CircleShape)
            )
        }
    }
}

// ── Notifications View ─────────────────────────────────────────────────────────

@Composable
private fun NotificationsView(
    questions: List<Question>,
    isDarkTheme: Boolean
) {
    val bg = if (isDarkTheme) PureBlack else Color.White
    val ink = if (isDarkTheme) Color.White else Color(0xFF1A1A1A)
    val dateFormatter = remember { SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    "Daily Interview Questions",
                    color = PostmanOrange,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    modifier = Modifier.padding(bottom = 4.dp, top = 4.dp)
                )
                Text(
                    "All 6:00 AM daily interview questions sent to you, with dates.",
                    color = Color.Gray,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

            if (questions.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.Notifications,
                                contentDescription = null,
                                tint = PostmanOrange.copy(alpha = 0.4f),
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "No notifications yet",
                                color = Color.Gray,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Your daily 6:00 AM interview questions will appear here.",
                                color = Color.Gray,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(questions, key = { it.id }) { q ->
                    var expanded by remember { mutableStateOf(false) }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expanded = !expanded },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDarkTheme) DarkGrey else Color.White
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        border = BorderStroke(1.dp, PostmanOrange.copy(alpha = 0.25f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Notifications,
                                    contentDescription = null,
                                    tint = PostmanOrange,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "6:00 AM · ${dateFormatter.format(Date(q.timestamp))}",
                                    color = PostmanOrange,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.weight(1f))
                                Icon(
                                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (expanded) "Collapse" else "Expand",
                                    tint = Color.Gray,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                q.question.ifBlank { "Interview question" },
                                color = ink,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                lineHeight = 20.sp
                            )
                            AnimatedVisibility(
                                visible = expanded,
                                enter = expandVertically(),
                                exit = shrinkVertically()
                            ) {
                                Column {
                                    Spacer(Modifier.height(10.dp))
                                    HorizontalDivider(color = PostmanOrange.copy(alpha = 0.2f))
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "Answer · BeakAI",
                                        color = PostmanOrange,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        q.answer.ifBlank { "No answer recorded." },
                                        color = if (isDarkTheme) Color.LightGray else Color(0xFF3A3A3A),
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp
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

// Keep LearningListView for backward-compat (used by dsaPatterns from DB, still referenced)
@Composable
fun LearningListView(
    title: String,
    items: List<DsaPattern>,
    isDarkTheme: Boolean,
    onToggle: (DsaPattern) -> Unit
) {
    val grouped = items.groupBy { it.category }
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item {
            Text(title, color = PostmanOrange, fontWeight = FontWeight.Black, fontSize = 18.sp, modifier = Modifier.padding(bottom = 12.dp, top = 4.dp))
        }
        grouped.forEach { (category, rows) ->
            item {
                Text(category, fontWeight = FontWeight.Bold, color = if (isDarkTheme) Color.White else Color.Black, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
            }
            items(rows, key = { it.id }) { item ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Checkbox(
                        checked = item.completed,
                        onCheckedChange = { onToggle(item) },
                        colors = CheckboxDefaults.colors(checkedColor = PostmanOrange)
                    )
                    Text(item.patternName, color = if (isDarkTheme) Color.White else Color.Black)
                }
            }
        }
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    text: String,
    confirm: String,
    isDarkTheme: Boolean,
    confirmColor: Color = PostmanOrange,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isDarkTheme) DarkGrey else Color.White,
        title = { Text(title, color = confirmColor, fontWeight = FontWeight.Bold) },
        text = { Text(text, color = if (isDarkTheme) Color.White else Color.Black) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm, color = confirmColor) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL", color = Color.Gray) } }
    )
}
