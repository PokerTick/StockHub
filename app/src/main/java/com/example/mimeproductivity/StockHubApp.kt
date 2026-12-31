package com.example.mimeproductivity

import android.app.Application
import android.widget.Toast
import com.example.mimeproductivity.data.LostWrites
import com.example.mimeproductivity.data.Repositories
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

class StockHubApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Repositories.init(this)
        // Lives as long as the app, because the screen that asked for the write is already closed.
        MainScope().launch {
            LostWrites.failures.collect {
                Toast.makeText(this@StockHubApp, R.string.save_lost, Toast.LENGTH_LONG).show()
            }
        }
    }
}
