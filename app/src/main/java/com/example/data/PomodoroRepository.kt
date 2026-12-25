package com.example.data

import kotlinx.coroutines.flow.Flow

class PomodoroRepository(
    private val taskDao: TaskDao,
    private val sessionDao: SessionDao,
    private val preferences: PomodoroPreferences
) {
    val allTasks: Flow<List<TaskEntity>> = taskDao.getAllTasks()
    val allSessions: Flow<List<SessionEntity>> = sessionDao.getAllSessions()
    val settings = preferences.settings

    fun getSessionsSince(sinceTimestamp: Long): Flow<List<SessionEntity>> {
        return sessionDao.getSessionsSince(sinceTimestamp)
    }

    suspend fun insertTask(task: TaskEntity): Long = taskDao.insertTask(task)

    suspend fun updateTask(task: TaskEntity) = taskDao.updateTask(task)

    suspend fun deleteTask(task: TaskEntity) = taskDao.deleteTask(task)

    suspend fun deleteTaskById(taskId: Long) = taskDao.deleteTaskById(taskId)

    suspend fun deleteCompletedTasks() = taskDao.deleteCompletedTasks()

    suspend fun incrementTaskPomodoro(taskId: Long) = taskDao.incrementPomodoro(taskId)

    suspend fun recordSession(session: SessionEntity): Long = sessionDao.insertSession(session)

    fun updateSettings(newSettings: PomodoroSettings) = preferences.updateSettings(newSettings)
}
