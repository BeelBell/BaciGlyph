package com.bacillus.baciglyph.forge1165;

import com.bacillus.baciglyph.core.BaciGlyphCore;
import com.bacillus.baciglyph.forge1165.gui.FontSettingsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.util.InputMappings;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;
import org.lwjgl.glfw.GLFW;

@Mod(BaciGlyphCore.MOD_ID)
public final class BaciGlyphMod {
    public static KeyBinding OPEN_SETTINGS_KEY;

    public BaciGlyphMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> initClient(modEventBus));
    }

    private static void initClient(IEventBus modEventBus) {
        BaciGlyphCore.init(FMLPaths.CONFIGDIR.get());

        // Register dynamic virtual font pack before initial resource reload
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.getResourcePackRepository() != null) {
            mc.getResourcePackRepository().addPackFinder(new BaciGlyphPackFinder());
        }

        modEventBus.addListener(BaciGlyphMod::onClientSetup);

        ModLoadingContext.get().registerExtensionPoint(
                ExtensionPoint.CONFIGGUIFACTORY,
                () -> (client, parent) -> new FontSettingsScreen(parent)
        );

        MinecraftForge.EVENT_BUS.addListener(BaciGlyphMod::onClientTick);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            OPEN_SETTINGS_KEY = new KeyBinding(
                    "key.baciglyph.open_settings",
                    InputMappings.Type.KEYSYM,
                    GLFW.GLFW_KEY_F9,
                    "key.categories.baciglyph"
            );
            ClientRegistry.registerKeyBinding(OPEN_SETTINGS_KEY);
        });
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
