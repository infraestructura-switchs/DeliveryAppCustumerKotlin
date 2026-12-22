package com.freshfastfood;

import android.app.Application;
import android.content.Context;
import android.content.res.Configuration;
import android.util.Log;

import com.bumptech.glide.Glide;
import com.bumptech.glide.GlideBuilder;
import com.freshfastfood.BuildConfig;
import com.freshfastfood.utils.LocaleHelper;
import com.google.firebase.FirebaseApp;
import com.onesignal.OneSignal;

public class MyApplication extends Application {
    public static Context mContext;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LocaleHelper.wrap(base));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        LocaleHelper.followSystemLocales();
        com.freshfastfood.core.network.ApiEnvironment.Companion.lockForProcess(
                com.freshfastfood.retrofit.APIClient.baseUrl,
                BuildConfig.DEBUG
        );
        if (!Glide.isInitialized()) {
            Glide.init(this, new GlideBuilder().setLogLevel(Log.ERROR));
        }
        FirebaseApp.initializeApp(this);
        mContext = LocaleHelper.wrap(this);
        OneSignal.initWithContext(this, BuildConfig.ONESIGNAL_APP_ID);
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        mContext = LocaleHelper.wrap(this);
    }
}
