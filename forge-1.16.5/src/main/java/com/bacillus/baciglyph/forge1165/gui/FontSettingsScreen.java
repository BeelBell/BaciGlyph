package com.bacillus.baciglyph.forge1165.gui;

import com.bacillus.baciglyph.core.BaciGlyphCore;
import com.bacillus.baciglyph.core.config.BaciGlyphConfig;
import com.bacillus.baciglyph.core.font.FontEntry;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.AbstractSlider;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.Util;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;

import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

public final class FontSettingsScreen extends Screen {
    private static final int ROW_HEIGHT = 20;

    @Nullable
    private final Screen parent;
    private final BaciGlyphCore core;

    private List<FontEntry> fontEntries;
    private int scrollOffset = 0;

    private int listLeft;
    private int listTop;
    private int listWidth;
    private int listHeight;

    private Button deleteButton;
    private Button importGoogleButton;
    private TextFieldWidget googleUrlBox;

    private String statusMessage = "";
    private int statusColor = 0xA3E635;
    private boolean dirty = false;
    private boolean importingGoogle = false;

    public FontSettingsScreen(@Nullable Screen parent) {
        super(new TranslationTextComponent("screen.baciglyph.title"));
        this.parent = parent;
        this.core = BaciGlyphCore.get();
        this.core.refreshFonts();
        this.fontEntries = this.core.getFonts();
    }

    @Override
    protected void init() {
        this.buttons.clear();
        this.children.clear();
        BaciGlyphConfig cfg = core.getConfig();

        int margin = 16;
        int panelGap = 14;
        int contentTop = 34;
        int bottomBarHeight = 32;

        this.listLeft = margin;
        this.listTop = contentTop;
        this.listWidth = Math.max(150, (this.width - margin * 2 - panelGap) * 44 / 100);
        this.listHeight = Math.max(80, this.height - contentTop - bottomBarHeight - 28);

        int rightLeft = this.listLeft + this.listWidth + panelGap;
        int rightWidth = Math.max(170, this.width - rightLeft - margin);

        // Left column actions
        int leftBtnY = this.listTop + this.listHeight + 4;
        int thirdW = (this.listWidth - 6) / 3;

        addButton(new Button(this.listLeft, leftBtnY, thirdW, 20,
                new TranslationTextComponent("screen.baciglyph.open_folder"), b -> {
            try {
                core.getStorage().ensureDirectories();
                Util.getPlatform().openFile(core.getStorage().getLocalFontsDir().toFile());
                setStatus("Opened fonts/local folder", 0xA3E635);
            } catch (IOException e) {
                setStatus("Cannot open folder: " + e.getMessage(), 0xEF4444);
            }
        }));

        addButton(new Button(this.listLeft + thirdW + 3, leftBtnY, thirdW, 20,
                new TranslationTextComponent("screen.baciglyph.refresh"), b -> {
            core.refreshFonts();
            this.fontEntries = core.getFonts();
            clampScroll();
            updateDeleteButtonState();
            setStatus("Refreshed " + fontEntries.size() + " font(s)", 0xA3E635);
        }));

        this.deleteButton = addButton(new Button(
                this.listLeft + (thirdW + 3) * 2, leftBtnY, this.listWidth - (thirdW + 3) * 2, 20,
                new TranslationTextComponent("screen.baciglyph.delete"), b -> {
            FontEntry active = core.getActiveFont();
            if (active != null && active.isDeletable()) {
                if (core.deleteFont(active)) {
                    this.fontEntries = core.getFonts();
                    clampScroll();
                    updateDeleteButtonState();
                    this.dirty = true;
                    setStatus("Deleted: " + active.getDisplayName(), 0xFBBF24);
                }
            }
        }));

        // Right column controls
        int y = contentTop;
        int halfRight = (rightWidth - 4) / 2;

        addButton(new Button(rightLeft, y, halfRight, 20, enableLabel(cfg.isEnabled()), b -> {
            cfg.setEnabled(!cfg.isEnabled());
            b.setMessage(enableLabel(cfg.isEnabled()));
            this.dirty = true;
        }));

        addButton(new Button(rightLeft + halfRight + 4, y, rightWidth - halfRight - 4, 20,
                skipAsciiLabel(cfg.isSkipAscii()), b -> {
            cfg.setSkipAscii(!cfg.isSkipAscii());
            b.setMessage(skipAsciiLabel(cfg.isSkipAscii()));
            this.dirty = true;
        }));
        y += 24;

        // Typography sliders
        addButton(new FloatSlider(rightLeft, y, rightWidth, 20, "Size", 4.0f, 24.0f, 0.5f, cfg.getSize(), v -> {
            cfg.setSize(v);
            this.dirty = true;
        }));
        y += 23;

        addButton(new FloatSlider(rightLeft, y, rightWidth, 20, "Shift Y", -8.0f, 8.0f, 0.5f, cfg.getShiftY(), v -> {
            cfg.setShiftY(v);
            this.dirty = true;
        }));
        y += 23;

        addButton(new FloatSlider(rightLeft, y, rightWidth, 20, "Oversample", 1.0f, 8.0f, 1.0f, cfg.getOversample(), v -> {
            cfg.setOversample(v);
            this.dirty = true;
        }));
        y += 28;

        // Google Fonts URL import row
        this.googleUrlBox = new TextFieldWidget(this.font, rightLeft, y, rightWidth, 20,
                new TranslationTextComponent("screen.baciglyph.google_hint"));
        this.googleUrlBox.setMaxLength(512);
        this.googleUrlBox.setSuggestion("https://fonts.google.com/specimen/Prompt");
        this.googleUrlBox.setResponder(val ->
                this.googleUrlBox.setSuggestion(val.isEmpty() ? "https://fonts.google.com/specimen/Prompt" : ""));
        addButton(this.googleUrlBox);
        y += 23;

        this.importGoogleButton = addButton(new Button(rightLeft, y, rightWidth, 20,
                new TranslationTextComponent("screen.baciglyph.import_google"), b -> startGoogleImport()));
        this.importGoogleButton.active = !importingGoogle;

        // Bottom bar
        int bottomY = this.height - 26;
        int centerX = this.width / 2;

        addButton(new Button(centerX - 156, bottomY, 96, 20,
                new TranslationTextComponent("screen.baciglyph.reset"), b -> {
            cfg.resetTypographyDefaults();
            this.dirty = true;
            this.init();
            setStatus("Reset typography defaults", 0xFBBF24);
        }));

        addButton(new Button(centerX - 52, bottomY, 108, 20,
                new TranslationTextComponent("screen.baciglyph.apply"), b -> applyAndReload()));

        addButton(new Button(centerX + 60, bottomY, 96, 20,
                new TranslationTextComponent("screen.baciglyph.done"), b -> onClose()));

        updateDeleteButtonState();
    }

