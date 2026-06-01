package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.RatiblyApiService
import com.example.model.TaskItem
import com.example.model.SubTaskItem
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

data class ApiConfig(
    val baseUrl: String = "",
    val apiToken: String = "",
    val fetchTasksEndpoint: String = "tasks",
    val createTaskEndpoint: String = "tasks",
    val autoSync: Boolean = false
)

data class NetworkLog(
    val timestamp: String,
    val method: String,
    val url: String,
    val status: String, // e.g. "SUCCESS (200)" or "FAILED (404)" or "ERROR"
    val durationMs: Long,
    val bodySnippet: String
)

data class UiState(
    val tasks: List<TaskItem> = emptyList(),
    val config: ApiConfig = ApiConfig(),
    val isTestingConnection: Boolean = false,
    val isSyncing: Boolean = false,
    val testConnectionMessage: String? = null,
    val isTestConnectionSuccess: Boolean? = null,
    val logs: List<NetworkLog> = emptyList(),
    val darkThemeMode: String = "system", // "system", "light", "dark"
    val accentColorKey: String = "purple" // "purple", "teal", "amber", "rose", "emerald"
)

class RatiblyViewModel(application: Application) : AndroidViewModel(application) {

    private val sharedPrefs = application.getSharedPreferences("ratibly_prefs", Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    init {
        loadSavedConfigAndTasks()
    }

    private fun loadSavedConfigAndTasks() {
        val baseUrl = sharedPrefs.getString("api_base_url", "https://api.ratibly.online/v1/") ?: "https://api.ratibly.online/v1/"
        val apiToken = sharedPrefs.getString("api_token", "") ?: ""
        val fetchTasksEndpoint = sharedPrefs.getString("endpoint_fetch", "tasks") ?: "tasks"
        val createTaskEndpoint = sharedPrefs.getString("endpoint_create", "tasks") ?: "tasks"
        val autoSync = sharedPrefs.getBoolean("auto_sync", false)
        val darkThemeMode = sharedPrefs.getString("dark_theme_mode", "system") ?: "system"
        val accentColorKey = sharedPrefs.getString("accent_color_key", "purple") ?: "purple"

        val config = ApiConfig(
            baseUrl = baseUrl,
            apiToken = apiToken,
            fetchTasksEndpoint = fetchTasksEndpoint,
            createTaskEndpoint = createTaskEndpoint,
            autoSync = autoSync
        )

        // Generate some elegant initial Arabic task examples so the user has fully-styled data on first open
        val tasksJson = sharedPrefs.getString("tasks_list_json", null)
        val initialTasks = if (tasksJson != null) {
            try {
                val listType = com.squareup.moshi.Types.newParameterizedType(List::class.java, TaskItem::class.java)
                val adapter = moshi.adapter<List<TaskItem>>(listType)
                adapter.fromJson(tasksJson) ?: emptyList()
            } catch (e: Exception) {
                fallbackTasks()
            }
        } else {
            fallbackTasks()
        }

        _uiState.update { 
            it.copy(
                config = config, 
                tasks = initialTasks, 
                darkThemeMode = darkThemeMode,
                accentColorKey = accentColorKey
            ) 
        }
        saveTasksToLocalPrefs(initialTasks)
    }

    fun updateDarkThemeMode(mode: String) {
        _uiState.update { it.copy(darkThemeMode = mode) }
        sharedPrefs.edit().putString("dark_theme_mode", mode).apply()
    }

    fun updateAccentColorKey(key: String) {
        _uiState.update { it.copy(accentColorKey = key) }
        sharedPrefs.edit().putString("accent_color_key", key).apply()
    }

    private fun fallbackTasks(): List<TaskItem> {
        return listOf(
            TaskItem(
                id = UUID.randomUUID().toString(),
                title = "تهيئة لوحة تحكم رتبلي",
                description = "تفعيل التطبيق وربطه بالروابط البرمجية (API)",
                priority = "High",
                category = "⚙️ تقني",
                dueDate = getRelativeDate(0),
                isCompleted = true,
                synced = false
            ),
            TaskItem(
                id = UUID.randomUUID().toString(),
                title = "اختبار الاتصال بالخادم",
                description = "استخدام زر اختبار الاتصال للتحقق من صلاحية مفاتيح الربط",
                priority = "High",
                category = "⚙️ تقني",
                dueDate = getRelativeDate(1),
                isCompleted = false,
                synced = false
            ),
            TaskItem(
                id = UUID.randomUUID().toString(),
                title = "مراجعة المهام والجدولة",
                description = "تنظيم المهام الأسبوعية للموقع رتبلي اونلاين",
                priority = "Medium",
                category = "💡 عام",
                dueDate = getRelativeDate(3),
                isCompleted = false,
                synced = false
            )
        )
    }

    private fun getRelativeDate(days: Int): String {
        val sdf = SimpleDateFormat("dd MMMM yyyy", Locale("ar"))
        val calendar = java.util.Calendar.getInstance()
        calendar.add(java.util.Calendar.DAY_OF_YEAR, days)
        return sdf.format(calendar.time)
    }

    // Update dynamic config properties
    fun updateConfig(newConfig: ApiConfig) {
        _uiState.update { it.copy(config = newConfig) }
        sharedPrefs.edit().apply {
            putString("api_base_url", newConfig.baseUrl)
            putString("api_token", newConfig.apiToken)
            putString("endpoint_fetch", newConfig.fetchTasksEndpoint)
            putString("endpoint_create", newConfig.createTaskEndpoint)
            putBoolean("auto_sync", newConfig.autoSync)
            apply()
        }
    }

    // Local Tasks functions
    fun addTask(title: String, description: String, priority: String, category: String = "💡 عام", dueDate: String = "") {
        val dateValue = dueDate.ifBlank { getRelativeDate(0) }
        val newTask = TaskItem(
            id = UUID.randomUUID().toString(),
            title = title,
            description = description,
            priority = priority,
            category = category,
            dueDate = dateValue,
            isCompleted = false,
            synced = false
        )
        val updatedList = _uiState.value.tasks + newTask
        _uiState.update { it.copy(tasks = updatedList) }
        saveTasksToLocalPrefs(updatedList)

        // Auto Sync if enabled
        if (_uiState.value.config.autoSync) {
            syncSingleTaskToServer(newTask)
        }
    }

    fun toggleTaskCompletion(taskId: String) {
        val updatedList = _uiState.value.tasks.map {
            if (it.id == taskId) {
                val nextState = !it.isCompleted
                it.copy(isCompleted = nextState, synced = false) // Mark unsynced on modification
            } else it
        }
        _uiState.update { it.copy(tasks = updatedList) }
        saveTasksToLocalPrefs(updatedList)
    }

    fun deleteTask(taskId: String) {
        val updatedList = _uiState.value.tasks.filterNot { it.id == taskId }
        _uiState.update { it.copy(tasks = updatedList) }
        saveTasksToLocalPrefs(updatedList)
    }

    fun editTask(taskId: String, newTitle: String, newDescription: String, newPriority: String, newCategory: String, newDueDate: String) {
        val dateValue = newDueDate.ifBlank { getRelativeDate(0) }
        val updatedList = _uiState.value.tasks.map {
            if (it.id == taskId) {
                val updatedTask = it.copy(
                    title = newTitle,
                    description = newDescription,
                    priority = newPriority,
                    category = newCategory,
                    dueDate = dateValue,
                    synced = false
                )
                if (_uiState.value.config.autoSync) {
                    syncSingleTaskToServer(updatedTask)
                }
                updatedTask
            } else it
        }
        _uiState.update { it.copy(tasks = updatedList) }
        saveTasksToLocalPrefs(updatedList)
    }

    fun addSubTask(taskId: String, subTitle: String) {
        if (subTitle.isBlank()) return
        val updatedList = _uiState.value.tasks.map { task ->
            if (task.id == taskId) {
                val newSub = SubTaskItem(
                    id = UUID.randomUUID().toString(),
                    title = subTitle,
                    isCompleted = false
                )
                task.copy(subtasks = task.subtasks + newSub, synced = false)
            } else task
        }
        _uiState.update { it.copy(tasks = updatedList) }
        saveTasksToLocalPrefs(updatedList)
    }

    fun toggleSubTask(taskId: String, subTaskId: String) {
        val updatedList = _uiState.value.tasks.map { task ->
            if (task.id == taskId) {
                val updatedSubs = task.subtasks.map { sub ->
                    if (sub.id == subTaskId) sub.copy(isCompleted = !sub.isCompleted) else sub
                }
                task.copy(subtasks = updatedSubs, synced = false)
            } else task
        }
        _uiState.update { it.copy(tasks = updatedList) }
        saveTasksToLocalPrefs(updatedList)
    }

    fun deleteSubTask(taskId: String, subTaskId: String) {
        val updatedList = _uiState.value.tasks.map { task ->
            if (task.id == taskId) {
                val updatedSubs = task.subtasks.filterNot { it.id == subTaskId }
                task.copy(subtasks = updatedSubs, synced = false)
            } else task
        }
        _uiState.update { it.copy(tasks = updatedList) }
        saveTasksToLocalPrefs(updatedList)
    }

    fun addFocusMinutes(taskId: String, minutes: Int) {
        val updatedList = _uiState.value.tasks.map { task ->
            if (task.id == taskId) {
                task.copy(totalFocusMinutes = task.totalFocusMinutes + minutes, synced = false)
            } else task
        }
        _uiState.update { it.copy(tasks = updatedList) }
        saveTasksToLocalPrefs(updatedList)
    }

    private fun saveTasksToLocalPrefs(list: List<TaskItem>) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val listType = com.squareup.moshi.Types.newParameterizedType(List::class.java, TaskItem::class.java)
                val adapter = moshi.adapter<List<TaskItem>>(listType)
                val json = adapter.toJson(list)
                sharedPrefs.edit().putString("tasks_list_json", json).apply()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // Create a dynamic Retrofit instance pointing to whatever URL the user specified!
    private fun createDynamicApiService(customBaseUrl: String): RatiblyApiService? {
        val cleanUrl = if (customBaseUrl.endsWith("/")) customBaseUrl else "$customBaseUrl/"
        return try {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            }
            val okHttpClient = OkHttpClient.Builder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(5, TimeUnit.SECONDS)
                .addInterceptor(logging)
                .build()

            Retrofit.Builder()
                .baseUrl(cleanUrl)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(RatiblyApiService::class.java)
        } catch (e: Exception) {
            addLog("STDL", cleanUrl, "SETUP_FAILED", 0, "أخطاء في تهيئة العنوان: ${e.message}")
            null
        }
    }

