package fi.dy.masa.tweakeroo.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import fi.dy.masa.tweakeroo.tweaks.AccuratePlacement;

/**
 * Hooks the vanilla raytrace so tweaks can adjust the mouse-over result in the
 * same frame it is computed, rather than in a later event (more reliable and
 * lets flexible/accurate placement work together).
 */
@Mixin(EntityRenderer.class)
public abstract class MixinEntityRenderer
{
    @Inject(method = "getMouseOver(F)V", at = @At("RETURN"))
    private void onGetMouseOver(float partialTicks, CallbackInfo ci)
    {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc != null)
        {
            AccuratePlacement.onRenderTick(mc);
        }
    }
}
