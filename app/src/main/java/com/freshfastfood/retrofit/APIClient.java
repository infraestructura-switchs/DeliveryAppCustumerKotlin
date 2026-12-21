package com.freshfastfood.retrofit;


import android.content.Intent;
import android.net.Uri;

import com.freshfastfood.BuildConfig;
import com.freshfastfood.MyApplication;
import com.freshfastfood.activity.LoginActivity;
import com.freshfastfood.utils.SessionManager;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class APIClient {
    private static Retrofit retrofit = null;
    private static UserService userService = null;
    private static final AtomicBoolean SESSION_REDIRECT = new AtomicBoolean(false);

    public static String baseUrl = BuildConfig.BASE_URL;

    /** Turn on only after the Laravel host passes the /v2 smoke. */
    public static final boolean USE_V2 = false;

    /** Relative path (no leading slash) so Retrofit resolves against baseUrl correctly. */
    public static final String APPEND_URL = USE_V2 ? "v2/api/" : "api/";

    public static UserService getInterface() {
        if (userService != null) {
            return userService;
        }

        HttpLoggingInterceptor interceptor = new HttpLoggingInterceptor();
        interceptor.redactHeader("Authorization");
        interceptor.redactHeader("X-Session-Token");
        interceptor.setLevel(BuildConfig.DEBUG
                ? HttpLoggingInterceptor.Level.BASIC
                : HttpLoggingInterceptor.Level.NONE);

        OkHttpClient client = new OkHttpClient.Builder()
                .dns(new ApiDns())
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .callTimeout(45, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .addInterceptor(APIClient::attachSession)
                .addInterceptor(interceptor)
                .build();

        retrofit = new Retrofit.Builder()
                .baseUrl(baseUrl)
                .addConverterFactory(GsonConverterFactory.create())
                .client(client)
                .build();

        userService = retrofit.create(UserService.class);
        return userService;
    }

    /** Join base URL and a relative media path without producing "//". */
    public static String mediaUrl(String path) {
        if (path == null || path.trim().isEmpty()) {
            return "";
        }
        String relative = path.trim();
        if (relative.startsWith("http://") || relative.startsWith("https://")) {
            return relative;
        }
        String root = baseUrl == null ? "" : baseUrl;
        if (root.endsWith("/")) {
            root = root.substring(0, root.length() - 1);
        }
        if (relative.startsWith("/")) {
            relative = relative.substring(1);
        }
        return root + "/" + encodePath(relative);
    }

    /** Encode spaces and reserved chars in each path segment (e.g. banner file names). */
    private static String encodePath(String relative) {
        if (relative == null || relative.isEmpty()) {
            return "";
        }
        String[] parts = relative.split("/", -1);
        StringBuilder encoded = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                encoded.append('/');
            }
            encoded.append(Uri.encode(parts[i]));
        }
        return encoded.toString();
    }

    /** For unit tests. Not used in production. */
    public static void resetForTests() {
        retrofit = null;
        userService = null;
    }

    private static Response attachSession(okhttp3.Interceptor.Chain chain) throws java.io.IOException {
        Request.Builder builder = chain.request().newBuilder()
                .header("Accept", "application/json");
        String token = "";
        if (MyApplication.mContext != null) {
            token = new SessionManager(MyApplication.mContext).getStringData(SessionManager.KEY_TOKEN);
        }
        if (token != null && !token.trim().isEmpty()) {
            String value = token.trim();
            builder.header("Authorization", "Bearer " + value);
            builder.header("X-Session-Token", value);
        }
        Request request = builder.build();
        Response response = chain.proceed(request);
        if (response.code() == 401 && request.header("Authorization") != null && MyApplication.mContext != null) {
            if (SESSION_REDIRECT.compareAndSet(false, true)) {
                new SessionManager(MyApplication.mContext).logoutUser();
                Intent intent = new Intent(MyApplication.mContext, LoginActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                MyApplication.mContext.startActivity(intent);
            }
        } else if (response.isSuccessful()) {
            SESSION_REDIRECT.set(false);
        }
        return response;
    }
}
