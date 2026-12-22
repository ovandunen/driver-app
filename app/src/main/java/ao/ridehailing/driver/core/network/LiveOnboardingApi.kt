package ao.ridehailing.driver.core.network

import com.squareup.moshi.JsonClass
import javax.inject.Inject
import javax.inject.Singleton
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

interface OnboardingHttp {
    @Multipart
    @POST("drivers/me/onboarding/documents")
    suspend fun uploadDocument(
        @Part("kind") kind: okhttp3.RequestBody,
        @Part file: MultipartBody.Part,
    ): Response<OnboardingStatusDto>

    @GET("drivers/me/onboarding/status")
    suspend fun status(): OnboardingStatusDto

    @Multipart
    @POST("drivers/me/onboarding/video")
    suspend fun uploadVideo(@Part file: MultipartBody.Part): Response<OnboardingStatusDto>
}

@JsonClass(generateAdapter = true)
data class OnboardingStatusDto(val status: String)

@Singleton
class LiveOnboardingApi @Inject constructor(
    private val http: OnboardingHttp,
) : OnboardingApi {
    override suspend fun uploadDocument(kind: String, bytes: ByteArray): NetworkResult<Unit> {
        if (bytes.isEmpty()) return NetworkResult.Failure("empty file")
        return try {
            val response = http.uploadDocument(
                kind.toRequestBody("text/plain".toMediaType()),
                filePart("document.bin", bytes),
            )
            if (response.isSuccessful) NetworkResult.Success(Unit) else NetworkResult.Failure("upload")
        } catch (_: Exception) {
            NetworkResult.Failure("upload")
        }
    }

    override suspend fun status(): NetworkResult<String> = try {
        NetworkResult.Success(http.status().status)
    } catch (_: Exception) {
        NetworkResult.Failure("status")
    }

    override suspend fun uploadVideo(bytes: ByteArray): NetworkResult<Unit> {
        if (bytes.isEmpty()) return NetworkResult.Failure("empty file")
        return try {
            val response = http.uploadVideo(filePart("video.bin", bytes))
            if (response.isSuccessful) NetworkResult.Success(Unit) else NetworkResult.Failure("video")
        } catch (_: Exception) {
            NetworkResult.Failure("video")
        }
    }

    private fun filePart(name: String, bytes: ByteArray): MultipartBody.Part =
        MultipartBody.Part.createFormData(
            "file",
            name,
            bytes.toRequestBody("application/octet-stream".toMediaType()),
        )
}