    private void startGoogleImport() {
        if (importingGoogle) {
            return;
        }
        String input = googleUrlBox.getValue().trim();
        if (input.isEmpty()) {
            setStatus("Paste a Google Fonts link or font name first.", 0xFBBF24);
            return;
        }
        importingGoogle = true;
        importGoogleButton.active = false;
        setStatus("Downloading from Google Fonts...", 0x60A5FA);

        core.importGoogleFontAsync(input).thenAccept(result -> {
            if (this.minecraft != null) {
                this.minecraft.execute(() -> {
                    importingGoogle = false;
                    if (importGoogleButton != null) {
                        importGoogleButton.active = true;
                    }
                    if (result.isSuccess()) {
                        this.fontEntries = core.getFonts();
                        clampScroll();
                        updateDeleteButtonState();
                        googleUrlBox.setValue("");
                        this.dirty = false;
                        setStatus(result.getMessage() + " (Reloading...)", 0xA3E635);
                        this.minecraft.reloadResourcePacks();
                    } else {
                        setStatus(result.getMessage(), 0xEF4444);
                    }
                });
            }
        });
    }

    private void applyAndReload() {
        core.saveConfig();
        this.dirty = false;
        setStatus("Saved config & reloading fonts...", 0xA3E635);
        if (this.minecraft != null) {
            this.minecraft.reloadResourcePacks();
        }
    }

