package com.car.kitkatlauncher;

import org.junit.Assert;
import org.junit.Test;

import java.util.Collections;

public class RouteRerouteHelperTest {

    @Test
    public void testProjectOntoLongSegmentAvoidsVertexFalseOffRoute() {
        // 5km North-South straight segment (approx 21.000 to 21.045 at lon 105.850)
        double[] lats = new double[]{21.000, 21.045};
        double[] lons = new double[]{105.850, 105.850};

        // Car strictly centered on middle of the 5km highway segment (2.5km from each vertex)
        RouteResolver.PolylineProjection onRoad =
                RouteResolver.projectOntoPolyline(21.0225, 105.850, lats, lons, 0, 1);
        Assert.assertEquals(0, onRoad.segIndex);
        Assert.assertTrue("Center of straight segment must be < 2m off", onRoad.distanceMeters < 2.0);
        Assert.assertTrue("Remaining dist should be ~2500m", onRoad.remainingAlongRouteMeters > 2300.0);

        // Car turns 90m east onto a parallel street
        double eastDeg = 90.0 / (111320.0 * Math.cos(Math.toRadians(21.0225)));
        RouteResolver.PolylineProjection offRoad =
                RouteResolver.projectOntoPolyline(21.0225, 105.850 + eastDeg, lats, lons, 0, 1);
        Assert.assertTrue("Expected ~90m off-route, got " + offRoad.distanceMeters,
                offRoad.distanceMeters > 82.0 && offRoad.distanceMeters < 98.0);
    }

    @Test
    public void testPickRejoinAnchorAheadOnLongAndShortRoutes() {
        double[] longLats = new double[]{21.000, 21.025, 21.060};
        double[] longLons = new double[]{105.850, 105.850, 105.850};
        RouteResolver.RouteData longRoute = new RouteResolver.RouteData(
                "A", "B", "", "CT07",
                21.000, 105.850, Double.NaN, Double.NaN, false, 21.060, 105.850,
                6600.0, 360.0, longLats, longLons, Collections.emptyList());

        double[] anchor = RouteResolver.pickRejoinAnchorOnRoute(longRoute, 0, 180.0);
        Assert.assertNotNull("Long route should yield forward rejoin anchor", anchor);
        double distFromStart = RouteResolver.distanceMeters(21.000, 105.850, anchor[0], anchor[1]);
        Assert.assertTrue("Rejoin anchor should be ~950m ahead, got " + distFromStart,
                distFromStart >= 900.0 && distFromStart <= 1100.0);

        // Near destination (< 1100m remaining) should return null so reroute goes direct to dest
        double[] shortLats = new double[]{21.055, 21.060};
        double[] shortLons = new double[]{105.850, 105.850};
        RouteResolver.RouteData shortRoute = new RouteResolver.RouteData(
                "A", "B", "", "",
                21.055, 105.850, Double.NaN, Double.NaN, false, 21.060, 105.850,
                555.0, 45.0, shortLats, shortLons, Collections.emptyList());
        Assert.assertNull(RouteResolver.pickRejoinAnchorOnRoute(shortRoute, 0, 120.0));
    }

    @Test
    public void testMergeRerouteCandidatesPrefersDirectPathToDestOverSlowerRejoin() {
        double[] pts = new double[]{21.020, 21.060};
        double[] lons = new double[]{105.855, 105.850};
        RouteResolver.RouteData directCtoB = new RouteResolver.RouteData(
                "Vị trí xe", "B", "", "Đường C",
                21.020, 105.855, Double.NaN, Double.NaN, false, 21.060, 105.850,
                4800.0, 420.0, pts, lons, Collections.emptyList());
        RouteResolver.RouteData rejoinDetour = new RouteResolver.RouteData(
                "Vị trí xe", "B", "", "Quay lại đường cũ",
                21.020, 105.855, Double.NaN, Double.NaN, false, 21.060, 105.850,
                5600.0, 510.0, pts, lons, Collections.emptyList());

        java.util.List<RouteResolver.RouteData> preferred = RouteResolver.mergeRerouteCandidates(
                Collections.singletonList(directCtoB),
                Collections.singletonList(rejoinDetour));
        Assert.assertFalse(preferred.isEmpty());
        Assert.assertEquals("Đường C", preferred.get(0).roadSummary);

        java.util.List<RouteResolver.RouteData> fallback = RouteResolver.mergeRerouteCandidates(
                Collections.emptyList(),
                Collections.singletonList(rejoinDetour));
        Assert.assertEquals(1, fallback.size());
        Assert.assertEquals("Quay lại đường cũ", fallback.get(0).roadSummary);
    }
}
