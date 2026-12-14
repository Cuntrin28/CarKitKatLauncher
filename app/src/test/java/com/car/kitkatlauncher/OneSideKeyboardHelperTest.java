package com.car.kitkatlauncher;

import org.junit.Assert;
import org.junit.Test;

public class OneSideKeyboardHelperTest {

    @Test
    public void testModeNormalizationDefaultsAndBounds() {
        Assert.assertEquals(OneSideKeyboardHelper.MODE_RIGHT,
                OneSideKeyboardHelper.normalizeMode(OneSideKeyboardHelper.MODE_RIGHT));
        Assert.assertEquals(OneSideKeyboardHelper.MODE_LEFT,
                OneSideKeyboardHelper.normalizeMode(OneSideKeyboardHelper.MODE_LEFT));
        Assert.assertEquals(OneSideKeyboardHelper.MODE_SYSTEM,
                OneSideKeyboardHelper.normalizeMode(OneSideKeyboardHelper.MODE_SYSTEM));
        Assert.assertEquals(OneSideKeyboardHelper.MODE_RIGHT,
                OneSideKeyboardHelper.normalizeMode(-1));
        Assert.assertEquals(OneSideKeyboardHelper.MODE_RIGHT,
                OneSideKeyboardHelper.normalizeMode(99));
    }

    @Test
    public void testCursorReplaceAndDeleteRanges() {
        // Unfocused / invalid selection inserts at end or deletes trailing char
        Assert.assertArrayEquals(new int[]{5, 5}, OneSideKeyboardHelper.computeReplaceBounds(5, -1, -1));
        Assert.assertArrayEquals(new int[]{4, 5}, OneSideKeyboardHelper.computeDeleteRange(5, -1, -1));

        // Middle insertion & selection replacement
        Assert.assertArrayEquals(new int[]{2, 4}, OneSideKeyboardHelper.computeReplaceBounds(8, 4, 2));
        Assert.assertArrayEquals(new int[]{2, 4}, OneSideKeyboardHelper.computeDeleteRange(8, 4, 2));

        // Cursor at index 3 deletes index 2..3; cursor at 0 deletes nothing
        Assert.assertArrayEquals(new int[]{2, 3}, OneSideKeyboardHelper.computeDeleteRange(5, 3, 3));
        Assert.assertArrayEquals(new int[]{0, 0}, OneSideKeyboardHelper.computeDeleteRange(5, 0, 0));
        Assert.assertArrayEquals(new int[]{0, 0}, OneSideKeyboardHelper.computeDeleteRange(0, 0, 0));
    }
}
