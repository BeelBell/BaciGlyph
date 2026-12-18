package com.bacillus.baciglyph.core.google;

import com.bacillus.baciglyph.core.font.FontEntry;
import com.bacillus.baciglyph.core.font.FontStorage;
import com.bacillus.baciglyph.core.font.FontValidator;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class GoogleFontsImporter {
    // Legacy User-Agent without WOFF2 support causes Google Fonts CSS2 API to serve direct .ttf URLs.
    private static final String LEGACY_TTF_USER_AGENT = "Mozilla/4.0 (compatible; MSIE 8.0; Windows NT 6.1)";
    private static final int CONNECT_TIMEOUT_MS = 10000;
    private static final int READ_TIMEOUT_MS = 20000;
    private static final Pattern FONT_URL_PATTERN =
            Pattern.compile("url\\((['\"]?)(https://fonts\\.gstatic\\.com/[^)'\"\\s]+\\.(?:ttf|otf))\\1\\)");

    private final FontStorage storage;

    public GoogleFontsImporter(FontStorage storage) {
        this.storage = storage;
    }

    public static final class ImportResult {
        private final boolean success;
        private final FontEntry fontEntry;
        private final String message;

        private ImportResult(boolean success, FontEntry fontEntry, String message) {
            this.success = success;
            this.fontEntry = fontEntry;
            this.message = message;
        }

        public static ImportResult ok(FontEntry entry, String message) {
            return new ImportResult(true, entry, message);
        }

        public static ImportResult fail(String message) {
            return new ImportResult(false, null, message);
        }

        public boolean isSuccess() {
            return success;
        }

        public FontEntry getFontEntry() {
            return fontEntry;
        }

        public String getMessage() {
            return message;
        }
    }

    public CompletableFuture<ImportResult> importFontAsync(final String urlOrFamilyName, Executor executor) {
        return CompletableFuture.supplyAsync(() -> importFont(urlOrFamilyName), executor);
    }

    public ImportResult importFont(String urlOrFamilyName) {
        try {
            GoogleFontUrlParser.ParsedRequest request = GoogleFontUrlParser.parse(urlOrFamilyName);
            String fontDownloadUrl;

            if (request.isDirectFontFile()) {
                fontDownloadUrl = request.getRequestUrl();
            } else {
                String css = new String(downloadBytes(request.getRequestUrl(), 512 * 1024), StandardCharsets.UTF_8);
                fontDownloadUrl = extractFontUrlFromCss(css);
                if (fontDownloadUrl == null) {
                    return ImportResult.fail(
                            "Could not find a downloadable .ttf/.otf font for '" + request.getFamilyName() + "'.");
                }
            }

            byte[] fontBytes = downloadBytes(fontDownloadUrl, FontValidator.MAX_FONT_BYTES);
            if (!FontValidator.isValidFontBytes(fontBytes)) {
                return ImportResult.fail("Downloaded file is not a valid TrueType/OpenType font.");
            }

            String ext = fontDownloadUrl.toLowerCase(Locale.ROOT).endsWith(".otf") ? ".otf" : ".ttf";
            String fileName = FontValidator.sanitizeFileName(request.getFamilyName(), ext);
            Path saved = storage.saveGoogleFontBytes(fileName, fontBytes);
            String id = "google:" + saved.getFileName().toString();
            String displayName = FontValidator.toDisplayName(saved.getFileName().toString());
            FontEntry entry = FontEntry.google(id, displayName, saved, request.getOriginalInput());

            return ImportResult.ok(entry, "Imported Google Font: " + displayName);
        } catch (IllegalArgumentException e) {
            return ImportResult.fail(e.getMessage());
        } catch (IOException e) {
            return ImportResult.fail("Download failed: " + e.getMessage());
        } catch (Exception e) {
            return ImportResult.fail("Unexpected error: " + e.getMessage());
        }
    }

    public static String extractFontUrlFromCss(String css) {
        if (css == null || css.isEmpty()) {
            return null;
        }
        // Prefer Thai subset block if Google Fonts returns split unicode-range blocks
        int thaiIdx = css.toLowerCase(Locale.ROOT).indexOf("/* thai */");
        if (thaiIdx >= 0) {
            Matcher thaiMatcher = FONT_URL_PATTERN.matcher(css.substring(thaiIdx));
            if (thaiMatcher.find()) {
                return thaiMatcher.group(2);
            }
        }
        Matcher matcher = FONT_URL_PATTERN.matcher(css);
        if (matcher.find()) {
            return matcher.group(2);
        }
        return null;
    }

    private static byte[] downloadBytes(String urlString, long maxBytes) throws IOException {
        URI uri = URI.create(urlString);
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
        if (!GoogleFontUrlParser.isAllowedGoogleFontsHost(host)) {
            throw new IOException("Blocked download from non-Google Fonts host: " + host);
        }

        HttpURLConnection conn = (HttpURLConnection) new URL(urlString).openConnection();
        conn.setInstanceFollowRedirects(false);
        conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
        conn.setReadTimeout(READ_TIMEOUT_MS);
        conn.setRequestProperty("User-Agent", LEGACY_TTF_USER_AGENT);
        conn.setRequestProperty("Accept", "*/*");

        try {
            int code = conn.getResponseCode();
            if (code == HttpURLConnection.HTTP_MOVED_PERM
                    || code == HttpURLConnection.HTTP_MOVED_TEMP
                    || code == 307
                    || code == 308) {
                String location = conn.getHeaderField("Location");
                if (location == null || location.isEmpty()) {
                    throw new IOException("Empty redirect from Google Fonts.");
                }
                return downloadBytes(location, maxBytes);
            }
            if (code != HttpURLConnection.HTTP_OK) {
                throw new IOException("HTTP " + code + " from " + host);
            }
            try (InputStream in = conn.getInputStream();
                 ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[8192];
                long total = 0;
                int read;
                while ((read = in.read(buffer)) != -1) {
                    total += read;
                    if (total > maxBytes) {
                        throw new IOException("Font file exceeds maximum allowed size.");
                    }
                    out.write(buffer, 0, read);
                }
                return out.toByteArray();
            }
        } finally {
            conn.disconnect();
        }
    }
}
