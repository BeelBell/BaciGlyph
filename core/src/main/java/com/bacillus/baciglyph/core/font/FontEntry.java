package com.bacillus.baciglyph.core.font;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

public final class FontEntry {
    private final String id;
    private final String displayName;
    private final FontSourceType sourceType;
    private final Path filePath;
    private final String classpathResource;
    private final String sourceUrl;

    private FontEntry(
            String id,
            String displayName,
            FontSourceType sourceType,
            Path filePath,
            String classpathResource,
            String sourceUrl) {
        this.id = Objects.requireNonNull(id, "id");
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        this.sourceType = Objects.requireNonNull(sourceType, "sourceType");
        this.filePath = filePath;
        this.classpathResource = classpathResource;
        this.sourceUrl = sourceUrl;
    }

    public static FontEntry builtin(String id, String displayName, String classpathResource) {
        return new FontEntry(id, displayName, FontSourceType.BUILTIN, null, classpathResource, null);
    }

    public static FontEntry local(String id, String displayName, Path filePath) {
        return new FontEntry(id, displayName, FontSourceType.LOCAL, filePath, null, null);
    }

    public static FontEntry google(String id, String displayName, Path filePath, String sourceUrl) {
        return new FontEntry(id, displayName, FontSourceType.GOOGLE, filePath, null, sourceUrl);
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public FontSourceType getSourceType() {
        return sourceType;
    }

    public Path getFilePath() {
        return filePath;
    }

    public String getClasspathResource() {
        return classpathResource;
    }

    public String getSourceUrl() {
        return sourceUrl;
    }

    public InputStream openStream() throws IOException {
        if (sourceType == FontSourceType.BUILTIN) {
            InputStream stream = FontEntry.class.getResourceAsStream(classpathResource);
            if (stream == null) {
                throw new IOException("Built-in font resource not found: " + classpathResource);
            }
            return stream;
        }
        if (filePath == null || !Files.isRegularFile(filePath)) {
            throw new IOException("Font file not found: " + filePath);
        }
        return Files.newInputStream(filePath);
    }

    public boolean isDeletable() {
        return sourceType != FontSourceType.BUILTIN && filePath != null;
    }

    @Override
    public String toString() {
        return "[" + sourceType.getLabel() + "] " + displayName;
    }
}
