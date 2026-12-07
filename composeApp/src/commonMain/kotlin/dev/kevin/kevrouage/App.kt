package dev.kevin.kevrouage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.kevin.kevrouage.presentation.AppConfig
import dev.kevin.kevrouage.presentation.AppController
import dev.kevin.kevrouage.presentation.navigation.AppNavigator
import dev.kevin.kevrouage.resources.Res
import dev.kevin.kevrouage.ui.components.LocalAnimated
import dev.kevin.kevrouage.ui.components.LocalUiFeedback
import dev.kevin.kevrouage.ui.navigation.AppNavHost
import dev.kevin.kevrouage.ui.navigation.LocalEdgeSwipeBack
import dev.kevin.kevrouage.ui.theme.AtelierTheme
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.ui.PlatformServices
import dev.kevin.kit.ui.i18n.LocalizedApp
import dev.kevin.kit.ui.skin.LocalIdleMotion
import dev.kevin.kit.ui.skin.prefersReducedMotion
import org.koin.compose.koinInject

/** Point d'entrée Compose partagé par Android, iOS et le bureau (tests). Koin est démarré par la plateforme. */
@Composable
fun App(
    services: PlatformServices = koinInject(),
    controller: AppController = koinInject(),
    navigator: AppNavigator = koinInject(),
    config: AppConfig = koinInject(),
    language: LanguagePreference = koinInject(),
) {
    LaunchedEffect(Unit) {
        controller.loadSounds { path -> Res.readBytes(path) }
        controller.followMusic()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { controller.onBackground(true) }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { controller.onBackground(false) }
    // Parcours automatisés, ou animations réduites dans les réglages du système : tout se met au repos.
    val animated = !config.fast && !prefersReducedMotion()
    LocalizedApp(language) {
        AtelierTheme {
            CompositionLocalProvider(
                LocalUiFeedback provides controller::uiTap,
                LocalEdgeSwipeBack provides services.edgeSwipeBack,
                LocalAnimated provides animated,
                LocalIdleMotion provides animated,
            ) {
                AppNavHost(navigator)
            }
        }
    }
}
