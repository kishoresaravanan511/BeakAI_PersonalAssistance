package com.example.taskschedulerapp.data

data class ResumeLink(
    val label: String,
    val url: String
)

data class ResumeCertificate(
    val title: String,
    val issuer: String,
    val year: String,
    val verifyUrl: String
)

object ResumeProfile {
    const val NAME = "Kishore Saravanan"
    const val TITLE = "Aspiring Java Full Stack Developer"
    const val DEGREE = "B.E. Computer Science Engineering, 2024–2028"
    const val LOCATION = "Coimbatore, Tamil Nadu"
    const val PHONE_DISPLAY = "+91-8056484395"
    const val PHONE_URI = "tel:+918056484395"
    const val EMAIL = "kishoresaravanan511@gmail.com"
    const val EMAIL_URI = "mailto:kishoresaravanan511@gmail.com"

    val objective =
        "Motivated CSE student with a strong foundation in Java, OOP, and backend development. " +
            "Passionate about scalable software, AI, and Full Stack. Seeking an entry-level Software Engineer role."

    val education = listOf(
        "B.E. CSE · Dr. N.G.P. Institute of Technology, Coimbatore · 2024–2028 · CGPA 8.1/10",
        "Class XII · Kongu Vellalar MHSS, Tirupur · 2024 · 90%",
        "Class X · Kongu Vellalar MHSS, Tirupur · 2022 · 90%"
    )

    val skills = listOf(
        "Languages: Java, Kotlin (Fundamentals)",
        "Web: HTML, CSS, JavaScript, React.js (Fundamentals)",
        "Backend: Spring, Spring Boot, Spring MVC, REST, SOAP, JPA, Hibernate, Maven",
        "Databases: PostgreSQL, MySQL",
        "Tools: Git, GitHub, IntelliJ IDEA, Android Studio, Postman",
        "Core: OOP, Java 8+, Multithreading, DBMS, Computer Networks",
        "AI: Generative AI, Prompt Engineering, AI Fluency (Anthropic)"
    )

    val projects = listOf(
        "GasGuard — IoT gas-leak monitor (Safe / Warning / Risk) with rapid-rise prediction, live dashboard, graphs, and event logs.",
        "Student Management System — Java console CRUD with OOP, Collections, and exception handling.",
        "Jewellery Management System — Java console inventory and customer management with a menu-driven UI."
    )

    val achievements = listOf(
        "260+ coding problems on LeetCode",
        "graVITas 24-hour hackathon, VIT Vellore",
        "Codenych 24-hour hackathon, Erode Sengunthar Engineering College",
        "Active GitHub learner — Java console apps and IoT simulation"
    )

    val links = listOf(
        ResumeLink("LinkedIn", "https://www.linkedin.com/in/kishore-saravanan-java"),
        ResumeLink("GitHub", "https://github.com/kishoresaravanan511"),
        ResumeLink("LeetCode", "https://leetcode.com/kishoresaravanan511"),
        ResumeLink("HackerRank", "https://www.hackerrank.com/kishoresaravanan511")
    )

    val certificates = listOf(
        ResumeCertificate(
            "AI Automation with Claude",
            "Coursera",
            "2026",
            "https://www.coursera.org/account/accomplishments"
        ),
        ResumeCertificate(
            "AI Fluency",
            "Anthropic",
            "2026",
            "https://www.anthropic.com/learn"
        ),
        ResumeCertificate(
            "Java (Basic)",
            "HackerRank",
            "2025",
            "https://www.hackerrank.com/skills-verification/java_basic"
        ),
        ResumeCertificate(
            "SQL (Basic)",
            "HackerRank",
            "2026",
            "https://www.hackerrank.com/skills-verification/sql_basic"
        )
    )
}
