package fi.dy.masa.tweakeroo.tweaks;

import java.lang.reflect.Field;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityFallingBlock;
import fi.dy.masa.tweakeroo.config.FeatureToggle;

/**
 * Rendering / particle tweaks for 1.8.9. These are the closest equivalents of
 * Tweakeroo 1.12.2's disableParticles / disableEntityRendering /
 * disableBlockBreakingParticles / disableFallingBlockEntityRendering /
 * disablePortalGuiClosing toggles, which upstream implemented with Mixins.
 *
 * Entity hiding swaps in a no-op Render in RenderManager's public
 * entityRenderMap (and, for players, the private skinMap via reflection).
 * Forge's RenderLivingEvent / RenderPlayerEvent are NOT cancelable in 1.8.9,
 * so event cancellation is not an option here.
 */
public final class RenderTweaks
{
    private static final Field FIELD_FX_LAYERS = findField(EffectRenderer.class, "fxLayers", "field_78876_b");
    private static final Field FIELD_SKIN_MAP  = findField(RenderManager.class, "skinMap", "field_178636_l");

    private enum HideMode { NONE, FALLING, ALL }
    private static HideMode currentMode = HideMode.NONE;

    private static Render<Entity> noopRenderer = null;
    // Players bypass entityRenderMap via skinMap, which casts to RenderPlayer,
    // so hiding them needs a no-op that IS a RenderPlayer.
    private static net.minecraft.client.renderer.entity.RenderPlayer noopPlayerRenderer = null;
    // Originals saved when the current mode was applied.
    private static final Map<Class<?>, Render<?>> savedEntities = new LinkedHashMap<Class<?>, Render<?>>();
    private static final Map<String, net.minecraft.client.renderer.entity.RenderPlayer> savedSkins =
            new LinkedHashMap<String, net.minecraft.client.renderer.entity.RenderPlayer>();

    private static int lastDimension = Integer.MIN_VALUE;
    private static boolean portalTeleportPending = false;

    private RenderTweaks() {}

    private static Field findField(Class<?> cls, String... names)
    {
        for (String name : names)
        {
            try
            {
                Field f = cls.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            }
            catch (Exception ignored) {}
        }
        return null;
    }

    /** Called each client tick (END). */
    public static void onClientTick(Minecraft mc)
    {
        if (mc.theWorld == null || mc.thePlayer == null)
        {
            setHideMode(mc, HideMode.NONE);
            portalTeleportPending = false;
            return;
        }
        applyDisableParticles(mc);
        applyDisableBreakingParticles(mc);

        HideMode wanted = HideMode.NONE;
        if (FeatureToggle.TWEAK_DISABLE_ENTITY_RENDER.isEnabled()) wanted = HideMode.ALL;
        else if (FeatureToggle.TWEAK_DISABLE_FALLING_BLOCK_RENDER.isEnabled()) wanted = HideMode.FALLING;
        setHideMode(mc, wanted);

        trackDimension(mc);
    }

    /** Disable all particles: clear every particle layer each tick. */
    private static void applyDisableParticles(Minecraft mc)
    {
        if (!FeatureToggle.TWEAK_DISABLE_PARTICLES.isEnabled()) return;
        EffectRenderer er = mc.effectRenderer;
        if (er != null) er.clearEffects(mc.theWorld);
    }

    /** Disable block-breaking particles: remove their EntityFX instances from the layers. */
    private static void applyDisableBreakingParticles(Minecraft mc)
    {
        if (!FeatureToggle.TWEAK_DISABLE_BLOCK_BREAKING_PARTICLES.isEnabled()) return;
        if (FeatureToggle.TWEAK_DISABLE_PARTICLES.isEnabled()) return; // already all gone
        if (FIELD_FX_LAYERS == null) return;
        EffectRenderer er = mc.effectRenderer;
        if (er == null) return;
        try
        {
            List<?>[][] layers = (List<?>[][]) FIELD_FX_LAYERS.get(er);
            for (List<?>[] group : layers)
            {
                if (group == null) continue;
                for (List<?> layer : group)
                {
                    if (layer == null) continue;
                    Iterator<?> it = layer.iterator();
                    while (it.hasNext())
                    {
                        Object fx = it.next();
                        if (fx instanceof net.minecraft.client.particle.EntityDiggingFX
                                || fx instanceof net.minecraft.client.particle.EntityBreakingFX)
                        {
                            it.remove();
                        }
                    }
                }
            }
        }
        catch (Exception ignored) {}
    }

