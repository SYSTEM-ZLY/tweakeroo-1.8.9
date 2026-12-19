package com.example.examplemod;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Central config for the 1.21.11 Tweakeroo rewrite.
 * Values are persisted by ForgeConfigSpec; the in-game GUI toggles these at runtime.
 */
public final class TweakConfig
{
    public static final class Toggle
    {
        public final String id;
        public final String name;
        public final String category;
        public final ForgeConfigSpec.BooleanValue spec;
        public boolean value;

        Toggle(String id, String name, String category, boolean def, ForgeConfigSpec.Builder b)
        {
            this.id = id;
            this.name = name;
            this.category = category;
            this.spec = b.comment(name).define(id, def);
        }

        public boolean get() { return value; }
        public void set(boolean v) { this.value = v; this.spec.set(v); }
    }

    public static final class Number
    {
        public final String id;
        public final String name;
        public final String category;
        public final ForgeConfigSpec.IntValue spec;
        public final int min;
        public final int max;
        public int value;

        Number(String id, String name, String category, int def, int min, int max, ForgeConfigSpec.Builder b)
        {
            this.id = id;
            this.name = name;
            this.category = category;
            this.min = min;
            this.max = max;
            this.spec = b.comment(name).defineInRange(id, def, min, max);
        }

        public int get() { return value; }
        public void set(int v) { this.value = Math.max(min, Math.min(max, v)); this.spec.set(this.value); }
    }

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec SPEC;

    public static final Map<String, Toggle> TOGGLES = new LinkedHashMap<>();
    public static final Map<String, Number> NUMBERS = new LinkedHashMap<>();

    static
    {
        // --- toggles (mirror the 1.8.9 feature set) ---
        t("gammaOverride", "亮度覆盖 Gamma", "通用", false);
        t("zoom", "缩放 Zoom", "通用", false);
        t("hudExtra", "HUD 扩展信息", "视角", false);
        t("showCoords", "HUD 显示坐标", "视角", false);
        t("fastRightClick", "快速右键/快速放置", "操作", false);
        t("fastLeftClick", "快速左键", "操作", false);
        t("afterClicker", "After Clicker 连点", "操作", false);
        t("handRestock", "自动补充手持物品", "物品", false);
        t("hotbarSlotCycle", "自动轮换热键栏", "物品", false);
        t("hotbarSwap", "热键栏整行交换", "物品", false);
        t("durabilitySwap", "低耐久自动替换", "物品", false);
        t("fakeSneaking", "边缘防掉(伪潜行)", "移动", false);
        t("autoSprint", "自动冲刺", "移动", false);
        t("flySpeed", "飞行速度", "移动", false);
        t("snapAim", "视角吸附", "移动", false);
        t("freeCamera", "灵魂出窍", "视角", false);
        t("placementLimit", "放置数量限制", "放置", false);
        t("placementRestriction", "同层放置限制", "放置", false);
        t("bridgeAssist", "搭桥辅助", "放置", false);
        t("reverseBridging", "反向搭桥", "放置", false);
        t("accuratePlacement", "精准放置", "放置", false);
        t("flexiblePlacement", "灵活放置", "放置", false);
        t("breakingGrid", "破坏网格", "操作", false);
        t("disableParticles", "关闭所有粒子", "渲染", false);
        t("disableBlockBreakingParticles", "关闭破坏粒子", "渲染", false);
        t("disableEntityRender", "关闭实体渲染", "渲染", false);
        t("disableFallingBlockRender", "关闭掉落方块渲染", "渲染", false);
        t("disablePortalGuiClose", "传送门不关 GUI", "渲染", false);
        t("durabilityWarning", "耐久警告", "提示", false);
        t("potionWarning", "药水到期提醒", "提示", false);
        t("chatTimestamp", "聊天时间戳", "提示", false);

        // --- numbers ---
        n("gammaValue", "亮度值", "通用", 30, 0, 100);
        n("zoomFov", "缩放 FOV", "通用", 22, 1, 90);
        n("hotbarCycleMax", "轮转最大槽位", "物品", 9, 1, 9);
        n("hotbarCycleInterval", "轮转间隔(tick)", "物品", 4, 1, 100);
        n("snapAimYawStep", "水平吸附步长", "移动", 45, 1, 180);
        n("snapAimPitchStep", "垂直吸附步长", "移动", 30, 1, 90);
        n("flySpeed", "飞行速度", "移动", 2, 1, 20);
        n("freeCameraSpeed", "自由相机速度", "视角", 10, 1, 100);
        n("placementLimit", "单次放置上限", "放置", 1, 1, 64);
        n("durabilityThreshold", "耐久替换阈值", "物品", 10, 1, 200);
        n("durabilityWarnThreshold", "耐久警告阈值", "提示", 20, 1, 500);
        n("bridgeInterval", "搭桥间隔(tick)", "放置", 4, 1, 20);
        n("accuratePlacementThreshold", "精准放置边缘阈值(%)", "放置", 0, 0, 45);
        n("afterClickerInterval", "连点间隔(tick)", "操作", 2, 1, 20);
        n("fastRightClickInterval", "快速右键间隔(tick)", "操作", 4, 1, 20);
        n("flexiblePlacementEdge", "灵活放置边缘(%)", "放置", 15, 1, 45);
        n("breakingGridSize", "破坏网格大小", "操作", 2, 2, 16);

        SPEC = BUILDER.build();
    }

    private static void t(String id, String name, String cat, boolean def)
    {
        TOGGLES.put(id, new Toggle(id, name, cat, def, BUILDER));
    }

    private static void n(String id, String name, String cat, int def, int min, int max)
    {
        NUMBERS.put(id, new Number(id, name, cat, def, min, max, BUILDER));
    }

    /** Load live values from the built specs after config is loaded. */
    public static void syncFromSpec()
    {
        for (Toggle t : TOGGLES.values()) t.value = t.spec.get();
        for (Number n : NUMBERS.values()) n.value = n.spec.get();
    }

    public static Toggle toggle(String id) { return TOGGLES.get(id); }
    public static Number number(String id) { return NUMBERS.get(id); }
    public static boolean on(String id) { Toggle t = toggle(id); return t != null && t.value; }
    public static int num(String id) { Number n = number(id); return n != null ? n.value : 0; }
}
