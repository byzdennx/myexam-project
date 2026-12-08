package com.example.data.repository

import android.os.Build
import com.example.data.local.SecureSessionStore
import com.example.data.remote.ApiErrorResponse
import com.example.data.remote.HeartbeatRequest
import com.example.data.remote.HeartbeatResponse
import com.example.data.remote.JoinExamRequest
import com.example.data.remote.JoinExamResponse
import com.example.data.remote.NetworkModule
import com.example.data.remote.SchoolAccessConfig
import com.example.data.remote.StudentLoginRequest
import com.example.data.remote.StudentLoginResponse
import com.example.data.remote.SubmitExamRequest
import com.example.data.remote.SubmitExamResponse
import com.example.data.remote.VerifyAccessKeyRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Response
import java.io.IOException

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val message: String, val code: Int? = null) : ApiResult<Nothing>()
}

class ExamRepository(
    private val sessionStore: SecureSessionStore,
    private val networkModule: NetworkModule
) {

    fun getSavedSchoolConfig(): SchoolAccessConfig? = sessionStore.getSchoolConfig()

    fun getSavedAuthToken(): String? = sessionStore.getAuthToken()

    fun getSavedStudentProfile() = sessionStore.getStudentProfile()

    fun clearSchoolConfig() {
        sessionStore.clearSchoolConfig()
    }

    fun clearStudentSession() {
        sessionStore.clearStudentSession()
    }

    fun buildDeviceInfo(): String {
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        val deviceName = if (model.startsWith(manufacturer, ignoreCase = true)) {
            model
        } else {
            "$manufacturer $model".trim()
        }
        return "Android ${Build.VERSION.RELEASE} · ${deviceName.ifBlank { "Perangkat Android" }}"
    }

    /**
     * Layar 1:
     * 1) Ambil daftar / data key & url dari https://myexam-urlandkey.vercel.app/api/views?keys=
     * 2) Cocokkan access_key yang dimasukkan siswa untuk mendapatkan url server sekolah
     * 3) Verifikasi kembali ke endpoint POST /api/auth/verify-access-key pada server sekolah tersebut
     */
    suspend fun verifySchoolAccessKey(rawKey: String): ApiResult<SchoolAccessConfig> =
        withContext(Dispatchers.IO) {
            val cleanKey = rawKey.trim()
            if (cleanKey.isEmpty()) {
                return@withContext ApiResult.Error("Kode akses sekolah wajib diisi.")
            }

            val registryMatch = fetchAccessEntryFromRegistry(cleanKey)
                ?: return@withContext ApiResult.Error(
                    "Kode akses sekolah tidak ditemukan atau server direktori tidak dapat dijangkau."
                )

            if (registryMatch.url.isBlank()) {
                return@withContext ApiResult.Error(
                    "URL server sekolah untuk kode akses tersebut tidak tersedia."
                )
            }

            val normalizedUrl = networkModule.normalizeBaseUrl(registryMatch.url)
            return@withContext try {
                val api = networkModule.getServerApi(normalizedUrl)
                val response = api.verifyAccessKey(VerifyAccessKeyRequest(accessKey = cleanKey))
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null && body.valid) {
                        val finalUrl = body.domainUrl?.takeIf { it.isNotBlank() } ?: normalizedUrl
                        val finalSchool = body.schoolName?.takeIf { it.isNotBlank() }
                            ?: registryMatch.schoolName.ifBlank { "Sekolah Terverifikasi" }
                        val config = SchoolAccessConfig(
                            accessKey = cleanKey,
                            serverUrl = networkModule.normalizeBaseUrl(finalUrl),
                            schoolName = finalSchool
                        )
                        sessionStore.saveSchoolConfig(config)
                        ApiResult.Success(config)
                    } else {
                        ApiResult.Error(
                            body?.error ?: "Kode akses sekolah tidak valid.",
                            response.code()
                        )
                    }
                } else {
                    ApiResult.Error(
                        parseErrorMessage(response, "Kode akses sekolah tidak valid."),
                        response.code()
                    )
                }
            } catch (e: IOException) {
                ApiResult.Error("Gagal terhubung ke server sekolah (${e.localizedMessage ?: "koneksi terputus"}).")
            } catch (e: Exception) {
                ApiResult.Error("Terjadi kesalahan saat verifikasi: ${e.localizedMessage ?: "tidak diketahui"}")
            }
        }

    private data class RegistryMatch(val url: String, val schoolName: String)

    private fun fetchAccessEntryFromRegistry(accessKey: String): RegistryMatch? {
        val request = Request.Builder()
            .url(NetworkModule.ACCESS_REGISTRY_URL)
            .get()
            .build()

        return try {
            networkModule.registryHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val rawBody = response.body?.string()?.trim().orEmpty()
                if (rawBody.isEmpty()) return null
                parseRegistryJson(rawBody, accessKey)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseRegistryJson(rawBody: String, targetKey: String): RegistryMatch? {
        if (rawBody.startsWith("[")) {
            val array = JSONArray(rawBody)
            return findMatchInArray(array, targetKey)
        }

        if (rawBody.startsWith("{")) {
            val obj = JSONObject(rawBody)

            // Check direct object first
            matchObject(obj, targetKey)?.let { return it }

            // Check wrapped arrays in common keys
            val candidateArrayKeys = listOf("data", "keys", "views", "items", "results", "records")
            for (key in candidateArrayKeys) {
                val arr = obj.optJSONArray(key)
                if (arr != null) {
                    findMatchInArray(arr, targetKey)?.let { return it }
                }
            }

            // Check if object is a map keyed by access_key -> { "url": "..." } or string url
            val directKeyMatch = obj.keys().asSequence().firstOrNull {
                it.equals(targetKey, ignoreCase = true)
            }
            if (directKeyMatch != null) {
                val nestedObj = obj.optJSONObject(directKeyMatch)
                if (nestedObj != null) {
                    val url = extractUrl(nestedObj)
                    if (url.isNotBlank()) {
                        return RegistryMatch(url = url, schoolName = extractSchoolName(nestedObj))
                    }
                } else {
                    val directUrl = obj.optString(directKeyMatch, "").trim()
                    if (directUrl.startsWith("http", ignoreCase = true)) {
                        return RegistryMatch(url = directUrl, schoolName = "")
                    }
                }
            }
        }
        return null
    }

    private fun findMatchInArray(array: JSONArray, targetKey: String): RegistryMatch? {
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            matchObject(item, targetKey)?.let { return it }
        }
        return null
    }

    private fun matchObject(obj: JSONObject, targetKey: String): RegistryMatch? {
        val candidateKey = listOf("access_key", "accessKey", "key", "code")
            .firstNotNullOfOrNull { field ->
                obj.optString(field, "").trim().takeIf { it.isNotEmpty() }
            } ?: return null

        if (!candidateKey.equals(targetKey, ignoreCase = true)) {
            return null
        }

        val url = extractUrl(obj)
        if (url.isBlank()) return null
        return RegistryMatch(
            url = url,
            schoolName = extractSchoolName(obj)
        )
    }

    private fun extractUrl(obj: JSONObject): String {
        return listOf("url", "domain_url", "server_url", "serverUrl", "base_url")
            .firstNotNullOfOrNull { field ->
                obj.optString(field, "").trim().takeIf { it.isNotEmpty() }
            }.orEmpty()
    }

    private fun extractSchoolName(obj: JSONObject): String {
        return listOf("school_name", "schoolName", "school", "name", "nama_sekolah")
            .firstNotNullOfOrNull { field ->
                obj.optString(field, "").trim().takeIf { it.isNotEmpty() }
            }.orEmpty()
    }

    suspend fun checkServerHealth(): ApiResult<Boolean> = withContext(Dispatchers.IO) {
        val serverUrl = sessionStore.getSchoolConfig()?.serverUrl
            ?: return@withContext ApiResult.Error("Konfigurasi server belum tersedia.")
        return@withContext try {
            val response = networkModule.getServerApi(serverUrl).checkHealth()
            if (response.isSuccessful && response.body()?.status.equals("ok", ignoreCase = true)) {
                ApiResult.Success(true)
            } else {
                ApiResult.Error("Server sekolah tidak merespons normal.", response.code())
            }
        } catch (_: Exception) {
            ApiResult.Error("Koneksi ke server sekolah terganggu.")
        }
    }

    suspend fun loginStudent(username: String, password: String): ApiResult<StudentLoginResponse> =
        withContext(Dispatchers.IO) {
            val serverUrl = sessionStore.getSchoolConfig()?.serverUrl
                ?: return@withContext ApiResult.Error("Server sekolah belum dipilih.")
            val cleanUsername = username.trim()
            if (cleanUsername.isEmpty() || password.isEmpty()) {
                return@withContext ApiResult.Error("Username / NISN dan kata sandi wajib diisi.")
            }

            return@withContext try {
                val api = networkModule.getServerApi(serverUrl)
                val response = api.studentLogin(
                    StudentLoginRequest(username = cleanUsername, password = password)
                )
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null && body.token.isNotBlank()) {
                        sessionStore.saveStudentSession(body.token, body.student)
                        ApiResult.Success(body)
                    } else {
                        ApiResult.Error("Respons login tidak valid dari server.")
                    }
                } else {
                    ApiResult.Error(
                        parseErrorMessage(response, "Username/NISN atau kata sandi salah."),
                        response.code()
                    )
                }
            } catch (_: IOException) {
                ApiResult.Error("Tidak dapat terhubung ke server sekolah.")
            } catch (e: Exception) {
                ApiResult.Error("Gagal masuk: ${e.localizedMessage ?: "kesalahan sistem"}")
            }
        }

    suspend fun joinExamRoom(roomToken: String): ApiResult<JoinExamResponse> =
        withContext(Dispatchers.IO) {
            val serverUrl = sessionStore.getSchoolConfig()?.serverUrl
                ?: return@withContext ApiResult.Error("Server sekolah belum dipilih.")
            val cleanToken = roomToken.trim().uppercase()
            if (cleanToken.length != 6) {
                return@withContext ApiResult.Error("Token ruang ujian harus 6 karakter.")
            }

            return@withContext try {
                val api = networkModule.getServerApi(serverUrl)
                val response = api.joinExam(
                    JoinExamRequest(
                        roomToken = cleanToken,
                        deviceInfo = buildDeviceInfo()
                    )
                )
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        ApiResult.Success(body)
                    } else {
                        ApiResult.Error("Data ruang ujian kosong.")
                    }
                } else {
                    ApiResult.Error(
                        parseErrorMessage(response, "Token ruang ujian tidak ditemukan atau belum dibuka."),
                        response.code()
                    )
                }
            } catch (_: IOException) {
                ApiResult.Error("Koneksi terputus saat masuk ruang ujian.")
            } catch (e: Exception) {
                ApiResult.Error("Gagal bergabung: ${e.localizedMessage ?: "kesalahan sistem"}")
            }
        }

    suspend fun sendHeartbeat(
        examRoomId: Long,
        remainingSeconds: Int,
        answers: Map<String, List<String>>,
        violationEvent: String?
    ): ApiResult<HeartbeatResponse> = withContext(Dispatchers.IO) {
        val serverUrl = sessionStore.getSchoolConfig()?.serverUrl
            ?: return@withContext ApiResult.Error("Server sekolah belum dipilih.")
        return@withContext try {
            val api = networkModule.getServerApi(serverUrl)
            val response = api.sendHeartbeat(
                HeartbeatRequest(
                    examRoomId = examRoomId,
                    remainingSeconds = remainingSeconds,
                    answers = answers,
                    violationEvent = violationEvent,
                    deviceInfo = buildDeviceInfo()
                )
            )
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    ApiResult.Success(body)
                } else {
                    ApiResult.Error("Respons heartbeat kosong.")
                }
            } else {
                ApiResult.Error(
                    parseErrorMessage(response, "Gagal mengirim status ujian."),
                    response.code()
                )
            }
        } catch (_: IOException) {
            ApiResult.Error("Koneksi terputus saat sinkronisasi.")
        } catch (e: Exception) {
            ApiResult.Error("Kesalahan heartbeat: ${e.localizedMessage ?: "tidak diketahui"}")
        }
    }

    suspend fun submitExam(
        examRoomId: Long,
        remainingSeconds: Int,
        autoSubmitted: Boolean,
        answers: Map<String, List<String>>
    ): ApiResult<SubmitExamResponse> = withContext(Dispatchers.IO) {
        val serverUrl = sessionStore.getSchoolConfig()?.serverUrl
            ?: return@withContext ApiResult.Error("Server sekolah belum dipilih.")
        return@withContext try {
            val api = networkModule.getServerApi(serverUrl)
            val response = api.submitExam(
                SubmitExamRequest(
                    examRoomId = examRoomId,
                    remainingSeconds = remainingSeconds,
                    autoSubmitted = autoSubmitted,
                    answers = answers
                )
            )
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    ApiResult.Success(body)
                } else {
                    ApiResult.Error("Respons pengumpulan kosong.")
                }
            } else {
                ApiResult.Error(
                    parseErrorMessage(response, "Gagal mengumpulkan jawaban ujian."),
                    response.code()
                )
            }
        } catch (_: IOException) {
            ApiResult.Error("Koneksi terputus saat mengumpulkan ujian. Silakan coba lagi.")
        } catch (e: Exception) {
            ApiResult.Error("Gagal submit: ${e.localizedMessage ?: "kesalahan sistem"}")
        }
    }

    private fun <T> parseErrorMessage(response: Response<T>, fallback: String): String {
        val raw = try {
            response.errorBody()?.string()
        } catch (_: Exception) {
            null
        }
        if (!raw.isNullOrBlank()) {
            try {
                val adapter = networkModule.moshi.adapter(ApiErrorResponse::class.java)
                val parsed = adapter.fromJson(raw)
                val msg = parsed?.error ?: parsed?.message
                if (!msg.isNullOrBlank()) return msg
            } catch (_: Exception) {
                // fallback to JSONObject
                try {
                    val json = JSONObject(raw)
                    val msg = json.optString("error").ifBlank { json.optString("message") }
                    if (msg.isNotBlank()) return msg
                } catch (_: Exception) {
                }
            }
        }
        return fallback
    }
}
