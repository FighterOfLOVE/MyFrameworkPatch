package com.android.systemui.aoro;

import android.content.res.TypedArray;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

public class NavigationTutorialPagerAdapter extends RecyclerView.Adapter<
        NavigationTutorialPagerAdapter.PageViewHolder> {

    private final int[] mPageResIds;

    public NavigationTutorialPagerAdapter(TypedArray pages) {
        final int count = pages.length();
        mPageResIds = new int[count];
        for (int i = 0; i < count; i++) {
            mPageResIds[i] = pages.getResourceId(i, 0);
        }
        pages.recycle();
    }

    @Override
    public int getItemCount() {
        return mPageResIds.length;
    }

    @NonNull
    @Override
    public PageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ImageView imageView = new ImageView(parent.getContext());
        imageView.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imageView.setAdjustViewBounds(true);
        return new PageViewHolder(imageView);
    }

    @Override
    public void onBindViewHolder(@NonNull PageViewHolder holder, int position) {
        int resId = mPageResIds[position];
        if (resId != 0) {
            holder.imageView.setImageResource(resId);
        } else {
            holder.imageView.setImageDrawable(null);
        }
    }

    static final class PageViewHolder extends RecyclerView.ViewHolder {
        final ImageView imageView;

        PageViewHolder(ImageView imageView) {
            super(imageView);
            this.imageView = imageView;
        }
    }
}
