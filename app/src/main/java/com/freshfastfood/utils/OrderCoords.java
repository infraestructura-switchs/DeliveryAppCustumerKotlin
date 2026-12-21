package com.freshfastfood.utils;

public final class OrderCoords {

    private OrderCoords() {
    }

    public static boolean usable(Double lat, Double lng) {
        return lat != null && lng != null
                && Math.abs(lat) > 0.000001
                && Math.abs(lng) > 0.000001;
    }

    public static boolean isLiveStatus(String rawStatus) {
        String key = DisplayText.statusKey(rawStatus);
        return "asignado".equals(key) || "processing".equals(key);
    }
}
