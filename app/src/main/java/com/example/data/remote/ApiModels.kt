package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class HealthResponse(
    val status: String,
    val service: String? = null,
    val timestamp: String? = null
)

@JsonClass(generateAdapter = true)
data class VerifyAccessKeyRequest(
    @Json(name = "access_key") val accessKey: String
)

@JsonClass(generateAdapter = true)
data class VerifyAccessKeyResponse(
    val valid: Boolean = false,
    @Json(name = "school_name") val schoolName: String? = null,
    @Json(name = "domain_url") val domainUrl: String? = null,
    val error: String? = null
)

@JsonClass(generateAdapter = true)
data class StudentLoginRequest(
    val username: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class StudentProfile(
    val id: Long,
    val nisn: String,
    val username: String,
    @Json(name = "full_name") val fullName: String,
    @Json(name = "class_name") val className: String
)

@JsonClass(generateAdapter = true)
data class StudentLoginResponse(
    val token: String,
    @Json(name = "token_type") val tokenType: String? = "Bearer",
    val student: StudentProfile
)

@JsonClass(generateAdapter = true)
data class JoinExamRequest(
    @Json(name = "room_token") val roomToken: String,
    @Json(name = "device_info") val deviceInfo: String
)

@JsonClass(generateAdapter = true)
data class ExamSessionInfo(
    val id: Long,
    val status: String,
    @Json(name = "remaining_seconds") val remainingSeconds: Int,
    @Json(name = "violation_count") val violationCount: Int = 0,
    @Json(name = "saved_answers") val savedAnswers: Map<String, List<String>>? = null
)

@JsonClass(generateAdapter = true)
data class ExamRoomInfo(
    val id: Long,
    val title: String,
    @Json(name = "room_token") val roomToken: String,
    @Json(name = "subject_code") val subjectCode: String? = null,
    @Json(name = "subject_name") val subjectName: String? = null,
    @Json(name = "duration_minutes") val durationMinutes: Int,
    @Json(name = "show_result") val showResult: Boolean = false,
    @Json(name = "shuffle_questions") val shuffleQuestions: Boolean = false,
    @Json(name = "max_violations") val maxViolations: Int = 3,
    @Json(name = "keyboard_locked") val keyboardLocked: Boolean = true
)

@JsonClass(generateAdapter = true)
data class QuestionOption(
    val id: String,
    val text: String
)

@JsonClass(generateAdapter = true)
data class ExamQuestion(
    val id: Long,
    @Json(name = "question_type") val questionType: String,
    val prompt: String,
    val options: List<QuestionOption>? = null,
    val points: Int? = null,
    @Json(name = "order_index") val orderIndex: Int? = null
)

@JsonClass(generateAdapter = true)
data class JoinExamResponse(
    val session: ExamSessionInfo,
    @Json(name = "exam_room") val examRoom: ExamRoomInfo,
    val questions: List<ExamQuestion>
)

@JsonClass(generateAdapter = true)
data class HeartbeatRequest(
    @Json(name = "exam_room_id") val examRoomId: Long,
    @Json(name = "remaining_seconds") val remainingSeconds: Int,
    val answers: Map<String, List<String>>,
    @Json(name = "violation_event") val violationEvent: String?,
    @Json(name = "device_info") val deviceInfo: String
)

@JsonClass(generateAdapter = true)
data class HeartbeatResponse(
    val status: String,
    @Json(name = "force_submitted") val forceSubmitted: Boolean = false,
    @Json(name = "remaining_seconds") val remainingSeconds: Int? = null,
    @Json(name = "violation_count") val violationCount: Int? = null,
    @Json(name = "max_violations") val maxViolations: Int? = null
)

@JsonClass(generateAdapter = true)
data class SubmitExamRequest(
    @Json(name = "exam_room_id") val examRoomId: Long,
    @Json(name = "remaining_seconds") val remainingSeconds: Int,
    @Json(name = "auto_submitted") val autoSubmitted: Boolean,
    val answers: Map<String, List<String>>
)

@JsonClass(generateAdapter = true)
data class SubmitExamResponse(
    val submitted: Boolean = true,
    @Json(name = "auto_submitted") val autoSubmitted: Boolean = false,
    @Json(name = "show_result") val showResult: Boolean = false,
    @Json(name = "score_hidden") val scoreHidden: Boolean = false,
    val message: String? = null,
    val score: Double? = null,
    @Json(name = "max_score") val maxScore: Double? = null,
    @Json(name = "correct_count") val correctCount: Int? = null,
    @Json(name = "total_questions") val totalQuestions: Int? = null
)

@JsonClass(generateAdapter = true)
data class ApiErrorResponse(
    val error: String? = null,
    val message: String? = null
)

data class SchoolAccessConfig(
    val accessKey: String,
    val serverUrl: String,
    val schoolName: String
)
