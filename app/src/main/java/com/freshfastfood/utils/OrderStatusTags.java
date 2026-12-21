package com.freshfastfood.utils;

import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.freshfastfood.R;

/**
 * Soft status tags for order list/detail. Uses muted tints so brand yellow stays on price/actions.
 */
public final class OrderStatusTags {

    private OrderStatusTags() {
    }

    public static int backgroundRes(String rawStatus) {
        switch (DisplayText.statusKey(rawStatus)) {
            case "asignado":
                return R.drawable.bg_status_assigned;
            case "processing":
                return R.drawable.bg_status_processing;
            case "completed":
                return R.drawable.bg_status_completed;
            case "cancelled":
                return R.drawable.bg_status_cancelled;
            case "pending":
            default:
                return R.drawable.bg_status_pending;
        }
    }

    public static int foregroundRes(String rawStatus) {
        switch (DisplayText.statusKey(rawStatus)) {
            case "asignado":
                return R.color.status_assigned_fg;
            case "processing":
                return R.color.status_processing_fg;
            case "completed":
                return R.color.status_completed_fg;
            case "cancelled":
                return R.color.status_cancelled_fg;
            case "pending":
            default:
                return R.color.status_pending_fg;
        }
    }

    public static void apply(TextView view, String rawStatus) {
        if (view == null) {
            return;
        }
        view.setBackgroundResource(backgroundRes(rawStatus));
        view.setTextColor(ContextCompat.getColor(view.getContext(), foregroundRes(rawStatus)));
    }

    public static int paymentBackgroundRes(String rawStatus) {
        switch (DisplayText.paymentStatusKey(rawStatus)) {
            case "paid":
                return R.drawable.bg_status_completed;
            case "failed":
                return R.drawable.bg_status_cancelled;
            case "refunded":
                return R.drawable.bg_status_assigned;
            case "pending":
            default:
                return R.drawable.bg_status_pending;
        }
    }

    public static int paymentForegroundRes(String rawStatus) {
        switch (DisplayText.paymentStatusKey(rawStatus)) {
            case "paid":
                return R.color.status_completed_fg;
            case "failed":
                return R.color.status_cancelled_fg;
            case "refunded":
                return R.color.status_assigned_fg;
            case "pending":
            default:
                return R.color.status_pending_fg;
        }
    }

    public static void applyPayment(TextView view, String rawStatus) {
        if (view == null) {
            return;
        }
        view.setBackgroundResource(paymentBackgroundRes(rawStatus));
        view.setTextColor(ContextCompat.getColor(view.getContext(), paymentForegroundRes(rawStatus)));
    }
}
