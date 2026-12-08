package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import com.example.data.remote.SchoolAccessConfig
import com.example.data.remote.StudentProfile

class SecureSessionStore(context: Context) {

    private val prefs: SharedPreferences = createEncryptedPrefs(context.applicationContext)

    @Volatile
    private var cachedToken: String? = prefs.getString(KEY_AUTH_TOKEN, null)

    private fun createEncryptedPrefs(context: Context): SharedPreferences {
        return try {
            val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
            EncryptedSharedPreferences.create(
                PREFS_FILE_NAME,
                masterKeyAlias,
                context,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Exception) {
            // Fallback in case Keystore is unavailable in restricted test environments
            context.getSharedPreferences(PREFS_FILE_NAME_FALLBACK, Context.MODE_PRIVATE)
        }
    }

    fun saveSchoolConfig(config: SchoolAccessConfig) {
        prefs.edit()
            .putString(KEY_ACCESS_KEY, config.accessKey)
            .putString(KEY_SERVER_URL, config.serverUrl)
            .putString(KEY_SCHOOL_NAME, config.schoolName)
            .apply()
    }

    fun getSchoolConfig(): SchoolAccessConfig? {
        val accessKey = prefs.getString(KEY_ACCESS_KEY, null) ?: return null
        val serverUrl = prefs.getString(KEY_SERVER_URL, null) ?: return null
        val schoolName = prefs.getString(KEY_SCHOOL_NAME, null).orEmpty()
        if (accessKey.isBlank() || serverUrl.isBlank()) return null
        return SchoolAccessConfig(
            accessKey = accessKey,
            serverUrl = serverUrl,
            schoolName = schoolName
        )
    }

    fun clearSchoolConfig() {
        clearStudentSession()
        prefs.edit()
            .remove(KEY_ACCESS_KEY)
            .remove(KEY_SERVER_URL)
            .remove(KEY_SCHOOL_NAME)
            .apply()
    }

    fun saveStudentSession(token: String, profile: StudentProfile) {
        cachedToken = token
        prefs.edit()
            .putString(KEY_AUTH_TOKEN, token)
            .putLong(KEY_STUDENT_ID, profile.id)
            .putString(KEY_STUDENT_NISN, profile.nisn)
            .putString(KEY_STUDENT_USERNAME, profile.username)
            .putString(KEY_STUDENT_FULL_NAME, profile.fullName)
            .putString(KEY_STUDENT_CLASS_NAME, profile.className)
            .apply()
    }

    fun getAuthToken(): String? {
        return cachedToken ?: prefs.getString(KEY_AUTH_TOKEN, null)
    }

    fun getStudentProfile(): StudentProfile? {
        val id = prefs.getLong(KEY_STUDENT_ID, -1L)
        if (id < 0L) return null
        val nisn = prefs.getString(KEY_STUDENT_NISN, null) ?: return null
        val username = prefs.getString(KEY_STUDENT_USERNAME, null) ?: return null
        val fullName = prefs.getString(KEY_STUDENT_FULL_NAME, null) ?: return null
        val className = prefs.getString(KEY_STUDENT_CLASS_NAME, null) ?: return null
        return StudentProfile(
            id = id,
            nisn = nisn,
            username = username,
            fullName = fullName,
            className = className
        )
    }

    fun clearStudentSession() {
        cachedToken = null
        prefs.edit()
            .remove(KEY_AUTH_TOKEN)
            .remove(KEY_STUDENT_ID)
            .remove(KEY_STUDENT_NISN)
            .remove(KEY_STUDENT_USERNAME)
            .remove(KEY_STUDENT_FULL_NAME)
            .remove(KEY_STUDENT_CLASS_NAME)
            .apply()
    }

    companion object {
        private const val PREFS_FILE_NAME = "myexam_secure_session"
        private const val PREFS_FILE_NAME_FALLBACK = "myexam_secure_session_fallback"
        private const val KEY_ACCESS_KEY = "access_key"
        private const val KEY_SERVER_URL = "server_url"
        private const val KEY_SCHOOL_NAME = "school_name"
        private const val KEY_AUTH_TOKEN = "auth_token"
        private const val KEY_STUDENT_ID = "student_id"
        private const val KEY_STUDENT_NISN = "student_nisn"
        private const val KEY_STUDENT_USERNAME = "student_username"
        private const val KEY_STUDENT_FULL_NAME = "student_full_name"
        private const val KEY_STUDENT_CLASS_NAME = "student_class_name"
    }
}
