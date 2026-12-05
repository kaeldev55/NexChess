package com.nexchess.app.di

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nexchess.app.NexChessApplication

/** Creates a ViewModel whose dependencies come from the [AppContainer]. */
@Composable
inline fun <reified VM : ViewModel> containerViewModel(
    crossinline create: (AppContainer) -> VM,
): VM = viewModel(
    factory = viewModelFactory {
        initializer {
            val application = this[APPLICATION_KEY] as NexChessApplication
            create(application.container)
        }
    },
)
