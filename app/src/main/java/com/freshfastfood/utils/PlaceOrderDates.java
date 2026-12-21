package com.freshfastfood.utils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Delivery date for checkout: tomorrow through five days ahead, {@code dd-MM-yyyy}.
 */
public final class PlaceOrderDates {

    public static final String PATTERN = "dd-MM-yyyy";
    public static final int MIN_OFFSET_DAYS = 1;
    public static final int MAX_OFFSET_DAYS = 5;

    private PlaceOrderDates() {
    }

    public static SimpleDateFormat formatter() {
        SimpleDateFormat sdf = new SimpleDateFormat(PATTERN, Locale.US);
        sdf.setLenient(false);
        return sdf;
    }

    public static Calendar startOfDay(Calendar src) {
        Calendar c = (Calendar) src.clone();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c;
    }

    public static Calendar today() {
        return startOfDay(Calendar.getInstance());
    }

    public static Calendar minDeliveryDate() {
        Calendar c = today();
        c.add(Calendar.DATE, MIN_OFFSET_DAYS);
        return c;
    }

    public static Calendar maxDeliveryDate() {
        Calendar c = today();
        c.add(Calendar.DATE, MAX_OFFSET_DAYS);
        return c;
    }

    public static String format(Calendar calendar) {
        return formatter().format(calendar.getTime());
    }

    public static Calendar parse(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return minDeliveryDate();
        }
        try {
            Date parsed = formatter().parse(raw.trim());
            Calendar c = Calendar.getInstance();
            c.setTime(parsed);
            return startOfDay(c);
        } catch (ParseException e) {
            return minDeliveryDate();
        }
    }

    public static Calendar clamp(Calendar date) {
        Calendar c = startOfDay(date);
        Calendar min = minDeliveryDate();
        Calendar max = maxDeliveryDate();
        if (c.before(min)) {
            return min;
        }
        if (c.after(max)) {
            return max;
        }
        return c;
    }

    public static Calendar shift(String displayed, int deltaDays) {
        Calendar c = parse(displayed);
        c.add(Calendar.DATE, deltaDays);
        return clamp(c);
    }
}
