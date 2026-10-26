package com.moyun.weather.dlam.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.moyun.weather.dlam.data.WeatherRepository
import com.moyun.weather.dlam.data.model.WeatherData
import com.moyun.weather.dlam.notif.FavoriteAlertWatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class WeatherViewModel(app: Application) : AndroidViewModel(app) {

    sealed class UiState {
        data object Loading : UiState()
        data class Success(val data: WeatherData) : UiState()
        data class Error(val message: String) : UiState()
    }

    private val _state = MutableStateFlow<UiState>(UiState.Loading)
    val state: StateFlow<UiState> = _state

    val latest: WeatherData? get() = (_state.value as? UiState.Success)?.data

    fun refresh() {
        viewModelScope.launch {
            _state.value = UiState.Loading
            try {
                val data = WeatherRepository.load(getApplication())
                _state.value = UiState.Success(data)
                // 主数据成功后，异步巡检特别关注城市的预警；独立协程，失败不影响主流程
                viewModelScope.launch(Dispatchers.IO) {
                    FavoriteAlertWatcher.check(getApplication())
                }
            } catch (e: Exception) {
                _state.value = UiState.Error(e.message ?: "天气数据加载失败")
            }
        }
    }
}
