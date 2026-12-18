package com.bacillus.baciglyph.core.font;

import com.bacillus.baciglyph.core.config.BaciGlyphConfig;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class FontStorage {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path baseDir;
    private final Path configFile;
    private final Path localFontsDir;
    private final Path googleFontsDir;

    public FontStorage(Path mcConfigDir) {
        this.baseDir = mcConfigDir.resolve("baciglyph");
        this.configFile = baseDir.resolve("config.json");
        this.localFontsDir = baseDir.resolve("fonts").resolve("local");
        this.googleFontsDir = baseDir.resolve("fonts").resolve("google");
    }

    public void ensureDirectories() throws IOException {
        Files.createDirectories(baseDir);
        Files.createDirectories(localFontsDir);
        Files.createDirectories(googleFontsDir);
    }

    public Path getBaseDir() {
        return baseDir;
    }

    public Path getConfigFile() {
        return configFile;
    }

    public Path getLocalFontsDir() {
        return localFontsDir;
    }

    public Path getGoogleFontsDir() {
        return googleFontsDir;
    }

    public BaciGlyphConfig loadConfig() {
        try {
            ensureDirectories();
            if (!Files.isRegularFile(configFile)) {
                BaciGlyphConfig defaults = new BaciGlyphConfig();
                saveConfig(defaults);
                return defaults;
            }
            try (Reader reader = Files.newBufferedReader(configFile, StandardCharsets.UTF_8)) {
                BaciGlyphConfig loaded = GSON.fromJson(reader, BaciGlyphConfig.class);
                if (loaded == null) {
                    loaded = new BaciGlyphConfig();
                }
                loaded.sanitize();
                return loaded;
            }
        } catch (Exception e) {
            BaciGlyphConfig fallback = new BaciGlyphConfig();
            fallback.sanitize();
            return fallback;
        }
    }

    public void saveConfig(BaciGlyphConfig config) throws IOException {
        ensureDirectories();
        config.sanitize();
        Path tempFile = baseDir.resolve("config.json.tmp");
        try (Writer writer = Files.newBufferedWriter(tempFile, StandardCharsets.UTF_8)) {
            GSON.toJson(config, writer);
        }
        Files.move(tempFile, configFile, StandardCopyOption.REPLACE_EXISTING);
    }

    public Path importLocalFontFile(Path sourceFile) throws IOException {
        ensureDirectories();
        if (!FontValidator.isValidFontFile(sourceFile)) {
            throw new IOException("Invalid or unsupported font file (must be .ttf or .otf): " + sourceFile);
        }
        String sanitized = FontValidator.sanitizeFileName(sourceFile.getFileName().toString(), ".ttf");
        Path target = localFontsDir.resolve(sanitized);
        Files.copy(sourceFile, target, StandardCopyOption.REPLACE_EXISTING);
        return target;
    }

    public Path saveGoogleFontBytes(String fileName, byte[] fontBytes) throws IOException {
        ensureDirectories();
        if (!FontValidator.isValidFontBytes(fontBytes)) {
            throw new IOException("Downloaded data is not a valid TrueType/OpenType font.");
        }
        String sanitized = FontValidator.sanitizeFileName(fileName, ".ttf");
        Path target = googleFontsDir.resolve(sanitized);
        Path temp = googleFontsDir.resolve(sanitized + ".tmp");
        Files.write(temp, fontBytes);
        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        return target;
    }

    public boolean deleteFontFile(FontEntry entry) throws IOException {
        if (entry == null || !entry.isDeletable()) {
            return false;
        }
        Path target = entry.getFilePath().toAbsolutePath().normalize();
        Path allowedRoot = baseDir.resolve("fonts").toAbsolutePath().normalize();
        if (!target.startsWith(allowedRoot)) {
            throw new IOException("Refusing to delete file outside BaciGlyph fonts directory: " + target);
        }
        return Files.deleteIfExists(target);
    }
}