    /** Transition between hide modes, always restoring before re-applying. */
    @SuppressWarnings("unchecked")
    private static void setHideMode(Minecraft mc, HideMode wanted)
    {
        if (wanted == currentMode) return;
        RenderManager rm = mc.getRenderManager();
        // Restore whatever is currently swapped first.
        if (currentMode != HideMode.NONE && rm != null && rm.entityRenderMap != null)
        {
            for (Map.Entry<Class<?>, Render<?>> e : savedEntities.entrySet())
            {
                rm.entityRenderMap.put((Class<? extends Entity>) e.getKey(), (Render<? extends Entity>) e.getValue());
            }
            restoreSkins(rm);
            savedEntities.clear();
        }
        currentMode = HideMode.NONE;
        if (wanted == HideMode.NONE || rm == null || rm.entityRenderMap == null) return;

        if (noopRenderer == null) noopRenderer = new NoopRenderer(rm);

        if (wanted == HideMode.ALL)
        {
            Map<Class<? extends Entity>, Render<? extends Entity>> map = rm.entityRenderMap;
            for (Map.Entry<Class<? extends Entity>, Render<? extends Entity>> e : map.entrySet())
            {
                if (e.getValue() == null) continue;
                savedEntities.put(e.getKey(), e.getValue());
                e.setValue(noopRenderer);
            }
            saveAndHideSkins(rm);
        }
        else // FALLING
        {
            Render<?> original = rm.entityRenderMap.get(EntityFallingBlock.class);
            if (original != null)
            {
                savedEntities.put(EntityFallingBlock.class, original);
                rm.entityRenderMap.put(EntityFallingBlock.class, noopRenderer);
            }
        }
        currentMode = wanted;
    }

    @SuppressWarnings("unchecked")
    private static void saveAndHideSkins(RenderManager rm)
    {
        if (FIELD_SKIN_MAP == null) return;
        try
        {
            Map<String, net.minecraft.client.renderer.entity.RenderPlayer> skinMap =
                    (Map<String, net.minecraft.client.renderer.entity.RenderPlayer>) FIELD_SKIN_MAP.get(rm);
            if (skinMap == null) return;
            if (noopPlayerRenderer == null) noopPlayerRenderer = new NoopPlayerRenderer(rm);
            for (Map.Entry<String, net.minecraft.client.renderer.entity.RenderPlayer> e : skinMap.entrySet())
            {
                if (e.getValue() == null) continue;
                savedSkins.put(e.getKey(), e.getValue());
                e.setValue(noopPlayerRenderer);
            }
        }
        catch (Exception ignored) {}
    }

    @SuppressWarnings("unchecked")
    private static void restoreSkins(RenderManager rm)
    {
        if (FIELD_SKIN_MAP == null || savedSkins.isEmpty()) return;
        try
        {
            Map<String, net.minecraft.client.renderer.entity.RenderPlayer> skinMap =
                    (Map<String, net.minecraft.client.renderer.entity.RenderPlayer>) FIELD_SKIN_MAP.get(rm);
            if (skinMap == null) return;
            for (Map.Entry<String, net.minecraft.client.renderer.entity.RenderPlayer> e : savedSkins.entrySet())
            {
                skinMap.put(e.getKey(), e.getValue());
            }
        }
        catch (Exception ignored) {}
        savedSkins.clear();
    }

    /** Track dimension changes so GuiOpenEvent can tell a portal teleport from ESC. */
    private static void trackDimension(Minecraft mc)
    {
        int dim = mc.thePlayer.dimension;
        if (lastDimension == Integer.MIN_VALUE) { lastDimension = dim; return; }
        if (dim != lastDimension) { portalTeleportPending = true; lastDimension = dim; }
    }

    /** Called from GuiOpenEvent. True means the event should be canceled. */
    public static boolean shouldBlockGuiClose(net.minecraft.client.gui.GuiScreen gui)
    {
        if (!FeatureToggle.TWEAK_DISABLE_PORTAL_GUI_CLOSE.isEnabled()) return false;
        if (gui != null || !portalTeleportPending) return false;
        portalTeleportPending = false;
        return true;
    }

    /** A player renderer that draws nothing (must be a RenderPlayer due to skinMap casts). */
    private static final class NoopPlayerRenderer extends net.minecraft.client.renderer.entity.RenderPlayer
    {
        NoopPlayerRenderer(RenderManager rm) { super(rm); }

        @Override
        public void doRender(net.minecraft.client.entity.AbstractClientPlayer entity, double x, double y, double z,
                             float yaw, float partialTickTime)
        {
            // Empty: the player is hidden.
        }
    }

    /** A renderer that draws nothing. */
    private static final class NoopRenderer extends Render<Entity>
    {
        NoopRenderer(RenderManager rm) { super(rm); }

        @Override
        public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTickTime)
        {
            // Empty: the entity is hidden.
        }

        @Override
        protected net.minecraft.util.ResourceLocation getEntityTexture(Entity entity)
        {
            return null; // never called (doRender is empty)
        }
    }
}
