package com.bacillus.baciglyph.core.font;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

public final class FontValidator {
    public static final long MAX_FONT_BYTES = 25L * 1024L * 1024L;

    private FontValidator() {
    }

    public static boolean hasSupportedExtension(String fileName) {
        if (fileName == null) {
            return false;
        }
        String lower = fileName.toLowerCase(Locale.ROOT);
        return lower.endsWith(".ttf") || lower.endsWith(".otf");
    }

    public static boolean isValidFontFile(Path path) {
        if (path == null || !Files.isRegularFile(path)) {
            return false;
        }
        if (!hasSupportedExtension(path.getFileName().toString())) {
            return false;
        }
        try {
            long size = Files.size(path);
            if (size < 12 || size > MAX_FONT_BYTES) {
                return false;
            }
            byte[] header = new byte[4];
            try (InputStream in = Files.newInputStream(path)) {
                int read = in.read(header);
                return read == 4 && isValidFontHeader(header);
            }
        } catch (IOException e) {
            return false;
        }
    }

    public static boolean isValidFontBytes(byte[] bytes) {
        if (bytes == null || bytes.length < 12 || bytes.length > MAX_FONT_BYTES) {
            return false;
        }
        return isValidFontHeader(bytes);
    }

    public static boolean isValidFontHeader(byte[] header) {
        if (header == null || header.length < 4) {
            return false;
        }
        int b0 = header[0] & 0xFF;
        int b1 = header[1] & 0xFF;
        int b2 = header[2] & 0xFF;
        int b3 = header[3] & 0xFF;

        // TrueType: 00 01 00 00
        if (b0 == 0x00 && b1 == 0x01 && b2 == 0x00 && b3 == 0x00) {
            return true;
        }
        // Apple TrueType: 'true'
        if (b0 == 't' && b1 == 'r' && b2 == 'u' && b3 == 'e') {
            return true;
        }
        // OpenType CFF: 'OTTO'
        if (b0 == 'O' && b1 == 'T' && b2 == 'T' && b3 == 'O') {
            return true;
        }
        // TrueType Collection: 'ttcf'
        if (b0 == 't' && b1 == 't' && b2 == 'c' && b3 == 'f') {
            return true;
        }
        return false;
    }

    public static String sanitizeFileName(String rawName, String defaultExtension) {
        String name = rawName == null ? "" : rawName.trim();
        name = name.replaceAll("[\\\\/:*?\"<>|]", "_");
        name = name.replaceAll("\\s+", "_");
        name = name.replaceAll("_+", "_");
        name = name.replaceAll("^[_\\.]+|[_\\.]+$", "");
        if (name.isEmpty()) {
            name = "custom_font";
        }
        if (name.length() > 80) {
            name = name.substring(0, 80);
        }
        String lower = name.toLowerCase(Locale.ROOT);
        if (!lower.endsWith(".ttf") && !lower.endsWith(".otf")) {
            name = name + (defaultExtension != null ? defaultExtension : ".ttf");
        }
        return name;
    }

    public static String toDisplayName(String fileName) {
        if (fileName == null || fileName.isEmpty()) {
            return "Unknown Font";
        }
        String base = fileName;
        int dot = base.lastIndexOf('.');
        if (dot > 0) {
            base = base.substring(0, dot);
        }
        base = base.replace('_', ' ').replace('-', ' ').replaceAll("\\s+", " ").trim();
        return base.isEmpty() ? fileName : base;
    }
}
