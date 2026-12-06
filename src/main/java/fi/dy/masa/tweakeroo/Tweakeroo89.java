package fi.dy.masa.tweakeroo;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import fi.dy.masa.malilib.config.ConfigManager;
import fi.dy.masa.tweakeroo.config.Configs;
import fi.dy.masa.tweakeroo.config.FeatureToggle;
import fi.dy.masa.tweakeroo.config.Hotkeys;
import fi.dy.masa.tweakeroo.tweaks.TweakHandler;

/**
 * Tweakeroo, rewritten from scratch for Minecraft Forge 1.8.9.
 *
 * This is NOT a bytecode backport of the 1.12.2 jars: those use 56 Mixins
 * against 1.12.2 internals that do not exist in 1.8.9. This rewrite keeps
 * the feature set that can be expressed with public Forge 1.8.9 APIs and
 * uses a lightweight, from-scratch MaLiLib replacement for configs/hotkeys.
 */
@Mod(modid = Tweakeroo89.MOD_ID, name = "Tweakeroo 1.8.9 Rewrite",
     version = Tweakeroo89.VERSION, dependencies = "required-after:malilib189")
public class Tweakeroo89
{
    public static final String MOD_ID = "tweakeroo189";
    public static final String VERSION = "2.0.0";

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event)
    {
        // Order matters: register configs, create keybindings, then load values.
        Configs.init();
        FeatureToggle.values();
        Hotkeys.init();
        ConfigManager.load();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event)
    {
        TweakHandler handler = new TweakHandler();
        MinecraftForge.EVENT_BUS.register(handler);
        FMLCommonHandler.instance().bus().register(handler);
    }
}
