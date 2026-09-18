package com.moyun.weather.dlam.ui.weather

import android.view.Gravity
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.recyclerview.widget.RecyclerView
import com.moyun.weather.dlam.data.model.HourlyItem
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.theme.Palette
import com.moyun.weather.dlam.util.WeatherUtils

class HourlyAdapter(
    private val items: List<HourlyItem>,
    private val p: Palette
) : RecyclerView.Adapter<HourlyAdapter.VH>() {

    class VH(val box: LinearLayout) : RecyclerView.ViewHolder(box)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val box = LinearLayout(parent.context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(UiKit.dp(10f), UiKit.dp(4f), UiKit.dp(10f), UiKit.dp(4f))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        return VH(box)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.box.removeAllViews()
        holder.box.addView(UiKit.tv(item.time, 12f, p.subTextColor, gravity = Gravity.CENTER))
        val icon = ImageView(holder.box.context).apply {
            setImageResource(WeatherUtils.iconFor(item.text))
            layoutParams = LinearLayout.LayoutParams(UiKit.dp(32f), UiKit.dp(32f))
                .apply { topMargin = UiKit.dp(6f); bottomMargin = UiKit.dp(6f) }
        }
        holder.box.addView(icon)
        holder.box.addView(UiKit.tv("${item.temp}°", 15f, p.textColor, bold = true,
            gravity = Gravity.CENTER))
        item.precipProb?.let {
            if (it > 0) holder.box.addView(
                UiKit.tv("$it%", 11f, 0xFF7AB8FF.toInt(), gravity = Gravity.CENTER))
        }
    }
}
