package com.bacillus.baciglyph.core.google;

import java.io.UnsupportedEncodingException;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.Locale;

public final class GoogleFontUrlParser {
    private GoogleFontUrlParser() {
    }

    public static final class ParsedRequest {
        private final String familyName;
        private final String requestUrl;
        private final boolean directFontFile;
        private final String originalInput;

        public ParsedRequest(String familyName, String requestUrl, boolean directFontFile, String originalInput) {
            this.familyName = familyName;
            this.requestUrl = requestUrl;
            this.directFontFile = directFontFile;
            this.originalInput = originalInput;
        }

        public String getFamilyName() {
            return familyName;
        }

        public String getRequestUrl() {
            return requestUrl;
        }

        public boolean isDirectFontFile() {
            return directFontFile;
        }

        public String getOriginalInput() {
            return originalInput;
        }
    }

    public static ParsedRequest parse(String rawInput) {
        if (rawInput == null || rawInput.trim().isEmpty()) {
            throw new IllegalArgumentException("Please enter a Google Fonts URL or font family name.");
        }
        String trimmed = rawInput.trim();

        // Allow plain Google Font family names like "Prompt" or "IBM Plex Sans Thai"
        if (!trimmed.contains("://") && !trimmed.contains(".")) {
            String family = normalizeFamilyName(trimmed);
            return new ParsedRequest(family, buildCss2Url(family), false, trimmed);
        }

        String normalizedUrl = trimmed.startsWith("http://") || trimmed.startsWith("https://")
                ? trimmed
                : "https://" + trimmed;

        URI uri;
        try {
            uri = URI.create(normalizedUrl);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid URL format: " + trimmed, e);
        }

        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!"https".equals(scheme) && !"http".equals(scheme)) {
            throw new IllegalArgumentException("Only HTTP/HTTPS Google Fonts links are supported.");
        }

        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
        if (!isAllowedGoogleFontsHost(host)) {
            throw new IllegalArgumentException(
                    "Unsupported host '" + host + "'. Use a fonts.google.com, fonts.googleapis.com, or fonts.gstatic.com link.");
        }

        String path = uri.getRawPath() == null ? "" : uri.getRawPath();

        // 1) Direct font file from fonts.gstatic.com
        if ("fonts.gstatic.com".equals(host)) {
            String lowerPath = path.toLowerCase(Locale.ROOT);
            if (!lowerPath.endsWith(".ttf") && !lowerPath.endsWith(".otf")) {
                throw new IllegalArgumentException("Direct fonts.gstatic.com link must point to a .ttf or .otf file.");
            }
            String fileName = path.substring(path.lastIndexOf('/') + 1);
            String baseName = fileName.contains(".") ? fileName.substring(0, fileName.lastIndexOf('.')) : fileName;
            return new ParsedRequest(baseName, "https://" + host + path, true, trimmed);
        }

        // 2) Specimen page: https://fonts.google.com/specimen/IBM+Plex+Sans+Thai
        if ("fonts.google.com".equals(host)) {
            String specimenPrefix = "/specimen/";
            int idx = path.indexOf(specimenPrefix);
            if (idx >= 0) {
                String tail = path.substring(idx + specimenPrefix.length());
                int slash = tail.indexOf('/');
                if (slash >= 0) {
                    tail = tail.substring(0, slash);
                }
                String family = normalizeFamilyName(urlDecode(tail));
                if (family.isEmpty()) {
                    throw new IllegalArgumentException("Could not detect font family name from specimen URL.");
                }
                return new ParsedRequest(family, buildCss2Url(family), false, trimmed);
            }
            throw new IllegalArgumentException(
                    "Expected a Google Fonts specimen URL like https://fonts.google.com/specimen/Prompt");
        }

        // 3) CSS / CSS2 API link: https://fonts.googleapis.com/css2?family=Kanit:wght@400;700
        String query = uri.getRawQuery();
        String familyParam = extractQueryParam(query, "family");
        if (familyParam == null || familyParam.trim().isEmpty()) {
            throw new IllegalArgumentException("Missing 'family=' parameter in fonts.googleapis.com URL.");
        }
        String decodedFamily = urlDecode(familyParam);
        // Strip weight/axis suffix like ":wght@400;700" or ":400,700"
        int colonIdx = decodedFamily.indexOf(':');
        String baseFamily = colonIdx >= 0 ? decodedFamily.substring(0, colonIdx) : decodedFamily;
        baseFamily = normalizeFamilyName(baseFamily);
        if (baseFamily.isEmpty()) {
            throw new IllegalArgumentException("Invalid font family name in Google Fonts URL.");
        }

        return new ParsedRequest(baseFamily, buildCss2Url(baseFamily), false, trimmed);
    }

    public static boolean isAllowedGoogleFontsHost(String host) {
        return "fonts.google.com".equals(host)
                || "fonts.googleapis.com".equals(host)
                || "fonts.gstatic.com".equals(host);
    }

    private static String buildCss2Url(String familyName) {
        return "https://fonts.googleapis.com/css2?family=" + urlEncode(familyName);
    }

    private static String normalizeFamilyName(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replace('+', ' ').replaceAll("\\s+", " ").trim();
    }

    private static String extractQueryParam(String rawQuery, String key) {
        if (rawQuery == null || rawQuery.isEmpty()) {
            return null;
        }
        String[] pairs = rawQuery.split("&");
        for (String pair : pairs) {
            int eq = pair.indexOf('=');
            if (eq > 0 && pair.substring(0, eq).equals(key)) {
                return pair.substring(eq + 1);
            }
        }
        return null;
    }

    private static String urlDecode(String value) {
        try {
            return URLDecoder.decode(value, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return value;
        }
    }

    private static String urlEncode(String value) {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return value.replace(" ", "+");
        }
    }
}
