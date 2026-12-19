package com.example.examplemod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.event.MovementInputUpdateEvent;

/** Movement-related tweaks via the public movement input event. */
public final class MovementTweaks
{
    private MovementTweaks() {}

    public static void onMovementInput(MovementInputUpdateEvent event)
    {
        ClientInput input = event.getInput();
        if (input == null) return;

        // Auto sprint: while moving forward and not sneaking, force sprint.
        // Input is an immutable record in 1.21, so set the player state instead.
        if (TweakConfig.on("autoSprint") && input.hasForwardImpulse() && !input.keyPresses.shift())
        {
            event.getEntity().setSprinting(true);
        }

        // Edge guard (fake sneaking): predict the block under the next step;
        // if unsupported, zero the movement input (client and server stay in sync).
        if (TweakConfig.on("fakeSneaking") && !(event.getEntity() instanceof LocalPlayer lp)) return;
        if (TweakConfig.on("fakeSneaking"))
        {
            LocalPlayer player = (LocalPlayer) event.getEntity();
            Level level = player.level();
            Input kp = input.keyPresses;
            if (kp.jump() || kp.shift() || Minecraft.getInstance().options.keyUse.isDown()) return; // don't interfere
            if (!kp.forward() && !kp.backward() && !kp.left() && !kp.right()) return;

            float yaw = player.getYRot() * Mth.DEG_TO_RAD;
            float forward = (kp.forward() ? 1 : 0) - (kp.backward() ? 1 : 0);
            float strafe = (kp.right() ? 1 : 0) - (kp.left() ? 1 : 0);
            double dx = (-Mth.sin(yaw) * forward + Mth.cos(yaw) * strafe) * 0.4D;
            double dz = (Mth.cos(yaw) * forward + Mth.sin(yaw) * strafe) * 0.4D;
            int bx = Mth.floor(player.getX() + dx);
            int bz = Mth.floor(player.getZ() + dz);
            int by = Mth.floor(player.getY()) - 1;
            BlockPos check = new BlockPos(bx, by, bz);
            if (level.isLoaded(check) && level.getBlockState(check).isAir())
            {
                input.keyPresses = new Input(false, false, false, false, false, false, false);
            }
        }
    }
}
