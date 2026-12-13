package com.example.mimeproductivity

import android.app.Application
import com.example.mimeproductivity.data.Repositories

class StockHubApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Repositories.init(this)
    }
}
