package com.college.faceattendance.activities

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.matcher.ViewMatchers.hasErrorText
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.espresso.assertion.ViewAssertions.matches
import com.college.faceattendance.R
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LoginActivityTest {
    @Test
    fun emptyLoginShowsRequiredFieldErrorsWithoutCallingFirebase() {
        ActivityScenario.launch(LoginActivity::class.java).use {
            onView(withId(R.id.etEmail)).perform(replaceText(""))
            onView(withId(R.id.etPassword)).perform(replaceText(""))
            onView(withId(R.id.btnLogin)).perform(click())
            onView(withId(R.id.tilEmail)).check(
                matches(hasErrorText("This field is required"))
            )
        }
    }

    @Test
    fun demoCredentialsNavigateToDashboard() {
        ActivityScenario.launch(LoginActivity::class.java).use {
            onView(withId(R.id.btnLogin)).perform(click())
            onView(withId(R.id.tvWelcome)).check(matches(withText("Welcome Back!")))
        }
    }
}
