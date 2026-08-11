package com.college.faceattendance.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.college.faceattendance.BuildConfig
import com.college.faceattendance.models.User
import com.college.faceattendance.repositories.AuthRepository
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * ViewModel for Login screen
 */
class LoginViewModel(
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    companion object {
        const val DEMO_ENROLLMENT = "demo"
        const val DEMO_PASSWORD = "demo123"
        private const val DEMO_EMAIL = "$DEMO_ENROLLMENT@faceattendance.com"
        private const val DEMO_USER_ID = "demo-user"
        private const val DEMO_USER_NAME = "Demo Teacher"
    }
    
    private val _loginState = MutableLiveData<LoginState>()
    val loginState: LiveData<LoginState> = _loginState
    
    private val _loading = MutableLiveData<Boolean>()
    val loading: LiveData<Boolean> = _loading
    
    /**
     * Login with credentials
     */
    fun login(email: String, password: String) {
        _loading.value = true

        if (BuildConfig.DEBUG && email == DEMO_EMAIL && password == DEMO_PASSWORD) {
            _loginState.value = LoginState.Success(
                User(
                    userId = DEMO_USER_ID,
                    name = DEMO_USER_NAME,
                    email = DEMO_EMAIL,
                    role = User.ROLE_TEACHER
                )
            )
            _loading.value = false
            Timber.d("Demo login successful")
            return
        }
        
        viewModelScope.launch {
            try {
                val result = authRepository.login(email, password)
                
                if (result.isSuccess) {
                    val user = result.getOrNull()
                    _loginState.value = LoginState.Success(user!!)
                    Timber.d("Login successful")
                } else {
                    val error = result.exceptionOrNull()?.message ?: "Login failed"
                    _loginState.value = LoginState.Error(error)
                    Timber.e("Login failed: $error")
                }
            } catch (e: Exception) {
                _loginState.value = LoginState.Error(e.message ?: "Unknown error")
                Timber.e(e, "Login exception")
            } finally {
                _loading.value = false
            }
        }
    }
    
    /**
     * Send password reset email
     */
    fun sendPasswordReset(email: String) {
        _loading.value = true
        
        viewModelScope.launch {
            try {
                val result = authRepository.sendPasswordResetEmail(email)
                
                if (result.isSuccess) {
                    _loginState.value = LoginState.PasswordResetSent
                    Timber.d("Password reset email sent")
                } else {
                    val error = result.exceptionOrNull()?.message ?: "Failed to send email"
                    _loginState.value = LoginState.Error(error)
                    Timber.e("Password reset failed: $error")
                }
            } catch (e: Exception) {
                _loginState.value = LoginState.Error(e.message ?: "Unknown error")
                Timber.e(e, "Password reset exception")
            } finally {
                _loading.value = false
            }
        }
    }
    
    /**
     * Login state sealed class
     */
    sealed class LoginState {
        data class Success(val user: User) : LoginState()
        data class Error(val message: String) : LoginState()
        object PasswordResetSent : LoginState()
    }
}
