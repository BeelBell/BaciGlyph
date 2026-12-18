package com.bacillus.baciglyph.forge1201;

import com.bacillus.baciglyph.core.BaciGlyphCore;
import com.bacillus.baciglyph.core.font.FontJsonGenerator;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.resources.IoSupplier;

import javax.annotation.Nullable;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public final class BaciGlyphPackResources implements PackResources {
    private static final ResourceLocation DEFAULT_FONT_JSON =
            new ResourceLocation("minecraft", "font/default.json");
    private static final ResourceLocation ACTIVE_FONT_TTF =
            new ResourceLocation(BaciGlyphCore.MOD_ID, FontJsonGenerator.VIRTUAL_FONT_RESOURCE_PATH);
    private static final Set<String> NAMESPACES = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList("minecraft", BaciGlyphCore.MOD_ID)));

    private final String packId;
    private final byte[] packMcmetaBytes;

    public BaciGlyphPackResources(String packId) {
        this.packId = packId;
        this.packMcmetaBytes = FontJsonGenerator
                .generateVirtualPackMcmeta(15, "Bacillus: BaciGlyph Dynamic Fonts")
                .getBytes(StandardCharsets.UTF_8);
    }

    @Nullable
    @Override
    public IoSupplier<InputStream> getRootResource(String... elements) {
        if (elements.length == 1 && "pack.mcmeta".equals(elements[0])) {
            return () -> new ByteArrayInputStream(packMcmetaBytes);
        }
        return null;
    }

    @Nullable
    @Override
    public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
        if (type != PackType.CLIENT_RESOURCES || !BaciGlyphCore.isInitialized()) {
            return null;
        }
        if (DEFAULT_FONT_JSON.equals(location)) {
            byte[] jsonBytes = BaciGlyphCore.get().generateDefaultFontJson().getBytes(StandardCharsets.UTF_8);
            return () -> new ByteArrayInputStream(jsonBytes);
        }
        if (ACTIVE_FONT_TTF.equals(location) && BaciGlyphCore.get().getActiveFont() != null) {
            return () -> BaciGlyphCore.get().openActiveFontStream();
        }
        return null;
    }

    @Override
    public void listResources(PackType type, String namespace, String path, ResourceOutput resourceOutput) {
        if (type != PackType.CLIENT_RESOURCES || !BaciGlyphCore.isInitialized()) {
            return;
        }
        if ("minecraft".equals(namespace) && "font".equals(path)) {
            IoSupplier<InputStream> supplier = getResource(type, DEFAULT_FONT_JSON);
            if (supplier != null) {
                resourceOutput.accept(DEFAULT_FONT_JSON, supplier);
            }
        } else if (BaciGlyphCore.MOD_ID.equals(namespace) && "font".equals(path)) {
            IoSupplier<InputStream> supplier = getResource(type, ACTIVE_FONT_TTF);
            if (supplier != null) {
                resourceOutput.accept(ACTIVE_FONT_TTF, supplier);
            }
        }
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        return type == PackType.CLIENT_RESOURCES ? NAMESPACES : Collections.emptySet();
    }

    @Nullable
    @Override
    public <T> T getMetadataSection(MetadataSectionSerializer<T> deserializer) throws IOException {
        try (InputStream stream = new ByteArrayInputStream(packMcmetaBytes)) {
            return AbstractPackResources.getMetadataFromStream(deserializer, stream);
        }
    }

    @Override
    public String packId() {
        return packId;
    }

    @Override
    public boolean isHidden() {
        return true;
    }

    @Override
    public void close() {
    }
}
