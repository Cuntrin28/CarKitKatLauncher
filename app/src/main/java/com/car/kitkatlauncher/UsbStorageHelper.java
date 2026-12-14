package com.car.kitkatlauncher;

import android.os.Environment;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Discovers removable USB flash drives & SD card mounts across Android 4.1..14 car head units
 * (including KitKat 4.2 /mnt/usb_storage, /mnt/udisk*, /mnt/usbhost*, /storage/*, and /proc/mounts).
 */
public final class UsbStorageHelper {

    private static final String[] KNOWN_USB_PARENTS = {
            "/storage",
            "/mnt",
            "/mnt/usb_storage",
            "/mnt/usbhost",
            "/mnt/usb",
            "/Removable"
    };

    private static final String[] DIRECT_USB_CANDIDATES = {
            "/mnt/usb_storage",
            "/mnt/usb_storage/USB_DISK0",
            "/mnt/usb_storage/USB_DISK1",
            "/mnt/usb_storage/USB_DISK0/udisk0",
            "/mnt/udisk",
            "/mnt/udisk0",
            "/mnt/udisk1",
            "/mnt/usb",
            "/mnt/usb0",
            "/mnt/usb1",
            "/mnt/usbhost",
            "/mnt/usbhost0",
            "/mnt/usbhost1",
            "/mnt/extsd",
            "/mnt/external_sd",
            "/storage/udisk",
            "/storage/usbotg",
            "/storage/usb0",
            "/storage/extsd"
    };

    private UsbStorageHelper() {
    }

    /**
     * Collects distinct, readable mounted USB / SD directories (excluding internal emulated storage).
     */
    public static List<File> collectExternalMountRoots() {
        Map<String, File> unique = new LinkedHashMap<>();
        File extPrimary = null;
        String extCanon = "";
        try {
            extPrimary = Environment.getExternalStorageDirectory();
            if (extPrimary != null) {
                extCanon = extPrimary.getCanonicalPath();
            }
        } catch (Throwable ignored) {
        }

        // 1. Parse /proc/mounts first so real mounted USB partitions (vfat/exfat/ntfs/fuse) are found
        for (String procPath : parseProcMounts(readProcMountsSafe())) {
            addIfValidMount(unique, new File(procPath), extCanon);
        }

        // 2. Direct Android 4.2 / car head unit USB mount paths
        for (String path : DIRECT_USB_CANDIDATES) {
            addIfValidMount(unique, new File(path), extCanon);
        }

        // 3. Children (up to 2 levels under /storage, /mnt/usb_storage, etc.)
        for (String parentPath : KNOWN_USB_PARENTS) {
            File parent = new File(parentPath);
            scanMountParent(unique, parent, extCanon, 0);
        }

        return new ArrayList<>(unique.values());
    }

    /**
     * Parses raw /proc/mounts text and extracts candidate removable USB / SD mount directories.
     */
    public static List<String> parseProcMounts(String procMountsContent) {
        List<String> out = new ArrayList<>();
        if (procMountsContent == null || procMountsContent.trim().isEmpty()) {
            return out;
        }
        String[] lines = procMountsContent.split("\\r?\\n");
        for (String line : lines) {
            if (line == null) continue;
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;
            String[] parts = trimmed.split("\\s+");
            if (parts.length < 3) continue;

            String mountPoint = parts[1].replace("\\040", " ");
            String fsType = parts[2].toLowerCase(Locale.ROOT);
            if (!isCandidateMountPath(mountPoint)) continue;
            if (!isUserStorageFs(fsType)) continue;
            if (!out.contains(mountPoint)) {
                out.add(mountPoint);
            }
        }
        return out;
    }

    public static String describeDetectedUsbRoots() {
        List<File> mounts = collectExternalMountRoots();
        if (mounts.isEmpty()) {
            return "Chưa thấy USB/thẻ nhớ rời đang gắn";
        }
        List<String> names = new ArrayList<>();
        for (File f : mounts) {
            names.add(f.getName().isEmpty() ? f.getAbsolutePath() : f.getAbsolutePath());
        }
        return "Đã nhận " + mounts.size() + " ổ rời: " + joinPaths(names);
    }

    private static String joinPaths(List<String> items) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(items.get(i));
        }
        return sb.toString();
    }

    private static boolean isCandidateMountPath(String mountPoint) {
        if (mountPoint == null || mountPoint.length() < 5) return false;
        String low = mountPoint.toLowerCase(Locale.ROOT);
        if (!low.startsWith("/storage/") && !low.startsWith("/mnt/") && !low.startsWith("/removable/")) {
            return false;
        }
        if (low.contains("/emulated") || low.equals("/storage/self")
                || low.contains("/asec") || low.contains("/obb")
                || low.contains("/secure") || low.contains("/media_rw")
                || low.contains("/runtime/") || low.contains("/shell")
                || low.equals("/mnt/sdcard")) {
            return false;
        }
        return true;
    }

    private static boolean isUserStorageFs(String fsType) {
        return "vfat".equals(fsType)
                || "exfat".equals(fsType)
                || "ntfs".equals(fsType)
                || "texfat".equals(fsType)
                || "sdfat".equals(fsType)
                || "fuse".equals(fsType)
                || "sdcardfs".equals(fsType)
                || "fuseblk".equals(fsType)
                || "ext4".equals(fsType)
                || "fat32".equals(fsType);
    }

    private static void scanMountParent(
            Map<String, File> out, File parent, String extCanon, int depth) {
        if (parent == null || !parent.isDirectory() || depth > 1) return;
        File[] children;
        try {
            children = parent.listFiles();
        } catch (Throwable ignored) {
            return;
        }
        if (children == null) return;
        for (File child : children) {
            if (child == null || !child.isDirectory()) continue;
            String low = child.getName().toLowerCase(Locale.ROOT);
            if ("self".equals(low) || "emulated".equals(low) || "asec".equals(low)
                    || "obb".equals(low) || "secure".equals(low) || "sdcard".equals(low)
                    || "shell".equals(low) || "runtime".equals(low) || "media_rw".equals(low)
                    || "user".equals(low) || "expand".equals(low) || "knox-emulated".equals(low)) {
                continue;
            }
            if (parent.getAbsolutePath().equals("/mnt")
                    && !low.contains("usb") && !low.contains("udisk")
                    && !low.contains("extsd") && !low.contains("external")
                    && !low.contains("sd") && !low.contains("disk")) {
                continue;
            }
            addIfValidMount(out, child, extCanon);
            if (depth == 0 && (low.contains("usb") || low.contains("udisk"))) {
                scanMountParent(out, child, extCanon, 1);
            }
        }
    }

    private static void addIfValidMount(Map<String, File> out, File dir, String extCanon) {
        if (dir == null || !dir.isDirectory()) return;
        try {
            String canon = dir.getCanonicalPath();
            if (canon.equals(extCanon)) return;
            File[] items = dir.listFiles();
            // Empty unmounted stub folders in /mnt/usbhost return null or have 0 capacity + 0 entries
            if (items == null) return;
            if (items.length == 0 && dir.getTotalSpace() <= 0L) return;
            if (!out.containsKey(canon)) {
                out.put(canon, dir);
            }
        } catch (Throwable ignored) {
        }
    }

    private static String readProcMountsSafe() {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new FileReader("/proc/mounts"))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append('\n');
            }
        } catch (Throwable ignored) {
        }
        return sb.toString();
    }
}
