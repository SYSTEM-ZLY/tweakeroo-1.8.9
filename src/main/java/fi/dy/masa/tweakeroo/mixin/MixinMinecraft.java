package fi.dy.masa.tweakeroo.mixin;

import net.minecraft.client.Minecraft;
import fi.dy.masa.tweakeroo.tweaks.BridgeAssist;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.gen.Invoker;
import fi.dy.masa.tweakeroo.config.Configs;
import fi.dy.masa.tweakeroo.config.FeatureToggle;

/**
 * After Clicker: while an attack/use button is held, periodically re-trigger
 * the vanilla click handlers. Implemented as a Mixin because these handlers
 * are private and must run inside Minecraft.runTick at the right point.
 */
@Mixin(Minecraft.class)
public abstract class MixinMinecraft
{
    private int afterClickerCounter = 0;

    // Mixin-generated accessors for the private vanilla click handlers.
    @Invoker("clickMouse")
    public abstract void invokeClickMouse();

    @Invoker("rightClickMouse")
    public abstract void invokeRightClickMouse();

    // While bridging is active, suppress the vanilla right-click so holding
    // the use button doesn't fire a second, unrelated placement every tick.
    // BridgeAssist places the bridge block itself at the right position.
    @Inject(method = "rightClickMouse()V", at = @At("HEAD"), cancellable = true)
    private void onRightClickMouseHead(CallbackInfo ci)
    {
        if (BridgeAssist.isActive((Minecraft) (Object) this)) ci.cancel();
    }

    @Inject(method = "runTick()V", at = @At("TAIL"))
    private void onRunTickTail(CallbackInfo ci)
    {
        if (!FeatureToggle.TWEAK_AFTER_CLICKER.isEnabled()) return;
        Minecraft mc = (Minecraft) (Object) this;
        if (mc.thePlayer == null || mc.theWorld == null || mc.currentScreen != null) return;
        if (FeatureToggle.TWEAK_FAST_RIGHT_CLICK.isEnabled())
        {
            // Fast right click already repeats via the vanilla timer path.
            return;
        }

        int interval = Math.max(1, Configs.AFTER_CLICKER_INTERVAL.getIntegerValue());
        if (++this.afterClickerCounter < interval) return;
        this.afterClickerCounter = 0;

        boolean attack = mc.gameSettings.keyBindAttack.isKeyDown();
        boolean use = mc.gameSettings.keyBindUseItem.isKeyDown();
        if (attack) this.invokeClickMouse();
        if (use) this.invokeRightClickMouse();
    }
}
