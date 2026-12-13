package fi.dy.masa.tweakeroo.config;

import net.minecraft.client.settings.KeyBinding;
import org.lwjgl.input.Keyboard;
import fi.dy.masa.malilib.hotkeys.KeybindManager;

/** Global hotkeys of the 1.8.9 Tweakeroo rewrite. */
public final class Hotkeys
{
    public static final KeyBinding OPEN_CONFIG_GUI = KeybindManager.create(
            "openConfigGui", "打开配置界面 (右Shift / X+C / F7)", Keyboard.KEY_RSHIFT, "Tweakeroo 1.8.9");
    public static final KeyBinding ZOOM = KeybindManager.create(
            "zoom", "按住缩放", Keyboard.KEY_Z, "Tweakeroo 1.8.9");
    public static final KeyBinding SNAP_AIM = KeybindManager.create(
            "snapAim", "视角吸附", 0, "Tweakeroo 1.8.9");
    public static final KeyBinding HOTBAR_SWAP = KeybindManager.create(
            "hotbarSwap", "热键栏整行交换", 0, "Tweakeroo 1.8.9");
    public static final KeyBinding FREE_CAMERA_TOGGLE = KeybindManager.create(
            "freeCameraToggle", "切换灵魂出窍", 0, "Tweakeroo 1.8.9");
    public static final KeyBinding BRIDGE_ASSIST = KeybindManager.create(
            "bridgeAssist", "按住搭桥辅助", 0, "Tweakeroo 1.8.9");
    public static final KeyBinding ACCURATE_PLACEMENT = KeybindManager.create(
            "accuratePlacement", "按住精准放置", 0, "Tweakeroo 1.8.9");
    public static final KeyBinding FLEXIBLE_PLACEMENT = KeybindManager.create(
            "flexiblePlacement", "按住灵活放置", 0, "Tweakeroo 1.8.9");

    private Hotkeys() {}
    public static void init() { /* triggers static initialization */ }
}