    // Test API Connection
    fun testApiConnection() {
        val config = _uiState.value.config
        if (config.baseUrl.isBlank()) {
            _uiState.update {
                it.copy(
                    testConnectionMessage = "الرجاء إدخال عنوان خادم الـ API أولاً",
                    isTestConnectionSuccess = false
                )
            }
            return
        }

        _uiState.update { it.copy(isTestingConnection = true, testConnectionMessage = null, isTestConnectionSuccess = null) }

        viewModelScope.launch(Dispatchers.IO) {
            val startTime = System.currentTimeMillis()
            val apiService = createDynamicApiService(config.baseUrl)
            if (apiService == null) {
                _uiState.update {
                    it.copy(
                        isTestingConnection = false,
                        testConnectionMessage = "فشل إنشاء محاكي الاتصال، تأكد من صحة الرابط",
                        isTestConnectionSuccess = false
                    )
                }
                return@launch
            }

            try {
                val authHeader = if (config.apiToken.isNotBlank()) "Bearer ${config.apiToken}" else null
                
                // Let's resolve the path
                val fullTestUrl = if (config.baseUrl.endsWith("/")) {
                    "${config.baseUrl}${config.fetchTasksEndpoint}"
                } else {
                    "${config.baseUrl}/${config.fetchTasksEndpoint}"
                }

                val response = apiService.fetchTasksFromUrl(fullTestUrl, authHeader)
                val duration = System.currentTimeMillis() - startTime

                if (response.isSuccessful) {
                    val taskCount = response.body()?.size ?: 0
                    addLog("GET", fullTestUrl, "SUCCESS (${response.code()})", duration, "نجح الاتصال بالخادم. عدد المهام المتوفرة: $taskCount")
                    _uiState.update {
                        it.copy(
                            isTestingConnection = false,
                            testConnectionMessage = "تم الاتصال بنجاح! خادم رتبلي مستجيب (تم جلب $taskCount مهمة)",
                            isTestConnectionSuccess = true
                        )
                    }
                } else {
                    val errorBody = response.errorBody()?.string() ?: "بدون تفاصيل"
                    addLog("GET", fullTestUrl, "FAIL (${response.code()})", duration, "رد الخادم: $errorBody")
                    _uiState.update {
                        it.copy(
                            isTestingConnection = false,
                            testConnectionMessage = "تم الاتصال بالخادم ولكن برمز خطأ: ${response.code()}",
                            isTestConnectionSuccess = false
                        )
                    }
                }
            } catch (e: Exception) {
                val duration = System.currentTimeMillis() - startTime
                addLog("GET", config.baseUrl, "EXCEPTION", duration, "حدث خطأ أثناء الاتصال بالخادم: ${e.localizedMessage}")
                _uiState.update {
                    it.copy(
                        isTestingConnection = false,
                        testConnectionMessage = "تعذر الوصول للملقب: ${e.localizedMessage}",
                        isTestConnectionSuccess = false
                    )
                }
            }
        }
    }

