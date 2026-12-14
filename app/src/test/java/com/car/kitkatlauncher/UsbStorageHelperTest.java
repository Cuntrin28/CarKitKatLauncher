package com.car.kitkatlauncher;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class UsbStorageHelperTest {

    @Test
    public void parseProcMountsFindsAndroid42AndModernUsbMountsWhileIgnoringSystemPaths() {
        String sampleMounts =
                "rootfs / rootfs ro,relatime 0 0\n"
                        + "tmpfs /mnt/secure tmpfs rw 0 0\n"
                        + "/dev/block/vold/8:1 /mnt/usb_storage/USB_DISK0/udisk0 vfat rw,dirsync 0 0\n"
                        + "/dev/block/vold/8:17 /mnt/usbhost1 exfat rw 0 0\n"
                        + "/dev/fuse /storage/emulated/0 fuse rw 0 0\n"
                        + "/dev/block/vold/public:8,1 /storage/7A3C-19F2 vfat rw 0 0\n"
                        + "/dev/fuse /mnt/media_rw/7A3C-19F2 fuse rw 0 0\n"
                        + "none /storage/self tmpfs ro 0 0\n";

        List<String> mounts = UsbStorageHelper.parseProcMounts(sampleMounts);
        assertEquals(3, mounts.size());
        assertTrue(mounts.contains("/mnt/usb_storage/USB_DISK0/udisk0"));
        assertTrue(mounts.contains("/mnt/usbhost1"));
        assertTrue(mounts.contains("/storage/7A3C-19F2"));
        assertFalse(mounts.contains("/storage/emulated/0"));
        assertFalse(mounts.contains("/mnt/media_rw/7A3C-19F2"));
        assertFalse(mounts.contains("/storage/self"));
    }

    @Test
    public void parseProcMountsHandlesSpacesAndEmptyInput() {
        assertTrue(UsbStorageHelper.parseProcMounts(null).isEmpty());
        assertTrue(UsbStorageHelper.parseProcMounts("   ").isEmpty());

        String escapedSpace = "/dev/block/sda1 /storage/MY\\040USB ntfs rw 0 0\n";
        List<String> mounts = UsbStorageHelper.parseProcMounts(escapedSpace);
        assertEquals(1, mounts.size());
        assertEquals("/storage/MY USB", mounts.get(0));
    }
}
