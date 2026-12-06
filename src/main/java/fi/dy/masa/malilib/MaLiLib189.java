package fi.dy.masa.malilib;

import java.io.File;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import fi.dy.masa.malilib.config.ConfigManager;

/**
 * MaLiLib, rewritten from scratch for Minecraft Forge 1.8.9.
 *
 * The original 1.12.2 MaLiLib is a ~300-class library with its own Mixin
 * bootstrap, GUI framework and config serializer. This rewrite keeps only
 * the parts Tweakeroo actually needs: boolean/integer configs, hotkeys,
 * persistence and a config screen, all implemented with vanilla Forge APIs.
 */
@Mod(modid = MaLiLib189.MOD_ID, name = "MaLiLib 1.8.9 Rewrite", version = MaLiLib189.VERSION)
public class MaLiLib189
{
    public static final String MOD_ID = "malilib189";
    public static final String VERSION = "2.0.0";

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event)
    {
        ConfigManager.setFile(new File(event.getModConfigurationDirectory(), "tweakeroo189.cfg"));
    }
}
