package com.example.mimeproductivity.ui.register

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mimeproductivity.core.state.SaveAction
import com.example.mimeproductivity.core.util.AuthValidator
import com.example.mimeproductivity.core.util.FieldError
import com.example.mimeproductivity.data.Repositories
import com.example.mimeproductivity.data.SessionRepository

data class RegisterErrors(
    val name: FieldError?,
    val phone: FieldError?,
    val password: FieldError?,
    val missingConsent: Boolean,
) {
    val isValid get() = name == null && phone == null && password == null && !missingConsent
}

class RegisterViewModel : ViewModel() {
    private val session: SessionRepository = Repositories.session
    val registering = SaveAction(viewModelScope)

    fun submit(name: String, phone: String, password: String, consent: Boolean): RegisterErrors {
        val errors = RegisterErrors(
            AuthValidator.name(name),
            AuthValidator.phone(phone),
            AuthValidator.newPassword(password),
            // Consent is required before an account is created (UU PDP).
            missingConsent = !consent,
        )
        if (errors.isValid) {
            registering.run {
                session.register(name.trim(), AuthValidator.normalizePhone(phone), password)
            }
        }
        return errors
    }
}
