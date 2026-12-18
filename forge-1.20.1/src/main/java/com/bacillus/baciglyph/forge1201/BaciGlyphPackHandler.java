package com.bacillus.baciglyph.forge1201;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.event.AddPackFindersEvent;

public final class BaciGlyphPackHandler {
    public static final String DYNAMIC_PACK_ID = "baciglyph_dynamic_fonts";

    private BaciGlyphPackHandler() {
    }

    public static void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) {
            return;
        }
        Pack pack = Pack.readMetaAndCreate(
                DYNAMIC_PACK_ID,
                Component.literal("Bacillus: BaciGlyph Dynamic Fonts"),
                true,
                BaciGlyphPackResources::new,
                PackType.CLIENT_RESOURCES,
                Pack.Position.TOP,
                PackSource.BUILT_IN
        );
        if (pack != null) {
            event.addRepositorySource(consumer -> consumer.accept(pack));
        }
    }
}
