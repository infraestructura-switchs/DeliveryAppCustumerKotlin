package com.freshfastfood.utils;

import android.app.Activity;
import android.content.Context;
import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.freshfastfood.R;
import com.freshfastfood.retrofit.APIClient;

/**
 * Loads catalog media with a local fallback when the URL is missing or the server returns 404.
 */
public final class MediaImages {

    private MediaImages() {
    }

    public static void load(Context context, ImageView view, String path) {
        load(context, view, path, R.drawable.empty);
    }

    public static void load(Context context, ImageView view, String path, int fallbackRes) {
        if (view == null) {
            return;
        }
        if (!isUsableContext(context)) {
            view.setImageResource(fallbackRes);
            return;
        }
        String url = APIClient.mediaUrl(path);
        if (url == null || url.trim().isEmpty()) {
            view.setImageResource(fallbackRes);
            return;
        }
        Glide.with(context)
                .load(url)
                .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
                .placeholder(fallbackRes)
                .error(fallbackRes)
                .fallback(fallbackRes)
                .into(view);
    }

    private static boolean isUsableContext(Context context) {
        if (context == null) {
            return false;
        }
        if (context instanceof Activity) {
            Activity activity = (Activity) context;
            return !activity.isFinishing() && !activity.isDestroyed();
        }
        return true;
    }
}