    @Override
    public void onFilesDrop(List<Path> files) {
        int imported = 0;
        String lastError = null;
        for (Path path : files) {
            try {
                core.importLocalFile(path);
                imported++;
            } catch (IOException e) {
                lastError = e.getMessage();
            }
        }
        if (imported > 0) {
            this.fontEntries = core.getFonts();
            clampScroll();
            updateDeleteButtonState();
            this.dirty = false;
            setStatus("Imported " + imported + " local font(s). Reloading...", 0xA3E635);
            if (this.minecraft != null) {
                this.minecraft.reloadResourcePacks();
            }
        } else if (lastError != null) {
            setStatus(lastError, 0xEF4444);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isInsideList(mouseX, mouseY)) {
            int relY = (int) mouseY - this.listTop + this.scrollOffset;
            int idx = relY / ROW_HEIGHT;
            if (idx >= 0 && idx < this.fontEntries.size()) {
                FontEntry selected = this.fontEntries.get(idx);
                core.getConfig().setSelectedFontId(selected.getId());
                this.dirty = true;
                updateDeleteButtonState();
                setStatus("Selected: " + selected.getDisplayName() + " (Click Apply & Reload)", 0xA3E635);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (isInsideList(mouseX, mouseY)) {
            this.scrollOffset -= (int) (delta * ROW_HEIGHT);
            clampScroll();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public void render(MatrixStack poseStack, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(poseStack);

        drawCenteredString(poseStack, this.font, this.title, this.width / 2, 12, 0xFFFFFF);

        // Font list panel
        fill(poseStack, listLeft - 1, listTop - 1, listLeft + listWidth + 1, listTop + listHeight + 1, 0xFF334155);
        fill(poseStack, listLeft, listTop, listLeft + listWidth, listTop + listHeight, 0xCC0F172A);

        String activeId = core.getConfig().getSelectedFontId();
        for (int i = 0; i < fontEntries.size(); i++) {
            int rowTop = listTop + i * ROW_HEIGHT - scrollOffset;
            if (rowTop < listTop || rowTop + ROW_HEIGHT > listTop + listHeight) {
                continue;
            }
            FontEntry entry = fontEntries.get(i);
            boolean selected = entry.getId().equals(activeId);
            boolean hovered = isInsideList(mouseX, mouseY) && mouseY >= rowTop && mouseY < rowTop + ROW_HEIGHT;

            if (selected) {
                fill(poseStack, listLeft + 1, rowTop + 1, listLeft + listWidth - 1, rowTop + ROW_HEIGHT - 1, 0xFF166534);
            } else if (hovered) {
                fill(poseStack, listLeft + 1, rowTop + 1, listLeft + listWidth - 1, rowTop + ROW_HEIGHT - 1, 0x55334155);
            }

            String label = "[" + entry.getSourceType().getLabel() + "] " + entry.getDisplayName();
            String clipped = this.font.plainSubstrByWidth(label, listWidth - 10);
            drawString(poseStack, this.font, clipped, listLeft + 5, rowTop + 6, selected ? 0xD9F99D : 0xE2E8F0);
        }

        // Preview & status panel
        int rightLeft = this.listLeft + this.listWidth + 14;
        int rightWidth = Math.max(170, this.width - rightLeft - 16);
        int previewTop = 34 + 24 + 23 * 3 + 28 + 23 + 26;
        int previewBottom = this.height - 34;

        if (previewBottom - previewTop >= 36) {
            fill(poseStack, rightLeft - 1, previewTop - 1, rightLeft + rightWidth + 1, previewBottom + 1, 0xFF334155);
            fill(poseStack, rightLeft, previewTop, rightLeft + rightWidth, previewBottom, 0xCC0F172A);

            drawString(poseStack, this.font, new TranslationTextComponent("screen.baciglyph.preview_label"),
                    rightLeft + 6, previewTop + 6, 0x94A3B8);
            drawString(poseStack, this.font, new TranslationTextComponent("screen.baciglyph.preview_sample"),
                    rightLeft + 6, previewTop + 20, 0xFFFFFF);

            if (!statusMessage.isEmpty() && previewBottom - previewTop >= 48) {
                String clippedStatus = this.font.plainSubstrByWidth(statusMessage, rightWidth - 12);
                drawString(poseStack, this.font, clippedStatus, rightLeft + 6, previewBottom - 14, statusColor);
            }
        }

        super.render(poseStack, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        core.saveConfig();
        if (this.dirty && this.minecraft != null) {
            this.minecraft.reloadResourcePacks();
        }
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    private boolean isInsideList(double mouseX, double mouseY) {
        return mouseX >= listLeft && mouseX <= listLeft + listWidth
                && mouseY >= listTop && mouseY <= listTop + listHeight;
    }

    private void clampScroll() {
        int maxScroll = Math.max(0, fontEntries.size() * ROW_HEIGHT - listHeight);
        if (scrollOffset < 0) {
            scrollOffset = 0;
        } else if (scrollOffset > maxScroll) {
            scrollOffset = maxScroll;
        }
    }

    private void updateDeleteButtonState() {
        if (deleteButton != null) {
            FontEntry active = core.getActiveFont();
            deleteButton.active = active != null && active.isDeletable();
        }
    }

    private void setStatus(String message, int color) {
        this.statusMessage = message != null ? message : "";
        this.statusColor = color;
    }

    private static ITextComponent enableLabel(boolean enabled) {
        return new TranslationTextComponent("screen.baciglyph.enable")
                .append(": ")
                .append(enabled ? "ON" : "OFF");
    }

    private static ITextComponent skipAsciiLabel(boolean skip) {
        return new TranslationTextComponent("screen.baciglyph.skip_ascii")
                .append(": ")
                .append(skip ? "ON" : "OFF");
    }

    private static final class FloatSlider extends AbstractSlider {
        private final String label;
        private final float min;
        private final float max;
        private final float step;
        private final FloatConsumer onChange;

        FloatSlider(int x, int y, int width, int height, String label,
                    float min, float max, float step, float initialValue, FloatConsumer onChange) {
            super(x, y, width, height, StringTextComponent.EMPTY, (initialValue - min) / (max - min));
            this.label = label;
            this.min = min;
            this.max = max;
            this.step = step;
            this.onChange = onChange;
            updateMessage();
        }

        private float currentValue() {
            float raw = min + (float) (this.value * (max - min));
            float snapped = Math.round(raw / step) * step;
            return Math.max(min, Math.min(max, snapped));
        }

        @Override
        protected void updateMessage() {
            setMessage(new StringTextComponent(String.format(Locale.ROOT, "%s: %.1f", label, currentValue())));
        }

        @Override
        protected void applyValue() {
            onChange.accept(currentValue());
        }
    }

    @FunctionalInterface
    private interface FloatConsumer {
        void accept(float value);
    }
}
