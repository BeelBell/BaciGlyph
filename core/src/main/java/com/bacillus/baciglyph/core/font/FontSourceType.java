package com.bacillus.baciglyph.core.font;

public enum FontSourceType {
    BUILTIN("Built-in"),
    LOCAL("Local"),
    GOOGLE("Google");

    private final String label;

    FontSourceType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
