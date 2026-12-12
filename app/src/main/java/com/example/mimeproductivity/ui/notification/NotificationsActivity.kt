package com.example.mimeproductivity.ui.notification

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.mimeproductivity.R
import com.example.mimeproductivity.databinding.ActivityNotificationsBinding
import com.example.mimeproductivity.ui.common.enableLightEdgeToEdge
import com.example.mimeproductivity.ui.common.padForSystemBarsAndKeyboard
import com.example.mimeproductivity.ui.common.show
import kotlinx.coroutines.launch

class NotificationsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityNotificationsBinding
    private val viewModel: NotificationsViewModel by viewModels()
    private val adapter = NotificationAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLightEdgeToEdge()
        binding = ActivityNotificationsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForSystemBarsAndKeyboard()
        binding.header.textSubtitle.setText(R.string.action_notification)
        binding.header.buttonBack.setOnClickListener { finish() }
        binding.listNotifications.adapter = adapter

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.loadState.collect {
                        binding.load.show(it, binding.content, viewModel::retry)
                    }
                }
                viewModel.alerts.collect {
                    adapter.submitList(it)
                    binding.textEmpty.isVisible = it.isEmpty()
                }
            }
        }
    }
}
