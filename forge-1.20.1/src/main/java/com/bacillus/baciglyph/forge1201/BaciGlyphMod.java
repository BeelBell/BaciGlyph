package com.bacillus.baciglyph.forge1201;

import com.bacillus.baciglyph.core.BaciGlyphCore;
import com.bacillus.baciglyph.forge1201.gui.FontSettingsScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;
import org.lwjgl.glfw.GLFW;

@Mod(BaciGlyphCore.MOD_ID)
public final class BaciGlyphMod {
    public static KeyMapping OPEN_SETTINGS_KEY;

    public BaciGlyphMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> initClient(modEventBus));
    }

    private static void initClient(IEventBus modEventBus) {
        BaciGlyphCore.init(FMLPaths.CONFIGDIR.get());

        modEventBus.addListener(BaciGlyphPackHandler::onAddPackFinders);
        modEventBus.addListener(BaciGlyphMod::onRegisterKeyMappings);

        ModLoadingContext.get().registerExtensionPoint(
                ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new FontSettingsScreen(parent))
        );

        MinecraftForge.EVENT_BUS.addListener(BaciGlyphMod::onClientTick);
    }

    private static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        OPEN_SETTINGS_KEY = new KeyMapping(
                "key.baciglyph.open_settings",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_F9,
                "key.categories.baciglyph"
        );
        event.register(OPEN_SETTINGS_KEY);
    }

    private static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || OPEN_SETTINGS_KEY == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        while (OPEN_SETTINGS_KEY.consumeClick()) {
            if (mc.screen == null) {
                mc.setScreen(new FontSettingsScreen(null));
            }
        }
    }
}