    // Sync all unsynced tasks or load from server
    fun syncWithServer() {
        val config = _uiState.value.config
        if (config.baseUrl.isBlank()) {
            _uiState.update {
                it.copy(
                    testConnectionMessage = "أدخل عنوان الـ API لتمكين المزامنة",
                    isTestConnectionSuccess = false
                )
            }
            return
        }

        _uiState.update { it.copy(isSyncing = true) }

        viewModelScope.launch(Dispatchers.IO) {
            val apiService = createDynamicApiService(config.baseUrl)
            if (apiService == null) {
                _uiState.update { it.copy(isSyncing = false) }
                return@launch
            }

            val authHeader = if (config.apiToken.isNotBlank()) "Bearer ${config.apiToken}" else null
            
            // 1. Fetch Remote tasks and merge
            val fetchUrl = if (config.baseUrl.endsWith("/")) {
                "${config.baseUrl}${config.fetchTasksEndpoint}"
            } else {
                "${config.baseUrl}/${config.fetchTasksEndpoint}"
            }

            try {
                val startTime = System.currentTimeMillis()
                val response = apiService.fetchTasksFromUrl(fetchUrl, authHeader)
                val duration = System.currentTimeMillis() - startTime

                if (response.isSuccessful) {
                    val remoteTasks = response.body() ?: emptyList()
                    addLog("GET", fetchUrl, "SUCCESS (${response.code()})", duration, "تم جلب ${remoteTasks.size} مهمة من الخادم وتحديث القائمة المحلية.")
                    
                    // Simple intelligent merge: keep all unique IDs from remote, and all local unsynced IDs
                    val localUnsynced = _uiState.value.tasks.filter { !it.synced }
                    val remoteSynced = remoteTasks.map { it.copy(synced = true) }
                    
                    val combinedList = (remoteSynced + localUnsynced).distinctBy { it.id }
                    _uiState.update { it.copy(tasks = combinedList, isSyncing = false) }
                    saveTasksToLocalPrefs(combinedList)
                } else {
                    addLog("GET", fetchUrl, "FAIL (${response.code()})", duration, "تعذر المزامنة مع الخادم. رمز الخطأ: ${response.code()}")
                    
                    // Execute upload of unsynced anyway if server was partially responsive or auth completed
                    uploadUnsyncedTasks(apiService, config, authHeader)
                    _uiState.update { it.copy(isSyncing = false) }
                }
            } catch (e: Exception) {
                addLog("GET", fetchUrl, "EXCEPTION", 0, "مشكلة اتصال أثناء المزامنة: ${e.localizedMessage}")
                _uiState.update { it.copy(isSyncing = false) }
            }
        }
    }

