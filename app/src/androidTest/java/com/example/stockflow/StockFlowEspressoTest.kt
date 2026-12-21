package com.example.stockflow

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.typeText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StockFlowEspressoTest {

    @Test
    fun homeActivity_displaysSearchCategoriesAndAddFab() {
        ActivityScenario.launch(HomeActivity::class.java).use {
            onView(withId(R.id.editTextSearch)).check(matches(isDisplayed()))
            onView(withId(R.id.chipGroupCategories)).check(matches(isDisplayed()))
            onView(withId(R.id.fabAddProduct)).check(matches(isDisplayed()))
            onView(withId(R.id.bottomNavigation)).check(matches(isDisplayed()))
        }
    }

    @Test
    fun searchActivity_acceptsQueryInputCleanly() {
        ActivityScenario.launch(SearchActivity::class.java).use {
            onView(withId(R.id.editTextSearchQuery))
                .check(matches(isDisplayed()))
                .perform(typeText("TS-001"), closeSoftKeyboard())
            onView(withId(R.id.editTextSearchQuery)).check(matches(withText("TS-001")))
        }
    }

    @Test
    fun settingsActivity_showsPhase2AiAndFlutterActions() {
        ActivityScenario.launch(SettingsActivity::class.java).use {
            onView(withId(R.id.tvTotalProducts)).check(matches(isDisplayed()))
            onView(withId(R.id.rowOpenAiAssistant)).check(matches(isDisplayed()))
            onView(withId(R.id.rowCheckRestockAlert)).check(matches(isDisplayed()))
            onView(withId(R.id.rowOpenFlutterApp)).check(matches(isDisplayed()))
        }
    }
}
