package voicechat;

import necesse.entity.mobs.PlayerMob;
import necesse.gfx.camera.GameCamera;
import necesse.gfx.drawOptions.DrawOptionsList;
import necesse.gfx.drawOptions.StringDrawOptions;
import necesse.gfx.drawables.OrderableDrawables;
import necesse.gfx.gameFont.FontOptions;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks which player slots are currently speaking and draws a sound indicator
 * above their head. "Speaking" decays ~300 ms after the last frame, so the icon
 * blinks naturally with speech.
 *
 * Drawing mirrors the game's own above-mob text: a StringDrawOptions positioned
 * at (worldPos - camera) inside the overlay layer, so it scales with zoom and
 * sits at the right screen spot (the addDrawables x/y args are WORLD coords).
 */
public final class VoiceOverlay {
    private static final ConcurrentHashMap<Integer, Long> lastSpoke = new ConcurrentHashMap<>();
    /** Icon above the head: short TTL so it blinks with the speech itself. */
    private static final long SPEAK_TTL_MS = 300;
    /** HUD list: longer TTL so rows do not flicker on natural pauses between words. */
    private static final long LIST_TTL_MS = 900;

    private VoiceOverlay() {}

    /** Mark a slot as speaking now (called when a frame is sent or received). */
    public static void mark(int slot) {
        if (slot < 0) return;
        lastSpoke.put(slot, System.currentTimeMillis());
    }

    public static boolean isSpeaking(int slot) {
        return activeWithin(slot, SPEAK_TTL_MS);
    }

    /** Speaking recently enough to stay listed in the HUD panel. */
    public static boolean isListed(int slot) {
        return activeWithin(slot, LIST_TTL_MS);
    }

    private static boolean activeWithin(int slot, long ttlMs) {
        Long t = lastSpoke.get(slot);
        return t != null && System.currentTimeMillis() - t < ttlMs;
    }

    /** Drop stale entries so slots that left the server do not linger. */
    public static void reap() {
        long now = System.currentTimeMillis();
        lastSpoke.entrySet().removeIf(e -> now - e.getValue() >= LIST_TTL_MS);
    }

    /** Called from the PlayerMob.addDrawables patch to overlay the icon. */
    public static void maybeAdd(PlayerMob player, OrderableDrawables overlay, GameCamera camera) {
        if (player == null || overlay == null || camera == null) return;
        if (!Config.showIcon) return;
        if (!isSpeaking(player.getPlayerSlot())) return;

        final int sx = player.getX() - camera.getX();
        final int sy = player.getY() - camera.getY() - 50; // above the head

        // Expanding sound waves so it reads as active speech (ASCII-safe font).
        long phase = (System.currentTimeMillis() / 250) % 3;
        final String glyph = phase == 0 ? "(o)" : (phase == 1 ? "((o))" : "(((o)))");

        DrawOptionsList list = new DrawOptionsList();
        FontOptions fo = new FontOptions(16).color(255, 235, 64, 255);
        StringDrawOptions s = new StringDrawOptions(fo, glyph);
        list.add(s.posCenterX(sx, sy));
        overlay.add(tm -> list.draw());
    }
}
