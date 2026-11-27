package com.hash.common.ui.loading

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.hash.common.base.viewmodel.BaseViewModel
import kotlinx.coroutines.launch

internal fun LifecycleOwner.observeLoading(
    viewModel: BaseViewModel,
    render: (Boolean) -> Unit,
) {
    lifecycleScope.launch {
        repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.loading.collect { render(it) }
        }
    }
}
