package voicechat;

import necesse.engine.input.InputEvent;
import necesse.engine.network.client.ClientClient;
import necesse.gfx.Renderer;
import necesse.gfx.forms.components.lists.FormScoreboardList;
import necesse.gfx.gameFont.FontManager;
import necesse.gfx.gameFont.FontOptions;
import necesse.gfx.gameTooltips.GameTooltipManager;
import necesse.gfx.gameTooltips.StringTooltips;
import necesse.gfx.gameTooltips.TooltipLocation;

/**
 * The per-player mute + volume control drawn into each scoreboard (TAB) row.
 *
 * Everything here works in ELEMENT-LOCAL coordinates: the list draws each row
 * through a translated form shader state, and hands elements input events
 * remapped with {@code InputEvent.OffsetHudEvent(...)}. So (0,0) is the row's
 * top-left for both drawing and hit testing.
 *
 * Layout, right-aligned so it never depends on the nickname's length:
 *
 *   [ <) ][=====volume bar=====]  [latency bars]
 *   ^icon                          ^ the game's own, at width-32
 *
 * Geometry is pure and unit-tested (ScoreboardControlTest) because an off-by-one
 * in a hit rect is invisible until someone clicks the wrong thing in-game.
 */
public final class ScoreboardVoiceControl {
    /** The game draws its latency bars in the rightmost 32 px of the row. */
    public static final int LATENCY_W = 32;
    public static final int ICON_W    = 20;
    public static final int BAR_W     = 54;
    public static final int BAR_H     = 8;
    public static final int GAP       = 4;
    /** Breathing room between our bar and the game's latency bars. */
    public static final int RIGHT_GAP = 6;

    private ScoreboardVoiceControl() {}

    /** Left edge of the volume bar, in row-local x. */
    public static int barX(int listWidth) {
        return listWidth - LATENCY_W - RIGHT_GAP - BAR_W;
    }

    /** Left edge of the mute icon, in row-local x. */
    public static int iconX(int listWidth) {
        return barX(listWidth) - GAP - ICON_W;
    }

    /** Full width of the control, icon through bar. */
    public static int totalWidth() {
        return ICON_W + GAP + BAR_W;
    }

    public static boolean hitIcon(int listWidth, int rowHeight, int x, int y) {
        int ix = iconX(listWidth);
        return x >= ix && x < ix + ICON_W && y >= 0 && y < rowHeight;
    }

    public static boolean hitBar(int listWidth, int rowHeight, int x, int y) {
        int bx = barX(listWidth);
        return x >= bx && x < bx + BAR_W && y >= 0 && y < rowHeight;
    }

    /** Volume implied by a click at row-local x on the bar. */
    public static int volumeForClick(int listWidth, int x) {
        return VoiceMath.volumeFromBarClick(x - barX(listWidth), BAR_W);
    }

    /** Your own row gets no control: muting yourself is meaningless. */
    public static boolean appliesTo(ClientClient player) {
        if (player == null) return false;
        try { if (player.isLocalClient()) return false; }
        catch (Throwable ignored) { }
        return player.authentication != 0L;
    }

    // --- drawing ---

    private static final FontOptions ICON_FONT = new FontOptions(14);

    public static void draw(FormScoreboardList list, ClientClient player, InputEvent moveEvent) {
        if (list == null || !appliesTo(player)) return;
        int w = list.getWidth();
        int rowH = list.elementHeight - 4;
        if (w <= 0 || rowH <= 0) return;
        // No room on a very narrow scoreboard: skip rather than draw over the name.
        if (iconX(w) < 4) return;

        long auth = player.authentication;
        boolean muted = PlayerVoicePrefs.isMuted(auth);
        int vol = PlayerVoicePrefs.volume(auth);

        int ix = iconX(w), bx = barX(w);
        int barY = (rowH - BAR_H) / 2;

        // Backdrop: the game truncates the nickname at width-40, so a long name can
        // reach under the control. This keeps it readable regardless.
        Renderer.initQuadDraw(totalWidth() + GAP * 2, rowH - 2)
                .color(0f, 0f, 0f, 0.55f).draw(ix - GAP, 1);

        // Mute icon
        FontOptions iconFont = new FontOptions(ICON_FONT);
        if (muted) iconFont.color(230, 80, 80, 255); else iconFont.color(235, 235, 235, 255);
        FontManager.bit.drawString(ix, (rowH - 14) / 2f, muted ? "<x" : "<)", iconFont);

        // Volume bar: track, then fill
        Renderer.initQuadDraw(BAR_W, BAR_H).color(0.12f, 0.12f, 0.12f, 0.9f).draw(bx, barY);
        int fill = VoiceMath.barFillWidth(vol, BAR_W);
        if (fill > 0) {
            if (muted) Renderer.initQuadDraw(fill, BAR_H).color(0.35f, 0.15f, 0.15f, 0.9f).draw(bx, barY);
            else if (vol > 100) {
                // Past 100% is boosted: amber, so it reads as "louder than normal".
                Renderer.initQuadDraw(fill, BAR_H).color(0.95f, 0.72f, 0.20f, 0.95f).draw(bx, barY);
            } else {
                Renderer.initQuadDraw(fill, BAR_H).color(0.35f, 0.80f, 0.35f, 0.95f).draw(bx, barY);
            }
        }
        // 100% tick, so "normal" is findable by eye
        int tick = VoiceMath.barFillWidth(100, BAR_W);
        Renderer.initQuadDraw(1, BAR_H).color(1f, 1f, 1f, 0.45f).draw(bx + tick, barY);

        maybeTooltip(w, rowH, player, moveEvent, muted, vol);
    }

    private static void maybeTooltip(int listWidth, int rowH, ClientClient player,
                                     InputEvent moveEvent, boolean muted, int vol) {
        if (moveEvent == null) return;
        int mx = moveEvent.pos.hudX, my = moveEvent.pos.hudY;
        boolean onIcon = hitIcon(listWidth, rowH, mx, my);
        boolean onBar = hitBar(listWidth, rowH, mx, my);
        if (!onIcon && !onBar) return;
        String state = muted ? Lang.t(Lang.TIP_MUTED)
                             : String.format(Lang.t(Lang.TIP_VOLUME), vol);
        GameTooltipManager.addTooltip(
                new StringTooltips(player.getName(), state, Lang.t(Lang.TIP_HINT)),
                TooltipLocation.FORM_FOCUS);
    }

    // --- interaction ---

    /** Handles a click on a scoreboard row. Returns true when we consumed it. */
    public static boolean onClick(FormScoreboardList list, ClientClient player, InputEvent event) {
        if (list == null || event == null || !appliesTo(player)) return false;
        int w = list.getWidth();
        int rowH = list.elementHeight - 4;
        if (w <= 0 || rowH <= 0 || iconX(w) < 4) return false;

        int x = event.pos.hudX, y = event.pos.hudY;
        long auth = player.authentication;

        if (hitIcon(w, rowH, x, y)) {
            PlayerVoicePrefs.toggleMuted(auth);
            return true;
        }
        if (hitBar(w, rowH, x, y)) {
            // Clicking the bar also lifts a mute: you asked to hear them at that level.
            PlayerVoicePrefs.setVolume(auth, volumeForClick(w, x));
            PlayerVoicePrefs.setMuted(auth, false);
            return true;
        }
        return false;
    }
}