    private suspend fun uploadUnsyncedTasks(
        apiService: RatiblyApiService,
        config: ApiConfig,
        authHeader: String?
    ) {
        val unsyncedList = _uiState.value.tasks.filter { !it.synced }
        val createUrl = if (config.baseUrl.endsWith("/")) {
            "${config.baseUrl}${config.createTaskEndpoint}"
        } else {
            "${config.baseUrl}/${config.createTaskEndpoint}"
        }

        if (unsyncedList.isEmpty()) return

        addLog("SYNC", createUrl, "STARTING", 0, "جاري رفع ${unsyncedList.size} مهمة لم يتم مزامنتها بعد...")

        var syncCount = 0
        val updatedTasks = _uiState.value.tasks.toMutableList()

        for (task in unsyncedList) {
            try {
                val response = apiService.postTaskToUrl(createUrl, authHeader, task)
                if (response.isSuccessful) {
                    syncCount++
                    // Mark task as synced
                    val idx = updatedTasks.indexOfFirst { it.id == task.id }
                    if (idx != -1) {
                        updatedTasks[idx] = task.copy(synced = true)
                    }
                }
            } catch (e: Exception) {
                // Ignore single task errors
            }
        }

        if (syncCount > 0) {
            _uiState.update { it.copy(tasks = updatedTasks) }
            saveTasksToLocalPrefs(updatedTasks)
            addLog("POST", createUrl, "PARTIAL_SYNC", 0, "تم رفع $syncCount مهمة بنجاح إلى رتبلي اونلاين.")
        }
    }

