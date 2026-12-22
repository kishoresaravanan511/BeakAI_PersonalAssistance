package com.beakai.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beakai.app.ui.theme.PostmanOrange
import java.util.Calendar

// ── Daily rotating quick-topic suggestions (4 topics per day) ─────────────────
private val ALL_QUICK_TOPICS = listOf(
    // Set 0
    listOf("Explain Spring Boot DI", "DSA: Binary Search", "React hooks explained", "System Design: URL shortener"),
    // Set 1
    listOf("Java OOP concepts", "DSA: Two Pointers", "React useState vs useRef", "System Design: Chat app"),
    // Set 2
    listOf("Spring Boot REST APIs", "DSA: Sliding Window", "React useEffect explained", "System Design: Twitter feed"),
    // Set 3
    listOf("Java threads & concurrency", "DSA: Merge Intervals", "Redux vs Context API", "System Design: Rate limiter"),
    // Set 4
    listOf("Spring Security basics", "DSA: Binary Trees", "React memo & useMemo", "System Design: CDN design"),
    // Set 5
    listOf("Microservices vs Monolith", "DSA: Dynamic Programming", "React Router explained", "System Design: Payment system"),
    // Set 6
    listOf("MySQL indexing & tuning", "DSA: Graph BFS/DFS", "React custom hooks", "System Design: Notification service"),
    // Set 7
    listOf("Java Stream API", "DSA: Linked List reversal", "TypeScript with React", "System Design: E-commerce platform"),
    // Set 8
    listOf("Spring Boot JPA/Hibernate", "DSA: Heaps & Priority Queue", "React lazy loading", "System Design: Distributed cache"),
    // Set 9
    listOf("Java Generics", "DSA: Trie data structure", "React testing library", "System Design: File storage service"),
    // Set 10
    listOf("Kafka & event streaming", "DSA: Backtracking", "Next.js SSR vs SSG", "System Design: Search autocomplete"),
    // Set 11
    listOf("Docker & containerization", "DSA: LRU Cache", "React portals & refs", "System Design: Video streaming"),
    // Set 12
    listOf("SOLID design principles", "DSA: Union-Find (DSU)", "GraphQL vs REST", "System Design: Ride-sharing app"),
    // Set 13
    listOf("Spring Boot transactions", "DSA: Topological Sort", "React error boundaries", "System Design: Hotel booking"),
    // Set 14
    listOf("Java memory management", "DSA: Segment Tree", "WebSockets in React", "System Design: Real-time leaderboard")
)

private fun todayQuickTopics(): List<String> {
    val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    return ALL_QUICK_TOPICS[dayOfYear % ALL_QUICK_TOPICS.size]
}

// Daily rotating welcome messages – one per index mod size
private val DAILY_MESSAGES = listOf(
    "Every expert was once a beginner who refused to quit.\n" +
        "Show up today, ask the hard questions, and let BeakAI guide you " +
        "through Java, Spring Boot, React, MySQL, DSA, System Design & Microservices — " +
        "one consistent session at a time. Your dream placement is built question by question. " +
        "Let's start right now!",

    "Consistency beats intensity every single day.\n" +
        "One hour of focused preparation now compounds into confidence on interview day. " +
        "Pick a topic from the bottom bar, ask BeakAI your toughest question, " +
        "and cross it off your list. Small steps, every day.",

    "Your competition is preparing — so are you.\n" +
        "The difference between a dream company and a rejection email is the depth of your prep. " +
        "Drill DSA patterns, revise System Design trade-offs, and practise Spring Boot end-to-end. " +
        "BeakAI is your always-on mentor.",

    "Progress, not perfection.\n" +
        "You don't need to know everything today. Master one concept at a time — " +
        "binary search, then sliding window, then trees. " +
        "Every checked item on your list is proof you are moving forward.",

    "The best time to prepare was yesterday. The second best time is now.\n" +
        "Open the Tasks tab, add today's study goal, and let BeakAI explain anything you're unsure about. " +
        "Microservices, React hooks, SQL optimisation — just ask.",

    "Hard work in private shows up as confidence in public.\n" +
        "Every practice problem you solve now is one less surprise in the interview room. " +
        "Keep your DSA checklist moving, revisit System Design fundamentals, " +
        "and trust your preparation.",

    "Your future self will thank you for the work you do today.\n" +
        "Break your placement goal into daily tasks, track them here, " +
        "and use BeakAI to deepen your understanding. " +
        "One placement-ready question answered every day adds up fast.",

    "Discipline is choosing what you want most over what you want now.\n" +
        "Skip the scroll, open BeakAI, and work through one Java or Spring Boot concept you've been avoiding. " +
        "Clarity comes from practice, not from waiting.",

    "Big goals are just collections of small daily actions.\n" +
        "Your MAANG or product-company offer starts with today's session. " +
        "Open the Study tab, set a 90-minute block, and let BeakAI walk you through the topic step by step.",

    "Champions are built in the quiet hours no one else sees.\n" +
        "While others hesitate, you are here — consistent, curious, and committed. " +
        "Ask BeakAI your interview question for today, review the answer, and move on to the next. " +
        "That is what placement-readiness looks like.",

    "Every concept you master is a door you can open in any interview.\n" +
        "DSA, LLD, HLD, Microservices — none of them are magic, just patterns you learn one at a time. " +
        "Pick one, go deep with BeakAI, and own it.",

    "Momentum is the secret weapon of consistent learners.\n" +
        "Start small today — even 30 focused minutes on a DSA pattern or a System Design concept " +
        "keeps your momentum alive. Use BeakAI to accelerate every session.",

    "The interview room rewards preparation, not luck.\n" +
        "Every mock question you answer, every pattern you recognise, every concept you can explain clearly — " +
        "that is preparation turning into opportunity. Keep going.",

    "You are closer than you think.\n" +
        "Placement is not a single giant leap — it is hundreds of small consistent steps. " +
        "You have already taken one by opening BeakAI today. Take the next one right now.",

    "Learning never exhausts the mind — it ignites it.\n" +
        "Let curiosity drive today's session. Ask BeakAI anything about Java internals, " +
        "React state management, or distributed system trade-offs. " +
        "Every answer you understand is a skill you own for life."
)

