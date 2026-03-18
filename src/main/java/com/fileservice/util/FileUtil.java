package com.fileservice.util;

import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@UtilityClass
public class FileUtil {

    private static final long KB = 1024L;
    private static final long MB = KB * 1024L;
    private static final long GB = MB * 1024L;

    public String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
    }

    public String toHumanReadableSize(long bytes) {
        if (bytes >= GB) return String.format("%.1f GB", (double) bytes / GB);
        if (bytes >= MB) return String.format("%.1f MB", (double) bytes / MB);
        if (bytes >= KB) return String.format("%.1f KB", (double) bytes / KB);
        return bytes + " B";
    }

    public String sanitise(String originalFilename) {
        if (originalFilename == null) return "unknown";
        String sanitised = originalFilename.replaceAll("[/\\\\]", "_");
        sanitised = sanitised.replace(" ", "_");
        log.debug("[UTIL] Sanitised filename '{}' → '{}'", originalFilename, sanitised);
        return sanitised;
    }
}
