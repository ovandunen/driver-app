package ao.ridehailing.driver.core.mqtt

import ao.ridehailing.driver.BuildConfig
import ao.ridehailing.driver.core.storage.TokenStore
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DriverOnline @Inject constructor(
    private val manager: MqttConnectionManager,
    private val tokens: TokenStore,
) {
    suspend fun start(): Boolean {
        val driverId = tokens.driverId() ?: if (BuildConfig.DEV_BYPASS_LOGIN) BuildConfig.DEV_DRIVER_ID else return false
        val url = BuildConfig.MQTT_URL
        val host = MqttUrl.host(url)
        val port = runCatching { MqttUrl.port(url) }.getOrDefault(0)
        if (host.isBlank() || port !in 1..65535) return false
        val username = BuildConfig.MQTT_USERNAME.ifBlank { driverId }
        val password = BuildConfig.MQTT_PASSWORD.ifBlank { tokens.token().orEmpty() }
        if (!manager.isReady()) {
            manager.connect(
                MqttConfig(
                    host = host,
                    port = port,
                    tls = MqttUrl.tls(url),
                    username = username,
                    password = password,
                    clientId = "driver-$driverId",
                    willTopic = TopicMapper.driverStatus(driverId),
                    willBody = DriverStatusBody.offline(),
                ),
            )
        }
        return manager.isReady()
    }
}
