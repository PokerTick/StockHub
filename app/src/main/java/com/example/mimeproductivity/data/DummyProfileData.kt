package com.example.mimeproductivity.data

import com.example.mimeproductivity.model.Role
import com.example.mimeproductivity.model.UserProfile

// TODO: replace with the signed-in user from DataStore and the profile API.
object DummyProfileData {
    val profile = UserProfile(
        id = "u1",
        ownerName = "Pemilik Contoh",
        businessName = "Toko Berkah Utama",
        businessType = "Toko Kelontong",
        phone = "+62 812 •••• ••12",
        role = Role.OWNER,
    )
}
