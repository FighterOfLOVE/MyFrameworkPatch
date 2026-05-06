package com.android.settings.fuelgauge;

import android.content.Context;
import android.text.Html;
import android.text.Spanned;
import android.util.AttributeSet;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;

public class BatteryTemperatureInfoPreference extends Preference {

    private Spanned mFormattedContent;

    public BatteryTemperatureInfoPreference(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        init();
    }

    public BatteryTemperatureInfoPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    public BatteryTemperatureInfoPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public BatteryTemperatureInfoPreference(Context context) {
        super(context);
        init();
    }

    private void init() {
        setLayoutResource(R.layout.battery_temperature_preference);
        setSelectable(false);
        mFormattedContent = generateContent();
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);

        View rootView = holder.itemView;
        TextView contentText = rootView.findViewById(R.id.battery_temperature_content);

        if (contentText != null) {
            contentText.setText(mFormattedContent);
            contentText.setTextIsSelectable(true);
        }
    }

    private Spanned generateContent() {
        String htmlContent = 
            "<b>导言</b><br/>" +
            "设备温度会随着设备所运行的应用能耗不同，在安全范围内，温度呈现自然上升。同时，受环境等外部因素影响，部分情况下可能导致设备温度过高或过低。小米在设备内聚合了多种探测手段监控设备的温度状态，会在必要时给予提示。<br/><br/>" +

            "<b>一、如何定义“热”与“冷”</b><br/>" +
            "根据国家行业标准GB 4943.1，其规定了电子设备表面的安全运行温度的标准，当设备处于温度标准内运行时，设备各项指标与状态都是正常且安全的。同时，小米公司会对每一款产品进行严格的测试与论证，确保设备的正常运行温度低于法律法规的要求。<br/><br/>" +

            "<b>二、设备为什么会发热</b><br/>" +
            "设备内的芯片及电子元件在正常使用过程中，一部分能量以热能的形式散发，从而使设备器件的温度自然升高。所以只要设备在运行，就会不可避免的出现不同程度的发热现象。<br/><br/>" +

            "什么情况下设备会发热<br/>" +
            "以下情况可能会导致设备温度升高，这是设备元器件在运行过程中的正常现象，当结束以下使用场景后，设备温度会逐渐降低至正常水平。<br/>" +
            "1. 使用过程中：<br/>" +
            "• 首次激活设备使用的1~2天内<br/>" +
            "• 换机或数据备份、数据恢复<br/>" +
            "• 持续地下载、安装、更新APP<br/>" +
            "• 使用高功率充电器为设备快速充电<br/>" +
            "• 长时间使用高画质、高帧率、3D画面类游戏APP，或同类型的画面处理APP<br/>" +
            "• 长时间持续快速拍照、使用高画质录像功能<br/>" +
            "• 使用跑分等CPU、GPU性能评测软件<br/>" +
            "• 小窗、悬浮窗等多任务并行使用<br/><br/>" +

            "2. 特殊环境/状态下：<br/>" +
            "• 在较高的环境温度下持续使用<br/>" +
            "• 在散热不佳的环境下使用，如物体包裹、长时间置于其他热源附近等情况<br/>" +
            "• 长期在强光环境下使用，或持续被阳光照射<br/>" +
            "• 长期在WLAN、移动网络信号较差的情况下使用设备<br/><br/>" +

            "<b>三、设备温度较高或较低时的保护策略</b><br/>" +
            "1. 当设备感知到温度过高并超过最佳工作范围时，可能会自动激发以下的保护性策略：<br/>" +
            "• 屏幕逐渐变暗，包括室外阳光照射环境下<br/>" +
            "• 充电速率减缓，包括有线充电、无线充电，灭屏状态或亮屏使用中的情况<br/>" +
            "• 使用高性能游戏、跑分、评测等软件时，性能降低<br/>" +
            "• 5G信号切换为4G状态<br/>" +
            "• 暂时关闭热点、闪光灯等组件<br/><br/>" +

            "以上的情况都是为了保护用户的热体验及热安全而设定的，属于正常现象。当设备降温冷却后，设备的各项性能会逐步恢复。";

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            return Html.fromHtml(htmlContent, Html.FROM_HTML_MODE_LEGACY);
        } else {
            return Html.fromHtml(htmlContent);
        }
    }

    @Override
    public boolean isEnabled() {
        return false;
    }
}