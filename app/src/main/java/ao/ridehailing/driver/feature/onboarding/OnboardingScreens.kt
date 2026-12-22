package ao.ridehailing.driver.feature.onboarding

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ao.ridehailing.driver.R

@Composable
fun OnboardingRoute(driverId: String, viewModel: OnboardingViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(driverId) { viewModel.resume(driverId) }
    when (state.step) {
        "background" -> BackgroundCheckScreen(state, viewModel::poll)
        "video" -> VideoVerificationScreen(state, viewModel::submitVideo)
        "complete" -> OnboardingCompleteScreen()
        else -> DocumentUploadScreen(state, viewModel::upload)
    }
}

@Composable
fun DocumentUploadScreen(state: OnboardingUi, onUpload: (String, ByteArray) -> Unit) {
    val context = LocalContext.current
    var pendingKind by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        val kind = pendingKind
        pendingKind = null
        val bytes = uri?.let { context.contentResolver.openInputStream(it)?.use { stream -> stream.readBytes() } }
        if (kind != null && bytes != null) onUpload(kind, bytes)
    }
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Text(stringResource(R.string.onboarding_documents))
        DocButton(R.string.doc_vtc, state.vtc) {
            pendingKind = "vtc"
            picker.launch("*/*")
        }
        DocButton(R.string.doc_insurance, state.insurance) {
            pendingKind = "insurance"
            picker.launch("*/*")
        }
        DocButton(R.string.doc_registration, state.registration) {
            pendingKind = "registration"
            picker.launch("*/*")
        }
        DocButton(R.string.doc_id, state.identity) {
            pendingKind = "id"
            picker.launch("*/*")
        }
        state.message?.let { Text(it) }
    }
}

@Composable
fun BackgroundCheckScreen(state: OnboardingUi, onPoll: () -> Unit) {
    Column(Modifier.padding(24.dp)) {
        Text(stringResource(R.string.onboarding_background))
        Text(state.background)
        Button(onClick = onPoll) { Text(stringResource(R.string.onboarding_refresh)) }
    }
}

@Composable
fun VideoVerificationScreen(state: OnboardingUi, onVideo: (ByteArray) -> Unit) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        val bytes = uri?.let { context.contentResolver.openInputStream(it)?.use { stream -> stream.readBytes() } }
        if (bytes != null) onVideo(bytes)
    }
    Column(Modifier.padding(24.dp)) {
        Text(stringResource(R.string.onboarding_video))
        Button(onClick = { picker.launch("video/*") }) { Text(stringResource(R.string.onboarding_send_video)) }
        state.message?.let { Text(it) }
    }
}

@Composable
fun OnboardingCompleteScreen() {
    Text(stringResource(R.string.onboarding_complete), Modifier.padding(24.dp))
}

@Composable
private fun DocButton(label: Int, done: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = !done) { Text(stringResource(label)) }
}
