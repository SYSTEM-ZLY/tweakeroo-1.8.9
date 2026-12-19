package com.example.examplemod;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

import java.util.LinkedHashMap;
import java.util.Map;

@Mod(Tweakeroo1211.MODID)
public final class Tweakeroo1211
{
    public static final String MODID = "tweakeroo1211";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final Category CATEGORY = new Category(
        net.minecraft.resources.Identifier.fromNamespaceAndPath(MODID, "tweaks"));

    public static final Map<String, KeyMapping> KEYS = new LinkedHashMap<>();

    public Tweakeroo1211(FMLJavaModLoadingContext ctx)
    {
        var bus = ctx.getModBusGroup();
        RegisterKeyMappingsEvent.getBus(bus).addListener(this::registerKeys);
        ModConfigEvent.Loading.getBus(bus).addListener(e -> TweakConfig.syncFromSpec());
        ModConfigEvent.Reloading.getBus(bus).addListener(e -> TweakConfig.syncFromSpec());
        ctx.registerConfig(ModConfig.Type.CLIENT, TweakConfig.SPEC, "tweakeroo1211.toml");

        // client tick
        TickEvent.ClientTickEvent.Post.BUS.addListener(this::onClientTick);
        net.minecraftforge.client.event.MovementInputUpdateEvent.BUS.addListener(MovementTweaks::onMovementInput);
        net.minecraftforge.client.event.ClientChatReceivedEvent.BUS.addListener(ChatTweaks::onChat);
        net.minecraftforge.client.event.ComputeFovModifierEvent.BUS.addListener(RenderTweaks::onFov);
        net.minecraftforge.client.event.AddGuiOverlayLayersEvent.BUS.addListener(HudOverlay::register);
    }

    private void registerKeys(RegisterKeyMappingsEvent event)
    {
        key(event, "openConfig", "打开配置面板", -1);
        key(event, "zoom", "按住缩放", -1);
        key(event, "snapAim", "视角吸附", -1);
        key(event, "freeCamera", "切换灵魂出窍", -1);
        key(event, "bridgeAssist", "按住搭桥辅助", -1);
        key(event, "accuratePlacement", "按住精准放置", -1);
        key(event, "flexiblePlacement", "按住灵活放置", -1);
        key(event, "hotbarSwap", "热键栏整行交换", -1);
    }

    private void key(RegisterKeyMappingsEvent event, String id, String label, int code)
    {
        KeyMapping km = new KeyMapping("key." + MODID + "." + id, code, CATEGORY);
        KEYS.put(id, km);
        event.register(km);
    }

    public static boolean keyDown(String id)
    {
        KeyMapping km = KEYS.get(id);
        return km != null && km.isDown();
    }

    private void onClientTick(TickEvent.ClientTickEvent.Post event)
    {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        Tweaks.onClientTick(mc);
        Tweaks.snapAim(mc);
        BridgeTweak.onTick(mc);
        InventoryTweaks.onTick(mc);
        HintTweaks.onTick(mc);
    }
}
