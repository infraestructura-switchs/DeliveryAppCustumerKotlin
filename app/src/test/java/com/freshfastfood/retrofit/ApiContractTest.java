package com.freshfastfood.retrofit;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ApiContractTest {

    @Test
    public void appendUrl_isRelativeForRetrofit() {
        assertFalse(APIClient.APPEND_URL.startsWith("/"));
        assertTrue(APIClient.APPEND_URL.endsWith("/"));
        assertTrue(APIClient.APPEND_URL.equals("api/"));
    }

    @Test
    public void apiHost_matchesBackendEnvironment() {
        assertTrue(ApiDns.API_HOST.equals("delivery-test1.switchs.co"));
    }
}
