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
            // v1.9.18：冷启动/刷新时先立即展示缓存天气（不卡 Loading 白屏），
            // 然后后台拉取新数据，成功后自动刷新页面；失败则保留缓存，不跳到错误页。
            val cached = WeatherRepository.peekCache()
            if (cached != null && _state.value !is UiState.Success) {
                _state.value = UiState.Success(cached)
            } else if (_state.value !is UiState.Success) {
                _state.value = UiState.Loading
            }
            try {
                val fresh = WeatherRepository.load(getApplication())
                _state.value = UiState.Success(fresh)
                // 实时性：主 App 天气刷新成功后，主动请求全部桌面小组件立即刷新。
                runCatching { WidgetRefresher.refreshAll(getApplication()) }
            } catch (e: Exception) {
                // 已有成功数据（缓存或旧数据）时不打断显示，仅在完全无数据时报错。
                if (_state.value !is UiState.Success) {
                    _state.value = UiState.Error(e.message ?: "天气数据加载失败")
                }
            }
        }
    }
}
