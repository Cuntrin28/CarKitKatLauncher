package com.car.kitkatlauncher;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class TrafficAlertStoreTest {

    @Test
    public void parseOverpassJsonExtractsCamerasSignalsAndSpeedLimits() {
        String sample = "{"
                + "\"elements\":["
                + "  {\"type\":\"node\",\"lat\":21.594,\"lon\":105.848,\"tags\":{\"highway\":\"speed_camera\",\"maxspeed\":\"50\",\"name\":\"Cam QL3\"}},"
                + "  {\"type\":\"node\",\"lat\":21.595,\"lon\":105.849,\"tags\":{\"highway\":\"traffic_signals\"}},"
                + "  {\"type\":\"node\",\"lat\":21.596,\"lon\":105.851,\"tags\":{\"enforcement\":\"maxspeed\",\"maxspeed\":\"60\"}},"
                + "  {\"type\":\"way\",\"center\":{\"lat\":21.580,\"lon\":105.850},\"tags\":{\"highway\":\"trunk\",\"maxspeed\":\"80\",\"name\":\"Cao toc HN-TN\"}}"
                + "]}";
        List<TrafficAlertStore.TrafficItem> items = TrafficAlertStore.parseOverpassJson(sample);
        assertEquals(4, items.size());
        assertEquals(TrafficAlertStore.KIND_CAMERA, items.get(0).kind);
        assertEquals(50, items.get(0).speedLimitKmh);
        assertEquals(TrafficAlertStore.KIND_TRAFFIC_LIGHT, items.get(1).kind);
        assertEquals(TrafficAlertStore.KIND_CAMERA, items.get(2).kind);
        assertEquals(60, items.get(2).speedLimitKmh);
        assertEquals(TrafficAlertStore.KIND_SPEED_LIMIT, items.get(3).kind);
        assertEquals(80, items.get(3).speedLimitKmh);

        TrafficAlertStore.TrafficItem bundled =
                TrafficAlertStore.parseBundledTsvLine("1\t21.02850\t105.85420\t50\tPhố Huế");
        assertEquals(TrafficAlertStore.KIND_SPEED_LIMIT, bundled.kind);
        assertEquals(50, bundled.speedLimitKmh);
        assertEquals("Phố Huế", bundled.label);
    }

    @Test
    public void speedParsingAndVietnamHighwayDefaultsWorkCleanly() {
        assertEquals(60, TrafficAlertStore.parseSpeedLimitValue("60 km/h"));
        assertEquals(50, TrafficAlertStore.parseSpeedLimitValue("VN:urban"));
        assertEquals(100, TrafficAlertStore.inferDefaultVietnamSpeedLimitByHighway("motorway"));
        assertEquals(80, TrafficAlertStore.inferDefaultVietnamSpeedLimitByHighway("trunk"));
        assertEquals(60, TrafficAlertStore.inferDefaultVietnamSpeedLimitByHighway("primary"));
        assertEquals(50, TrafficAlertStore.inferDefaultVietnamSpeedLimitByHighway("residential"));
        assertTrue(TrafficAlertStore.classifyLabelToTrafficItem(
                21.0, 105.8, "Camera phat nguoi 60", "", "kml").kind == TrafficAlertStore.KIND_CAMERA);
    }
}
