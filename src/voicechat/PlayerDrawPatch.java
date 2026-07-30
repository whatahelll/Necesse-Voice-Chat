package voicechat;

import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.camera.GameCamera;
import necesse.gfx.drawables.OrderableDrawables;
import necesse.level.maps.Level;
import necesse.engine.modLoader.annotations.ModMethodPatch;
import net.bytebuddy.asm.Advice;

import java.util.List;

/**
 * Adds the "speaking" sound icon above a player when their voice is active.
 * Hooks the per-player drawable collector so the icon rides along with the
 * player at the correct screen position and depth.
 */
@ModMethodPatch(target = PlayerMob.class, name = "addDrawables",
        arguments = { List.class, OrderableDrawables.class, OrderableDrawables.class, Level.class,
                int.class, int.class, TickManager.class, GameCamera.class, PlayerMob.class })
public class PlayerDrawPatch {
    @Advice.OnMethodExit
    public static void onExit(@Advice.This PlayerMob player,
                              @Advice.Argument(2) OrderableDrawables overlay,
                              @Advice.Argument(7) GameCamera camera) {
        try {
            VoiceOverlay.maybeAdd(player, overlay, camera);
        } catch (Throwable ignored) {}
    }
}
