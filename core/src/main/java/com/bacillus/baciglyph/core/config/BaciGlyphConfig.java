package com.bacillus.baciglyph.core.config;

import java.util.LinkedHashMap;
import java.util.Map;

public class BaciGlyphConfig {
    public static final String DEFAULT_FONT_ID = "builtin:thai_pixel";
    public static final float DEFAULT_SIZE = 11.0f;
    public static final float DEFAULT_SHIFT_X = 0.0f;
    public static final float DEFAULT_SHIFT_Y = 1.5f;
    public static final float DEFAULT_OVERSAMPLE = 4.0f;

    private boolean enabled = true;
    private String selectedFontId = DEFAULT_FONT_ID;
    private float size = DEFAULT_SIZE;
    private float shiftX = DEFAULT_SHIFT_X;
    private float shiftY = DEFAULT_SHIFT_Y;
    private float oversample = DEFAULT_OVERSAMPLE;
    private boolean skipAscii = true;
    private Map<String, String> googleFontSources = new LinkedHashMap<String, String>();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getSelectedFontId() {
        return selectedFontId;
    }

    public void setSelectedFontId(String selectedFontId) {
        this.selectedFontId = (selectedFontId == null || selectedFontId.trim().isEmpty())
                ? DEFAULT_FONT_ID
                : selectedFontId.trim();
    }

    public float getSize() {
        return size;
    }

    public void setSize(float size) {
        this.size = clamp(size, 4.0f, 32.0f);
    }

    public float getShiftX() {
        return shiftX;
    }

    public void setShiftX(float shiftX) {
        this.shiftX = clamp(shiftX, -16.0f, 16.0f);
    }

    public float getShiftY() {
        return shiftY;
    }

    public void setShiftY(float shiftY) {
        this.shiftY = clamp(shiftY, -16.0f, 16.0f);
    }

    public float getOversample() {
        return oversample;
    }

    public void setOversample(float oversample) {
        this.oversample = clamp(oversample, 1.0f, 8.0f);
    }

    public boolean isSkipAscii() {
        return skipAscii;
    }

    public void setSkipAscii(boolean skipAscii) {
        this.skipAscii = skipAscii;
    }

    public Map<String, String> getGoogleFontSources() {
        if (googleFontSources == null) {
            googleFontSources = new LinkedHashMap<String, String>();
        }
        return googleFontSources;
    }

    public void sanitize() {
        setSelectedFontId(selectedFontId);
        setSize(size);
        setShiftX(shiftX);
        setShiftY(shiftY);
        setOversample(oversample);
        if (googleFontSources == null) {
            googleFontSources = new LinkedHashMap<String, String>();
        }
    }

    public void resetTypographyDefaults() {
        this.size = DEFAULT_SIZE;
        this.shiftX = DEFAULT_SHIFT_X;
        this.shiftY = DEFAULT_SHIFT_Y;
        this.oversample = DEFAULT_OVERSAMPLE;
        this.skipAscii = true;
    }

    private static float clamp(float value, float min, float max) {
        if (Float.isNaN(value) || Float.isInfinite(value)) {
            return min;
        }
        return Math.max(min, Math.min(max, value));
    }
}
