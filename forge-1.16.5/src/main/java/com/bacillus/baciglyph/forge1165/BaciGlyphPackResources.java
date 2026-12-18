package com.bacillus.baciglyph.forge1165;

import com.bacillus.baciglyph.core.BaciGlyphCore;
import com.bacillus.baciglyph.core.font.FontJsonGenerator;
import net.minecraft.resources.IResourcePack;
import net.minecraft.resources.ResourcePack;
import net.minecraft.resources.ResourcePackType;
import net.minecraft.resources.data.IMetadataSectionSerializer;
import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;
import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

public final class BaciGlyphPackResources implements IResourcePack {
    private static final ResourceLocation DEFAULT_FONT_JSON =
            new ResourceLocation("minecraft", "font/default.json");
    private static final ResourceLocation ACTIVE_FONT_TTF =
            new ResourceLocation(BaciGlyphCore.MOD_ID, FontJsonGenerator.VIRTUAL_FONT_RESOURCE_PATH);
    private static final Set<String> NAMESPACES = Collections.unmodifiableSet(
            new HashSet<String>(Arrays.asList("minecraft", BaciGlyphCore.MOD_ID)));

    private final String packName;
    private final byte[] packMcmetaBytes;

    public BaciGlyphPackResources(String packName) {
        this.packName = packName;
        this.packMcmetaBytes = FontJsonGenerator
                .generateVirtualPackMcmeta(6, "Bacillus: BaciGlyph Dynamic Fonts")
                .getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public InputStream getRootResource(String fileName) throws IOException {
        if ("pack.mcmeta".equals(fileName)) {
            return new ByteArrayInputStream(packMcmetaBytes);
        }
        throw new FileNotFoundException(fileName);
    }

    @Override
    public InputStream getResource(ResourcePackType type, ResourceLocation location) throws IOException {
        if (type != ResourcePackType.CLIENT_RESOURCES || !BaciGlyphCore.isInitialized()) {
            throw new FileNotFoundException(location.toString());
        }
        if (DEFAULT_FONT_JSON.equals(location)) {
            byte[] jsonBytes = BaciGlyphCore.get().generateDefaultFontJson().getBytes(StandardCharsets.UTF_8);
            return new ByteArrayInputStream(jsonBytes);
        }
        if (ACTIVE_FONT_TTF.equals(location) && BaciGlyphCore.get().getActiveFont() != null) {
            return BaciGlyphCore.get().openActiveFontStream();
        }
        throw new FileNotFoundException(location.toString());
    }

    @Override
    public Collection<ResourceLocation> getResources(
            ResourcePackType type,
            String namespace,
            String path,
            int maxDepth,
            Predicate<String> filter) {
        if (type != ResourcePackType.CLIENT_RESOURCES || !BaciGlyphCore.isInitialized()) {
            return Collections.emptyList();
        }
        if ("minecraft".equals(namespace) && "font".equals(path) && filter.test("default.json")) {
            return Collections.singletonList(DEFAULT_FONT_JSON);
        }
        if (BaciGlyphCore.MOD_ID.equals(namespace)
                && "font".equals(path)
                && filter.test("active_font.ttf")
                && BaciGlyphCore.get().getActiveFont() != null) {
            return Collections.singletonList(ACTIVE_FONT_TTF);
        }
        return Collections.emptyList();
    }

    @Override
    public boolean hasResource(ResourcePackType type, ResourceLocation location) {
        if (type != ResourcePackType.CLIENT_RESOURCES || !BaciGlyphCore.isInitialized()) {
            return false;
        }
        if (DEFAULT_FONT_JSON.equals(location)) {
            return true;
        }
        return ACTIVE_FONT_TTF.equals(location) && BaciGlyphCore.get().getActiveFont() != null;
    }

    @Override
    public Set<String> getNamespaces(ResourcePackType type) {
        return type == ResourcePackType.CLIENT_RESOURCES ? NAMESPACES : Collections.emptySet();
    }

    @Nullable
    @Override
    public <T> T getMetadataSection(IMetadataSectionSerializer<T> deserializer) throws IOException {
        try (InputStream stream = new ByteArrayInputStream(packMcmetaBytes)) {
            return ResourcePack.getMetadataFromStream(deserializer, stream);
        }
    }

    @Override
    public String getName() {
        return packName;
    }

    @Override
    public boolean isHidden() {
        return true;
    }

    @Override
    public void close() {
    }
}
