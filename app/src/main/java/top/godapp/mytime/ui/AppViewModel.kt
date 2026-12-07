package top.godapp.mytime.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import top.godapp.mytime.IHoursApplication
import top.godapp.mytime.data.AppRepository

/**
 * Creates a ViewModel backed by the app-wide [AppRepository] (no Hilt needed).
 * Usage: `val vm = viewModelWith<HomeViewModel> { HomeViewModel(it) }`
 */
@Composable
inline fun <reified VM : ViewModel> viewModelWith(
    crossinline creator: (AppRepository) -> VM
): VM {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as IHoursApplication
    return viewModel(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = creator(app.repository) as T
        }
    )
}
