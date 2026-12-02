package com.example.taskschedulerapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.taskschedulerapp.data.ResumeProfile
import com.example.taskschedulerapp.ui.theme.PostmanOrange

@Composable
fun HomeResumeScreen(isDarkTheme: Boolean) {
    val uri = LocalUriHandler.current
    val ink = if (isDarkTheme) Color.White else Color(0xFF1A1A1A)
    val muted = if (isDarkTheme) Color(0xFFBDBDBD) else Color(0xFF4A4A4A)
    val paper = if (isDarkTheme) Color(0xFF1C1C1C) else Color(0xFFFFFBF7)
    val rule = PostmanOrange.copy(alpha = 0.35f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, rule, RoundedCornerShape(6.dp))
                .background(paper, RoundedCornerShape(6.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                ResumeProfile.NAME.uppercase(),
                color = PostmanOrange,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                letterSpacing = 0.6.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                ResumeProfile.TITLE,
                color = ink,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                ResumeProfile.DEGREE,
                color = muted,
                fontFamily = FontFamily.SansSerif,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                "${ResumeProfile.LOCATION}  ·  ${ResumeProfile.PHONE_DISPLAY}",
                color = muted,
                fontFamily = FontFamily.SansSerif,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { uri.openUri(ResumeProfile.PHONE_URI) }
            )
            Text(
                ResumeProfile.EMAIL,
                color = PostmanOrange,
                fontFamily = FontFamily.SansSerif,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { uri.openUri(ResumeProfile.EMAIL_URI) }
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                ResumeProfile.links.forEachIndexed { index, link ->
                    if (index > 0) Text("  ·  ", color = muted, fontSize = 10.sp)
                    Text(
                        link.label,
                        color = PostmanOrange,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier.clickable { uri.openUri(link.url) }
                    )
                }
            }

            ResumeSection("Career objective", rule)
            Text(
                ResumeProfile.objective,
                color = ink,
                fontFamily = FontFamily.SansSerif,
                fontSize = 10.sp,
                lineHeight = 13.sp
            )

            ResumeSection("Education", rule)
            ResumeProfile.education.forEach {
                Text(
                    "• $it",
                    color = ink,
                    fontFamily = FontFamily.Serif,
                    fontSize = 10.sp,
                    lineHeight = 13.sp
                )
            }

            ResumeSection("Technical skills", rule)
            ResumeProfile.skills.forEach {
                Text(
                    "• $it",
                    color = ink,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    lineHeight = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            ResumeSection("Projects", rule)
            ResumeProfile.projects.forEach {
                Text(
                    "• $it",
                    color = ink,
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 10.sp,
                    lineHeight = 13.sp
                )
            }

            ResumeSection("Certifications · tap Verify", rule)
            ResumeProfile.certificates.forEach { cert ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${cert.title} — ${cert.issuer} (${cert.year})",
                        color = ink,
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 10.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "Verify",
                        color = PostmanOrange,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .clickable { uri.openUri(cert.verifyUrl) }
                    )
                }
            }

            ResumeSection("Achievements", rule)
            ResumeProfile.achievements.forEach {
                Text(
                    "• $it",
                    color = ink,
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 10.sp,
                    lineHeight = 13.sp
                )
            }
        }
    }
}

@Composable
private fun ResumeSection(title: String, rule: Color) {
    Spacer(Modifier.height(8.dp))
    Text(
        title.uppercase(),
        color = PostmanOrange,
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 10.sp,
        letterSpacing = 0.8.sp
    )
    HorizontalDivider(color = rule, thickness = 1.dp, modifier = Modifier.padding(vertical = 3.dp))
}
