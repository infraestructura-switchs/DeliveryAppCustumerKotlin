package com.freshfastfood.utils;

import com.freshfastfood.model.OrderDatum;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class OrderHistoryDatesTest {

    @Test
    public void parseToKey_acceptsIsoAndCheckoutFormats() {
        assertEquals("2026-09-01", OrderHistoryDates.parseToKey("2026-09-01 10:00:00"));
        assertEquals("2026-09-01", OrderHistoryDates.parseToKey("2026-09-01"));
        assertEquals("2026-09-01", OrderHistoryDates.parseToKey("01-09-2026"));
        assertEquals("", OrderHistoryDates.parseToKey("--"));
        assertEquals("", OrderHistoryDates.parseToKey(""));
    }

    @Test
    public void listDayKey_prefersDeliveryDate() {
        OrderDatum order = new OrderDatum();
        order.setDdate("02-09-2026");
        order.setOrderDate("2026-08-31");
        assertEquals("2026-09-02", OrderHistoryDates.listDayKey(order));

        order.setDdate("");
        assertEquals("2026-08-31", OrderHistoryDates.listDayKey(order));
    }

    @Test
    public void shiftKey_movesOneDay() {
        assertEquals("2026-09-02", OrderHistoryDates.shiftKey("2026-09-01", 1));
        assertEquals("2026-08-31", OrderHistoryDates.shiftKey("2026-09-01", -1));
    }

    @Test
    public void filter_byDayAndStatus() {
        OrderDatum todayPending = order("1", "2026-09-01", "pending");
        OrderDatum todayDone = order("2", "2026-09-01", "completed");
        OrderDatum other = order("3", "2026-08-30", "pending");
        List<OrderDatum> all = Arrays.asList(todayPending, todayDone, other);

        List<OrderDatum> day = OrderHistoryDates.filter(all, "2026-09-01", null);
        assertEquals(2, day.size());

        List<OrderDatum> pending = OrderHistoryDates.filter(all, "2026-09-01", "pending");
        assertEquals(1, pending.size());
        assertEquals("1", pending.get(0).getId());
    }

    @Test
    public void groupByDay_newestDateFirst() {
        List<OrderDatum> orders = Arrays.asList(
                order("1", "2026-09-01", "pending"),
                order("2", "2026-08-30", "completed"),
                order("3", "2026-09-01", "asignado")
        );
        Map<String, List<OrderDatum>> grouped = OrderHistoryDates.groupByDay(orders);
        List<String> keys = new java.util.ArrayList<>(grouped.keySet());
        assertEquals("2026-09-01", keys.get(0));
        assertEquals("2026-08-30", keys.get(1));
        assertEquals(2, grouped.get("2026-09-01").size());
        assertTrue(grouped.get("2026-09-01").get(0).getId().equals("1"));
    }

    private static OrderDatum order(String id, String isoDay, String status) {
        OrderDatum order = new OrderDatum();
        order.setId(id);
        order.setOrderDate(isoDay);
        order.setStatus(status);
        return order;
    }
}
