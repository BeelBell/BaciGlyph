package com.bacillus.baciglyph.core.font;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public final class LocalFontScanner {
    private LocalFontScanner() {
    }

    public static List<FontEntry> scanDirectory(
            Path directory,
            FontSourceType sourceType,
            Map<String, String> sourceUrlsByFileName) {
        if (directory == null || !Files.isDirectory(directory)) {
            return Collections.emptyList();
        }
        List<FontEntry> results = new ArrayList<FontEntry>();
        try (Stream<Path> stream = Files.list(directory)) {
            stream.filter(FontValidator::isValidFontFile).forEach(path -> {
                String fileName = path.getFileName().toString();
                String displayName = FontValidator.toDisplayName(fileName);
                String prefix = sourceType == FontSourceType.GOOGLE ? "google:" : "local:";
                String id = prefix + fileName;
                if (sourceType == FontSourceType.GOOGLE) {
                    String url = sourceUrlsByFileName != null ? sourceUrlsByFileName.get(fileName) : null;
                    results.add(FontEntry.google(id, displayName, path, url));
                } else {
                    results.add(FontEntry.local(id, displayName, path));
                }
            });
        } catch (IOException ignored) {
            return Collections.emptyList();
        }

        Collections.sort(results, new Comparator<FontEntry>() {
            @Override
            public int compare(FontEntry a, FontEntry b) {
                return a.getDisplayName().compareToIgnoreCase(b.getDisplayName());
            }
        });
        return results;
    }
}
