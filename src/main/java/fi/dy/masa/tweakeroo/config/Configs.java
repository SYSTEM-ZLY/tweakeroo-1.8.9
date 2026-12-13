package fi.dy.masa.tweakeroo.config;

import fi.dy.masa.malilib.config.ConfigInteger;
import fi.dy.masa.malilib.config.ConfigManager;

/** Numeric options of the 1.8.9 Tweakeroo rewrite. */
public final class Configs
{
    public static final ConfigInteger GAMMA_VALUE = new ConfigInteger(
            "gammaValue", "亮度值", "通用", 100, 0, 1000, "Gamma 覆写值 (内部除以 10)");
    public static final ConfigInteger ZOOM_FOV = new ConfigInteger(
            "zoomFov", "缩放 FOV", "通用", 20, 5, 90, "按住缩放时的视野角度");
    public static final ConfigInteger HOTBAR_CYCLE_MAX = new ConfigInteger(
            "hotbarCycleMax", "轮转最大槽位", "物品", 9, 1, 9, "自动轮转覆盖 1..N 号槽位");
    public static final ConfigInteger HOTBAR_CYCLE_INTERVAL = new ConfigInteger(
            "hotbarCycleInterval", "轮转间隔(tick)", "物品", 4, 1, 100, "每隔多少 tick 切换一次");
    public static final ConfigInteger SNAP_AIM_YAW_STEP = new ConfigInteger(
            "snapAimYawStep", "水平吸附步长", "移动", 45, 1, 180, "Yaw 对齐角度");
    public static final ConfigInteger SNAP_AIM_PITCH_STEP = new ConfigInteger(
            "snapAimPitchStep", "垂直吸附步长", "移动", 30, 1, 90, "Pitch 对齐角度");
    public static final ConfigInteger FLY_SPEED = new ConfigInteger(
            "flySpeed", "飞行速度", "移动", 2, 1, 10, "飞行速度 = 设定值 x 0.05");
    public static final ConfigInteger FREE_CAMERA_SPEED = new ConfigInteger(
            "freeCameraSpeed", "自由相机速度", "视角", 10, 1, 50, "方向键移动镜头的速度");
    public static final ConfigInteger PLACEMENT_LIMIT = new ConfigInteger(
            "placementLimit", "单次放置上限", "放置", 1, 1, 64, "一次按住右键最多放几个方块");
    public static final ConfigInteger DURABILITY_THRESHOLD = new ConfigInteger(
            "durabilityThreshold", "耐久替换阈值", "物品", 10, 1, 200, "剩余耐久低于此值时替换");
    public static final ConfigInteger BRIDGE_INTERVAL = new ConfigInteger(
            "bridgeInterval", "搭桥间隔(tick)", "放置", 4, 1, 20, "每多少 tick 铺一块；越大越慢越安全，太短容易被反作弊判定");
    public static final ConfigInteger DURABILITY_WARN_THRESHOLD = new ConfigInteger(
            "durabilityWarnThreshold", "耐久警告阈值", "提示", 20, 1, 500, "手持装备剩余耐久低于此值时提醒");
    public static final ConfigInteger ACCURATE_PLACEMENT_THRESHOLD = new ConfigInteger(
            "accuratePlacementThreshold", "精准放置边缘阈值(%)", "放置", 0, 0, 45, "命中点需偏离面中心超过此百分比才换面；0=只要偏离中心就换");
    public static final ConfigInteger AFTER_CLICKER_INTERVAL = new ConfigInteger(
            "afterClickerInterval", "连点间隔(tick)", "操作", 2, 1, 20, "After Clicker 每隔多少 tick 触发一次点击");
    public static final ConfigInteger FAST_RIGHT_CLICK_INTERVAL = new ConfigInteger(
            "fastRightClickInterval", "快速右键间隔(tick)", "操作", 4, 1, 20, "快速右键每隔多少 tick 才冷却一次；1=每 tick 放置(最快)，4=原版速度，越大越慢");
    public static final ConfigInteger FLEXIBLE_PLACEMENT_EDGE = new ConfigInteger(
            "flexiblePlacementEdge", "灵活放置边缘(%)", "放置", 15, 1, 45, "命中点距方块边缘小于此百分比时，放置偏移到相邻格");
    public static final ConfigInteger BREAKING_GRID_SIZE = new ConfigInteger(
            "breakingGridSize", "破坏网格大小", "操作", 2, 2, 8, "只有 X 和 Z 都能被此值整除的方块才允许破坏");

    private static boolean initialized = false;
    private Configs() {}

    public static void init()
    {
        if (initialized) return;
        initialized = true;
        ConfigManager.register(GAMMA_VALUE);
        ConfigManager.register(ZOOM_FOV);
        ConfigManager.register(HOTBAR_CYCLE_MAX);
        ConfigManager.register(HOTBAR_CYCLE_INTERVAL);
        ConfigManager.register(SNAP_AIM_YAW_STEP);
        ConfigManager.register(SNAP_AIM_PITCH_STEP);
        ConfigManager.register(FLY_SPEED);
        ConfigManager.register(FREE_CAMERA_SPEED);
        ConfigManager.register(PLACEMENT_LIMIT);
        ConfigManager.register(DURABILITY_THRESHOLD);
        ConfigManager.register(BRIDGE_INTERVAL);
        ConfigManager.register(DURABILITY_WARN_THRESHOLD);
        ConfigManager.register(ACCURATE_PLACEMENT_THRESHOLD);
        ConfigManager.register(AFTER_CLICKER_INTERVAL);
        ConfigManager.register(FAST_RIGHT_CLICK_INTERVAL);
        ConfigManager.register(FLEXIBLE_PLACEMENT_EDGE);
        ConfigManager.register(BREAKING_GRID_SIZE);
    }
}