private fun todayMessage(): String {
    val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    return DAILY_MESSAGES[dayOfYear % DAILY_MESSAGES.size]
}

@Composable
fun HomeResumeScreen(
    isDarkTheme: Boolean,
    hasApiKey: Boolean,
    onSendPrompt: (String) -> Unit = {},
    onSetupApiKey: () -> Unit = {}
) {
    val bg = if (isDarkTheme) Color(0xFF121212) else Color.White
    val ink = if (isDarkTheme) Color.White else Color(0xFF1A1A1A)
    val muted = if (isDarkTheme) Color(0xFFBDBDBD) else Color(0xFF4A4A4A)
    val uriHandler = LocalUriHandler.current

    var chatInput by remember { mutableStateOf("") }

    // Recalculate message once per composition (changes when date changes on a live device)
    val motivationalMessage = remember { todayMessage() }

    // Dynamic daily quick topics
    val suggestions = remember { todayQuickTopics() }

    // Outer column: fills screen, keeps search bar pinned at bottom above keyboard
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Scrollable content area — grows to fill space above the pinned search bar
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 16.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (hasApiKey) {
                // ── Welcome banner (only shown when API key is configured) ────────
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Welcome to",
                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    color = muted,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "BeakAI Placement Assistance",
                    style = MaterialTheme.typography.headlineSmall.copy(fontStyle = FontStyle.Italic),
                    fontWeight = FontWeight.Black,
                    color = PostmanOrange,
                    textAlign = TextAlign.Center,
                    lineHeight = 30.sp
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = motivationalMessage,
                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    color = muted,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )
                Spacer(Modifier.height(24.dp))

                // ── Quick-start suggestion chips (only shown when API key is configured) ──
                Text(
                    "Quick topics",
                    color = ink,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )
                suggestions.chunked(2).forEach { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { suggestion ->
                            SuggestionChip(
                                onClick = { onSendPrompt(suggestion) },
                                label = {
                                    Text(
                                        suggestion,
                                        fontSize = 11.sp,
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(20.dp),
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = PostmanOrange.copy(alpha = 0.08f),
                                    labelColor = PostmanOrange
                                ),
                                border = SuggestionChipDefaults.suggestionChipBorder(
                                    enabled = true,
                                    borderColor = PostmanOrange.copy(alpha = 0.30f)
                                )
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                // ── API key setup card (only shown when no key is configured) ─────
                Spacer(Modifier.height(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = PostmanOrange.copy(alpha = 0.08f)
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp, PostmanOrange.copy(alpha = 0.35f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            "⚡  Set up your free AI key to begin",
                            fontWeight = FontWeight.Bold,
                            color = PostmanOrange,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "BeakAI uses the Groq API — it's completely free for personal use. " +
                                "Get your key in under a minute:",
                            color = muted,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "1.  Visit ",
                                color = ink,
                                fontSize = 12.sp
                            )
                            Text(
                                "console.groq.com/keys",
                                color = PostmanOrange,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = TextDecoration.Underline,
                                modifier = Modifier.padding(0.dp)
                            )
                            TextButton(
                                onClick = {
                                    try { uriHandler.openUri("https://console.groq.com/keys") } catch (_: Exception) {}
                                },
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                            ) {
                                Text("Open ↗", color = PostmanOrange, fontSize = 11.sp)
                            }
                        }
                        Text(
                            "2.  Click \"Create API Key\" and copy it.",
                            color = ink,
                            fontSize = 12.sp
                        )
                        Text(
                            "3.  Come back and tap \"Set API Key\" below.",
                            color = ink,
                            fontSize = 12.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = onSetupApiKey,
                            colors = ButtonDefaults.buttonColors(containerColor = PostmanOrange),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Set API Key", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }

        // ── Chat input bar — pinned at bottom, always visible above keyboard ──
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(bg)
                .padding(horizontal = 20.dp)
                .padding(bottom = 12.dp, top = 4.dp)
        ) {
            if (!hasApiKey) {
                Text(
                    "Configure your API key above to enable the search bar.",
                    color = Color.Gray,
                    fontSize = 11.sp,
                    fontStyle = FontStyle.Italic,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = chatInput,
                    onValueChange = { chatInput = it },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(28.dp),
                    placeholder = {
                        Text(
                            if (hasApiKey) "Ask BeakAI anything..." else "Set up API key to start…",
                            color = Color.Gray,
                            fontSize = 14.sp
                        )
                    },
                    singleLine = true,
                    enabled = hasApiKey,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PostmanOrange,
                        unfocusedBorderColor = if (hasApiKey) PostmanOrange.copy(alpha = 0.4f)
                                               else Color.Gray.copy(alpha = 0.3f),
                        disabledBorderColor = Color.Gray.copy(alpha = 0.3f),
                        focusedTextColor = ink,
                        unfocusedTextColor = ink,
                        disabledTextColor = Color.Gray,
                        cursorColor = PostmanOrange
                    )
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (chatInput.isNotBlank() && hasApiKey) {
                            onSendPrompt(chatInput)
                            chatInput = ""
                        }
                    },
                    enabled = chatInput.isNotBlank() && hasApiKey,
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            color = if (chatInput.isNotBlank() && hasApiKey) PostmanOrange
                                    else PostmanOrange.copy(alpha = 0.30f),
                            shape = CircleShape
                        )
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
