package com.moyun.weather.dlam.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.moyun.weather.dlam.data.WeatherRepository
import com.moyun.weather.dlam.data.model.WeatherData
import com.moyun.weather.dlam.ui.widget.WidgetRefresher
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
                _state.value = UiState.Success(WeatherRepository.load(getApplication()))
                // 实时性：主 App 天气刷新成功后，主动请求全部桌面小组件立即刷新。
                // （WeatherFragment 在写入 widget 快照后也会调用，这里再加一道兜底，确保链路稳定）
                runCatching { WidgetRefresher.refreshAll(getApplication()) }
            } catch (e: Exception) {
                _state.value = UiState.Error(e.message ?: "天气数据加载失败")
            }
        }
    }
}
