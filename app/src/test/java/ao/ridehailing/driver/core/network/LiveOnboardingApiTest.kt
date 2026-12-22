package ao.ridehailing.driver.core.network

import kotlinx.coroutines.test.runTest
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okio.Buffer
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import retrofit2.Response

class LiveOnboardingApiTest {
    @Test
    fun uploadSendsKindAndFileBytes() = runTest {
        val http = RecordingOnboardingHttp()
        val api = LiveOnboardingApi(http)
        val payload = byteArrayOf(4, 5, 6)
        val result = api.uploadDocument("vtc", payload)
        assertTrue(result is NetworkResult.Success)
        assertEquals("vtc", http.kind)
        assertArrayEquals(payload, http.fileBytes)
    }

    @Test
    fun statusReturnsBackendValue() = runTest {
        val http = RecordingOnboardingHttp()
        http.statusValue = "review_pending"
        val api = LiveOnboardingApi(http)
        val result = api.status()
        assertEquals(NetworkResult.Success("review_pending"), result)
    }

    @Test
    fun emptyDocumentFailsWithoutCallingHttp() = runTest {
        val http = RecordingOnboardingHttp()
        val api = LiveOnboardingApi(http)
        val result = api.uploadDocument("id", byteArrayOf())
        assertEquals(NetworkResult.Failure("empty file"), result)
        assertEquals(null, http.kind)
    }
}

private class RecordingOnboardingHttp : OnboardingHttp {
    var kind: String? = null
    var fileBytes: ByteArray? = null
    var statusValue: String = "documents_pending"

    override suspend fun uploadDocument(kind: RequestBody, file: MultipartBody.Part): Response<OnboardingStatusDto> {
        val buffer = Buffer()
        kind.writeTo(buffer)
        this.kind = buffer.readUtf8()
        val fileBuffer = Buffer()
        file.body.writeTo(fileBuffer)
        fileBytes = fileBuffer.readByteArray()
        return Response.success(OnboardingStatusDto(statusValue))
    }

    override suspend fun status(): OnboardingStatusDto = OnboardingStatusDto(statusValue)

    override suspend fun uploadVideo(file: MultipartBody.Part): Response<OnboardingStatusDto> {
        val fileBuffer = Buffer()
        file.body.writeTo(fileBuffer)
        fileBytes = fileBuffer.readByteArray()
        return Response.success(OnboardingStatusDto(statusValue))
    }
}
