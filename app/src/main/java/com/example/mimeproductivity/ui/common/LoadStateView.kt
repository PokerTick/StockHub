package com.example.mimeproductivity.ui.common

import android.view.View
import androidx.core.view.isVisible
import com.example.mimeproductivity.core.state.LoadState
import com.example.mimeproductivity.databinding.ViewLoadStateBinding

fun ViewLoadStateBinding.show(state: LoadState, content: View, onRetry: () -> Unit) {
    content.isVisible = state == LoadState.READY
    root.isVisible = state != LoadState.READY
    progressLoad.isVisible = state == LoadState.LOADING
    textLoadError.isVisible = state == LoadState.ERROR
    buttonRetry.isVisible = state == LoadState.ERROR
    buttonRetry.setOnClickListener { onRetry() }
}
