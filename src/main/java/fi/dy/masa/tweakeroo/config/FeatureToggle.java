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
    TWEAK_ZOOM             ("tweakZoom",                "缩放 Zoom",           "通用", false, "开启后按住缩放热键(默认 Z)降低 FOV"),
    TWEAK_FAST_RIGHT_CLICK ("tweakFastRightClick",      "快速右键/快速放置",   "操作", false, "去掉右键冷却，可连续放置方块"),
    TWEAK_FAST_LEFT_CLICK  ("tweakFastLeftClick",       "快速左键",            "操作", false, "去掉左键冷却"),
    TWEAK_HAND_RESTOCK     ("tweakHandRestock",         "自动补充手持物品",    "物品", false, "手持格空了补背包物品，快用完时换同类堆"),
    TWEAK_HOTBAR_SLOT_CYCLE("tweakHotbarSlotCycle",     "自动轮换热键栏",      "物品", false, "按设定间隔自动切换手持槽位"),
    TWEAK_HOTBAR_SWAP      ("tweakHotbarSwap",          "热键栏整行交换",      "物品", false, "开启后按控制设置里绑定的热键，把热键栏与背包底行互换"),
    TWEAK_FAKE_SNEAKING    ("tweakFakeSneaking",        "边缘防掉(伪潜行)",    "移动", false, "预测前方落脚点，快踏空时停住；主动潜行/搭桥时不介入"),
    TWEAK_SNAP_AIM         ("tweakSnapAim",             "视角吸附 Snap Aim",   "移动", false, "开启后按控制设置里绑定的热键，把视角对齐到设定的角度步长"),
    TWEAK_FLY_SPEED        ("tweakFlySpeed",            "飞行速度预设",        "移动", false, "覆盖创造模式飞行速度（多人服可能被服务器纠正）"),
    TWEAK_FREE_CAMERA      ("tweakFreeCamera",          "灵魂出窍 Free Cam",   "视角", false, "分离相机，用方向键移动镜头"),
    TWEAK_SHOW_COORDS      ("tweakShowCoords",          "HUD 显示坐标",        "视角", false, "屏幕左上角显示坐标与朝向"),
    TWEAK_POTION_WARNING   ("tweakPotionWarning",       "药水到期提醒",        "提示", false, "药效剩余 10 秒时聊天栏提醒"),
    TWEAK_DURABILITY_SWAP  ("tweakDurabilitySwap",      "低耐久自动替换",      "物品", false, "手持工具快坏时换成背包里同类的新工具"),
    TWEAK_PLACEMENT_LIMIT  ("tweakPlacementLimit",      "放置数量限制",        "放置", false, "一次按住右键最多放置设定数量的方块"),
    TWEAK_PLACEMENT_RESTRICTION("tweakPlacementRestriction", "同层放置限制",  "放置", false, "只允许在与第一次点击相同的高度放置"),
    TWEAK_BRIDGE_ASSIST    ("tweakBridgeAssist",         "搭桥辅助",            "放置", false, "按住右键前进或专用热键，自动在前方脚下铺方块（类似基岩版；公共服可能被判作弊）"),
    TWEAK_REVERSE_BRIDGING ("tweakReverseBridging",      "反向搭桥",            "放置", false, "需同时开启搭桥辅助：视角朝前，方块往身后铺，按住右键后退(S)即可边退边搭；热键触发则仍按身后方向铺"),
    TWEAK_DURABILITY_WARNING("tweakDurabilityWarning",  "耐久警告",            "提示", false, "手持装备快坏时聊天栏提醒一次"),
    TWEAK_HUD_EXTRA        ("tweakHudExtra",             "HUD 扩展信息",        "视角", false, "显示 FPS、游戏时间、生物群系与手持耐久"),
    TWEAK_CHAT_TIMESTAMP   ("tweakChatTimestamp",        "聊天时间戳",          "提示", false, "聊天消息前加上 HH:MM 时间"),
    TWEAK_AUTO_SPRINT      ("tweakAutoSprint",           "自动冲刺",            "移动", false, "按住前进且未潜行 / 未用物品时自动冲刺"),
    TWEAK_ACCURATE_PLACEMENT("tweakAccuratePlacement",   "精准放置",            "放置", false, "按住精准放置热键，瞄准方块面边缘可决定放置朝向（活塞/观察者/楼梯等）"),
    TWEAK_DISABLE_PARTICLES ("tweakDisableParticles",    "关闭所有粒子",        "渲染", false, "每 tick 清空全部粒子（含烟雾/火花/药水等），提升 FPS"),
    TWEAK_DISABLE_ENTITY_RENDER("tweakDisableEntityRender", "关闭实体渲染",     "渲染", false, "隐藏生物与玩家的渲染（大幅提升 FPS；非生物实体不适用）"),
    TWEAK_DISABLE_BLOCK_BREAKING_PARTICLES("tweakDisableBlockBreakingParticles", "关闭破坏粒子", "渲染", false, "只隐藏挖方块时飞出的方块碎屑粒子，保留其他粒子"),
    TWEAK_DISABLE_FALLING_BLOCK_RENDER("tweakDisableFallingBlockRender", "关闭掉落方块渲染", "渲染", false, "隐藏正在下落的方块实体（砂砾/沙子等）"),
    TWEAK_DISABLE_PORTAL_GUI_CLOSE("tweakDisablePortalGuiClose", "传送门不关 GUI", "渲染", false, "穿过传送门维度切换时不自动关闭当前 GUI（例如背包）"),
    TWEAK_AFTER_CLICKER     ("tweakAfterClicker",          "After Clicker 连点", "操作", false, "按住左键/右键时连续触发破坏/放置（Mixin 实现，公共服慎用）"),
    TWEAK_FLEXIBLE_PLACEMENT("tweakFlexiblePlacement",     "灵活放置",           "放置", false, "对着方块接缝放置，突破原版必须瞄准完整面的限制（Mixin 实现）"),
    TWEAK_BREAKING_GRID     ("tweakBreakingGrid",          "破坏网格",           "操作", false, "只允许破坏网格交点上的方块（Mixin 实现，grid 大小可调）");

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
