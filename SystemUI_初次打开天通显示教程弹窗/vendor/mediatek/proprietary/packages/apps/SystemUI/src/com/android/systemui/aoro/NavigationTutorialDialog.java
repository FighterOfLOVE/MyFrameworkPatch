package com.android.systemui.aoro;

import android.content.Context;
import android.content.res.TypedArray;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.viewpager2.widget.ViewPager2;

import com.android.systemui.R;
import com.android.systemui.statusbar.phone.SystemUIDialog;

public class NavigationTutorialDialog extends SystemUIDialog {

    private static NavigationTutorialDialog sShowingDialog;

    public static void show(Context context) {
        Context appContext = context.getApplicationContext();
        Runnable showAction = () -> {
            if (sShowingDialog != null && sShowingDialog.isShowing()) {
                return;
            }
            sShowingDialog = new NavigationTutorialDialog(appContext);
            sShowingDialog.setOnDismissListener(dialog -> sShowingDialog = null);
            sShowingDialog.show();
        };
        if (Looper.myLooper() == Looper.getMainLooper()) {
            showAction.run();
        } else {
            new Handler(Looper.getMainLooper()).post(showAction);
        }
    }

    private NavigationTutorialDialog(Context context) {
        super(context);
        setShowForAllUsers(true);
        setCancelable(false);

        View content = LayoutInflater.from(context)
                .inflate(R.layout.navigation_tutorial_dialog, null);
        setView(content);

        TextView pageIndicator = content.findViewById(R.id.navigation_tutorial_page_indicator);
        Button readButton = content.findViewById(R.id.navigation_tutorial_read_button);
        ViewPager2 viewPager = content.findViewById(R.id.navigation_tutorial_pager);

        TypedArray pages = context.getResources().obtainTypedArray(R.array.navigation_tutorial_pages);
        int pageCount = pages.length();
        viewPager.setAdapter(new NavigationTutorialPagerAdapter(pages));

        pageIndicator.setText(context.getString(
                R.string.navigation_tutorial_page_indicator, 1, pageCount));

        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                pageIndicator.setText(context.getString(
                        R.string.navigation_tutorial_page_indicator, position + 1, pageCount));
            }
        });

        readButton.setOnClickListener(v -> {
            android.os.SystemProperties.set("persist.sys.aoro.navigation_tutorial_read", "1");
            dismiss();
        });
    }
}
