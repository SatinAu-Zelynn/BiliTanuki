package cn.satinau.bilitanuki

import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.remember
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cn.satinau.bilitanuki.core.datastore.AppPreferencesRepository
import cn.satinau.bilitanuki.core.util.DeepLinkParser
import cn.satinau.bilitanuki.core.util.DeepLinkTarget
import cn.satinau.bilitanuki.ui.navigation.BiliWearApp
import cn.satinau.bilitanuki.ui.theme.BiliWearTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var prefsRepository: AppPreferencesRepository
    private val pendingDeepLink = MutableStateFlow<DeepLinkTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        volumeControlStream = AudioManager.STREAM_MUSIC
        handleIncomingIntent(intent)

        setContent {
            val useDynamicColorFlow = remember(prefsRepository) {
                prefsRepository.preferencesFlow
                    .map { it.useDynamicColor }
                    .distinctUntilChanged()
            }
            val useDynamicColor = useDynamicColorFlow.collectAsStateWithLifecycle(initialValue = true)
            val deepLink = pendingDeepLink.collectAsStateWithLifecycle()

            BiliWearTheme(
                useDynamicColor = useDynamicColor.value
            ) {
                BiliWearApp(
                    initialDeepLink = deepLink.value,
                    onDeepLinkConsumed = { pendingDeepLink.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val uri = intent?.data?.toString() ?: return
        pendingDeepLink.value = DeepLinkParser.parse(uri)
    }
}
