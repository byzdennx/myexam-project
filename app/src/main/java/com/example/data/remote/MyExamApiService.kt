package com.example.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface MyExamApiService {

    @GET("api/health")
    suspend fun checkHealth(): Response<HealthResponse>

    @POST("api/auth/verify-access-key")
    suspend fun verifyAccessKey(
        @Body request: VerifyAccessKeyRequest
    ): Response<VerifyAccessKeyResponse>

    @POST("api/auth/student-login")
    suspend fun studentLogin(
        @Body request: StudentLoginRequest
    ): Response<StudentLoginResponse>

    @POST("api/exam/join")
    suspend fun joinExam(
        @Body request: JoinExamRequest
    ): Response<JoinExamResponse>

    @POST("api/exam/heartbeat")
    suspend fun sendHeartbeat(
        @Body request: HeartbeatRequest
    ): Response<HeartbeatResponse>

    @POST("api/exam/submit")
    suspend fun submitExam(
        @Body request: SubmitExamRequest
    ): Response<SubmitExamResponse>
}
