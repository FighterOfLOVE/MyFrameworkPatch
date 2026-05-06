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

public class BatteryHealthInfoPreference extends Preference {

    private Spanned mFormattedContent;

    public BatteryHealthInfoPreference(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        init();
    }

    public BatteryHealthInfoPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    public BatteryHealthInfoPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public BatteryHealthInfoPreference(Context context) {
        super(context);
        init();
    }

    private void init() {
        setLayoutResource(R.layout.battery_health_preference);
        setSelectable(false);
        mFormattedContent = generateContent();
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);

        View rootView = holder.itemView;
        ImageView imageView = rootView.findViewById(R.id.battery_health_image);
        TextView contentText = rootView.findViewById(R.id.battery_health_content);

        if (contentText != null) {
            contentText.setText(mFormattedContent);
            contentText.setTextIsSelectable(true);
        }

        if (imageView != null) {
            imageView.setImageResource(R.drawable.ic_battery_health);
        }
    }

    private Spanned generateContent() {
        String htmlContent = 
            "<b>导言</b><br/>" +
            "电池健康状态会随着设备使用时间的增长而自然下降，但是我们可以通过合理使用电池，注意用机习惯的方式延缓电池老化，在有限的时间尺度内尽可能提升电池性能。<br/><br/>" +

            "<b>一、什么是“电池健康”</b><br/>" +
            "“电池健康”是评估电池寿命的指标，用以表示当前的电池最大容量与一块全新的电池之间的差距。电池健康状态越好，电池在单次电量周期内的可用时间越长，反之则越短。<br/><br/>" +

            "<b>二、为什么电池会“老化”</b><br/>" +
            "随着设备使用时间变长，电池健康会自然下降，这是锂离子电池的化学特性所导致的，是无法避免的正常现象。<br/><br/>" +
            "电池的健康状态和您的用机环境与使用习惯有关，如电池长时间处于高温环境、长时间保持满电量，或经常将电量用尽都会导致电池健康状态下降更快。<br/><br/>" +

            "<b>三、如何延长电池使用时间，延缓电池老化</b><br/>" +
            "1. 避免设备长时间处于高温环境下：<br/>" +
            "15℃~28℃是电池体现最佳性能的环境温度。设备长时间处于环境温度高于35℃时，将会加速电池老化，使电池性能降低。<br/><br/>" +

            "2. 避免极端低温环境下使用电池：<br/>" +
            "在低于0℃的寒冷环境下使用设备时，电池可使用时间会暂时缩短，这是电池的化学低温特性导致的，回到常温温度范围后，电池可用时间方可恢复正常。<br/><br/>" +

            "3. 避免长时间饱充电池或频繁将电量用光：<br/>" +
            "电池电量在40%~80%时是维持电池寿命最佳的电量使用范围。长时间将电池保持在充满电的状态下或频繁将电池电量耗尽的行为都会加速电池寿命下降。建议您充满电后随手拔除充电器，并在电池电量不足时及时补电，以延缓电池老化。<br/><br/>" +

            "以上仅为从电池原理层面有助于电池寿命提升的建议，电池是消耗品，建议根据实际使用情况有选择的对电池进行合理养护。";
        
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