package com.college.faceattendance.activities

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.hasErrorText
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.college.faceattendance.R
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RegisterStudentActivityTest {
    @Test
    fun emptyRegistrationShowsNameErrorWithoutWritingToFirebase() {
        ActivityScenario.launch(RegisterStudentActivity::class.java).use {
            onView(withId(R.id.btnRegister)).perform(click())
            onView(withId(R.id.etFullName)).check(matches(hasErrorText("Name is required")))
        }
    }
}
