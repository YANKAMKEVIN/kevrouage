package dev.kevin.kevrouage.android

import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.kevin.kevrouage.domain.campaign.Campaign
import dev.kevin.kevrouage.domain.model.Action
import dev.kevin.kevrouage.domain.model.GameState
import dev.kevin.kevrouage.domain.model.MoveResult
import dev.kevin.kevrouage.domain.model.Status
import dev.kevin.kevrouage.domain.rules.Rules
import dev.kevin.kevrouage.domain.solver.Solver
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.ui.AndroidStore
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Parcours complet sur un vrai Android : accueil, premier niveau gagné en un geste, niveaux suivants,
 * geste refusé, échec annulé, retour système (pause), reprise après fermeture, carnet et réglages.
 * Mesure le temps jusqu'au premier geste et prend une capture à chaque étape (récupérées par la CI).
 */
@RunWith(AndroidJUnit4::class)
class GameJourneyTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private var launchedAt = 0L

    @Before
    fun launch() {
        context
            .getSharedPreferences("kevrouage", 0)
            .edit()
            .clear()
            .commit()
        // La CI tourne en anglais : le parcours vérifie les textes français.
        LanguagePreference(AndroidStore(context, "kevrouage")).select(AppLanguage.FRENCH)
        launchedAt = SystemClock.elapsedRealtime()
        scenario = ActivityScenario.launch(Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_FAST, true))
    }

    @After
    fun close() = scenario.close()

    private fun ComposeTestRule.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeTestRule.waitTag(tag: String) = waitUntil(TIMEOUT) { exists(tag) }

    private fun ComposeTestRule.waitGone(tag: String) = waitUntil(TIMEOUT) { !exists(tag) }

    private fun ComposeTestRule.tap(tag: String) {
        waitTag(tag)
        // Un bouton au bas d'un écran qui défile doit d'abord être amené à l'écran.
        if (onAllNodes(hasTestTag(tag) and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag(tag).performScrollTo()
        }
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    private fun capture(name: String) {
        rule.waitForIdle()
        val shot: Bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        val dir = File(context.getExternalFilesDir(null), "captures").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
    }

    /** Un geste au toucher : choisir la taille dans la boîte puis toucher l'axe, ou toucher sa roue pour la retirer. */
    private fun play(action: Action) {
        when (action) {
            is Action.Place -> {
                rule.tap("boite-${action.size.name}")
                rule.tap("axe-${action.axle}")
            }
            is Action.Remove -> rule.tap("axe-${action.axle}")
            is Action.Move -> error("Un déplacement se joue au glissé")
        }
    }

    private fun win(number: Int) {
        Solver.solve(Rules.initial(Campaign.level(number))).moves.forEach { play(it) }
        rule.waitTag("victoire")
    }

    /** Une suite courte de roues posées qui mène à l'échec (profondeur croissante). */
    private fun losingLine(state: GameState): List<Action>? = (1..LOSS_DEPTH).firstNotNullOfOrNull { losingLine(state, it) }

    private fun losingLine(
        state: GameState,
        depth: Int,
    ): List<Action>? {
        if (state.status == Status.LOST) return emptyList()
        if (depth == 0 || state.status != Status.PLAYING) return null
        for (axle in state.placed.indices) {
            for (size in state.level.traySizes) {
                if (state.gearAt(axle) != null || state.inTray(size) <= 0) continue
                val place = Action.Place(axle, size)
                val next = (Rules.apply(state, place) as? MoveResult.Moved)?.state ?: continue
                losingLine(next, depth - 1)?.let { return listOf(place) + it }
            }
        }
        return null
    }

    @Test
    fun deLAccueilAuCinquiemeNiveau() {
        // Premier geste : accueil, un bouton, le plateau. Moins de dix secondes, deux écrans.
        rule.waitTag("ecran-accueil")
        capture("01-accueil")
        rule.tap("jouer")
        rule.waitTag("axe-1")
        val firstGesture = SystemClock.elapsedRealtime() - launchedAt
        assertTrue("Premier geste possible après $firstGesture ms", firstGesture < FIRST_GESTURE_MS)
        capture("02-niveau-1")
        rule.tap("axe-1")
        rule.waitTag("victoire")
        capture("03-victoire")
        rule.tap("suivant")
        rule.waitGone("victoire")

        // Niveau 2 : toucher la cloche (fixée à la planche) est refusé, et le bandeau dit pourquoi.
        rule.tap("axe-${Campaign.level(2).bells.first().axle}")
        assertTrue(rule.exists("conseil"))
        capture("04-refus")
        win(2)
        rule.tap("suivant")
        rule.waitGone("victoire")
        win(LAST_LESSON - 1)
        rule.tap("suivant")
        rule.waitGone("victoire")
        capture("05-niveau-4")

        // Niveau 4, la leçon du blocage : échec, expliqué, annulé d'un toucher.
        checkNotNull(losingLine(Rules.initial(Campaign.level(LOSS_LEVEL)))).forEach { play(it) }
        rule.waitTag("echec")
        capture("06-echec")
        rule.tap("annuler-dernier")
        rule.waitGone("echec")
        rule.tap("recommencer")
        win(LOSS_LEVEL)
        rule.tap("suivant")
        rule.waitGone("victoire")

        // Niveau 5 : une roue, retour système (pause), puis l'appli se ferme et reprend la partie.
        val five = Solver.solve(Rules.initial(Campaign.level(LOSS_LEVEL + 1))).moves
        play(five.first())
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitTag("pause-fenetre")
        capture("07-pause")
        rule.tap("accueil")
        rule.waitTag("ecran-accueil")
        capture("08-accueil-en-cours")
        scenario.recreate()
        rule.waitTag("ecran-accueil")
        rule.tap("jouer")
        rule.waitTag("ecran-partie")
        capture("09-reprise")
        five.drop(1).forEach { play(it) }
        rule.waitTag("victoire")
        rule.tap("victoire-accueil")
        rule.waitTag("ecran-accueil")

        // Carnet d'Adjo et réglages.
        rule.tap("carnet")
        rule.waitTag("ecran-carnet")
        capture("10-carnet")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
        rule.tap("reglages")
        rule.waitTag("ecran-reglages")
        capture("11-reglages")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
    }

    private companion object {
        const val TIMEOUT = 30_000L
        const val PNG_QUALITY = 100
        const val FIRST_GESTURE_MS = 10_000L
        const val LAST_LESSON = 4
        const val LOSS_LEVEL = 4
        const val LOSS_DEPTH = 3
    }
}
