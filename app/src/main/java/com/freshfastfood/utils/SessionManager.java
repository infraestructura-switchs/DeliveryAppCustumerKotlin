package com.freshfastfood.utils;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.preference.PreferenceManager;

import com.freshfastfood.model.Address;
import com.freshfastfood.model.User;
import com.google.gson.Gson;

public class SessionManager {
    private final SharedPreferences mPrefs;
    private static final String KEY_ENV_NAMESPACE = "chasqui_env_namespace";
    public static String login = "login";
    public static final String KEY_TOKEN = "session_token";
    public static String isopen = "isopen";
    public static String userdata = "Userdata";
    public static String address1 = "address";
    public static boolean iscart = false;
    public static String area = "area";
    public static String currncy = "currncy";
    public static String privacy = "privacy_policy";
    public static String tremcodition = "tremcodition";
    public static String aboutUs = "about_us";
    public static String contactUs = "contact_us";
    public static String oMin = "o_min";
    public static String razKey = "raz_key";
    public static String tax = "tax";
    public static String CURRUNCY = "currncy";
    public static String COUPON = "coupon";
    public static String COUPONID = "couponid";
    public static String WALLET = "wallet";

    public SessionManager(Context context) {
        mPrefs = PreferenceManager.getDefaultSharedPreferences(context);
        enforceEnvironmentIsolation();
    }

    private void enforceEnvironmentIsolation() {
        String activeNs = com.freshfastfood.core.network.ApiEnvironment.sessionNamespace();
        String storedNs = mPrefs.getString(KEY_ENV_NAMESPACE, "");
        if (!storedNs.isEmpty() && !storedNs.equals(activeNs)) {
            logoutUser();
        }
        if (!activeNs.equals(mPrefs.getString(KEY_ENV_NAMESPACE, ""))) {
            mPrefs.edit().putString(KEY_ENV_NAMESPACE, activeNs).apply();
        }
    }

    public void setStringData(String key, String val) {
        if (KEY_TOKEN.equals(key)) {
            SecureTokenStore.saveToken(mPrefs, KEY_TOKEN, val);
            return;
        }
        mPrefs.edit().putString(key, val).apply();
    }

    public String getStringData(String key) {
        if (KEY_TOKEN.equals(key)) {
            return SecureTokenStore.readToken(mPrefs, KEY_TOKEN);
        }
        return mPrefs.getString(key, "");
    }

    public void setFloatData(String key, float val) {
        mPrefs.edit().putFloat(key, val).apply();
    }

    public float getFloatData(String key) {
        return mPrefs.getFloat(key, 0);
    }

    public void setBooleanData(String key, Boolean val) {
        mPrefs.edit().putBoolean(key, val).apply();
    }

    public boolean getBooleanData(String key) {
        return mPrefs.getBoolean(key, false);
    }

    public void setIntData(String key, int val) {
        mPrefs.edit().putInt(key, val).apply();
    }

    public int getIntData(String key) {
        return mPrefs.getInt(key, 0);
    }

    public void setUserDetails(String key, User val) {
        if (val != null) {
            val.normalizeIds();
            // SEC-04: never persist plaintext password inside cached user JSON
            val.setPassword("");
        }
        mPrefs.edit().putString(userdata, new Gson().toJson(val)).apply();
    }

    public User getUserDetails(String key) {
        String raw = mPrefs.getString(userdata, "");
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        User user = new Gson().fromJson(raw, User.class);
        if (user != null) {
            user.normalizeIds();
        }
        return user;
    }

    public String getUid() {
        User user = getUserDetails("");
        return user == null ? null : user.resolveUid();
    }

    public boolean hasSessionToken() {
        String token = getStringData(KEY_TOKEN);
        return token != null && !token.trim().isEmpty();
    }

    public boolean isClientLoggedIn() {
        if (!getBooleanData(login) || !User.isRealId(getUid())) {
            return false;
        }
        if (com.freshfastfood.core.network.ApiEnvironment.usesNestJs()) {
            return hasSessionToken();
        }
        return true;
    }

    public String uidForApi() {
        return uidForApi(getUserDetails(""));
    }

    /**
     * PHP empty("0") is true and rejects history/order APIs. Guests send "00".
     */
    public static String uidForApi(User user) {
        if (user == null) {
            return "00";
        }
        String uid = user.resolveUid();
        if (uid == null || uid.trim().isEmpty()) {
            return "00";
        }
        return uid.trim();
    }

    public void setAddress(String key, Address val) {
        mPrefs.edit().putString(address1, new Gson().toJson(val)).apply();
    }

    public Address getAddress(String key) {
        String raw = mPrefs.getString(address1, "");
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        return new Gson().fromJson(raw, Address.class);
    }

    public void logoutUser() {
        String activeNs = com.freshfastfood.core.network.ApiEnvironment.sessionNamespace();
        SecureTokenStore.clearToken(mPrefs, KEY_TOKEN);
        mPrefs.edit()
                .clear()
                .putString(KEY_ENV_NAMESPACE, activeNs)
                .commit();
    }
}
