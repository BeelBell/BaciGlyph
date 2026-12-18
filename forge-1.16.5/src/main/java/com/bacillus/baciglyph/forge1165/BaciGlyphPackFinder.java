package com.bacillus.baciglyph.forge1165;

import net.minecraft.resources.IPackFinder;
import net.minecraft.resources.IPackNameDecorator;
import net.minecraft.resources.ResourcePackInfo;

import java.util.function.Consumer;

public final class BaciGlyphPackFinder implements IPackFinder {
    public static final String DYNAMIC_PACK_ID = "baciglyph_dynamic_fonts";

    @Override
    public void loadPacks(Consumer<ResourcePackInfo> packConsumer, ResourcePackInfo.IFactory packConstructor) {
        ResourcePackInfo pack = ResourcePackInfo.create(
                DYNAMIC_PACK_ID,
                true,
                () -> new BaciGlyphPackResources(DYNAMIC_PACK_ID),
                packConstructor,
                ResourcePackInfo.Priority.TOP,
                IPackNameDecorator.BUILT_IN
        );
        if (pack != null) {
            packConsumer.accept(pack);
        }
    }
}
