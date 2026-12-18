package com.beakai.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(16.dp))

        // ── Welcome banner ───────────────────────────────────────────────────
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
            text = "Every expert was once a beginner who refused to quit.\n" +
                "Show up today, ask the hard questions, and let BeakAI guide you " +
                "through Java, Spring Boot, React, MySQL, DSA, System Design & Microservices — " +
                "one consistent session at a time. Your dream placement is built question by question. " +
                "Let's start right now!",
            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
            color = muted,
            textAlign = TextAlign.Center,
            lineHeight = 19.sp
        )

        Spacer(Modifier.height(24.dp))

        // ── API key setup card (shown only when no key is configured) ─────────
        if (!hasApiKey) {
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
            Spacer(Modifier.height(16.dp))
        }

        // ── Quick-start suggestion chips ──────────────────────────────────────
        val suggestions = listOf(
            "Explain Spring Boot DI",
            "DSA: Binary Search",
            "React hooks explained",
            "System Design: URL shortener"
        )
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
                        onClick = { if (hasApiKey) onSendPrompt(suggestion) else onSetupApiKey() },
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
                            containerColor = if (hasApiKey) PostmanOrange.copy(alpha = 0.08f)
                                             else Color.Gray.copy(alpha = 0.08f),
                            labelColor = if (hasApiKey) PostmanOrange else Color.Gray
                        ),
                        border = SuggestionChipDefaults.suggestionChipBorder(
                            enabled = true,
                            borderColor = if (hasApiKey) PostmanOrange.copy(alpha = 0.30f)
                                          else Color.Gray.copy(alpha = 0.20f)
                        )
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        Spacer(Modifier.weight(1f))

        // ── Chat input bar ────────────────────────────────────────────────────
        if (!hasApiKey) {
            Text(
                "Configure your API key above to enable the search bar.",
                color = Color.Gray,
                fontSize = 11.sp,
                fontStyle = FontStyle.Italic,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 6.dp)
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
        Spacer(Modifier.height(8.dp))
    }
}
