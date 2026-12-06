package fi.dy.masa.tweakeroo.config;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.settings.KeyBinding;
import fi.dy.masa.malilib.config.ConfigBoolean;
import fi.dy.masa.malilib.config.ConfigManager;
import fi.dy.masa.malilib.hotkeys.KeybindManager;

/**
 * Feature toggles of the 1.8.9 Tweakeroo rewrite.
 *
 * Each toggle owns a ConfigBoolean (persisted) and a vanilla KeyBinding
 * (rebindable from the config GUI) - the same two concepts MaLiLib provided
 * on 1.12.2, here implemented with Forge-only APIs.
 */
public enum FeatureToggle
{
    TWEAK_GAMMA_OVERRIDE   ("tweakGammaOverride",       "亮度覆盖 Gamma",      "通用", false, "强制提高游戏亮度，矿洞/夜晚全亮"),
    TWEAK_ZOOM             ("tweakZoom",                "缩放 Zoom",           "通用", false, "按住缩放热键时降低 FOV"),
    TWEAK_FAST_RIGHT_CLICK ("tweakFastRightClick",      "快速右键/快速放置",   "操作", false, "去掉右键冷却，可连续放置方块"),
    TWEAK_FAST_LEFT_CLICK  ("tweakFastLeftClick",       "快速左键",            "操作", false, "去掉左键冷却"),
    TWEAK_HAND_RESTOCK     ("tweakHandRestock",         "自动补充手持物品",    "物品", false, "手持物用完时自动从背包补同类"),
    TWEAK_HOTBAR_SLOT_CYCLE("tweakHotbarSlotCycle",     "自动轮换热键栏",      "物品", false, "按设定间隔自动切换手持槽位"),
    TWEAK_HOTBAR_SWAP      ("tweakHotbarSwap",          "热键栏整行交换",      "物品", false, "按热键把热键栏与背包上三行互换"),
    TWEAK_FAKE_SNEAKING    ("tweakFakeSneaking",        "边缘防掉(伪潜行)",    "移动", false, "脚下是空气时自动保持潜行，防止走下边缘"),
    TWEAK_SNAP_AIM         ("tweakSnapAim",             "视角吸附 Snap Aim",   "移动", false, "按热键把视角对齐到设定的角度步长"),
    TWEAK_FLY_SPEED        ("tweakFlySpeed",            "飞行速度预设",        "移动", false, "覆盖创造模式飞行速度"),
    TWEAK_FREE_CAMERA      ("tweakFreeCamera",          "灵魂出窍 Free Cam",   "视角", false, "分离相机，用方向键移动镜头"),
    TWEAK_SHOW_COORDS      ("tweakShowCoords",          "HUD 显示坐标",        "视角", false, "屏幕左上角显示坐标/朝向/FPS"),
    TWEAK_POTION_WARNING   ("tweakPotionWarning",       "药水到期提醒",        "提示", false, "药效剩余 10 秒时聊天栏提醒"),
    TWEAK_DURABILITY_SWAP  ("tweakDurabilitySwap",      "低耐久自动替换",      "物品", false, "手持工具快坏时换成背包里同类的新工具"),
    TWEAK_PLACEMENT_LIMIT  ("tweakPlacementLimit",      "放置数量限制",        "放置", false, "一次按住右键最多放置设定数量的方块"),
    TWEAK_PLACEMENT_RESTRICTION("tweakPlacementRestriction", "同层放置限制",  "放置", false, "只允许在与第一次点击相同的高度放置");

    private final ConfigBoolean config;
    private final KeyBinding keybind;
    private static final Map<String, FeatureToggle> BY_NAME = new HashMap<String, FeatureToggle>();

    FeatureToggle(String id, String displayName, String category, boolean defaultValue, String comment)
    {
        this.config = new ConfigBoolean(id, displayName, category, defaultValue, comment);
        this.keybind = KeybindManager.create(id, displayName, 0, "Tweakeroo 1.8.9 Toggles");
        ConfigManager.register(this.config);
    }

    static
    {
        for (FeatureToggle t : values()) BY_NAME.put(t.config.getName(), t);
    }

    public String getName() { return this.config.getName(); }
    public String getDisplayName() { return this.config.getDisplayName(); }
    public ConfigBoolean getConfig() { return this.config; }
    public KeyBinding getKeybind() { return this.keybind; }
    public boolean isEnabled() { return this.config.getBooleanValue(); }

    public void setEnabled(boolean value)
    {
        this.config.setBooleanValue(value);
        ConfigManager.save();
    }

    public static FeatureToggle byConfig(ConfigBoolean config)
    {
        return config == null ? null : BY_NAME.get(config.getName());
    }

    public static KeyBinding getHotkey(ConfigBoolean config)
    {
        FeatureToggle t = byConfig(config);
        return t == null ? null : t.keybind;
    }
}
