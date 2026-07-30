package voicechat;

import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.input.InputEvent;
import necesse.engine.network.client.Client;
import necesse.engine.network.client.ClientClient;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.PlayerSprite;
import necesse.gfx.drawOptions.StringDrawOptions;
import necesse.gfx.forms.Form;
import necesse.gfx.forms.position.FormFixedPosition;
import necesse.gfx.gameFont.FontManager;
import necesse.gfx.gameFont.FontOptions;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * HUD panel listing who is talking right now, drawn directly under the "Voice"
 * button. One row per speaker: a 32x32 portrait of their character (same icon
 * the game uses for player previews) plus their nickname.
 *
 * Purely informational: it never takes mouse events, so it cannot swallow a
 * click meant for the world or another form. When nobody is speaking it draws
 * nothing at all.
 */
public class SpeakerListForm extends Form {
    /** Sits right below the HUD button at (4,140) with height 20. */
    public static final int POS_X = 4;
    public static final int POS_Y = 164;

    private static final int MAX_ROWS   = 8;
    private static final int PAD        = 6;
    private static final int ICON       = 32;
    private static final int ICON_GAP   = 6;
    private static final int ROW_H      = 34;
    private static final int HEADER_H   = 18;
    private static final int MIN_WIDTH  = 120;
    private static final int MAX_WIDTH  = 260;

    private final FontOptions headerFont = new FontOptions(12).color(255, 235, 64, 255);
    private final FontOptions nameFont   = new FontOptions(14).color(255, 255, 255, 255);
    private final FontOptions mutedFont  = new FontOptions(14).color(150, 150, 150, 255);

    public SpeakerListForm() {
        super("voicechat_speakers", MIN_WIDTH, HEADER_H + ROW_H + PAD);
        setPosition(new FormFixedPosition(POS_X, POS_Y));
        drawBaseAlpha = 0.75f;
    }

    /** One listed speaker: nickname, (maybe) their loaded character, and mute state. */
    private static final class Row {
        final String name;
        final PlayerMob mob;
        final boolean muted;
        Row(String name, PlayerMob mob, boolean muted) {
            this.name = name; this.mob = mob; this.muted = muted;
        }
        /** Muted players stay listed, marked, so you know they are talking at you. */
        String label() { return muted ? "<x " + name : name; }
    }

    /**
     * Slots currently marked as speaking, in slot order so rows never jump
     * around while people talk over each other.
     */
    private List<Row> collect() {
        ArrayList<Row> rows = new ArrayList<>();
        Client c = VoiceEngine.get().client();
        if (c == null) return rows;
        int slots = c.getSlots();
        if (slots <= 0) slots = 64; // getClient() is bounds-safe, so over-scanning is free
        for (int slot = 0; slot < slots && rows.size() < MAX_ROWS; slot++) {
            if (!VoiceOverlay.isListed(slot)) continue;
            ClientClient cc = c.getClient(slot);
            if (cc == null) continue;
            String name = cc.getName();
            if (name == null || name.isEmpty()) name = "#" + slot;
            rows.add(new Row(name, cc.playerMob, PlayerVoicePrefs.isMuted(cc.authentication)));
        }
        return rows;
    }

    @Override
    public void draw(TickManager tickManager, PlayerMob perspective, Rectangle renderBox) {
        if (!Config.showSpeakerList) return;
        try { drawList(tickManager); }
        catch (Throwable t) { /* HUD decoration must never break the frame */ }
    }

    private void drawList(TickManager tickManager) {
        List<Row> rows = collect();
        if (rows.isEmpty()) return;

        String header = Lang.t(Lang.LIST_TITLE);
        int textW = FontManager.bit.getWidthCeil(header, headerFont);
        for (Row r : rows) {
            textW = Math.max(textW, ICON + ICON_GAP + FontManager.bit.getWidthCeil(r.label(), nameFont));
        }
        int w = Math.max(MIN_WIDTH, Math.min(MAX_WIDTH, textW + PAD * 2));
        int h = HEADER_H + rows.size() * ROW_H + PAD;
        setWidth(w);
        setHeight(h);

        drawBase(tickManager);
        drawEdge(tickManager);

        int x = getX(), y = getY();
        new StringDrawOptions(headerFont, header).draw(x + PAD, y + 4);

        int rowY = y + HEADER_H;
        for (Row r : rows) {
            if (r.mob != null && r.mob.getLevel() != null) {
                try { PlayerSprite.getIconDrawOptions(x + PAD, rowY, r.mob).draw(); }
                catch (Throwable ignored) { /* unloaded look/armor: fall back to name only */ }
            }
            new StringDrawOptions(r.muted ? mutedFont : nameFont, r.label())
                    .draw(x + PAD + ICON + ICON_GAP, rowY + (ICON - 14) / 2);
            rowY += ROW_H;
        }
    }

    // --- non-interactive: never consume input, never block clicks ---

    @Override
    public List<Rectangle> getHitboxes() { return Collections.emptyList(); }

    /**
     * Required, and not optional: the game culls with
     * {@code shouldSkipRenderBoxCheck() || renderBox.intersects(getBoundingBox())},
     * and getBoundingBox() derives from getHitboxes() - an empty hitbox list gives
     * an empty rectangle, which never intersects anything. Without this override a
     * non-interactive panel is silently never drawn. Covered by HudCullingTest.
     */
    @Override
    public boolean shouldSkipRenderBoxCheck() { return true; }

    @Override
    public boolean shouldUseMouseEvents() { return false; }

    @Override
    public boolean isMouseOver(InputEvent event) { return false; }

    @Override
    public void handleInputEvent(InputEvent event, TickManager tickManager, PlayerMob perspective) { }
}
