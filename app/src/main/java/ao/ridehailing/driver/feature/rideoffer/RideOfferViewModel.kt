package ao.ridehailing.driver.feature.rideoffer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ao.ridehailing.driver.core.mqtt.MqttQos
import ao.ridehailing.driver.core.mqtt.OnlineSession
import ao.ridehailing.driver.core.mqtt.TopicMapper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface OfferUi {
    data object Idle : OfferUi
    data class Showing(val offer: RideOffer, val seconds: Int) : OfferUi
    data object Accepted : OfferUi
    data object Declined : OfferUi
}

@HiltViewModel
class RideOfferViewModel @Inject constructor(
    private val session: OnlineSession,
    private val parser: OfferParser,
) : ViewModel() {
    private val states = MutableStateFlow<OfferUi>(OfferUi.Idle)
    val state: StateFlow<OfferUi> = states.asStateFlow()
    var consecutiveDeclines: Int = 0
        private set
    var ratingScore: Int = 0
        private set
    var acceptedRideId: String? = null
        private set
    var acceptedPassengerId: String = ""
        private set
    private val seenRides = HashSet<String>()
    private val seenTokens = HashSet<String>()

    fun onMessage(json: String) {
        val offer = parser.parse(json) ?: return
        if (!seenRides.add(offer.rideId)) return
        states.value = OfferUi.Showing(offer, 15)
    }

    fun tick() {
        val current = states.value as? OfferUi.Showing ?: return
        if (current.seconds <= 1) decline(current.offer) else {
            states.value = current.copy(seconds = current.seconds - 1)
        }
    }

    fun accept(driverId: String = "") {
        val offer = (states.value as? OfferUi.Showing)?.offer ?: return
        publish(TopicMapper.rideAccept(offer.rideId), RideCommands.accept(offer.rideId, offer.messageId, driverId))
        consecutiveDeclines = 0
        acceptedRideId = offer.rideId
        acceptedPassengerId = offer.passengerId
        states.value = OfferUi.Accepted
    }

    fun decline() {
        val offer = (states.value as? OfferUi.Showing)?.offer ?: return
        decline(offer)
    }

    fun onRating(json: String) {
        val effect = parser.ratingImpact(json) ?: return
        val token = effect.token.ifEmpty { json }
        if (!seenTokens.add(token)) return
        ratingScore += effect.impact
    }

    private fun decline(offer: RideOffer) {
        publish(TopicMapper.rideDecline(offer.rideId), RideCommands.decline(offer.rideId, offer.messageId))
        consecutiveDeclines += 1
        states.value = OfferUi.Declined
    }

    private fun publish(topic: String, body: String) {
        viewModelScope.launch { session.publish(topic, body, MqttQos.AT_LEAST_ONCE) }
    }
}
