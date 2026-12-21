package com.freshfastfood.utils;

import android.content.Context;

import com.freshfastfood.R;

public final class AddressTypes {
    public static final String HOME = "Casa";
    public static final String WORK = "Trabajo";
    public static final String OTHER = "Otro";

    private AddressTypes() {
    }

    public static String[] keys() {
        return new String[]{HOME, WORK, OTHER};
    }

    public static String normalize(String raw) {
        if (raw == null) {
            return HOME;
        }
        String t = raw.trim();
        if (t.isEmpty() || t.equalsIgnoreCase(HOME) || t.equalsIgnoreCase("Home")
                || t.equalsIgnoreCase("House")) {
            return HOME;
        }
        if (t.equalsIgnoreCase(WORK) || t.equalsIgnoreCase("Work")
                || t.equalsIgnoreCase("Office") || t.equalsIgnoreCase("Oficina")) {
            return WORK;
        }
        if (t.equalsIgnoreCase(OTHER) || t.equalsIgnoreCase("Other")) {
            return OTHER;
        }
        return OTHER;
    }

    public static String label(Context context, String raw) {
        if (context == null) {
            return raw == null ? "" : raw.trim();
        }
        String original = raw == null ? "" : raw.trim();
        String key = normalize(original);
        if (HOME.equals(key)) {
            return context.getString(R.string.address_type_home);
        }
        if (WORK.equals(key)) {
            return context.getString(R.string.address_type_work);
        }
        if (!original.isEmpty() && !original.equalsIgnoreCase(OTHER)
                && !original.equalsIgnoreCase("Other")) {
            return original;
        }
        return context.getString(R.string.address_type_other);
    }
}
