package com.example.mimeproductivity.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mimeproductivity.core.state.SaveAction
import com.example.mimeproductivity.core.util.AuthValidator
import com.example.mimeproductivity.core.util.FieldError
import com.example.mimeproductivity.data.Repositories
import com.example.mimeproductivity.data.SessionRepository

data class LoginErrors(val phone: FieldError?, val password: FieldError?) {
    val isValid get() = phone == null && password == null
}

class LoginViewModel : ViewModel() {
    private val session: SessionRepository = Repositories.session
    val signingIn = SaveAction(viewModelScope)

    suspend fun isSignedIn() = session.isSignedIn()

    fun submit(phone: String, password: String): LoginErrors {
        val errors = LoginErrors(AuthValidator.phone(phone), AuthValidator.password(password))
        if (errors.isValid) {
            signingIn.run { session.login(AuthValidator.normalizePhone(phone), password) }
        }
        return errors
    }
}
