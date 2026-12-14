package com.car.kitkatlauncher;

import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import okhttp3.OkHttpClient;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class NetHealthCheckerTest {

    @Before
    public void setUp() {
        NetHealthChecker.resetStateForTest();
    }

    @Test
    public void cooldownTripsOnConnectivityExceptionsAndClearsOnSuccess() {
        assertTrue(NetHealthChecker.shouldAttemptOnline(null));

        NetHealthChecker.markOnlineFailure(new UnknownHostException("mt1.google.com"));
        assertFalse(NetHealthChecker.shouldAttemptOnline(null));

        NetHealthChecker.markOnlineSuccess();
        assertTrue(NetHealthChecker.shouldAttemptOnline(null));
        assertTrue(NetHealthChecker.wasRecentlyOnlineOk());
    }

    @Test
    public void connectivityFailureDetectionUnwrapsNestedCauses() {
        Exception wrapped = new RuntimeException("outer",
                new IOException("middle", new SocketTimeoutException("connect timed out")));
        assertTrue(NetHealthChecker.isLikelyConnectivityFailure(wrapped));
        assertTrue(NetHealthChecker.isLikelyConnectivityFailure(
                new IOException("Unable to resolve host router.project-osrm.org")));
        assertFalse(NetHealthChecker.isLikelyConnectivityFailure(
                new IllegalArgumentException("bad JSON payload")));
    }

    @Test
    public void deriveFastClientAppliesBoundedTimeouts() {
        OkHttpClient base = new OkHttpClient();
        OkHttpClient fast = NetHealthChecker.deriveFastClient(base, 2200L, 3500L);
        assertNotNull(fast);
        assertEquals(2200, fast.connectTimeoutMillis());
        assertEquals(3500, fast.readTimeoutMillis());
    }
}
