package pk.outsy.app.data.remote

import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface SupabaseApi {

    // --- Supabase Auth ---
    @POST("auth/v1/signup")
    suspend fun signUp(
        @Header("apikey") apiKey: String,
        @Body body: SupabaseAuthRequest
    ): Response<SupabaseAuthResponse>

    @POST("auth/v1/token?grant_type=password")
    suspend fun signInWithPassword(
        @Header("apikey") apiKey: String,
        @Body body: SupabaseAuthRequest
    ): Response<SupabaseAuthResponse>

    // --- Profiles ---
    @GET("rest/v1/profiles")
    suspend fun getProfiles(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("select") select: String = "*"
    ): Response<List<SupabaseProfileDto>>

    @Headers("Prefer: resolution=merge-duplicates,return=representation")
    @POST("rest/v1/profiles")
    suspend fun upsertProfile(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body profile: SupabaseProfileDto
    ): Response<List<SupabaseProfileDto>>

    // --- Activities ---
    @GET("rest/v1/activities")
    suspend fun getActivities(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc"
    ): Response<List<SupabaseActivityDto>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/activities")
    suspend fun createActivity(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body activity: SupabaseActivityDto
    ): Response<List<SupabaseActivityDto>>

    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/activities")
    suspend fun updateActivity(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("id") idFilter: String,
        @Body updates: Map<String, @JvmSuppressWildcards Any?>
    ): Response<List<SupabaseActivityDto>>

    // --- Saved Activities ---
    @GET("rest/v1/saved_activities")
    suspend fun getSavedActivities(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("user_id") userIdFilter: String
    ): Response<List<SupabaseSavedActivityDto>>

    @Headers("Prefer: resolution=ignore-duplicates")
    @POST("rest/v1/saved_activities")
    suspend fun saveActivity(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body payload: SupabaseSavedActivityDto
    ): Response<Unit>

    @DELETE("rest/v1/saved_activities")
    suspend fun unsaveActivity(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("user_id") userIdFilter: String,
        @Query("activity_id") activityIdFilter: String
    ): Response<Unit>

    // --- Join Requests & Members ---
    @Headers("Prefer: return=representation")
    @POST("rest/v1/join_requests")
    suspend fun createJoinRequest(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body request: SupabaseJoinRequestDto
    ): Response<List<SupabaseJoinRequestDto>>

    @PATCH("rest/v1/join_requests")
    suspend fun updateJoinRequestStatus(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("id") idFilter: String,
        @Body updates: Map<String, String>
    ): Response<Unit>

    @POST("rest/v1/activity_members")
    suspend fun addMember(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body member: SupabaseActivityMemberDto
    ): Response<Unit>

    @DELETE("rest/v1/activity_members")
    suspend fun removeMember(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("activity_id") activityIdFilter: String,
        @Query("user_id") userIdFilter: String
    ): Response<Unit>

    // --- Reports & Feedback ---
    @POST("rest/v1/reports")
    suspend fun submitReport(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body report: SupabaseReportDto
    ): Response<Unit>

    @POST("rest/v1/feedback")
    suspend fun submitFeedback(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body feedback: SupabaseFeedbackDto
    ): Response<Unit>

    // --- Supabase Storage ---
    @POST("storage/v1/object/{bucket}/{path}")
    suspend fun uploadImage(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Header("x-upsert") upsert: String = "true",
        @Path("bucket") bucket: String,
        @Path(value = "path", encoded = true) objectPath: String,
        @Body fileBody: RequestBody
    ): Response<Unit>
}
