package top.godapp.mytime.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import top.godapp.mytime.data.AppRepository

class SettingsViewModel(private val repo: AppRepository) : ViewModel() {

    private val _hasPassword = MutableStateFlow(repo.getRecordPassword() != null)
    val hasPassword: StateFlow<Boolean> = _hasPassword.asStateFlow()

    /** Validate a candidate password. Returns null if valid, else an error message. */
    fun validate(input: String): String? {
        return when {
            input.length < 4 -> "密码至少 4 位"
            input.length > 8 -> "密码最多 8 位"
            else -> null
        }
    }

    fun setPassword(input: String): Boolean {
        val err = validate(input)
        if (err != null) return false
        repo.setRecordPassword(input)
        _hasPassword.value = true
        return true
    }

    fun clearPassword() {
        repo.setRecordPassword(null)
        _hasPassword.value = false
    }
}
