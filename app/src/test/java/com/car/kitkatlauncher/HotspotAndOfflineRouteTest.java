package com.car.kitkatlauncher;

import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class HotspotAndOfflineRouteTest {

    @Test
    public void testWifiQrPayloadEscaping() {
        Assert.assertEquals("WIFI:T:WPA;S:Xe\\;Nha\\:1;P:pass\\,1234;;",
                CarHotspotHelper.buildWifiQrPayload("Xe;Nha:1", "pass,1234"));
        Assert.assertEquals("WIFI:T:nopass;S:CarGuest;;",
                CarHotspotHelper.buildWifiQrPayload("CarGuest", ""));
    }

    @Test
    public void testPickHotspotUrlPrefersSoftApOverLanOrEmpty() {
        List<RemoteServer.EndpointInfo> eps = Arrays.asList(
                new RemoteServer.EndpointInfo("172.20.10.2", "wlan0", "Hotspot iPhone / Bluetooth PAN"),
                new RemoteServer.EndpointInfo("192.168.49.1", "swlan0", "Wi-Fi Phát trực tiếp (Hotspot)")
        );
        Assert.assertEquals("http://192.168.49.1:8080", RemoteServer.pickHotspotUrl(eps, 8080));

        List<RemoteServer.EndpointInfo> noApYet = Collections.singletonList(
                new RemoteServer.EndpointInfo("10.0.2.15", "eth0", "Wi-Fi LAN")
        );
        Assert.assertEquals("http://192.168.43.1:8080", RemoteServer.pickHotspotUrl(noApYet, 8080));
        Assert.assertEquals("http://192.168.43.1:8080", RemoteServer.pickHotspotUrl(Collections.emptyList(), 8080));
    }

    @Test
    public void testParseBRouterGeoJsonMapsTurnsAndStreetNames() throws Exception {
        String geoJson = "{"
                + "\"type\":\"FeatureCollection\","
                + "\"features\":[{"
                + "  \"type\":\"Feature\","
                + "  \"properties\":{"
                + "    \"track-length\":\"530\","
                + "    \"total-time\":\"48\","
                + "    \"voicehints\":[[1,5,0,310,90]],"
                + "    \"messages\":["
                + "      [\"Longitude\",\"Latitude\",\"Elevation\",\"Distance\",\"CostPerKm\",\"ElevCost\",\"TurnCost\",\"NodeCost\",\"InitialCost\",\"WayTags\",\"NodeTags\",\"Time\",\"Energy\"],"
                + "      [\"105851500\",\"21002000\",\"10\",\"310\",\"1000\",\"0\",\"0\",\"0\",\"0\",\"highway=primary name=Phố_Huế\",\"\",\"25\",\"0\"]"
                + "    ]"
                + "  },"
                + "  \"geometry\":{\"type\":\"LineString\",\"coordinates\":[[105.850,21.000,10],[105.850,21.002,10],[105.853,21.002,10]]}"
                + "}]"
                + "}";

        RouteResolver.RouteData route = OfflineRouterEngine.parseBRouterGeoJson(
                geoJson, 21.000, 105.850, "Xuất phát", Double.NaN, Double.NaN, "", false, 21.002, 105.853, "Đích");
        Assert.assertNotNull(route);
        Assert.assertEquals(530.0, route.totalDistanceMeters, 0.1);
        Assert.assertEquals(3, route.steps.size());
        Assert.assertEquals("right", route.steps.get(1).modifier);
        Assert.assertTrue(route.steps.get(1).instructionVi.contains("Phố Huế"));
    }

    @Test
    public void testIosPhoneWebUiHasSafeAreaTabBarAndOfflineAssets() {
        String html = RemoteServer.buildMobileHtml();
        Assert.assertTrue(html.contains("viewport-fit=cover"));
        Assert.assertTrue(html.contains("apple-mobile-web-app-capable"));
        Assert.assertTrue(html.contains("prefers-color-scheme:light"));
        Assert.assertTrue(html.contains("id='tabMusicBtn'"));
        Assert.assertTrue(html.contains("id='tabNavBtn'"));
        Assert.assertTrue(html.contains("id='tabCarBtn'"));
        Assert.assertTrue(html.contains("class='tabbar'"));
        Assert.assertTrue(html.contains("/api/route/go"));
        Assert.assertTrue(html.contains("/api/search"));
        // Must have zero external CDN dependencies so it renders cleanly over offline car Hotspot
        Assert.assertFalse(html.contains("<script src="));
        Assert.assertFalse(html.contains("fonts.googleapis.com"));
    }

    @Test
    public void testRemoteServerOfflinePingAndLocalMediaEndpoints() throws Exception {
        final String[] playedLocal = new String[1];
        RemoteServer server = new RemoteServer(new RemoteServer.Listener() {
            @Override public RemoteServer.StatusSnapshot getStatus() { return new RemoteServer.StatusSnapshot(); }
            @Override public List<YouTubeResolver.SearchItem> searchYouTube(String q, boolean n) { return Collections.emptyList(); }
            @Override public void playFromRemote(String in, String t) {}
            @Override public void performAction(String a) {}
            @Override public void seekFromRemote(long posMs) {}
            @Override public String getYouTubeHistoryJson() { return "{\"ok\":true}"; }
            @Override public String getLocalMediaJson() {
                return "{\"ok\":true,\"items\":[{\"uri\":\"/sdcard/Music/song.mp3\",\"title\":\"Nhạc Offline\",\"subtitle\":\"USB\",\"duration\":\"04:12\",\"isVideo\":false}]}";
            }
            @Override public void playLocalMediaFromRemote(String uriOrTitle) { playedLocal[0] = uriOrTitle; }
            @Override public String searchPlacesJson(String q) { return "{\"ok\":true,\"places\":[]}"; }
            @Override public String getRoutePresetsJson() { return "{\"ok\":true}"; }
            @Override public String saveRoutePresetJson(String s, String n, String sub, double la, double lo) { return "{\"ok\":true}"; }
            @Override public String startRouteJson(String o, String v, double la, double lo, String n, String dq) { return "{\"ok\":true}"; }
            @Override public String selectRouteJson(int i) { return "{\"ok\":true}"; }
            @Override public void onServerReady(int port) {}
        });
        server.start();
        try {
            int port = server.waitUntilReadyPort(3000L);
            Assert.assertTrue("Server must bind to local port", port > 0);

            java.net.HttpURLConnection pingConn = (java.net.HttpURLConnection)
                    new java.net.URL("http://127.0.0.1:" + port + "/api/ping").openConnection();
            Assert.assertEquals(200, pingConn.getResponseCode());
            String pingBody = new java.util.Scanner(pingConn.getInputStream(), "UTF-8").useDelimiter("\\A").next();
            Assert.assertTrue(pingBody.contains("\"ok\":true"));
            Assert.assertTrue(pingBody.contains("CarKitKatLauncher"));

            java.net.HttpURLConnection listConn = (java.net.HttpURLConnection)
                    new java.net.URL("http://127.0.0.1:" + port + "/api/local/list").openConnection();
            Assert.assertEquals(200, listConn.getResponseCode());
            String listBody = new java.util.Scanner(listConn.getInputStream(), "UTF-8").useDelimiter("\\A").next();
            Assert.assertTrue(listBody.contains("Nhạc Offline"));

            java.net.HttpURLConnection playConn = (java.net.HttpURLConnection)
                    new java.net.URL("http://127.0.0.1:" + port + "/api/local/play").openConnection();
            playConn.setRequestMethod("POST");
            playConn.setDoOutput(true);
            playConn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            byte[] payload = "{\"input\":\"/sdcard/Music/song.mp3\"}".getBytes("UTF-8");
            playConn.getOutputStream().write(payload);
            Assert.assertEquals(200, playConn.getResponseCode());
            Assert.assertEquals("/sdcard/Music/song.mp3", playedLocal[0]);
        } finally {
            server.stop();
        }
    }
}
