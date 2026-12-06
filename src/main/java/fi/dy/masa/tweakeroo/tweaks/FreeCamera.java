package fi.dy.masa.tweakeroo.tweaks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import org.lwjgl.input.Keyboard;
import fi.dy.masa.tweakeroo.config.Configs;
import fi.dy.masa.tweakeroo.config.FeatureToggle;

/**
 * Simplified free-camera ("soul out of body") implementation for 1.8.9.
 *
 * The 1.12.2 original redirects the render view entity with a Mixin into
 * EntityRenderer. Here we swap Minecraft's render view entity directly.
 *
 * Important: EntityRenderer.orientCamera() interpolates the view entity via
 * prevRotationYaw / prevRotationPitch / prevPos*, and other render paths
 * interpolate lastTickPos*. A detached camera is never ticked by the world,
 * so ALL of these fields must be maintained here every tick. If prevRotation*
 * stays at the value from the moment the camera was enabled while rotation*
 * follows the player, every rendered frame interpolates back and forth
 * between those two angles - that is what causes violent camera shaking.
 */
public final class FreeCamera
{
    private static Entity camera;
    private static Entity previousViewEntity;
    private static boolean active;

    private FreeCamera() {}

    public static boolean isActive() { return active; }

    public static void setEnabled(Minecraft mc, boolean enabled)
    {
        if (mc == null || mc.thePlayer == null || mc.theWorld == null) return;
        if (enabled == active) return;

        if (enabled)
        {
            EntityPlayerSP player = mc.thePlayer;
            previousViewEntity = mc.getRenderViewEntity();
            camera = new CameraEntity(mc.theWorld);
            camera.setLocationAndAngles(player.posX, player.posY + player.getEyeHeight(),
                    player.posZ, player.rotationYaw, player.rotationPitch);
            syncInterpolationFields(camera);
            mc.setRenderViewEntity(camera);
            active = true;
        }
        else
        {
            mc.setRenderViewEntity(previousViewEntity != null ? previousViewEntity : mc.thePlayer);
            camera = null;
            previousViewEntity = null;
            active = false;
        }
    }

    public static void toggle(Minecraft mc) { setEnabled(mc, !active); }

    /**
     * Drop all state without touching Minecraft. Used when the world is
     * unloaded: the camera entity belongs to the old WorldClient and must
     * never be used as a render view entity in a new world.
     */
    public static void disable()
    {
        camera = null;
        previousViewEntity = null;
        active = false;
        FeatureToggle.TWEAK_FREE_CAMERA.setEnabled(false);
    }

    /** Make all prev / lastTick fields equal the current transform (no jump on the first frame). */
    private static void syncInterpolationFields(Entity entity)
    {
        entity.prevPosX = entity.lastTickPosX = entity.posX;
        entity.prevPosY = entity.lastTickPosY = entity.posY;
        entity.prevPosZ = entity.lastTickPosZ = entity.posZ;
        entity.prevRotationYaw = entity.rotationYaw;
        entity.prevRotationPitch = entity.rotationPitch;
    }

    public static void onClientTick(Minecraft mc)
    {
        if (!active) return;

        // World was unloaded/reloaded, or the camera points at a stale world.
        if (mc == null || mc.thePlayer == null || mc.theWorld == null
                || camera == null || camera.worldObj != mc.theWorld)
        {
            if (mc != null && mc.thePlayer != null) mc.setRenderViewEntity(mc.thePlayer);
            disable();
            return;
        }

        // Some vanilla paths (F5 / debug camera) reset the view entity; heal it.
        if (mc.getRenderViewEntity() != camera) mc.setRenderViewEntity(camera);

        double speed = Configs.FREE_CAMERA_SPEED.getIntegerValue() / 20.0D;
        double rad = Math.toRadians(camera.rotationYaw);
        double dx = 0.0D, dy = 0.0D, dz = 0.0D;

        if (Keyboard.isKeyDown(Keyboard.KEY_UP))    { dx -= Math.sin(rad) * speed; dz += Math.cos(rad) * speed; }
        if (Keyboard.isKeyDown(Keyboard.KEY_DOWN))  { dx += Math.sin(rad) * speed; dz -= Math.cos(rad) * speed; }
        if (Keyboard.isKeyDown(Keyboard.KEY_LEFT))  { dx -= Math.cos(rad) * speed; dz -= Math.sin(rad) * speed; }
        if (Keyboard.isKeyDown(Keyboard.KEY_RIGHT)) { dx += Math.cos(rad) * speed; dz += Math.sin(rad) * speed; }
        if (Keyboard.isKeyDown(Keyboard.KEY_PRIOR)) dy += speed;
        if (Keyboard.isKeyDown(Keyboard.KEY_NEXT))  dy -= speed;

        // prev / lastTick = transform at the start of this tick; pos* = after moving.
        camera.prevPosX = camera.lastTickPosX = camera.posX;
        camera.prevPosY = camera.lastTickPosY = camera.posY;
        camera.prevPosZ = camera.lastTickPosZ = camera.posZ;
        camera.setPosition(camera.posX + dx, camera.posY + dy, camera.posZ + dz);

        // Same for angles: prev* holds last tick's angles, current follows the mouse.
        camera.prevRotationYaw = camera.rotationYaw;
        camera.prevRotationPitch = camera.rotationPitch;
        camera.rotationYaw = mc.thePlayer.rotationYaw;
        camera.rotationPitch = mc.thePlayer.rotationPitch;

        // Do NOT force the player's position back every tick: that fights the
        // server position packets and is another source of view shaking. The
        // body naturally stays put because arrow keys, not WASD, drive the camera.
    }

    private static final class CameraEntity extends Entity
    {
        CameraEntity(World world)
        {
            super(world);
            this.width = 0.0F;
            this.height = 0.0F;
            this.noClip = true;
        }

        @Override public float getEyeHeight() { return 0.0F; }
        @Override protected void entityInit() {}
        @Override protected void readEntityFromNBT(NBTTagCompound tag) {}
        @Override protected void writeEntityToNBT(NBTTagCompound tag) {}
    }
}
