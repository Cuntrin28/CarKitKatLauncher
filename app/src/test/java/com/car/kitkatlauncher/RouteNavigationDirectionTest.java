package com.car.kitkatlauncher;

import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class RouteNavigationDirectionTest {

    private static final double BASE_LAT = 21.0000;
    private static final double BASE_LON = 105.8500;

    private static double dLat(double northMeters) {
        return northMeters / 111195.0;
    }

    private static double dLon(double eastMeters) {
        return eastMeters / (111195.0 * Math.cos(Math.toRadians(BASE_LAT)));
    }

    @Test
    public void testPickActiveStepDoesNotSkipBeforeLeftTurnCorner() {
        // North 100m -> Left (West) 30m -> Right (North) 80m
        double[] lats = new double[]{
                BASE_LAT,
                BASE_LAT + dLat(100.0),
                BASE_LAT + dLat(100.0),
                BASE_LAT + dLat(180.0)
        };
        double[] lons = new double[]{
                BASE_LON,
                BASE_LON,
                BASE_LON + dLon(-30.0),
                BASE_LON + dLon(-30.0)
        };

        List<RouteResolver.RouteStep> steps = Arrays.asList(
                new RouteResolver.RouteStep("Xuất phát", "Đường A", 100.0, lats[0], lons[0], "depart", "", 0),
                new RouteResolver.RouteStep("Rẽ trái • Đường B", "Đường B", 30.0, lats[1], lons[1], "turn", "left", 1),
                new RouteResolver.RouteStep("Rẽ phải • Đường C", "Đường C", 80.0, lats[2], lons[2], "turn", "right", 2),
                new RouteResolver.RouteStep("Đến: Đích", "", 0.0, lats[3], lons[3], "arrive", "", 3)
        );

        // At start (0m): depart step 0 advances cleanly to first upcoming turn (step 1: Rẽ trái)
        int stepAtStart = RouteResolver.pickActiveStepIndex(
                steps, lats, lons, 0, lats[0], lons[0], lats[0], lons[0], 0);
        Assert.assertEquals(1, stepAtStart);

        // 20m BEFORE left-turn corner (under old <35m bug this jumped prematurely to "Rẽ phải")
        double car20mBeforeLat = BASE_LAT + dLat(80.0);
        RouteResolver.PolylineProjection projBefore =
                RouteResolver.projectOntoPolyline(car20mBeforeLat, BASE_LON, lats, lons, 0, lats.length - 1);
        int stepBeforeCorner = RouteResolver.pickActiveStepIndex(
                steps, lats, lons, projBefore.segIndex, projBefore.projLat, projBefore.projLon,
                car20mBeforeLat, BASE_LON, 1);
        Assert.assertEquals("Must stay on Rẽ trái 20m before corner", 1, stepBeforeCorner);

        // 4m PAST left-turn corner (< 10m clear threshold) -> still on step 1
        double car4mPastLon = BASE_LON + dLon(-4.0);
        RouteResolver.PolylineProjection proj4mPast =
                RouteResolver.projectOntoPolyline(lats[1], car4mPastLon, lats, lons, 0, lats.length - 1);
        int step4mPast = RouteResolver.pickActiveStepIndex(
                steps, lats, lons, proj4mPast.segIndex, proj4mPast.projLat, proj4mPast.projLon,
                lats[1], car4mPastLon, 1);
        Assert.assertEquals("Must stay on step 1 right after vertex (<10m)", 1, step4mPast);

        // 12m PAST left-turn corner (>= 10m along route) -> advances to step 2 (Rẽ phải)
        double car12mPastLon = BASE_LON + dLon(-12.0);
        RouteResolver.PolylineProjection proj12mPast =
                RouteResolver.projectOntoPolyline(lats[1], car12mPastLon, lats, lons, 0, lats.length - 1);
        int step12mPast = RouteResolver.pickActiveStepIndex(
                steps, lats, lons, proj12mPast.segIndex, proj12mPast.projLat, proj12mPast.projLon,
                lats[1], car12mPastLon, 1);
        Assert.assertEquals("Must advance to Rẽ phải after clearing Rẽ trái >= 10m", 2, step12mPast);
    }

    @Test
    public void testPickActiveStepLegacyStepWithoutPolyIdx() {
        double[] lats = new double[]{
                BASE_LAT,
                BASE_LAT + dLat(60.0),
                BASE_LAT + dLat(60.0)
        };
        double[] lons = new double[]{
                BASE_LON,
                BASE_LON,
                BASE_LON + dLon(60.0)
        };

        List<RouteResolver.RouteStep> legacySteps = Arrays.asList(
                new RouteResolver.RouteStep("Rẽ phải", "Đường X", 60.0, lats[1], lons[1], "turn", "right"),
                new RouteResolver.RouteStep("Đến đích", "", 0.0, lats[2], lons[2], "arrive", "")
        );

        double dBefore = RouteResolver.distanceAlongRouteToStep(
                legacySteps.get(0), lats, lons, 0,
                BASE_LAT + dLat(45.0), BASE_LON,
                BASE_LAT + dLat(45.0), BASE_LON, true);
        Assert.assertTrue("Expected ~15m to legacy step, got " + dBefore,
                dBefore > 13.0 && dBefore < 17.0);

        int pickedBefore = RouteResolver.pickActiveStepIndex(
                legacySteps, lats, lons, 0,
                BASE_LAT + dLat(45.0), BASE_LON,
                BASE_LAT + dLat(45.0), BASE_LON, 0);
        Assert.assertEquals(0, pickedBefore);
    }

    @Test
    public void testAlignModifierWithGeometryFlipsWrongLeftRightAndPreservesSpecialTypes() {
        // Left bend (-90 deg): North 50m -> West 50m
        double[] leftLats = new double[]{BASE_LAT, BASE_LAT + dLat(50.0), BASE_LAT + dLat(50.0)};
        double[] leftLons = new double[]{BASE_LON, BASE_LON, BASE_LON + dLon(-50.0)};
        Assert.assertEquals("left", RouteResolver.alignModifierWithGeometry("turn", "right", leftLats, leftLons, 1));
        Assert.assertEquals("slight left", RouteResolver.alignModifierWithGeometry("off ramp", "slight right", leftLats, leftLons, 1));

        // Right bend (+90 deg): North 50m -> East 50m
        double[] rightLats = new double[]{BASE_LAT, BASE_LAT + dLat(50.0), BASE_LAT + dLat(50.0)};
        double[] rightLons = new double[]{BASE_LON, BASE_LON, BASE_LON + dLon(50.0)};
        Assert.assertEquals("right", RouteResolver.alignModifierWithGeometry("turn", "left", rightLats, rightLons, 1));
        Assert.assertEquals("right", RouteResolver.alignModifierWithGeometry("fork", "", rightLats, rightLons, 1));

        // Gentle slight curve (~15 deg right) must never flip an explicit modifier
        double[] slightLats = new double[]{BASE_LAT, BASE_LAT + dLat(50.0), BASE_LAT + dLat(100.0)};
        double[] slightLons = new double[]{BASE_LON, BASE_LON, BASE_LON + dLon(13.0)};
        Assert.assertEquals("slight left", RouteResolver.alignModifierWithGeometry("fork", "slight left", slightLats, slightLons, 1));

        // Special types (roundabout & uturn) must stay untouched
        Assert.assertEquals("right", RouteResolver.alignModifierWithGeometry("roundabout", "right", leftLats, leftLons, 1));
        Assert.assertEquals("uturn", RouteResolver.alignModifierWithGeometry("turn", "uturn", leftLats, leftLons, 1));

        // Sweeping curve where +/-18m bends ~20 deg right and +/-38m bends ~65 deg right
        double[] sweepLats = new double[]{
                BASE_LAT,
                BASE_LAT + dLat(25.0),
                BASE_LAT + dLat(45.0),
                BASE_LAT + dLat(60.0),
                BASE_LAT + dLat(62.0)
        };
        double[] sweepLons = new double[]{
                BASE_LON,
                BASE_LON,
                BASE_LON + dLon(6.0),
                BASE_LON + dLon(18.0),
                BASE_LON + dLon(48.0)
        };
        Assert.assertEquals("right", RouteResolver.alignModifierWithGeometry("continue", "left", sweepLats, sweepLons, 2));
        float aheadBrg = RouteResolver.polylineBearingAheadDeg(sweepLats, sweepLons, 0, 20.0);
        Assert.assertTrue("Expected forward north-ish bearing (~0 deg), got " + aheadBrg,
                aheadBrg < 25.0f || aheadBrg > 335.0f);
    }

    @Test
    public void testValhallaManeuverMappingsCoverRampsExitsForksAndMerges() {
        Assert.assertEquals("off ramp", RouteResolver.mapValhallaManeuverType(18));
        Assert.assertEquals("slight right", RouteResolver.mapValhallaManeuverModifier(18));
        Assert.assertEquals("↗", RouteResolver.maneuverArrow("off ramp", RouteResolver.mapValhallaManeuverModifier(18)));

        Assert.assertEquals("off ramp", RouteResolver.mapValhallaManeuverType(19));
        Assert.assertEquals("slight left", RouteResolver.mapValhallaManeuverModifier(19));
        Assert.assertEquals("↖", RouteResolver.maneuverArrow("off ramp", RouteResolver.mapValhallaManeuverModifier(19)));

        Assert.assertEquals("off ramp", RouteResolver.mapValhallaManeuverType(20));
        Assert.assertEquals("right", RouteResolver.mapValhallaManeuverModifier(20));
        Assert.assertEquals("↱", RouteResolver.maneuverArrow("off ramp", RouteResolver.mapValhallaManeuverModifier(20)));

        Assert.assertEquals("off ramp", RouteResolver.mapValhallaManeuverType(21));
        Assert.assertEquals("left", RouteResolver.mapValhallaManeuverModifier(21));
        Assert.assertEquals("↰", RouteResolver.maneuverArrow("off ramp", RouteResolver.mapValhallaManeuverModifier(21)));

        Assert.assertEquals("fork", RouteResolver.mapValhallaManeuverType(23));
        Assert.assertEquals("slight right", RouteResolver.mapValhallaManeuverModifier(23));

        Assert.assertEquals("fork", RouteResolver.mapValhallaManeuverType(24));
        Assert.assertEquals("slight left", RouteResolver.mapValhallaManeuverModifier(24));

        Assert.assertEquals("merge", RouteResolver.mapValhallaManeuverType(25));
        Assert.assertEquals("slight right", RouteResolver.mapValhallaManeuverModifier(37));
        Assert.assertEquals("slight left", RouteResolver.mapValhallaManeuverModifier(38));
    }

    @Test
    public void testDistanceAlongRouteToStepTracksPolylineDistance() {
        // L-shape before turn: 100m North -> 100m East -> step at index 2 (North)
        double[] lats = new double[]{
                BASE_LAT,
                BASE_LAT + dLat(100.0),
                BASE_LAT + dLat(100.0),
                BASE_LAT + dLat(160.0)
        };
        double[] lons = new double[]{
                BASE_LON,
                BASE_LON,
                BASE_LON + dLon(100.0),
                BASE_LON + dLon(100.0)
        };
        RouteResolver.RouteStep turnStep = new RouteResolver.RouteStep(
                "Rẽ trái", "Đường D", 60.0, lats[2], lons[2], "turn", "left", 2);

        // Car at 50m North along first leg: straight-line to v2 is ~112m, along route is 50 + 100 = 150m
        double carLat = BASE_LAT + dLat(50.0);
        double alongDist = RouteResolver.distanceAlongRouteToStep(
                turnStep, lats, lons, 0, carLat, BASE_LON, carLat, BASE_LON, true);
        Assert.assertTrue("Expected ~150m along route, got " + alongDist,
                alongDist > 145.0 && alongDist < 155.0);

        // When car has passed vertex 2 by 5m (before advancing), remaining distance to turn is 0m
        double pastLat = BASE_LAT + dLat(105.0);
        double pastDist = RouteResolver.distanceAlongRouteToStep(
                turnStep, lats, lons, 2, pastLat, BASE_LON + dLon(100.0), pastLat, BASE_LON + dLon(100.0), true);
        Assert.assertEquals(0.0, pastDist, 0.01);
    }

    @Test
    public void testCleanStepsPrunesStraightNoiseAndAccumulatesDistance() {
        double[] lats = new double[]{
                BASE_LAT,
                BASE_LAT + dLat(80.0),
                BASE_LAT + dLat(165.0),
                BASE_LAT + dLat(260.0),
                BASE_LAT + dLat(260.0)
        };
        double[] lons = new double[]{
                BASE_LON,
                BASE_LON,
                BASE_LON + dLon(12.0), // ~8 deg gentle bend (sub-25 deg)
                BASE_LON + dLon(22.0),
                BASE_LON + dLon(120.0)
        };
        List<RouteResolver.RouteStep> raw = Arrays.asList(
                new RouteResolver.RouteStep("Xuất phát • Đường Z115", "Đường Z115", 80.0, lats[0], lons[0], "depart", "", 0),
                new RouteResolver.RouteStep("Đi thẳng", "", 85.0, lats[1], lons[1], "continue", "", 1),
                new RouteResolver.RouteStep("Chếch phải • Đường Z115", "Đường Z115", 95.0, lats[2], lons[2], "turn", "slight right", 2),
                new RouteResolver.RouteStep("Rẽ phải • Lương Ngọc Quyến", "Lương Ngọc Quyến", 98.0, lats[3], lons[3], "turn", "right", 3),
                new RouteResolver.RouteStep("Đến: Đích", "", 0.0, lats[4], lons[4], "arrive", "", 4)
        );
        List<RouteResolver.RouteStep> cleaned = RouteResolver.cleanAndEnrichSteps(
                raw, lats, lons, "Đích", null);
        Assert.assertEquals(3, cleaned.size());
        Assert.assertEquals("depart", cleaned.get(0).maneuverType);
        Assert.assertEquals(260.0, cleaned.get(0).distanceMeters, 0.5);
        Assert.assertEquals("right", cleaned.get(1).modifier);
        Assert.assertEquals("Lương Ngọc Quyến", cleaned.get(1).streetName);
        Assert.assertEquals("arrive", cleaned.get(2).maneuverType);
    }

    @Test
    public void testVoiceNavigatorFiltersNoiseAndBuildsDecisivePrompts() {
        RouteResolver.RouteStep depart = new RouteResolver.RouteStep(
                "Xuất phát", "Đường Z115", 100.0, BASE_LAT, BASE_LON, "depart", "", 0);
        RouteResolver.RouteStep straight = new RouteResolver.RouteStep(
                "Đi thẳng", "", 90.0, BASE_LAT, BASE_LON, "continue", "", 1);
        RouteResolver.RouteStep leftTurn = new RouteResolver.RouteStep(
                "Rẽ trái • QL.3", "QL.3", 70.0, BASE_LAT, BASE_LON, "turn", "left", 2);
        RouteResolver.RouteStep rightFollow = new RouteResolver.RouteStep(
                "Rẽ phải • Đường Z115", "Đường Z115", 120.0, BASE_LAT, BASE_LON, "turn", "right", 3);
        RouteResolver.RouteStep roundabout = new RouteResolver.RouteStep(
                "Vào vòng xuyến, ra lối thứ 2", "Phan Đình Phùng", 150.0, BASE_LAT, BASE_LON, "roundabout", "", 4);
        RouteResolver.RouteStep arrive = new RouteResolver.RouteStep(
                "Đến: Chợ Thái", "", 0.0, BASE_LAT, BASE_LON, "arrive", "", 5);

        Assert.assertFalse(VoiceNavigator.isActionableVoiceStep(depart));
        Assert.assertFalse(VoiceNavigator.isActionableVoiceStep(straight));
        Assert.assertTrue(VoiceNavigator.isActionableVoiceStep(leftTurn));
        Assert.assertTrue(VoiceNavigator.isActionableVoiceStep(roundabout));
        Assert.assertTrue(VoiceNavigator.isActionableVoiceStep(arrive));

        Assert.assertEquals("250 mét", VoiceNavigator.formatVoiceDistance(244.0));
        Assert.assertEquals("1 phẩy 5 ki lô mét", VoiceNavigator.formatVoiceDistance(1520.0));
        Assert.assertEquals("Quốc lộ 3", VoiceNavigator.expandVietnameseRoadAbbreviations("QL.3"));
        Assert.assertEquals("Đường tỉnh 261", VoiceNavigator.expandVietnameseRoadAbbreviations("ĐT261"));
        Assert.assertEquals("Đường Lương Ngọc Quyến", VoiceNavigator.expandVietnameseRoadAbbreviations("Đ. Lương Ngọc Quyến"));

        String preWarn = VoiceNavigator.buildDecisiveTurnPrompt(leftTurn, rightFollow, 240.0, false, "Chợ Thái");
        Assert.assertEquals("Phía trước 250 mét, rẽ trái vào Quốc lộ 3.", preWarn);

        String immCompound = VoiceNavigator.buildDecisiveTurnPrompt(leftTurn, rightFollow, 30.0, true, "Chợ Thái");
        Assert.assertEquals("Rẽ trái vào Quốc lộ 3, rồi rẽ phải.", immCompound);

        String rbImm = VoiceNavigator.buildDecisiveTurnPrompt(roundabout, null, 25.0, true, "Chợ Thái");
        Assert.assertEquals("Vào vòng xuyến, ra lối thứ 2 vào Phan Đình Phùng.", rbImm);

        String arrImm = VoiceNavigator.buildDecisiveTurnPrompt(arrive, null, 20.0, true, "Chợ Thái");
        Assert.assertEquals("Đã đến Chợ Thái!", arrImm);
    }

    @Test
    public void testOfflineVoiceClipSequenceAndCorridorSummary() {
        List<String> preWarnClips = VoiceNavigator.buildOfflineAssetClipSequence(
                "Phía trước 250 mét, rẽ trái vào Quốc lộ 3.");
        Assert.assertEquals(Arrays.asList("ahead.mp3", "d_250m.mp3", "turn_left.mp3"), preWarnClips);

        List<String> immCompoundClips = VoiceNavigator.buildOfflineAssetClipSequence(
                "Rẽ trái vào Quốc lộ 3, rồi rẽ phải.");
        Assert.assertEquals(Arrays.asList("turn_left.mp3", "then_right.mp3"), immCompoundClips);

        List<String> rbClips = VoiceNavigator.buildOfflineAssetClipSequence(
                "Vào vòng xuyến, ra lối thứ 2 vào Phan Đình Phùng.");
        Assert.assertEquals(Arrays.asList("roundabout.mp3", "exit_2.mp3"), rbClips);

        Assert.assertEquals(Collections.singletonList("rerouting.mp3"),
                VoiceNavigator.buildOfflineAssetClipSequence("Đang tính lại đường mới."));
        Assert.assertEquals(Collections.singletonList("arrived.mp3"),
                VoiceNavigator.buildOfflineAssetClipSequence("Đã đến điểm đích!"));

        List<RouteResolver.RouteStep> noisySteps = Arrays.asList(
                new RouteResolver.RouteStep("Xuất phát • Đường Z115", "Đường Z115", 800.0, BASE_LAT, BASE_LON, "depart", "", 0),
                new RouteResolver.RouteStep("Nhập làn • Làn khẩn cấp", "Làn khẩn cấp", 2500.0, BASE_LAT, BASE_LON, "merge", "right", 1),
                new RouteResolver.RouteStep("Vào CT.07", "CT.07", 5000.0, BASE_LAT, BASE_LON, "turn", "left", 2),
                new RouteResolver.RouteStep("Vào QL.1", "QL.1", 4000.0, BASE_LAT, BASE_LON, "turn", "right", 3)
        );
        String summary = RouteResolver.summarizeMajorCorridorStreets(noisySteps);
        Assert.assertFalse("Must exclude Làn khẩn cấp from corridor summary", summary.contains("Làn khẩn cấp"));
        Assert.assertTrue(summary.contains("CT.07"));
        Assert.assertTrue(summary.contains("QL.1"));
    }

    @Test
    public void testSelectCarExpresswayRoutesPrioritizesExpresswayAndRerouteAlternates() {
        double[] pts = new double[]{BASE_LAT, BASE_LAT + 0.2};
        double[] lons = new double[]{BASE_LON, BASE_LON + 0.2};

        RouteResolver.RouteData expresswayRoute = new RouteResolver.RouteData(
                "Vị trí xe", "An Lâu", "", "CT.07, QL.1, CT.04",
                BASE_LAT, BASE_LON, Double.NaN, Double.NaN, false, BASE_LAT + 0.5, BASE_LON + 0.5,
                124200.0, 5100.0, pts, lons,
                Collections.singletonList(new RouteResolver.RouteStep(
                        "Vào CT.07", "CT.07", 85000.0, BASE_LAT, BASE_LON, "turn", "left", 0)));

        RouteResolver.RouteData slowExpresswayRoute = new RouteResolver.RouteData(
                "Vị trí xe", "An Lâu", "", "CT.07, QL.1",
                BASE_LAT, BASE_LON, Double.NaN, Double.NaN, false, BASE_LAT + 0.5, BASE_LON + 0.5,
                124200.0, 12600.0, pts, lons,
                Collections.singletonList(new RouteResolver.RouteStep(
                        "Vào CT.07", "CT.07", 85000.0, BASE_LAT, BASE_LON, "turn", "left", 0)));

        RouteResolver.RouteData localAlt = new RouteResolver.RouteData(
                "Vị trí xe", "An Lâu", "", "ĐT.270, Đường Tố Hữu",
                BASE_LAT, BASE_LON, Double.NaN, Double.NaN, false, BASE_LAT + 0.5, BASE_LON + 0.5,
                114700.0, 7980.0, pts, lons,
                Collections.singletonList(new RouteResolver.RouteStep(
                        "Đi theo ĐT.270", "ĐT.270", 70000.0, BASE_LAT, BASE_LON, "turn", "right", 0)));

        RouteResolver.RouteData innerCity = new RouteResolver.RouteData(
                "Vị trí xe", "Chợ Thái", "", "Đường Lương Ngọc Quyến",
                BASE_LAT, BASE_LON, Double.NaN, Double.NaN, false, BASE_LAT + 0.02, BASE_LON + 0.02,
                5000.0, 540.0, pts, lons,
                Collections.singletonList(new RouteResolver.RouteStep(
                        "Rẽ trái", "Lương Ngọc Quyến", 4000.0, BASE_LAT, BASE_LON, "turn", "left", 0)));

        // Normal routing: always stick strictly to expressway corridor(s), hide non-highway alternatives
        List<RouteResolver.RouteData> expresswayOnly = RouteResolver.selectCarExpresswayRoutes(
                Arrays.asList(expresswayRoute, localAlt), false);
        Assert.assertEquals(1, expresswayOnly.size());
        Assert.assertEquals("CT.07, QL.1, CT.04", expresswayOnly.get(0).roadSummary);

        // Even slower expressway remains strictly expressway-first without traffic check overriding it
        List<RouteResolver.RouteData> slowStillExpressway = RouteResolver.selectCarExpresswayRoutes(
                Arrays.asList(slowExpresswayRoute, localAlt), false);
        Assert.assertEquals(1, slowStillExpressway.size());
        Assert.assertEquals("CT.07, QL.1", slowStillExpressway.get(0).roadSummary);

        // Reroute / direction change: reveal expressway + alternative routes
        List<RouteResolver.RouteData> rerouteAll = RouteResolver.selectCarExpresswayRoutes(
                Arrays.asList(expresswayRoute, localAlt), true);
        Assert.assertEquals(2, rerouteAll.size());

        // Short city route with no expressways at all: keep city candidates normally
        List<RouteResolver.RouteData> cityAll = RouteResolver.selectCarExpresswayRoutes(
                Arrays.asList(innerCity, localAlt), false);
        Assert.assertEquals(2, cityAll.size());
    }
}
