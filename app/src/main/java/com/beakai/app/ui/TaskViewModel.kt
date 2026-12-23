package com.beakai.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.beakai.app.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TaskViewModel(private val repository: TaskRepository, private val sessionManager: SessionManager) : ViewModel() {

    private val geminiService = GeminiService(
        apiKeyProvider = { sessionManager.getGeminiApiKey().orEmpty() },
        modelNameProvider = { sessionManager.getGeminiModelName().orEmpty() }
    )

    val tasks: StateFlow<List<Task>> = repository.allTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dsaPatterns: StateFlow<List<DsaPattern>> = repository.dsaPatterns
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val questions: StateFlow<List<Question>> = repository.allQuestions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _chatMessages = MutableStateFlow<List<Pair<String, Boolean>>>(emptyList())
    val chatMessages: StateFlow<List<Pair<String, Boolean>>> = _chatMessages.asStateFlow()

    // Stores only the user prompt titles from past chat sessions (shown in "Show Chats")
    private val _chatHistory = MutableStateFlow<List<String>>(emptyList())
    val chatHistory: StateFlow<List<String>> = _chatHistory.asStateFlow()

    private val _isAILoading = MutableStateFlow(false)
    val isAILoading: StateFlow<Boolean> = _isAILoading.asStateFlow()

    private val _geminiApiKey = MutableStateFlow(sessionManager.getGeminiApiKey().orEmpty())
    val geminiApiKey: StateFlow<String> = _geminiApiKey.asStateFlow()

    private val _geminiModelName = MutableStateFlow(sessionManager.getGeminiModelName().orEmpty())
    val geminiModelName: StateFlow<String> = _geminiModelName.asStateFlow()

    private val _dailyQuestion = MutableStateFlow(sessionManager.getDailyInterviewQuestion())
    val dailyQuestion: StateFlow<String> = _dailyQuestion.asStateFlow()

    private val _dailyAnswer = MutableStateFlow(sessionManager.getDailyInterviewAnswer())
    val dailyAnswer: StateFlow<String> = _dailyAnswer.asStateFlow()

    private val _useCustomDaily = MutableStateFlow(sessionManager.useCustomDailyInterview())
    val useCustomDaily: StateFlow<Boolean> = _useCustomDaily.asStateFlow()

    private val _isDailySaving = MutableStateFlow(false)
    val isDailySaving: StateFlow<Boolean> = _isDailySaving.asStateFlow()

    private val _todayQuestion = MutableStateFlow("")
    val todayQuestion: StateFlow<String> = _todayQuestion.asStateFlow()

    private val _todayAnswer = MutableStateFlow("")
    val todayAnswer: StateFlow<String> = _todayAnswer.asStateFlow()

    private val _todayLoading = MutableStateFlow(false)
    val todayLoading: StateFlow<Boolean> = _todayLoading.asStateFlow()

    private val _todayAnswerVisible = MutableStateFlow(false)
    val todayAnswerVisible: StateFlow<Boolean> = _todayAnswerVisible.asStateFlow()

    private var boundUserEmail: String? = null

    fun onUserSessionStarted(email: String) {
        val normalized = email.lowercase().trim()
        if (boundUserEmail != normalized) {
            boundUserEmail = normalized
            _chatMessages.value = emptyList()
            _chatHistory.value = emptyList()
        }
        _geminiApiKey.value = sessionManager.getGeminiApiKey().orEmpty()
        val resolved = GeminiService.resolveModel(sessionManager.getGeminiModelName().orEmpty())
        if (resolved != sessionManager.getGeminiModelName()) {
            sessionManager.saveGeminiModelName(resolved)
        }
        _geminiModelName.value = resolved
        _dailyQuestion.value = sessionManager.getDailyInterviewQuestion()
        _dailyAnswer.value = sessionManager.getDailyInterviewAnswer()
        _useCustomDaily.value = sessionManager.useCustomDailyInterview()
    }

    /** Called each time the user opens the Chat screen — starts a fresh session. */
    fun startFreshChat() {
        // Save the prompts from the current session into history before clearing
        val currentPrompts = _chatMessages.value.filter { it.second }.map { it.first }
        if (currentPrompts.isNotEmpty()) {
            _chatHistory.value = (currentPrompts + _chatHistory.value).distinct()
        }
        _chatMessages.value = emptyList()
    }

    fun saveDailyInterview(question: String, useCustom: Boolean) {
        viewModelScope.launch {
            _isDailySaving.value = true
            val q = question.trim()
            val answer = if (useCustom && q.isNotBlank()) {
                geminiService.getInterviewAnswer(q)
            } else {
                ""
            }
            sessionManager.saveDailyInterview(q, answer, useCustom)
            _dailyQuestion.value = q
            _dailyAnswer.value = answer
            _useCustomDaily.value = useCustom
            repository.saveDailyInterview(q, answer, useCustom)
            _isDailySaving.value = false
        }
    }

    fun loadTodayInterview() {
        viewModelScope.launch {
            _todayLoading.value = true
            _todayAnswerVisible.value = false
            val cached = sessionManager.getTodayInterviewIfCurrent()
            if (cached != null) {
                _todayQuestion.value = cached.first
                _todayAnswer.value = cached.second
                _todayLoading.value = false
                return@launch
            }
            val question: String
            val answer: String
            if (sessionManager.useCustomDailyInterview() && sessionManager.getDailyInterviewQuestion().isNotBlank()) {
                question = sessionManager.getDailyInterviewQuestion()
                answer = geminiService.getInterviewAnswer(question)
            } else {
                val raw = geminiService.getDailyInterviewQuestion()
                val parts = raw.split("Answer:", ignoreCase = true)
                question = parts.getOrNull(0)?.replace("Question:", "", ignoreCase = true)?.trim()
                    ?: "Daily placement question"
                answer = parts.getOrNull(1)?.trim().orEmpty().ifBlank { raw }
            }
            sessionManager.saveTodayInterview(question, answer)
            repository.insertQuestion(Question(question = question, answer = answer))
            _todayQuestion.value = question
            _todayAnswer.value = answer
            _todayLoading.value = false
        }
    }

    fun revealTodayAnswer() {
        _todayAnswerVisible.value = true
    }

    fun updateGeminiSettings(key: String, modelName: String) {
        val trimmedKey = key.trim()
        val trimmedModel = GeminiService.resolveModel(modelName.trim().ifBlank { GeminiService.CURRENT_FREE_MODEL })
        sessionManager.saveGeminiApiKey(trimmedKey)
        sessionManager.saveGeminiModelName(trimmedModel)
        _geminiApiKey.value = trimmedKey
        _geminiModelName.value = trimmedModel
    }

    fun addTask(
        title: String,
        description: String,
        frequency: TaskFrequency,
        category: TaskCategory,
        hour: Int,
        minute: Int,
        endHour: Int,
        endMinute: Int,
        hasEndTime: Boolean,
        dueDate: Long
    ) {
        viewModelScope.launch {
            val task = Task(
                title = title,
                description = description,
                frequency = frequency,
                category = category,
                hour = hour,
                minute = minute,
                endHour = endHour,
                endMinute = endMinute,
                hasEndTime = hasEndTime,
                dueDate = dueDate,
                lastUpdated = System.currentTimeMillis(),
                status = TaskStatus.ACTIVE
            )
            repository.insert(task)
        }
    }

    fun setTaskCompletion(task: Task, completed: Boolean) {
        if (task.completed) return
        if (!completed) return
        val now = System.currentTimeMillis()
        val liveStatus = TaskTimes.resolveStatus(task, now)
        if (liveStatus != TaskStatus.ACTIVE) return
        if (now < TaskTimes.startMillis(task)) return
        viewModelScope.launch {
            val updatedTask = task.copy(
                completed = true,
                status = TaskStatus.ACHIEVED,
                lastCompletedTimestamp = now,
                lastUpdated = now
            )
            repository.update(updatedTask)
        }
    }

    fun deleteTask(task: Task) {
        if (task.completed) return
        if (TaskTimes.resolveStatus(task, System.currentTimeMillis()) != TaskStatus.ACTIVE) return
        viewModelScope.launch {
            repository.delete(task)
        }
    }

    fun toggleDsaPattern(item: DsaPattern) {
        viewModelScope.launch {
            repository.updateDsaPattern(item.copy(completed = !item.completed))
        }
    }

    fun refreshTasks() {
        repository.refresh()
    }

    suspend fun authenticateUser(email: String, password: String): Result<Unit> {
        return repository.authenticateUser(email, password)
    }

    suspend fun registerUser(email: String, password: String, phone: String = ""): Result<Unit> {
        return repository.registerUser(email, password, phone)
    }

    suspend fun startPasswordReset(context: android.content.Context, email: String, mobile: String): Result<Unit> {
        return repository.startPasswordReset(context, email, mobile)
    }

    suspend fun completePasswordReset(
        email: String,
        mobile: String,
        otp: String,
        newPassword: String,
        confirmPassword: String
    ): Result<Unit> {
        return repository.completePasswordReset(email, mobile, otp, newPassword, confirmPassword)
    }

    fun askGemini(prompt: String) {
        viewModelScope.launch {
            _geminiApiKey.value = sessionManager.getGeminiApiKey().orEmpty()
            _geminiModelName.value = sessionManager.getGeminiModelName().orEmpty()
            val currentMessages = _chatMessages.value.toMutableList()
            currentMessages.add(prompt to true)
            _chatMessages.value = currentMessages

            _isAILoading.value = true
            val response = geminiService.getTechChatResponse(prompt)
            _isAILoading.value = false

            val updatedMessages = _chatMessages.value.toMutableList()
            updatedMessages.add(response to false)
            _chatMessages.value = updatedMessages

            repository.logChatPrompt(prompt, response)
        }
    }
}

class TaskViewModelFactory(private val repository: TaskRepository, private val sessionManager: SessionManager) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TaskViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return TaskViewModel(repository, sessionManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
