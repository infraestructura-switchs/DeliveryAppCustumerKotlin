package com.freshfastfood.retrofit;

import android.util.Log;
import android.widget.Toast;

import com.freshfastfood.MyApplication;
import com.freshfastfood.R;
import com.freshfastfood.utils.AppStrings;
import com.freshfastfood.utils.Utiles;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class GetResult {
    public static MyListener myListener;
    public static String lastError = null;

    public void callForLogin(Call<JsonObject> call, String callno) {
        lastError = null;
        final MyListener listener = myListener;

        if (!Utiles.internetChack()) {
            lastError = AppStrings.orFallback(null, R.string.error_no_internet,
                    "Please Check Your Internet Connection");
            if (MyApplication.mContext != null) {
                Toast.makeText(MyApplication.mContext, lastError, Toast.LENGTH_SHORT).show();
            }
            notifyCallback(listener, null, callno);
            return;
        }

        call.enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                if (com.freshfastfood.BuildConfig.DEBUG) {
                    Log.d("GetResult", "code=" + response.code() + " callno=" + callno);
                }

                if (response.body() != null) {
                    notifyCallback(listener, response.body(), callno);
                    return;
                }

                JsonObject fromError = parseErrorBody(response.errorBody());
                if (fromError != null) {
                    notifyCallback(listener, fromError, callno);
                    return;
                }

                lastError = AppStrings.get(R.string.error_server_empty, response.code());
                if (lastError == null || lastError.isEmpty()) {
                    lastError = "Server responded " + response.code() + " with no data.";
                }
                Log.e("GetResult", lastError);
                notifyCallback(listener, null, callno);
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                lastError = ApiErrorMapper.mapFailure(t);
                Log.e("GetResult", "onFailure: " + lastError, t);
                notifyCallback(listener, null, callno);
            }
        });
    }

    public static String errorOr(String fallback) {
        if (lastError != null && !lastError.trim().isEmpty()) {
            return lastError;
        }
        return fallback;
    }

    private static void notifyCallback(MyListener listener, JsonObject result, String callno) {
        if (listener == null) {
            return;
        }
        try {
            listener.callback(result, callno);
        } catch (Exception e) {
            Log.e("GetResult", "callback failed callno=" + callno, e);
        }
    }

    private static JsonObject parseErrorBody(ResponseBody errorBody) {
        if (errorBody == null) {
            return null;
        }
        try {
            String raw = errorBody.string();
            if (raw == null || raw.trim().isEmpty()) {
                return null;
            }
            return JsonParser.parseString(raw).getAsJsonObject();
        } catch (Exception e) {
            Log.e("GetResult", "parseErrorBody", e);
            return null;
        }
    }

    public interface MyListener {
        void callback(JsonObject result, String callNo);
    }

    public void setMyListener(MyListener listener) {
        myListener = listener;
    }
}
