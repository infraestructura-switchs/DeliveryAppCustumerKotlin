package com.freshfastfood.utils;

import com.freshfastfood.model.OrderDatum;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Day keys for the order list: prefer delivery date ({@code ddate}), else {@code order_date}.
 */
public final class OrderHistoryDates {

    public static final String KEY_PATTERN = "yyyy-MM-dd";

    private OrderHistoryDates() {
    }

    public static String todayKey() {
        return dayKey(Calendar.getInstance());
    }

    public static String dayKey(Calendar calendar) {
        return formatter(KEY_PATTERN).format(startOfDay(calendar).getTime());
    }

    public static Calendar startOfDay(Calendar src) {
        Calendar c = (Calendar) src.clone();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c;
    }

    public static String parseToKey(String raw) {
        if (raw == null) {
            return "";
        }
        String value = raw.trim();
        if (value.isEmpty() || "--".equals(value)) {
            return "";
        }
        if (value.length() >= 10 && value.charAt(4) == '-') {
            Date parsed = tryParse(value.substring(0, 10), KEY_PATTERN);
            if (parsed != null) {
                Calendar c = Calendar.getInstance();
                c.setTime(parsed);
                return dayKey(c);
            }
        }
        Date dmy = tryParse(value.length() >= 10 ? value.substring(0, 10) : value, "dd-MM-yyyy");
        if (dmy != null) {
            Calendar c = Calendar.getInstance();
            c.setTime(dmy);
            return dayKey(c);
        }
        Date slash = tryParse(value.length() >= 10 ? value.substring(0, 10) : value, "dd/MM/yyyy");
        if (slash != null) {
            Calendar c = Calendar.getInstance();
            c.setTime(slash);
            return dayKey(c);
        }
        return "";
    }

    public static String listDayKey(OrderDatum order) {
        if (order == null) {
            return "";
        }
        String delivery = parseToKey(order.getDdate());
        if (!delivery.isEmpty()) {
            return delivery;
        }
        return parseToKey(order.getOrderDate());
    }

    public static Calendar parseKey(String key) {
        Date parsed = tryParse(key, KEY_PATTERN);
        Calendar c = Calendar.getInstance();
        if (parsed != null) {
            c.setTime(parsed);
        }
        return startOfDay(c);
    }

    public static String shiftKey(String key, int deltaDays) {
        Calendar c = parseKey(key == null || key.isEmpty() ? todayKey() : key);
        c.add(Calendar.DATE, deltaDays);
        return dayKey(c);
    }

    public static boolean isToday(String key) {
        return todayKey().equals(key);
    }

    public static List<OrderDatum> filter(List<OrderDatum> all, String dayKeyOrNull, String statusKeyOrNull) {
        List<OrderDatum> out = new ArrayList<>();
        if (all == null) {
            return out;
        }
        for (OrderDatum order : all) {
            if (dayKeyOrNull != null && !dayKeyOrNull.equals(listDayKey(order))) {
                continue;
            }
            if (statusKeyOrNull != null) {
                String status = DisplayText.statusKey(order.getStatusRaw());
                if (!statusKeyOrNull.equals(status)) {
                    continue;
                }
            }
            out.add(order);
        }
        return out;
    }

    public static Map<String, List<OrderDatum>> groupByDay(List<OrderDatum> orders) {
        LinkedHashMap<String, List<OrderDatum>> grouped = new LinkedHashMap<>();
        if (orders == null) {
            return grouped;
        }
        for (OrderDatum order : orders) {
            String key = listDayKey(order);
            List<OrderDatum> bucket = grouped.get(key);
            if (bucket == null) {
                bucket = new ArrayList<>();
                grouped.put(key, bucket);
            }
            bucket.add(order);
        }
        List<String> keys = new ArrayList<>(grouped.keySet());
        Collections.sort(keys, Collections.reverseOrder());
        LinkedHashMap<String, List<OrderDatum>> sorted = new LinkedHashMap<>();
        List<OrderDatum> unknown = grouped.get("");
        for (String key : keys) {
            if (key == null || key.isEmpty()) {
                continue;
            }
            sorted.put(key, grouped.get(key));
        }
        if (unknown != null) {
            sorted.put("", unknown);
        }
        return sorted;
    }

    private static SimpleDateFormat formatter(String pattern) {
        SimpleDateFormat sdf = new SimpleDateFormat(pattern, Locale.US);
        sdf.setLenient(false);
        return sdf;
    }

    private static Date tryParse(String raw, String pattern) {
        try {
            return formatter(pattern).parse(raw);
        } catch (ParseException e) {
            return null;
        }
    }
}
