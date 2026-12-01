package com.example.taskschedulerapp.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.telephony.SmsManager
import android.util.Log
import com.example.taskschedulerapp.receiver.AlarmScheduler
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class TaskRepository(private val taskDao: TaskDao, private val context: Context) {
    private val firebaseUrl = "https://beakai-default-rtdb.asia-southeast1.firebasedatabase.app"
    
    private var database: DatabaseReference? = null
    private var tasksRef: DatabaseReference? = null
    private var promptsRef: DatabaseReference? = null
    private var dsaRef: DatabaseReference? = null
    private var questionsRef: DatabaseReference? = null
    private var dailyInterviewRef: DatabaseReference? = null
    
    private var tasksListener: ValueEventListener? = null
    private var dsaListener: ValueEventListener? = null
    private var questionsListener: ValueEventListener? = null
    
    private var lastTasksRef: DatabaseReference? = null
    private var lastDsaRef: DatabaseReference? = null

    private var currentSanitizedEmail: String? = null
    private var pendingResetCode: String? = null
    private var pendingResetPhone: String? = null
    private var pendingResetEmail: String? = null
    private var pendingResetExpires: Long = 0L

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e("TaskRepo", "Repository Scope Exception: ${throwable.message}", throwable)
    }
    private val repositoryScope = CoroutineScope(Dispatchers.IO + SupervisorJob() + exceptionHandler)
    private val alarmScheduler = AlarmScheduler(context)
    private val syncMutex = Mutex()

    private fun firebaseAuth(): FirebaseAuth? {
        return try {
            FirebaseAuth.getInstance()
        } catch (e: Exception) {
            Log.e("TaskRepo", "FirebaseAuth unavailable: ${e.message}")
            null
        }
    }

    private val currentUserEmailFlow = MutableStateFlow<String?>(null)

    val allTasks: Flow<List<Task>> = currentUserEmailFlow.flatMapLatest { email ->
        taskDao.getAllTasks(email ?: "")
    }

    val dsaPatterns: Flow<List<DsaPattern>> = currentUserEmailFlow.flatMapLatest { email ->
        taskDao.getAllDsaPatterns(email ?: "")
    }

    val allQuestions: Flow<List<Question>> = taskDao.getAllQuestions()

    init {
        setupFirebase()
    }

    private fun setupFirebase() {
        repositoryScope.launch {
            try {
                val dbInstance = FirebaseDatabase.getInstance(firebaseUrl)
                try {
                    dbInstance.setPersistenceEnabled(true)
                } catch (e: Exception) {}
                database = dbInstance.reference
                
                questionsRef = database?.child("daily_questions")
                questionsRef?.keepSynced(true)
                
                checkConnection()
                listenToQuestionChanges()
                
                currentUserEmailFlow.value?.let { setUserEmail(it) }
            } catch (e: Exception) {
                Log.e("TaskRepo", "Firebase Init Error: ${e.message}")
            }
        }
    }

    fun setUserEmail(email: String) {
        val emailLower = email.lowercase().trim()
        val sanitizedEmail = emailLower.replace(".", "_").replace("@", "_")

        if (currentUserEmailFlow.value != emailLower) {
            currentUserEmailFlow.value = emailLower
        }
        
        val db = database ?: return
        
        if (currentSanitizedEmail == sanitizedEmail && tasksListener != null) return
        
        currentSanitizedEmail = sanitizedEmail
        removeListeners()

        val userRef = db.child("users").child(sanitizedEmail)
        tasksRef = userRef.child("tasks")
        promptsRef = userRef.child("chat_prompts")
        dsaRef = userRef.child("dsa_patterns")
        dailyInterviewRef = userRef.child("daily_interview")
        
        lastTasksRef = tasksRef
        lastDsaRef = dsaRef
        
        tasksRef?.keepSynced(true)
        dsaRef?.keepSynced(true)
        
        listenToFirebaseChanges()
        listenToDsaChanges()
        syncLocalDataToFirebase()
        seedLearningContent()
    }

    private fun removeListeners() {
        tasksListener?.let { lastTasksRef?.removeEventListener(it) }
        dsaListener?.let { lastDsaRef?.removeEventListener(it) }
        tasksListener = null
        dsaListener = null
    }

    fun refresh() {
        currentUserEmailFlow.value?.let { setUserEmail(it) }
    }

    suspend fun registerUser(email: String, password: String, phone: String = ""): Result<Unit> {
        val emailLower = email.lowercase().trim()
        AdminConfig.emailError(emailLower)?.let { return Result.failure(Exception(it)) }
        AdminConfig.passwordError(password)?.let { return Result.failure(Exception(it)) }
        val phoneKey = if (AdminConfig.isAdminEmail(emailLower)) {
            AdminConfig.indianPhoneKey(phone)
        } else {
            AdminConfig.indianPhoneKey(phone)
                ?: return Result.failure(Exception("Enter a valid India-registered mobile number"))
        }
        val auth = firebaseAuth() ?: return Result.failure(Exception("Firebase Auth unavailable"))
        return try {
            auth.createUserWithEmailAndPassword(emailLower, password).await()
            writeUserProfile(emailLower, password, phoneKey)
            setUserEmail(emailLower)
            Result.success(Unit)
        } catch (e: Exception) {
            val already = e.message.orEmpty().contains("already in use", ignoreCase = true) ||
                (e as? com.google.firebase.auth.FirebaseAuthException)?.errorCode == "ERROR_EMAIL_ALREADY_IN_USE"
            if (already) {
                try {
                    auth.signInWithEmailAndPassword(emailLower, password).await()
                    writeUserProfile(emailLower, password, phoneKey)
                    setUserEmail(emailLower)
                    Result.success(Unit)
                } catch (signInError: Exception) {
                    Result.failure(Exception(authMessage(signInError)))
                }
            } else {
                Result.failure(Exception(authMessage(e)))
            }
        }
    }

    suspend fun authenticateUser(email: String, password: String): Result<Unit> {
        val emailLower = email.lowercase().trim()
        AdminConfig.emailError(emailLower)?.let { return Result.failure(Exception(it)) }
        AdminConfig.passwordError(password)?.let { return Result.failure(Exception(it)) }
        val auth = firebaseAuth() ?: return Result.failure(Exception("Firebase Auth unavailable"))
        val db = database
        val sanitizedEmail = emailLower.replace(".", "_").replace("@", "_")
        return try {
            auth.signInWithEmailAndPassword(emailLower, password).await()
            writeUserProfile(emailLower, password, null)
            setUserEmail(emailLower)
            Result.success(Unit)
        } catch (e: Exception) {
            val snapshot = try {
                db?.child("users")?.child(sanitizedEmail)?.child("profile")?.get()?.await()
            } catch (_: Exception) {
                null
            }
            if (snapshot?.exists() == true && snapshot.child("password").getValue(String::class.java) == password) {
                try {
                    auth.signInWithEmailAndPassword(emailLower, password).await()
                } catch (_: Exception) {
                    try {
                        auth.createUserWithEmailAndPassword(emailLower, password).await()
                    } catch (_: Exception) {
                    }
                }
                writeUserProfile(emailLower, password, snapshot.child("phone").getValue(String::class.java))
                setUserEmail(emailLower)
                Result.success(Unit)
            } else {
                Result.failure(Exception(authMessage(e)))
            }
        }
    }

    private suspend fun writeUserProfile(emailLower: String, password: String? = null, phoneKey: String? = null) {
        val db = database ?: return
        val sanitizedEmail = emailLower.replace(".", "_").replace("@", "_")
        val updates = mutableMapOf<String, Any>(
            "email" to emailLower,
            "updatedAt" to ServerValue.TIMESTAMP
        )
        if (!password.isNullOrBlank()) updates["password"] = password
        if (!phoneKey.isNullOrBlank()) updates["phone"] = phoneKey
        try {
            db.child("users").child(sanitizedEmail).child("profile").updateChildren(updates).await()
            if (!phoneKey.isNullOrBlank()) {
                db.child("phone_index").child(phoneKey).setValue(
                    mapOf("email" to emailLower, "userKey" to sanitizedEmail)
                ).await()
            }
        } catch (e: Exception) {
            Log.e("TaskRepo", "Profile write failed: ${e.message}")
        }
    }

    private fun authMessage(e: Exception): String {
        val code = (e as? com.google.firebase.auth.FirebaseAuthException)?.errorCode.orEmpty()
        val msg = e.message.orEmpty()
        return when {
            code == "ERROR_EMAIL_ALREADY_IN_USE" || msg.contains("already in use", true) ->
                "This email is already registered. Login instead."
            code == "ERROR_WEAK_PASSWORD" || msg.contains("6 characters", true) ->
                "Password must be at least 6 characters."
            code == "ERROR_INVALID_EMAIL" ->
                "Enter a valid email address."
            code == "ERROR_USER_NOT_FOUND" || msg.contains("no user record", true) ->
                "No account for this email. Tap Sign Up."
            code == "ERROR_WRONG_PASSWORD" || msg.contains("password is invalid", true) ->
                "Invalid password."
            code == "ERROR_INVALID_CREDENTIAL" || msg.contains("invalid credential", true) ->
                "Email or password is incorrect."
            code == "ERROR_OPERATION_NOT_ALLOWED" || msg.contains("OPERATION_NOT_ALLOWED", true) ->
                "Email sign-up is not enabled on the server yet. Try again shortly."
            else -> e.localizedMessage ?: "Authentication failed"
        }
    }

    private fun syncLocalDataToFirebase() {
        val email = currentUserEmailFlow.value ?: return
        val tRef = tasksRef ?: return
        repositoryScope.launch {
            try {
                val localTasks = taskDao.getAllTasksSync(email)
                localTasks.filter { it.firebaseId.isNullOrBlank() }.forEach { task ->
                    syncMutex.withLock {
                        val latest = taskDao.getTaskById(task.id) ?: task
                        if (!latest.firebaseId.isNullOrBlank()) return@withLock
                        val newRef = tRef.push()
                        val key = newRef.key ?: return@withLock
                        val updatedTask = latest.copy(firebaseId = key, lastUpdated = System.currentTimeMillis())
                        taskDao.updateTask(updatedTask)
                        newRef.setValue(updatedTask.toFirebaseMap())
                    }
                }
            } catch (e: Exception) {
                Log.e("TaskRepo", "Sync to Firebase Error: ${e.message}")
            }
        }
    }

    private fun checkConnection() {
        database?.database?.getReference(".info/connected")?.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val connected = snapshot.getValue(Boolean::class.java) ?: false
                Log.d("TaskRepo", "RTDB Status: ${if(connected) "Connected" else "Offline"}")
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun listenToFirebaseChanges() {
        val email = currentUserEmailFlow.value ?: return
        val tRef = tasksRef ?: return
        
        tasksListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                repositoryScope.launch {
                    syncMutex.withLock {
                        try {
                            val localTasks = taskDao.getAllTasksSync(email)
                            val firebaseKeys = snapshot.children.mapNotNull { it.key }.toSet()

                            snapshot.children.forEach { taskSnapshot ->
                                val firebaseTask = taskSnapshot.parseRemoteTask(email) ?: return@forEach
                                val key = taskSnapshot.key ?: return@forEach
                                val localMatch = localTasks.find { it.firebaseId == key }
                                    ?: localTasks.find { it.logicalKey() == firebaseTask.logicalKey() }
                                val stickyCompleted = firebaseTask.completed || (localMatch?.completed == true)
                                val completedAt = maxOf(
                                    firebaseTask.lastCompletedTimestamp,
                                    localMatch?.lastCompletedTimestamp ?: 0L
                                )

                                if (localMatch == null) {
                                    val toInsert = firebaseTask.copy(
                                        id = 0,
                                        firebaseId = key,
                                        userEmail = email,
                                        completed = stickyCompleted,
                                        status = if (stickyCompleted) TaskStatus.ACHIEVED else firebaseTask.status,
                                        lastCompletedTimestamp = completedAt
                                    )
                                    val id = taskDao.insertTask(toInsert)
                                    alarmScheduler.scheduleAlarm(toInsert.copy(id = id.toInt()))
                                } else {
                                    val updated = firebaseTask.copy(
                                        id = localMatch.id,
                                        firebaseId = key,
                                        userEmail = email,
                                        completed = stickyCompleted,
                                        status = if (stickyCompleted) TaskStatus.ACHIEVED else firebaseTask.status,
                                        lastCompletedTimestamp = if (stickyCompleted && completedAt == 0L) {
                                            localMatch.lastCompletedTimestamp
                                        } else completedAt,
                                        lastUpdated = maxOf(firebaseTask.lastUpdated, localMatch.lastUpdated)
                                    )
                                    val remoteNewer = firebaseTask.lastUpdated > localMatch.lastUpdated
                                    val achievedNeedsPersist = stickyCompleted && !localMatch.completed
                                    val remoteLostAchieved = localMatch.completed && !firebaseTask.completed
                                    val needsFirebaseId = localMatch.firebaseId.isNullOrBlank()
                                    if (remoteNewer || achievedNeedsPersist || remoteLostAchieved || needsFirebaseId) {
                                        taskDao.updateTask(updated)
                                        if (updated.completed) alarmScheduler.cancelAlarm(updated)
                                        else alarmScheduler.scheduleAlarm(updated)
                                    }
                                    if (remoteLostAchieved) {
                                        tRef.child(key).setValue(
                                            localMatch.copy(
                                                completed = true,
                                                status = TaskStatus.ACHIEVED,
                                                lastUpdated = System.currentTimeMillis()
                                            ).toFirebaseMap()
                                        )
                                    }
                                }
                            }

                            if (firebaseKeys.isNotEmpty()) {
                                localTasks.forEach { localTask ->
                                    if (localTask.firebaseId != null && !firebaseKeys.contains(localTask.firebaseId)) {
                                        taskDao.deleteTask(localTask)
                                        alarmScheduler.cancelAlarm(localTask)
                                    }
                                }
                            }
                            dedupeLocalTasks(email)
                        } catch (e: Exception) {
                            Log.e("TaskRepo", "Firebase Sync Listener Error: ${e.message}")
                        }
                    }
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        tRef.addValueEventListener(tasksListener!!)
    }

    private fun listenToDsaChanges() {
        val email = currentUserEmailFlow.value ?: return
        val dRef = dsaRef ?: return
        dsaListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                repositoryScope.launch {
                    try {
                        val patterns = snapshot.children.mapNotNull { snap ->
                            try {
                                val parsed = snap.getValue(DsaPattern::class.java) ?: return@mapNotNull null
                                parsed.copy(
                                    userEmail = email,
                                    completed = snap.readCompletedFlag() || parsed.completed
                                )
                            } catch (_: Exception) {
                                null
                            }
                        }
                        val remoteIds = patterns.map { it.id }.toSet()
                        if (patterns.isNotEmpty()) {
                            taskDao.insertDsaPatterns(patterns)
                            taskDao.getAllDsaPatternsSync(email)
                                .filter { it.id !in remoteIds }
                                .forEach { taskDao.deleteDsaPattern(it) }
                        }
                    } catch (e: Exception) {
                        Log.e("TaskRepo", "DSA sync error: ${e.message}")
                    }
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        dRef.addValueEventListener(dsaListener!!)
    }

    private fun listenToQuestionChanges() {
        questionsListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                repositoryScope.launch {
                    try {
                        val localQuestions = taskDao.getAllQuestionsSync()
                        val remoteKeys = snapshot.children.mapNotNull { it.key }.toSet()
                        snapshot.children.forEach { qSnapshot ->
                            try {
                                val q = qSnapshot.getValue(Question::class.java) ?: return@forEach
                                if (localQuestions.none { it.firebaseId == qSnapshot.key }) {
                                    taskDao.insertQuestion(q.copy(firebaseId = qSnapshot.key))
                                }
                            } catch (_: Exception) {
                            }
                        }
                        localQuestions
                            .filter { it.firebaseId != null && it.firebaseId !in remoteKeys }
                            .forEach { q -> q.firebaseId?.let { taskDao.deleteQuestionByFirebaseId(it) } }
                    } catch (e: Exception) {
                        Log.e("TaskRepo", "Question sync error: ${e.message}")
                    }
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        questionsRef?.addValueEventListener(questionsListener!!)
    }

    private fun seedLearningContent() {
        val email = currentUserEmailFlow.value ?: return
        val dRef = dsaRef
        repositoryScope.launch {
            try {
                val existing = taskDao.getAllDsaPatternsSync(email).map { it.id }.toSet()
                val missing = LearningCatalog.all.filter { it.id !in existing }.map { topic ->
                    DsaPattern(
                        id = topic.id,
                        userEmail = email,
                        category = topic.category,
                        patternName = topic.patternName,
                        completed = false
                    )
                }
                if (missing.isNotEmpty()) {
                    taskDao.insertDsaPatterns(missing)
                    missing.forEach { pattern ->
                        dRef?.child(pattern.id)?.setValue(pattern.toFirebaseMap())
                    }
                }
            } catch (e: Exception) {
                Log.e("TaskRepo", "Learning seed error: ${e.message}")
            }
        }
    }

    suspend fun insert(task: Task): Long {
        val email = currentUserEmailFlow.value ?: ""
        val now = System.currentTimeMillis()
        return syncMutex.withLock {
            val firebaseRef = tasksRef?.push()
            val key = firebaseRef?.key
            val timestampedTask = task.copy(
                lastUpdated = now,
                createdAt = now,
                userEmail = email,
                firebaseId = key
            )
            val id = taskDao.insertTask(timestampedTask)
            val scheduledTime = alarmScheduler.scheduleAlarm(timestampedTask.copy(id = id.toInt()))
            val finalTask = timestampedTask.copy(id = id.toInt(), scheduledTimestamp = scheduledTime)
            taskDao.updateTask(finalTask)
            if (firebaseRef != null && key != null) {
                try {
                    firebaseRef.setValue(finalTask.toFirebaseMap()).await()
                } catch (e: Exception) {
                    Log.e("TaskRepo", "Firebase insert failed: ${e.message}")
                }
            }
            id
        }
    }

    private suspend fun dedupeLocalTasks(email: String) {
        val all = taskDao.getAllTasksSync(email)
        val grouped = all.groupBy { task ->
            task.firebaseId?.takeIf { it.isNotBlank() } ?: task.logicalKey()
        }
        grouped.values.filter { it.size > 1 }.forEach { group ->
            val keep = group.maxWith(
                compareBy<Task> { if (it.completed) 1 else 0 }
                    .thenBy { it.lastUpdated }
                    .thenBy { it.id }
            )
            group.filter { it.id != keep.id }.forEach { extra ->
                taskDao.deleteTask(extra)
                alarmScheduler.cancelAlarm(extra)
            }
        }
    }

    suspend fun updateDsaPattern(pattern: DsaPattern) {
        val email = currentUserEmailFlow.value ?: ""
        val updatedPattern = pattern.copy(userEmail = email)
        taskDao.updateDsaPattern(updatedPattern)
        try {
            dsaRef?.child(pattern.id)?.setValue(updatedPattern.toFirebaseMap())?.await()
        } catch (e: Exception) {
            Log.e("TaskRepo", "DSA update failed: ${e.message}")
        }
    }

    suspend fun saveDailyInterview(question: String, answer: String, useCustom: Boolean) {
        try {
            dailyInterviewRef?.setValue(
                mapOf(
                    "question" to question,
                    "answer" to answer,
                    "useCustom" to useCustom,
                    "updatedAt" to ServerValue.TIMESTAMP
                )
            )?.await()
        } catch (e: Exception) {
            Log.e("TaskRepo", "Daily interview save failed: ${e.message}")
        }
    }

    suspend fun logChatPrompt(prompt: String, response: String) {
        promptsRef?.push()?.setValue(mapOf("prompt" to prompt, "response" to response, "timestamp" to ServerValue.TIMESTAMP))
    }

    suspend fun update(task: Task) {
        val email = currentUserEmailFlow.value ?: ""
        val updatedTask = task.copy(lastUpdated = System.currentTimeMillis(), userEmail = email)
        
        val scheduledTime = if (!updatedTask.completed) alarmScheduler.scheduleAlarm(updatedTask) else 0L
        val taskWithScheduled = updatedTask.copy(scheduledTimestamp = scheduledTime)

        syncMutex.withLock {
            taskDao.updateTask(taskWithScheduled)
        }
        
        if (taskWithScheduled.completed) alarmScheduler.cancelAlarm(taskWithScheduled)
        
        taskWithScheduled.firebaseId?.let {
            try {
                tasksRef?.child(it)?.setValue(taskWithScheduled.toFirebaseMap())?.await()
            } catch (e: Exception) {
                Log.e("TaskRepo", "Firebase update failed: ${e.message}")
            }
        }
    }

    suspend fun delete(task: Task) {
        alarmScheduler.cancelAlarm(task)
        try {
            task.firebaseId?.let { tasksRef?.child(it)?.removeValue()?.await() }
        } catch (e: Exception) {
            Log.e("TaskRepo", "Firebase delete failed: ${e.message}")
        }
        syncMutex.withLock {
            taskDao.deleteTask(task)
        }
    }

    suspend fun insertQuestion(question: Question) {
        val id = taskDao.insertQuestion(question)
        questionsRef?.push()?.let {
            val finalQuestion = question.copy(id = id.toInt(), firebaseId = it.key)
            it.setValue(finalQuestion)
            taskDao.insertQuestion(finalQuestion)
        }
    }

    suspend fun getTaskById(id: Int): Task? = taskDao.getTaskById(id)

    suspend fun startPasswordReset(context: Context, email: String, mobile: String): Result<Unit> {
        val emailLower = email.lowercase().trim()
        AdminConfig.emailError(emailLower)?.let { return Result.failure(Exception(it)) }
        val phoneKey = AdminConfig.indianPhoneKey(mobile)
            ?: return Result.failure(Exception("Enter a valid India-registered mobile number"))
        val db = database ?: return Result.failure(Exception("Firebase not initialized"))
        val code = (100000..999999).random().toString()
        val expiresAt = System.currentTimeMillis() + 5 * 60 * 1000L
        return try {
            db.child("reset_otp").child(phoneKey).setValue(
                mapOf(
                    "code" to code,
                    "email" to emailLower,
                    "expiresAt" to expiresAt
                )
            ).await()
            pendingResetCode = code
            pendingResetPhone = phoneKey
            pendingResetEmail = emailLower
            pendingResetExpires = expiresAt
            sendResetMessages(context, AdminConfig.e164FromPhoneKey(phoneKey), code)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Could not send reset message"))
        }
    }

    suspend fun completePasswordReset(
        email: String,
        mobile: String,
        otp: String,
        newPassword: String,
        confirmPassword: String
    ): Result<Unit> {
        if (newPassword != confirmPassword) {
            return Result.failure(Exception("New password and confirm password do not match"))
        }
        AdminConfig.passwordError(newPassword)?.let { return Result.failure(Exception(it)) }
        val emailLower = email.lowercase().trim()
        val phoneKey = AdminConfig.indianPhoneKey(mobile)
            ?: return Result.failure(Exception("Enter a valid India-registered mobile number"))
        val db = database ?: return Result.failure(Exception("Firebase not initialized"))
        val otpSnap = try {
            db.child("reset_otp").child(phoneKey).get().await()
        } catch (_: Exception) {
            null
        }
        val storedCode = otpSnap?.child("code")?.getValue(String::class.java) ?: pendingResetCode
        val storedEmail = otpSnap?.child("email")?.getValue(String::class.java) ?: pendingResetEmail
        val expiresAt = otpSnap?.child("expiresAt")?.getValue(Long::class.java) ?: pendingResetExpires
        if (storedCode.isNullOrBlank() || storedCode != otp.trim()) {
            return Result.failure(Exception("Invalid OTP"))
        }
        if (System.currentTimeMillis() > expiresAt) {
            return Result.failure(Exception("OTP expired. Request a new one."))
        }
        if (!storedEmail.isNullOrBlank() && storedEmail != emailLower) {
            return Result.failure(Exception("This OTP is not for the entered email"))
        }
        val userKey = emailLower.replace(".", "_").replace("@", "_")
        val profileRef = db.child("users").child(userKey).child("profile")
        val profileSnap = try {
            profileRef.get().await()
        } catch (_: Exception) {
            null
        }
        val registeredPhone = profileSnap?.child("phone")?.getValue(String::class.java)
        if (!registeredPhone.isNullOrBlank() && registeredPhone != phoneKey && registeredPhone != AdminConfig.e164FromPhoneKey(phoneKey)) {
            return Result.failure(Exception("This mobile number is not registered for this email"))
        }
        val oldPassword = profileSnap?.child("password")?.getValue(String::class.java)
        val auth = firebaseAuth() ?: return Result.failure(Exception("Firebase Auth unavailable"))
        try {
            if (!oldPassword.isNullOrBlank()) {
                try {
                    auth.signInWithEmailAndPassword(emailLower, oldPassword).await()
                    auth.currentUser?.updatePassword(newPassword)?.await()
                } catch (_: Exception) {
                    try {
                        auth.signInWithEmailAndPassword(emailLower, newPassword).await()
                    } catch (_: Exception) {
                        try {
                            auth.createUserWithEmailAndPassword(emailLower, newPassword).await()
                        } catch (_: Exception) {
                        }
                    }
                }
            } else {
                try {
                    auth.createUserWithEmailAndPassword(emailLower, newPassword).await()
                } catch (_: Exception) {
                    try {
                        auth.signInWithEmailAndPassword(emailLower, newPassword).await()
                    } catch (_: Exception) {
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("TaskRepo", "Auth password update: ${e.message}")
        }
        try {
            profileRef.updateChildren(
                mapOf(
                    "email" to emailLower,
                    "phone" to phoneKey,
                    "password" to newPassword,
                    "resetCode" to otp.trim(),
                    "updatedAt" to ServerValue.TIMESTAMP
                )
            ).await()
            db.child("phone_index").child(phoneKey).setValue(
                mapOf("email" to emailLower, "userKey" to userKey)
            )
            db.child("reset_otp").child(phoneKey).removeValue()
        } catch (e: Exception) {
            return Result.failure(Exception(e.localizedMessage ?: "Could not save the new password"))
        }
        pendingResetCode = null
        pendingResetPhone = null
        pendingResetEmail = null
        setUserEmail(emailLower)
        return Result.success(Unit)
    }

    private fun sendResetMessages(context: Context, e164: String, otp: String) {
        val body = "BeakAI password reset OTP: $otp. Valid 5 minutes. Open BeakAI, enter OTP, then New Password and Confirm Password."
        try {
            val sms = context.getSystemService(SmsManager::class.java) ?: SmsManager.getDefault()
            sms.sendTextMessage(e164, null, body, null, null)
        } catch (e: Exception) {
            Log.e("TaskRepo", "SMS send failed: ${e.message}")
        }
        try {
            val wa = Uri.parse(
                "https://wa.me/${e164.removePrefix("+")}?text=${Uri.encode(body)}"
            )
            val intent = Intent(Intent.ACTION_VIEW, wa).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e("TaskRepo", "WhatsApp send failed: ${e.message}")
        }
    }

    suspend fun clearLocalData() {
        val email = currentUserEmailFlow.value ?: return
        removeListeners()
        questionsListener?.let { questionsRef?.removeEventListener(it) }
        taskDao.getAllTasksSync(email).forEach { alarmScheduler.cancelAlarm(it) }
        taskDao.deleteAllTasks(email)
        taskDao.deleteAllDsaPatterns(email)
        try {
            firebaseAuth()?.signOut()
        } catch (_: Exception) {
        }
        tasksRef = null
        currentSanitizedEmail = null
        currentUserEmailFlow.value = null
    }
}
