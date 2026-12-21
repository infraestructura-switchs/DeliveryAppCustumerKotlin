package com.freshfastfood.utils;

import android.content.Context;

import com.freshfastfood.R;

import java.util.Locale;

/**
 * Maps backend English labels (order status, payment, home sections) to the device language.
 * Keep API English values for payment/status comparisons; only use these helpers for display.
 */
public final class DisplayText {

    private DisplayText() {
    }

    public static String statusKey(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return "pending";
        }
        String key = raw.trim().toLowerCase(Locale.US);
        if ("asignado".equals(key) || "assigned".equals(key)) {
            return "asignado";
        }
        if ("canceled".equals(key) || "cancelled".equals(key) || "cancel".equals(key)) {
            return "cancelled";
        }
        if ("complete".equals(key) || "completed".equals(key) || "delivered".equals(key)) {
            return "completed";
        }
        if ("processing".equals(key) || "process".equals(key)
                || "on route".equals(key) || "on_route".equals(key)) {
            return "processing";
        }
        if ("ready to ship".equals(key) || "ready_to_ship".equals(key)) {
            return "asignado";
        }
        if ("pending".equals(key) || "pendiente".equals(key)
                || "pickup myself".equals(key) || "self pickup".equals(key)) {
            return "pending";
        }
        return key;
    }

    public static boolean canTrack(String raw) {
        String key = statusKey(raw);
        return "pending".equals(key) || "asignado".equals(key) || "processing".equals(key);
    }

    public static int timelineStep(String raw) {
        String key = statusKey(raw);
        if ("cancelled".equals(key)) {
            return 0;
        }
        if ("asignado".equals(key)) {
            return 2;
        }
        if ("processing".equals(key)) {
            return 3;
        }
        if ("completed".equals(key)) {
            return 4;
        }
        return 1;
    }

    public static String paymentStatusKey(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return "pending";
        }
        String key = raw.trim().toLowerCase(Locale.US);
        if ("paid".equals(key) || "pagado".equals(key)) {
            return "paid";
        }
        if ("failed".equals(key) || "fallido".equals(key)) {
            return "failed";
        }
        if ("refunded".equals(key) || "reembolsado".equals(key)) {
            return "refunded";
        }
        return "pending";
    }

    public static int paymentTimelineStep(String raw) {
        String key = paymentStatusKey(raw);
        if ("failed".equals(key)) {
            return 0;
        }
        if ("paid".equals(key) || "refunded".equals(key)) {
            return 2;
        }
        return 1;
    }

    public static String[] paymentStepLabels(Context context) {
        return new String[]{
                context.getString(R.string.payment_step_pending),
                context.getString(R.string.payment_step_paid)
        };
    }

    public static String paymentStatus(Context context, String raw) {
        if (context == null) {
            return raw == null ? "" : raw;
        }
        switch (paymentStatusKey(raw)) {
            case "paid":
                return context.getString(R.string.payment_status_paid);
            case "failed":
                return context.getString(R.string.payment_status_failed);
            case "refunded":
                return context.getString(R.string.payment_status_refunded);
            case "pending":
            default:
                return context.getString(R.string.payment_status_pending);
        }
    }

    public static String paymentTiming(Context context, String raw) {
        if (context == null) {
            return raw == null ? "" : raw;
        }
        String key = raw == null ? "" : raw.trim().toLowerCase(Locale.US);
        if ("immediate".equals(key) || "now".equals(key) || "prepaid".equals(key)
                || "pay_now".equals(key) || "inmediato".equals(key)) {
            return context.getString(R.string.payment_timing_immediate);
        }
        return context.getString(R.string.payment_timing_on_delivery);
    }

    public static String[] timelineStepLabels(Context context) {
        return new String[]{
                context.getString(R.string.status_step_pending),
                context.getString(R.string.status_step_assigned),
                context.getString(R.string.status_step_processing),
                context.getString(R.string.status_step_completed)
        };
    }

    public static String orderStatus(Context context, String raw) {
        if (raw == null || raw.trim().isEmpty() || context == null) {
            return raw == null ? "" : raw;
        }
        String key = raw.trim().toLowerCase(Locale.US);
        switch (key) {
            case "pending":
                return context.getString(R.string.status_pending);
            case "asignado":
            case "assigned":
                return context.getString(R.string.status_assigned);
            case "processing":
            case "on route":
            case "on_route":
                return context.getString(R.string.status_processing);
            case "ready to ship":
            case "ready_to_ship":
                return context.getString(R.string.status_ready_to_ship);
            case "delivered":
                return context.getString(R.string.status_delivered);
            case "completed":
            case "complete":
                return context.getString(R.string.status_completed);
            case "cancelled":
            case "canceled":
                return context.getString(R.string.status_cancelled);
            case "pickup myself":
            case "self pickup":
                return context.getString(R.string.self_pickup);
            default:
                return raw;
        }
    }

    public static String timelineEventTitle(Context context, String event, String from, String to) {
        return timelineEventTitle(context, event, from, to, "", "");
    }

    public static String timelineEventTitle(Context context, String event, String from, String to,
                                            String paymentFrom, String paymentTo) {
        String kind = event == null ? "" : event.trim().toLowerCase(Locale.US);
        if ("payment".equals(kind)) {
            String payFrom = paymentFrom == null || paymentFrom.trim().isEmpty() ? from : paymentFrom;
            String payTo = paymentTo == null || paymentTo.trim().isEmpty() ? to : paymentTo;
            String fromLabel = payFrom == null || payFrom.trim().isEmpty() ? "" : paymentStatus(context, payFrom);
            String toLabel = payTo == null || payTo.trim().isEmpty() ? "" : paymentStatus(context, payTo);
            if (!fromLabel.isEmpty() && !toLabel.isEmpty()) {
                return context.getString(R.string.timeline_event_payment) + ": " + fromLabel + " → " + toLabel;
            }
            if (!toLabel.isEmpty()) {
                return context.getString(R.string.timeline_event_payment) + ": " + toLabel;
            }
            return timelineEventName(context, event);
        }
        String fromLabel = from == null || from.trim().isEmpty() ? "" : orderStatus(context, from);
        String toLabel = to == null || to.trim().isEmpty() ? "" : orderStatus(context, to);
        if (!fromLabel.isEmpty() && !toLabel.isEmpty()) {
            return fromLabel + " → " + toLabel;
        }
        if (!toLabel.isEmpty()) {
            return toLabel;
        }
        return timelineEventName(context, event);
    }

    public static String timelineEventName(Context context, String event) {
        if (context == null || event == null) {
            return event == null ? "" : event;
        }
        switch (event.trim().toLowerCase(Locale.US)) {
            case "created":
                return context.getString(R.string.timeline_event_created);
            case "assigned":
                return context.getString(R.string.timeline_event_assigned);
            case "unassigned":
                return context.getString(R.string.timeline_event_unassigned);
            case "status":
                return context.getString(R.string.timeline_event_status);
            case "cancelled":
            case "canceled":
                return context.getString(R.string.timeline_event_cancelled);
            case "completed":
                return context.getString(R.string.timeline_event_completed);
            case "payment":
                return context.getString(R.string.timeline_event_payment);
            case "rated":
                return context.getString(R.string.timeline_event_rated);
            case "updated":
                return context.getString(R.string.timeline_event_updated);
            default:
                return event;
        }
    }

    public static String timelineActor(Context context, String type, String name) {
        if (context == null) {
            return name == null ? "" : name;
        }
        String key = type == null ? "system" : type.trim().toLowerCase(Locale.US);
        int res;
        switch (key) {
            case "admin":
                res = R.string.timeline_actor_admin;
                break;
            case "rider":
                res = R.string.timeline_actor_rider;
                break;
            case "customer":
                res = R.string.timeline_actor_customer;
                break;
            default:
                res = R.string.timeline_actor_system;
                break;
        }
        String label = context.getString(res);
        if (name != null && !name.trim().isEmpty()) {
            return label + " · " + name.trim();
        }
        return label;
    }

    public static String paymentMethod(Context context, String raw) {
        if (raw == null || raw.trim().isEmpty() || context == null) {
            return raw == null ? "" : raw;
        }
        String key = raw.trim().toLowerCase(Locale.US);
        if ("cash on delivery".equals(key) || "cod".equals(key)
                || "efectivo".equals(key) || "contado".equals(key)
                || key.contains("contra entrega") || key.contains("contraentrega")) {
            return context.getString(R.string.payment_cod);
        }
        if ("transferencia".equals(key) || "transfer".equals(key) || "bank transfer".equals(key)) {
            return context.getString(R.string.payment_transfer);
        }
        if ("pickup myself".equals(key) || "self pickup".equals(key)) {
            return context.getString(R.string.self_pickup);
        }
        if ("pay with online".equals(key) || "pay online".equals(key)) {
            return context.getString(R.string.payment_online);
        }
        if ("razorpay".equals(key)) {
            return context.getString(R.string.payment_razorpay);
        }
        if ("paypal".equals(key)) {
            return context.getString(R.string.payment_paypal);
        }
        return raw;
    }

    public static String homeSection(Context context, String raw) {
        if (raw == null || raw.trim().isEmpty() || context == null) {
            return raw == null ? "" : raw;
        }
        String key = raw.trim().toLowerCase(Locale.US);
        if ("featured product".equals(key) || "featured products".equals(key)
                || "featured".equals(key)) {
            return context.getString(R.string.home_featured);
        }
        if ("popular product".equals(key) || "popular products".equals(key)
                || "popular".equals(key)) {
            return context.getString(R.string.home_popular);
        }
        if ("new arrival".equals(key) || "new arrivals".equals(key)) {
            return context.getString(R.string.home_new_arrivals);
        }
        if ("recommended".equals(key) || "recommended product".equals(key)
                || "recommended products".equals(key)) {
            return context.getString(R.string.home_recommended);
        }
        if ("today's special".equals(key) || "todays special".equals(key)
                || "today special".equals(key)) {
            return context.getString(R.string.home_todays_special);
        }
        if ("best seller".equals(key) || "best sellers".equals(key)
                || "bestseller".equals(key) || "bestsellers".equals(key)) {
            return context.getString(R.string.home_best_seller);
        }
        return raw;
    }

    public static boolean isPickupMyself(Context context, String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return false;
        }
        String key = raw.trim();
        if (key.equalsIgnoreCase("Pickup Myself") || key.equalsIgnoreCase("Self Pickup")) {
            return true;
        }
        if (context == null) {
            return false;
        }
        return key.equalsIgnoreCase(context.getString(R.string.pic_myslf))
                || key.equalsIgnoreCase(context.getString(R.string.self_pickup));
    }

    public static boolean isCashOnDelivery(Context context, String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return false;
        }
        String key = raw.trim().toLowerCase(Locale.US);
        if ("cash on delivery".equals(key) || "cod".equals(key)
                || "efectivo".equals(key) || "contado".equals(key)
                || key.contains("contra entrega") || key.contains("contraentrega")
                || key.contains("cash")) {
            return true;
        }
        if (context == null) {
            return false;
        }
        String localized = context.getString(R.string.payment_cod);
        return localized != null && key.equals(localized.trim().toLowerCase(Locale.US));
    }

    /** Bank transfer / local methods that place the order without a card SDK. */
    public static boolean isLocalOfflinePayment(Context context, String raw) {
        if (isCashOnDelivery(context, raw) || isPickupMyself(context, raw)) {
            return true;
        }
        if (raw == null || raw.trim().isEmpty()) {
            return false;
        }
        String key = raw.trim().toLowerCase(Locale.US);
        if (key.contains("transferencia") || key.contains("transfer")
                || key.contains("nequi") || key.contains("daviplata")) {
            return true;
        }
        if (context == null) {
            return false;
        }
        String transfer = context.getString(R.string.payment_transfer);
        return transfer != null && key.equals(transfer.trim().toLowerCase(Locale.US));
    }

    public static boolean isRazorpay(String raw) {
        return raw != null && raw.trim().equalsIgnoreCase("Razorpay");
    }

    public static boolean isPaypal(String raw) {
        return raw != null && (raw.trim().equalsIgnoreCase("Paypal")
                || raw.trim().equalsIgnoreCase("PayPal"));
    }
}
