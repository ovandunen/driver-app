package ao.ridehailing.driver.core.network

import ao.ridehailing.driver.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import javax.inject.Inject
import javax.inject.Singleton
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface DriverLiveApi {
    @GET("drivers/{id}/earnings")
    suspend fun earnings(@Path("id") id: String, @Query("period") period: String): List<TripEarningDto>
}

@JsonClass(generateAdapter = true)
data class TripEarningDto(
    val rideId: String,
    val day: String,
    val fareAoa: Long,
    val commissionAoa: Long,
    val minutes: Int,
)

@Singleton
class LiveDriverStatusApi @Inject constructor() : DriverStatusApi {
    override suspend fun setStatus(status: String): NetworkResult<Unit> {
        if (status != "online" && status != "offline") return NetworkResult.Failure("status")
        return NetworkResult.Success(Unit)
    }
}

@Singleton
class LiveEarningsApi @Inject constructor(
    private val api: DriverLiveApi,
    private val tokens: ao.ridehailing.driver.core.storage.TokenStore,
) : EarningsApi {
    override suspend fun earnings(period: String): NetworkResult<List<TripEarning>> = try {
        val driverId = tokens.driverId() ?: BuildConfig.DEV_DRIVER_ID
        NetworkResult.Success(api.earnings(driverId, period).map {
            TripEarning(it.rideId, it.day, it.fareAoa, it.commissionAoa, it.minutes)
        })
    } catch (_: Exception) {
        NetworkResult.Failure("earnings")
    }
}
