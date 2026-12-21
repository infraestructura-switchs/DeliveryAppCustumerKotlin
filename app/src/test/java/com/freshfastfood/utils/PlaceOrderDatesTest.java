package com.freshfastfood.utils;

import org.junit.Test;

import java.util.Calendar;

import static org.junit.Assert.assertEquals;

public class PlaceOrderDatesTest {

    @Test
    public void defaultDate_isTomorrow() {
        assertEquals(PlaceOrderDates.format(PlaceOrderDates.minDeliveryDate()),
                PlaceOrderDates.format(PlaceOrderDates.parse(null)));
    }

    @Test
    public void shiftForward_movesOneDayUntilMax() {
        String min = PlaceOrderDates.format(PlaceOrderDates.minDeliveryDate());
        Calendar next = PlaceOrderDates.shift(min, 1);
        Calendar expected = PlaceOrderDates.minDeliveryDate();
        expected.add(Calendar.DATE, 1);
        assertEquals(PlaceOrderDates.format(expected), PlaceOrderDates.format(next));

        String max = PlaceOrderDates.format(PlaceOrderDates.maxDeliveryDate());
        assertEquals(max, PlaceOrderDates.format(PlaceOrderDates.shift(max, 1)));
    }

    @Test
    public void shiftBack_doesNotGoBeforeTomorrow() {
        String min = PlaceOrderDates.format(PlaceOrderDates.minDeliveryDate());
        assertEquals(min, PlaceOrderDates.format(PlaceOrderDates.shift(min, -1)));
    }

    @Test
    public void parse_roundTripsDisplayedDate() {
        Calendar max = PlaceOrderDates.maxDeliveryDate();
        String formatted = PlaceOrderDates.format(max);
        assertEquals(formatted, PlaceOrderDates.format(PlaceOrderDates.parse(formatted)));
    }
}
