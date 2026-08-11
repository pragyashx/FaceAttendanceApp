package com.college.faceattendance.viewmodels

import com.college.faceattendance.TestMainDispatcherRule
import com.college.faceattendance.models.User
import com.college.faceattendance.repositories.AuthRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito

class LoginViewModelTest {
    @get:Rule
    val mainDispatcherRule = TestMainDispatcherRule()

    @Test
    fun loginPublishesSuccessAndStopsLoading() = runTest {
        val repository = Mockito.mock(AuthRepository::class.java)
        val user = User(userId = "user-1", name = "Teacher", role = User.ROLE_TEACHER)
        Mockito.`when`(repository.login("teacher@example.com", "secret"))
            .thenReturn(Result.success(user))
        val viewModel = LoginViewModel(repository)

        viewModel.login("teacher@example.com", "secret")

        assertEquals(LoginViewModel.LoginState.Success(user), viewModel.loginState.value)
        assertEquals(false, viewModel.loading.value)
        Mockito.verify(repository).login("teacher@example.com", "secret")
    }

    @Test
    fun demoCredentialsPublishSuccessWithoutCallingFirebase() = runTest {
        val repository = Mockito.mock(AuthRepository::class.java)
        val viewModel = LoginViewModel(repository)

        viewModel.login(
            "${LoginViewModel.DEMO_ENROLLMENT}@faceattendance.com",
            LoginViewModel.DEMO_PASSWORD
        )

        val state = viewModel.loginState.value
        assertTrue(state is LoginViewModel.LoginState.Success)
        val user = (state as LoginViewModel.LoginState.Success).user
        assertEquals("demo-user", user.userId)
        assertEquals("Demo Teacher", user.name)
        assertEquals("demo@faceattendance.com", user.email)
        assertEquals(User.ROLE_TEACHER, user.role)
        assertEquals(false, viewModel.loading.value)
        Mockito.verifyNoInteractions(repository)
    }

    @Test
    fun loginPublishesRepositoryErrorAndStopsLoading() = runTest {
        val repository = Mockito.mock(AuthRepository::class.java)
        Mockito.`when`(repository.login("bad@example.com", "wrong"))
            .thenReturn(Result.failure(IllegalArgumentException("invalid credentials")))
        val viewModel = LoginViewModel(repository)

        viewModel.login("bad@example.com", "wrong")

        assertEquals(
            LoginViewModel.LoginState.Error("invalid credentials"),
            viewModel.loginState.value
        )
        assertEquals(false, viewModel.loading.value)
    }
}
