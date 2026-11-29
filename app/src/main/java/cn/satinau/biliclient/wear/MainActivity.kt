package cn.satinau.biliclient.wear

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cn.satinau.biliclient.wear.core.datastore.AppPreferencesRepository
import cn.satinau.biliclient.wear.core.util.DeepLinkParser
import cn.satinau.biliclient.wear.core.util.DeepLinkTarget
import cn.satinau.biliclient.wear.ui.navigation.BiliWearApp
import cn.satinau.biliclient.wear.ui.theme.BiliWearTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var prefsRepository: AppPreferencesRepository
    private val pendingDeepLink = MutableStateFlow<DeepLinkTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)

        setContent {
            val prefs = prefsRepository.preferencesFlow.collectAsStateWithLifecycle(initialValue = null)
            val deepLink = pendingDeepLink.collectAsStateWithLifecycle()

            BiliWearTheme(
                useDynamicColor = prefs.value?.useDynamicColor ?: true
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
