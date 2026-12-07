package com.example.plantpal.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.plantpal.MainActivity
import com.example.plantpal.data.PlantDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Runs the real app. Each test adds one plant with a unique name and removes it afterwards,
 * so your other plants are not touched.
 */
@RunWith(AndroidJUnit4::class)
class PlantListUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val plantName = "${TEST_PREFIX}${System.currentTimeMillis() % 100_000}"

    @After
    fun removeTestPlants() {
        val dao = PlantDatabase.getInstance(composeRule.activity.applicationContext).plantDao()
        runBlocking {
            dao.observeAll().first()
                .filter { it.name.startsWith(TEST_PREFIX) }
                .forEach { dao.delete(it) }
        }
    }

    private fun addPlant(name: String) {
        composeRule.onNodeWithContentDescription("Add plant")
            .performClick()

        composeRule.onNodeWithText("Plant name")
            .performTextInput(name)

        composeRule.onNodeWithText("Save")
            .performScrollTo()
            .performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("My plants")
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun addedPlant_appearsInTheList() {
        addPlant(plantName)

        composeRule.onNodeWithText(plantName).assertIsDisplayed()
    }

    @Test
    fun wateredButton_updatesTheLastWateredDate() {
        addPlant(plantName)

        composeRule.onNodeWithContentDescription(
            "Mark $plantName as watered",
            useUnmergedTree = true
        ).performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithContentDescription("$plantName was watered today")
                .fetchSemanticsNodes().isNotEmpty()
        }

        val today = LocalDate.now().format(
            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
        )

        assertTrue(
            composeRule.onAllNodesWithText("Last watered $today")
                .fetchSemanticsNodes().isNotEmpty()
        )
    }

    private companion object {
        const val TEST_PREFIX = "UiTest Fern "
    }
}
