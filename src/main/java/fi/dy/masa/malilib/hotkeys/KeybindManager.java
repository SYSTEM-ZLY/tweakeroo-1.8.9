package fi.dy.masa.malilib.hotkeys;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.client.registry.ClientRegistry;

/**
 * Lightweight stand-in for MaLiLib's hotkey registry.
 * Every keybind is a vanilla KeyBinding, so it shows up correctly in the
 * Minecraft controls screen and needs no Mixin/ASM.
 */
public final class KeybindManager
{
    public static final class KeybindEntry
    {
        public final String id;
        public final String displayName;
        public final KeyBinding binding;

        KeybindEntry(String id, String displayName, KeyBinding binding)
        {
            this.id = id;
            this.displayName = displayName;
            this.binding = binding;
        }
    }

    private static final List<KeybindEntry> ENTRIES = new ArrayList<KeybindEntry>();
    private KeybindManager() {}

    public static KeyBinding create(String id, String displayName, int defaultKeyCode, String category)
    {
        int keyCode = defaultKeyCode;
        String saved = fi.dy.masa.malilib.config.ConfigManager.getHotkey(id);
        if (saved != null)
        {
            try { keyCode = Integer.parseInt(saved); }
            catch (NumberFormatException ignored) {}
        }
        KeyBinding binding = new KeyBinding(displayName, keyCode, category);
        ENTRIES.add(new KeybindEntry(id, displayName, binding));
        ClientRegistry.registerKeyBinding(binding);
        return binding;
    }

    public static List<KeybindEntry> getEntries() { return ENTRIES; }
}
