package com.example.mimeproductivity.ui.staff

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mimeproductivity.core.state.SaveAction
import com.example.mimeproductivity.core.util.AuthValidator
import com.example.mimeproductivity.core.util.FieldError
import com.example.mimeproductivity.data.Repositories

data class StaffErrors(
    val name: FieldError?,
    val phone: FieldError?,
    val password: FieldError?,
    val phoneTaken: Boolean,
) {
    val isValid get() = name == null && phone == null && password == null && !phoneTaken
}

class StaffViewModel : ViewModel() {
    val staff = Repositories.session.staff
    val saving = SaveAction(viewModelScope)
    val removing = SaveAction(viewModelScope)

    fun remove(phone: String) = removing.run { Repositories.session.removeStaff(phone) }

    fun submit(name: String, phone: String, password: String): StaffErrors {
        val number = AuthValidator.normalizePhone(phone)
        val errors = StaffErrors(
            AuthValidator.name(name),
            AuthValidator.phone(phone),
            AuthValidator.newPassword(password),
            // The phone number is the login identity, so two accounts cannot share it.
            phoneTaken = staff.value.any { it.phone == number },
        )
        if (errors.isValid) {
            saving.run { Repositories.session.addStaff(name.trim(), number, password) }
        }
        return errors
    }
}
