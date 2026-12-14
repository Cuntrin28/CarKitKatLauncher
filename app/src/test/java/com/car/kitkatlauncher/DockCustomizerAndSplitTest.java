package com.car.kitkatlauncher;

import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class DockCustomizerAndSplitTest {

    @Test
    public void testDockKeysParseSerializeAddRemoveAndMove() {
        List<String> def = DockCustomizer.parseDockKeys("");
        Assert.assertEquals(DockCustomizer.DEFAULT_KEYS, def);

        List<String> custom = DockCustomizer.parseDockKeys(
                "builtin:map|pkg:com.zing.mp3|builtin:map|invalid_bad|builtin:settings|pkg:");
        Assert.assertEquals(Arrays.asList("builtin:map", "pkg:com.zing.mp3", "builtin:settings"), custom);
        Assert.assertEquals("builtin:map|pkg:com.zing.mp3|builtin:settings",
                DockCustomizer.serializeDockKeys(custom));

        List<String> added = DockCustomizer.addDockKey(custom, "pkg:com.vietmap.s2");
        Assert.assertEquals(4, added.size());
        Assert.assertEquals("pkg:com.vietmap.s2", added.get(3));

        // Dedup check
        Assert.assertEquals(4, DockCustomizer.addDockKey(added, "pkg:com.vietmap.s2").size());

        List<String> moved = DockCustomizer.moveDockKey(added, 3, -1);
        Assert.assertEquals("pkg:com.vietmap.s2", moved.get(2));
        Assert.assertEquals("builtin:settings", moved.get(3));

        // Never allow removing the last remaining dock item
        List<String> single = Collections.singletonList("builtin:map");
        Assert.assertEquals(1, DockCustomizer.removeDockKeyAt(single, 0).size());
        Assert.assertEquals(3, DockCustomizer.removeDockKeyAt(moved, 1).size());
    }

    @Test
    public void testSplitRatioClampAndDockMetricsScaling() {
        Assert.assertEquals(SplitLayoutHelper.DEFAULT_LEFT_RATIO,
                SplitLayoutHelper.clampRatio(Float.NaN,
                        SplitLayoutHelper.MIN_LEFT_RATIO, SplitLayoutHelper.MAX_LEFT_RATIO,
                        SplitLayoutHelper.DEFAULT_LEFT_RATIO), 0.001f);
        Assert.assertEquals(SplitLayoutHelper.MIN_LEFT_RATIO,
                SplitLayoutHelper.clampRatio(0.10f,
                        SplitLayoutHelper.MIN_LEFT_RATIO, SplitLayoutHelper.MAX_LEFT_RATIO,
                        SplitLayoutHelper.DEFAULT_LEFT_RATIO), 0.001f);
        Assert.assertEquals(SplitLayoutHelper.MAX_LEFT_RATIO,
                SplitLayoutHelper.clampRatio(0.95f,
                        SplitLayoutHelper.MIN_LEFT_RATIO, SplitLayoutHelper.MAX_LEFT_RATIO,
                        SplitLayoutHelper.DEFAULT_LEFT_RATIO), 0.001f);

        Assert.assertEquals(54, DockCustomizer.clampDockWidthDp(20));
        Assert.assertEquals(112, DockCustomizer.clampDockWidthDp(200));

        // Compact screen with max 8 dock items must shrink boxes so all icons fit within height
        SplitLayoutHelper.DockMetrics packed = SplitLayoutHelper.computeDockMetrics(96, 480, 1.0f, 8);
        int totalUsedHeight = packed.iconBoxPx * 8 + packed.iconGapPx * 7 + packed.homeBoxPx;
        Assert.assertTrue("8 dock items + home must fit in 480px height, got " + totalUsedHeight,
                totalUsedHeight < 480);

        SplitLayoutHelper.DockMetrics wide = SplitLayoutHelper.computeDockMetrics(106, 900, 1.0f, 5);
        SplitLayoutHelper.DockMetrics narrow = SplitLayoutHelper.computeDockMetrics(58, 900, 1.0f, 5);
        Assert.assertTrue(wide.dockWidthPx > narrow.dockWidthPx);
        Assert.assertTrue(wide.iconBoxPx > narrow.iconBoxPx);
        Assert.assertTrue(wide.clockSp > narrow.clockSp);
    }

    @Test
    public void testWallpaperThemeCountAndNormalization() {
        Assert.assertEquals(11, CarPlayWallpaperView.THEME_COUNT);
        Assert.assertEquals(0, CarPlayWallpaperView.normalizeThemeIndex(11));
        Assert.assertEquals(10, CarPlayWallpaperView.normalizeThemeIndex(-1));
        for (int i = 0; i < CarPlayWallpaperView.THEME_COUNT; i++) {
            String name = CarPlayWallpaperView.getThemeName(i);
            Assert.assertNotNull(name);
            Assert.assertFalse(name.isEmpty());
        }
    }

    @Test
    public void testSignalIndicatorVisibilityPolicy() {
        Assert.assertFalse(CarPlaySignalView.shouldShowIndicator(false, false, 4));
        Assert.assertFalse(CarPlaySignalView.shouldShowIndicator(true, false, 0));
        Assert.assertTrue(CarPlaySignalView.shouldShowIndicator(true, false, 3));
        Assert.assertTrue(CarPlaySignalView.shouldShowIndicator(false, true, 2));
    }
}
