package com.example.spamcalldetector

import android.view.View
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isEnabled
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import org.hamcrest.Description
import org.hamcrest.Matcher
import org.hamcrest.Matchers.not
import org.hamcrest.TypeSafeMatcher
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityButtonStateTest {
    @get:Rule
    val rules: TestRule = RuleChain
        .outerRule(GrantPermissionRule.grant(android.Manifest.permission.READ_CONTACTS))
        .around(ActivityScenarioRule(MainActivity::class.java))

    @Test
    fun testPredictionButtonDisabledWhenManualNumberIsEmpty() {
        onView(withId(R.id.debugToolsToggleButton)).perform(click())
        onView(withId(R.id.manualNumberInput)).perform(replaceText(""))
        closeSoftKeyboard()

        onView(withId(R.id.testPredictionButton)).check(matches(not(isEnabled())))
    }

    @Test
    fun testPredictionButtonMeetsMinimumTouchTarget() {
        onView(withId(R.id.debugToolsToggleButton)).perform(click())

        onView(withId(R.id.testPredictionButton)).check(matches(hasMinimumTouchTarget(48)))
    }

    private fun hasMinimumTouchTarget(minDp: Int): Matcher<View> {
        return object : TypeSafeMatcher<View>() {
            override fun describeTo(description: Description) {
                description.appendText("view with at least ${minDp}dp width and height")
            }

            override fun matchesSafely(view: View): Boolean {
                val minPx = (minDp * view.resources.displayMetrics.density).toInt()
                return view.width >= minPx && view.height >= minPx
            }
        }
    }
}
