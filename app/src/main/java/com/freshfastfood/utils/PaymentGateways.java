package com.freshfastfood.utils;

import com.freshfastfood.model.PaymentItem;

import java.util.List;
import java.util.Locale;

/**
 * Classifies payment methods from {@code api/paymentgateway.php} (payment_list).
 * Offline methods (Efectivo, Transferencia, …) place the order immediately.
 * Razorpay/PayPal SDKs only run when that API row has real credentials.
 */
public final class PaymentGateways {

    private PaymentGateways() {
    }

    public static boolean isActive(PaymentItem item) {
        if (item == null) {
            return false;
        }
        String status = item.getStatus();
        if (status == null || status.trim().isEmpty()) {
            return true;
        }
        String s = status.trim();
        return "1".equals(s) || "true".equalsIgnoreCase(s);
    }

    public static boolean hasSdkCredentials(PaymentItem item) {
        if (item == null) {
            return false;
        }
        String value = blankToEmpty(item.getCredValue());
        return !value.isEmpty()
                && !"-".equals(value)
                && !"xxxx".equalsIgnoreCase(value)
                && !"null".equalsIgnoreCase(value);
    }

    public static boolean isRazorpay(PaymentItem item) {
        if (item == null) {
            return false;
        }
        return contains(item.getTitle(), "razorpay")
                || contains(item.getCredTitle(), "razorpay")
                || contains(item.getCredTitle(), "key_id")
                || contains(item.getCredTitle(), "key id");
    }

    public static boolean isPaypal(PaymentItem item) {
        if (item == null) {
            return false;
        }
        return contains(item.getTitle(), "paypal")
                || contains(item.getCredTitle(), "paypal");
    }

    public static boolean useRazorpaySdk(PaymentItem item) {
        return isActive(item) && isRazorpay(item) && hasSdkCredentials(item);
    }

    public static boolean usePaypalSdk(PaymentItem item) {
        return isActive(item) && isPaypal(item) && hasSdkCredentials(item);
    }

    /**
     * Find the selected method in the live API list (id first, then title).
     */
    public static PaymentItem findActive(List<PaymentItem> fromApi, PaymentItem selected) {
        if (fromApi == null || fromApi.isEmpty()) {
            return null;
        }
        if (selected != null) {
            String id = blankToEmpty(selected.getId());
            if (!id.isEmpty()) {
                for (PaymentItem item : fromApi) {
                    if (isActive(item) && id.equals(blankToEmpty(item.getId()))) {
                        return item;
                    }
                }
            }
            String title = blankToEmpty(selected.getTitle());
            if (!title.isEmpty()) {
                for (PaymentItem item : fromApi) {
                    if (isActive(item) && title.equalsIgnoreCase(blankToEmpty(item.getTitle()))) {
                        return item;
                    }
                }
            }
        }
        return null;
    }

    private static boolean contains(String raw, String needle) {
        return blankToEmpty(raw).toLowerCase(Locale.US).contains(needle);
    }

    private static String blankToEmpty(String raw) {
        return raw == null ? "" : raw.trim();
    }
}
