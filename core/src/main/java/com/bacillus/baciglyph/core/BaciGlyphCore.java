package com.bacillus.baciglyph.core;

import com.bacillus.baciglyph.core.config.BaciGlyphConfig;
import com.bacillus.baciglyph.core.font.FontEntry;
import com.bacillus.baciglyph.core.font.FontJsonGenerator;
import com.bacillus.baciglyph.core.font.FontSourceType;
import com.bacillus.baciglyph.core.font.FontStorage;
import com.bacillus.baciglyph.core.font.LocalFontScanner;
import com.bacillus.baciglyph.core.google.GoogleFontsImporter;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

public final class BaciGlyphCore {
    public static final String MOD_ID = "baciglyph";
    public static final String BUILTIN_PIXEL_ID = "builtin:thai_pixel";
    public static final String BUILTIN_SMOOTH_ID = "builtin:thai_smooth";

    private static volatile BaciGlyphCore instance;

    private final FontStorage storage;
    private final GoogleFontsImporter googleImporter;
    private final ExecutorService ioExecutor;
    private BaciGlyphConfig config;
    private List<FontEntry> fonts = Collections.emptyList();

    private BaciGlyphCore(Path mcConfigDir) {
        this.storage = new FontStorage(mcConfigDir);
        this.googleImporter = new GoogleFontsImporter(storage);
        this.ioExecutor = Executors.newSingleThreadExecutor(new ThreadFactory() {
            @Override
            public Thread newThread(Runnable r) {
                Thread t = new Thread(r, "BaciGlyph-IO");
                t.setDaemon(true);
                return t;
            }
        });
        this.config = storage.loadConfig();
        refreshFonts();
    }

    public static synchronized BaciGlyphCore init(Path mcConfigDir) {
        if (instance == null) {
            instance = new BaciGlyphCore(mcConfigDir);
        }
        return instance;
    }

    public static BaciGlyphCore get() {
        if (instance == null) {
            throw new IllegalStateException("BaciGlyphCore has not been initialized yet.");
        }
        return instance;
    }

    public static boolean isInitialized() {
        return instance != null;
    }

    public synchronized void refreshFonts() {
        try {
            storage.ensureDirectories();
        } catch (IOException ignored) {
        }
        List<FontEntry> combined = new ArrayList<FontEntry>();
        combined.add(FontEntry.builtin(BUILTIN_PIXEL_ID, "Thai Pixel", "/baciglyph/fonts/thai_pixel.ttf"));
        combined.add(FontEntry.builtin(BUILTIN_SMOOTH_ID, "Thai Smooth", "/baciglyph/fonts/thai_smooth.ttf"));
        combined.addAll(LocalFontScanner.scanDirectory(
                storage.getLocalFontsDir(), FontSourceType.LOCAL, null));
        combined.addAll(LocalFontScanner.scanDirectory(
                storage.getGoogleFontsDir(), FontSourceType.GOOGLE, config.getGoogleFontSources()));
        this.fonts = Collections.unmodifiableList(combined);

        if (findFontById(config.getSelectedFontId()) == null && !this.fonts.isEmpty()) {
            config.setSelectedFontId(this.fonts.get(0).getId());
        }
    }

    public synchronized List<FontEntry> getFonts() {
        return fonts;
    }

    public synchronized FontEntry findFontById(String id) {
        if (id == null) {
            return null;
        }
        for (FontEntry entry : fonts) {
            if (entry.getId().equals(id)) {
                return entry;
            }
        }
        return null;
    }

    public synchronized FontEntry getActiveFont() {
        FontEntry found = findFontById(config.getSelectedFontId());
        if (found != null) {
            return found;
        }
        return fonts.isEmpty() ? null : fonts.get(0);
    }

    public synchronized BaciGlyphConfig getConfig() {
        return config;
    }

    public FontStorage getStorage() {
        return storage;
    }

    public synchronized void saveConfig() {
        try {
            storage.saveConfig(config);
        } catch (IOException ignored) {
        }
    }

    public synchronized FontEntry importLocalFile(Path file) throws IOException {
        Path copied = storage.importLocalFontFile(file);
        refreshFonts();
        String newId = "local:" + copied.getFileName().toString();
        FontEntry entry = findFontById(newId);
        if (entry != null) {
            config.setSelectedFontId(entry.getId());
            saveConfig();
        }
        return entry;
    }

    public CompletableFuture<GoogleFontsImporter.ImportResult> importGoogleFontAsync(String urlOrFamily) {
        return googleImporter.importFontAsync(urlOrFamily, ioExecutor).thenApply(result -> {
            if (result.isSuccess() && result.getFontEntry() != null) {
                synchronized (BaciGlyphCore.this) {
                    FontEntry entry = result.getFontEntry();
                    if (entry.getFilePath() != null && entry.getSourceUrl() != null) {
                        config.getGoogleFontSources().put(
                                entry.getFilePath().getFileName().toString(),
                                entry.getSourceUrl());
                    }
                    refreshFonts();
                    config.setSelectedFontId(entry.getId());
                    saveConfig();
                }
            }
            return result;
        });
    }

    public synchronized boolean deleteFont(FontEntry entry) {
        if (entry == null || !entry.isDeletable()) {
            return false;
        }
        try {
            boolean deleted = storage.deleteFontFile(entry);
            if (deleted) {
                if (entry.getFilePath() != null) {
                    config.getGoogleFontSources().remove(entry.getFilePath().getFileName().toString());
                }
                refreshFonts();
                saveConfig();
            }
            return deleted;
        } catch (IOException e) {
            return false;
        }
    }

    public synchronized String generateDefaultFontJson() {
        return FontJsonGenerator.generateDefaultFontJson(config, getActiveFont() != null);
    }

    public synchronized InputStream openActiveFontStream() throws IOException {
        FontEntry active = getActiveFont();
        if (active == null) {
            throw new IOException("No active font selected.");
        }
        return active.openStream();
    }
}
