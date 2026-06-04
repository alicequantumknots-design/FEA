package com.example

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.ExpedienteRepository
import com.example.ui.BunkerViewModel
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class GreetingScreenshotTest {

    @get:Rule 
    val composeTestRule = createComposeRule()

    private lateinit var database: AppDatabase
    private lateinit var repository: ExpedienteRepository
    private lateinit var viewModel: BunkerViewModel

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        repository = ExpedienteRepository(database.expedienteDao())
        viewModel = BunkerViewModel(repository, isTest = true)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun greeting_screenshot() {
        composeTestRule.setContent { 
            MyApplicationTheme { 
                HeaderSection() 
            } 
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/greeting.png")
    }

    @Test
    fun full_app_flow_test() {
        composeTestRule.setContent {
            MyApplicationTheme {
                CoatlicueBunkerApp(viewModel)
            }
        }

        // Verify initial state: we are on Vault / History Tab (with Empty Cabinet illustration)
        composeTestRule.onNodeWithText("Gabinete Criptográfico Listo").assertIsDisplayed()

        // Switch to CREATOR Tab using bottoms navigation tab bar
        composeTestRule.onNodeWithTag("nav_creator_tab").performClick()
        composeTestRule.waitForIdle()

        // Step 1: Elements
        composeTestRule.onNodeWithText("Paso 1: Elemento Original de Evidencia").assertIsDisplayed()
        composeTestRule.onNodeWithTag("step1_next_btn").performClick()
        composeTestRule.waitForIdle()

        // Step 2: e.firma / FEA SAT sign
        composeTestRule.onNodeWithText("Paso 2: Firma Electrónica Avanzada (FEA SAT)").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sign_fea_btn").performClick()
        
        // Wait precisely until step becomes 3
        composeTestRule.waitUntil(5000L) {
            viewModel.creatorStep.value == 3
        }
        composeTestRule.waitForIdle()

        // Step 3: Merkle Tree consolidator screen
        composeTestRule.onNodeWithText("Paso 3: Árbol de Merkle Auténtico (V6.1 Fix)").assertIsDisplayed()
        composeTestRule.onNodeWithTag("step3_next_btn").performClick()
        composeTestRule.waitForIdle()

        // Step 4: NOM-151 timestamp seal registry request
        composeTestRule.onNodeWithText("Paso 4: Constancia de Conservación NOM-151").assertIsDisplayed()
        composeTestRule.onNodeWithTag("seal_nom_btn").performClick()

        // Wait precisely until step becomes 5
        composeTestRule.waitUntil(5000L) {
            viewModel.creatorStep.value == 5
        }
        composeTestRule.waitForIdle()

        // Step 5: Bitcoin script OP_RETURN publishing stage
        composeTestRule.onNodeWithText("Paso 5: Anclaje Complementario en Blockchain").assertIsDisplayed()
        // We test "Omitir" / skip Bitcoin route
        composeTestRule.onNodeWithTag("skip_btc_btn").performClick()
        composeTestRule.waitForIdle()

        // Step 6: Persist in the vault database
        composeTestRule.onNodeWithText("¡Expediente Consolidado con Éxito!").assertIsDisplayed()
        composeTestRule.onNodeWithTag("step6_save_btn").performClick()
        
        // Wait precisely until the current tab becomes VAULT, current step resets to 1, and the empty illustration disappear.
        composeTestRule.waitUntil(5000L) {
            viewModel.currentTab.value == "VAULT" && viewModel.creatorStep.value == 1
        }
        composeTestRule.waitForIdle()

        // Wait until Room database has asynchronously emitted the new item lists so that the UI recomposes.
        composeTestRule.waitUntil(5000L) {
            composeTestRule.onAllNodesWithText("Gabinete Criptográfico Listo").fetchSemanticsNodes().isEmpty()
        }
        composeTestRule.waitForIdle()

        // We should be back to the Vault Tab screen, and our newly consolidated expediente should be visible
        composeTestRule.onNodeWithText("REGISTROS REGULARES EN EL COFRE").assertIsDisplayed()
        // The cabinet shouldn't be empty anymore since we stored one item
        composeTestRule.onNodeWithText("Gabinete Criptográfico Listo").assertDoesNotExist()
    }
}