    private fun syncSingleTaskToServer(task: TaskItem) {
        val config = _uiState.value.config
        viewModelScope.launch(Dispatchers.IO) {
            val apiService = createDynamicApiService(config.baseUrl) ?: return@launch
            val authHeader = if (config.apiToken.isNotBlank()) "Bearer ${config.apiToken}" else null
            val createUrl = if (config.baseUrl.endsWith("/")) {
                "${config.baseUrl}${config.createTaskEndpoint}"
            } else {
                "${config.baseUrl}/${config.createTaskEndpoint}"
            }

            try {
                val response = apiService.postTaskToUrl(createUrl, authHeader, task)
                if (response.isSuccessful) {
                    val updatedList = _uiState.value.tasks.map {
                        if (it.id == task.id) it.copy(synced = true) else it
                    }
                    _uiState.update { it.copy(tasks = updatedList) }
                    saveTasksToLocalPrefs(updatedList)
                    addLog("POST", createUrl, "SUCCESS (${response.code()})", 0, "مزامنة تلقائية ناجحة للمهمة الجديدة: ${task.title}")
                }
            } catch (e: Exception) {
                addLog("POST", createUrl, "AUTO_SYNC_FAILED", 0, "فشلت المزامنة التلقائية للمهمة: ${e.message}")
            }
        }
    }

    // Helper to log network activity
    private fun addLog(method: String, url: String, status: String, duration: Long, body: String) {
        val sdf = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault())
        val log = NetworkLog(
            timestamp = sdf.format(Date()),
            method = method,
            url = url,
            status = status,
            durationMs = duration,
            bodySnippet = body
        )
        _uiState.update {
            val newLogs = (listOf(log) + it.logs).take(30) // Keep last 30 logs
            it.copy(logs = newLogs)
        }
    }

    fun clearLogs() {
        _uiState.update { it.copy(logs = emptyList()) }
    }
}
