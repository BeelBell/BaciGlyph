package com.bacillus.baciglyph.core.font;

import com.bacillus.baciglyph.core.config.BaciGlyphConfig;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

public final class FontJsonGenerator {
    public static final String PRINTABLE_ASCII =
            " !\"#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`abcdefghijklmnopqrstuvwxyz{|}~";

    public static final String VIRTUAL_FONT_LOCATION = "baciglyph:active_font.ttf";
    public static final String VIRTUAL_FONT_RESOURCE_PATH = "font/active_font.ttf";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private FontJsonGenerator() {
    }

    public static String generateDefaultFontJson(BaciGlyphConfig config, boolean hasActiveFont) {
        JsonObject root = new JsonObject();
        JsonArray providers = new JsonArray();

        if (config != null && config.isEnabled() && hasActiveFont) {
            JsonObject ttf = new JsonObject();
            ttf.addProperty("type", "ttf");
            ttf.addProperty("file", VIRTUAL_FONT_LOCATION);

            JsonArray shift = new JsonArray();
            shift.add(config.getShiftX());
            shift.add(config.getShiftY());
            ttf.add("shift", shift);

            ttf.addProperty("size", config.getSize());
            ttf.addProperty("oversample", config.getOversample());

            if (config.isSkipAscii()) {
                ttf.addProperty("skip", PRINTABLE_ASCII);
            }

            providers.add(ttf);
        }

        root.add("providers", providers);
        return GSON.toJson(root);
    }

    public static String generateVirtualPackMcmeta(int packFormat, String description) {
        JsonObject root = new JsonObject();
        JsonObject pack = new JsonObject();
        pack.addProperty("pack_format", packFormat);
        pack.addProperty("description", description != null ? description : "Bacillus: BaciGlyph Dynamic Fonts");
        root.add("pack", pack);
        return GSON.toJson(root);
    }
}
