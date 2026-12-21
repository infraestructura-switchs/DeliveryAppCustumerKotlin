package com.freshfastfood.utils;

import com.freshfastfood.R;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class OrderStatusTagsTest {

    @Test
    public void mapsEachStatusToItsOwnTint() {
        assertEquals(R.drawable.bg_status_pending, OrderStatusTags.backgroundRes("pending"));
        assertEquals(R.drawable.bg_status_assigned, OrderStatusTags.backgroundRes("asignado"));
        assertEquals(R.drawable.bg_status_processing, OrderStatusTags.backgroundRes("processing"));
        assertEquals(R.drawable.bg_status_completed, OrderStatusTags.backgroundRes("completed"));
        assertEquals(R.drawable.bg_status_cancelled, OrderStatusTags.backgroundRes("cancelled"));
    }

    @Test
    public void aliasesUseTheSameTagAsCanonicalStatus() {
        assertEquals(R.color.status_assigned_fg, OrderStatusTags.foregroundRes("assigned"));
        assertEquals(R.color.status_completed_fg, OrderStatusTags.foregroundRes("delivered"));
        assertEquals(R.color.status_cancelled_fg, OrderStatusTags.foregroundRes("canceled"));
        assertEquals(R.color.status_pending_fg, OrderStatusTags.foregroundRes("pickup myself"));
    }

    @Test
    public void mapsEachPaymentStatusToItsOwnTint() {
        assertEquals(R.drawable.bg_status_pending, OrderStatusTags.paymentBackgroundRes("pending"));
        assertEquals(R.drawable.bg_status_completed, OrderStatusTags.paymentBackgroundRes("paid"));
        assertEquals(R.drawable.bg_status_cancelled, OrderStatusTags.paymentBackgroundRes("failed"));
        assertEquals(R.drawable.bg_status_assigned, OrderStatusTags.paymentBackgroundRes("refunded"));
    }

    @Test
    public void paymentAliasesUseTheSameTagAsCanonicalStatus() {
        assertEquals(R.color.status_completed_fg, OrderStatusTags.paymentForegroundRes("pagado"));
        assertEquals(R.color.status_cancelled_fg, OrderStatusTags.paymentForegroundRes("fallido"));
        assertEquals(R.color.status_assigned_fg, OrderStatusTags.paymentForegroundRes("reembolsado"));
        assertEquals(R.color.status_pending_fg, OrderStatusTags.paymentForegroundRes(""));
    }
}
