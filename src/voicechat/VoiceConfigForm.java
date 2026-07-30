package voicechat;

import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.input.InputEvent;
import necesse.engine.localization.message.StaticMessage;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.forms.Form;
import necesse.gfx.forms.components.FormCheckBox;
import necesse.gfx.forms.components.FormDropdownSelectionButton;
import necesse.gfx.forms.components.FormInputSize;
import necesse.gfx.forms.components.FormLabel;
import necesse.gfx.forms.components.FormSlider;
import necesse.gfx.forms.components.FormTextButton;
import necesse.gfx.gameFont.FontOptions;
import necesse.gfx.ui.ButtonColor;

import java.util.List;

/**
 * In-game voice configuration panel: enable, push-to-talk rebind, microphone
 * device (dropdown), playback volume, and speaking range (host-authoritative).
 * Opened/closed with the "Voice Settings" keybind (default F9).
 * Every callback is guarded so a UI hiccup can never take down the game or voice.
 */
public class VoiceConfigForm extends Form {
    private boolean listening = false;
    private FormTextButton keyButton;
    private FormLabel levelLabel;

    public VoiceConfigForm() {
        super("voicechat_config", 400, 660);
        try { build(); } catch (Throwable t) { System.out.println("[VoiceChat] config UI build failed: " + t); }
    }

    private final FontOptions font = new FontOptions(16);
    private static final int X = 20, W = 360;

    /** FormLabel(text, font, align, x, y) - first int is alignment, not x. */
    private void label(String text, int y) {
        addComponent(new FormLabel(text, font, FormLabel.ALIGN_LEFT, X, y));
    }

    private void build() {
        int y = 14;

        addComponent(new FormLabel(Lang.t(Lang.TITLE), new FontOptions(20), FormLabel.ALIGN_LEFT, X, y));
        y += 38;

        FormCheckBox enable = addComponent(new FormCheckBox(Lang.t(Lang.ENABLE), X, y, Config.enabled));
        enable.onClicked(e -> { Config.enabled = enable.checked; Config.save(); });
        y += 32;

        // Open mic: transmit on voice activation instead of holding the key
        FormCheckBox open = addComponent(new FormCheckBox(Lang.t(Lang.OPEN_MIC), X, y, Config.openMic));
        open.onClicked(e -> { Config.openMic = open.checked; Config.save(); });
        y += 32;

        // Push-to-talk key (still works as a manual override while open mic is on)
        label(Lang.t(Lang.PTT_LABEL), y);
        y += 22;
        keyButton = addComponent(new FormTextButton(keyLabel(), X, y, W));
        keyButton.onClicked(e -> { listening = true; keyButton.setText(Lang.t(Lang.KEY_PRESS)); });
        y += 40;

        // Microphone dropdown
        label(Lang.t(Lang.MIC), y);
        y += 22;
        FormDropdownSelectionButton<String> mic =
                addComponent(new FormDropdownSelectionButton<String>(X, y, FormInputSize.SIZE_24, ButtonColor.BASE, W));
        mic.options.add(null, new StaticMessage(Lang.t(Lang.MIC_DEFAULT)));
        List<String> devices = VoiceEngine.listInputDevices();
        for (String d : devices) mic.options.add(d, new StaticMessage(shorten(d)));
        mic.setSelected(Config.micDevice, new StaticMessage(deviceLabel(Config.micDevice)));
        mic.onSelected(e -> { try { VoiceEngine.get().setDevice(e.value); } catch (Throwable ignored) {} });
        y += 40;

        // Mic boost slider (amplify own mic), 100..400 %
        label(Lang.t(Lang.BOOST), y);
        y += 22;
        FormSlider boost = addComponent(new FormSlider("", X, y, Config.micBoost, 100, 400, W));
        boost.drawValue = true;
        boost.drawValueInPercent = true;
        boost.onChanged(e -> { Config.micBoost = Config.clampBoost(boost.getValue()); Config.save(); });
        y += 36;

        // Volume slider (playback of others), 0..200 %
        label(Lang.t(Lang.VOLUME), y);
        y += 22;
        FormSlider vol = addComponent(new FormSlider("", X, y, Config.volume, 0, 200, W));
        vol.drawValue = true;
        vol.drawValueInPercent = true;
        vol.onChanged(e -> { Config.volume = Config.clampVol(vol.getValue()); Config.save(); });
        y += 36;

        // Open-mic activation threshold, tuned against the live level meter below
        label(Lang.t(Lang.THRESHOLD), y);
        y += 22;
        FormSlider thr = addComponent(new FormSlider("", X, y, Config.micThreshold,
                VoiceMath.MIN_THRESHOLD_PCT, VoiceMath.MAX_THRESHOLD_PCT, W));
        thr.drawValue = true;
        thr.drawValueInPercent = false;
        thr.onChanged(e -> { Config.micThreshold = VoiceMath.clampThreshold(thr.getValue()); Config.save(); });
        y += 36;

        levelLabel = addComponent(new FormLabel(levelText(), font, FormLabel.ALIGN_LEFT, X, y));
        y += 30;

        // Speaking range slider (only the host's value is authoritative)
        label(Lang.t(Lang.RANGE), y);
        y += 22;
        FormSlider range = addComponent(new FormSlider("", X, y, Config.rangeTiles,
                VoiceMath.MIN_RANGE_TILES, VoiceMath.MAX_RANGE_TILES, W));
        range.drawValue = true;
        range.drawValueInPercent = false;
        range.onChanged(e -> { Config.rangeTiles = VoiceMath.clampRange(range.getValue()); Config.save(); });
        y += 36;

        // Global voice (host-authoritative): everyone hears everyone, no proximity
        FormCheckBox global = addComponent(new FormCheckBox(Lang.t(Lang.GLOBAL), X, y, Config.globalVoice));
        global.onClicked(e -> { Config.globalVoice = global.checked; Config.save(); });
        y += 32;

        // Show speaking icon (client-side)
        FormCheckBox icon = addComponent(new FormCheckBox(Lang.t(Lang.SHOW_ICON), X, y, Config.showIcon));
        icon.onClicked(e -> { Config.showIcon = icon.checked; Config.save(); });
        y += 32;

        // Show the HUD list of who is talking (client-side)
        FormCheckBox list = addComponent(new FormCheckBox(Lang.t(Lang.SHOW_LIST), X, y, Config.showSpeakerList));
        list.onClicked(e -> { Config.showSpeakerList = list.checked; Config.save(); });
        y += 38;

        addComponent(new FormTextButton(Lang.t(Lang.CLOSE), X, y, W)).onClicked(e -> VoiceMod.closeConfig());
    }

    /**
     * Keeps the mic open while this panel is visible and refreshes the level
     * readout, so the activation threshold can be set against a real number
     * instead of guesswork.
     */
    @Override
    public void draw(TickManager tickManager, PlayerMob perspective, java.awt.Rectangle renderBox) {
        try {
            VoiceEngine.get().pokeMonitor();
            if (levelLabel != null) levelLabel.setText(levelText());
        } catch (Throwable ignored) {}
        super.draw(tickManager, perspective, renderBox);
    }

    private static String levelText() {
        int lvl;
        try { lvl = VoiceEngine.get().micLevelPercent(); } catch (Throwable t) { lvl = 0; }
        int bars = Math.min(20, Math.round(lvl / 5f));
        StringBuilder meter = new StringBuilder(20);
        for (int i = 0; i < 20; i++) meter.append(i < bars ? '|' : '.');
        return String.format(Lang.t(Lang.LEVEL), lvl) + "  " + meter;
    }

    private String keyLabel() {
        String k = VoiceMod.PTT != null ? VoiceMod.PTT.getKeyName() : "?";
        return String.format(Lang.t(Lang.KEY_CURRENT), k);
    }

    private static String deviceLabel(String dev) {
        return dev == null ? Lang.t(Lang.MIC_DEFAULT) : shorten(dev);
    }

    private static String shorten(String d) {
        if (d == null) return "Padrao do sistema";
        return d.length() > 40 ? d.substring(0, 39) + "..." : d;
    }

    @Override
    public void handleInputEvent(InputEvent event, TickManager tickManager, PlayerMob perspective) {
        if (listening && event.isKeyboardEvent() && event.state && !event.isUsed()) {
            try {
                if (VoiceMod.PTT != null) VoiceMod.PTT.changeKey(event.getID());
            } catch (Throwable t) {
                System.out.println("[VoiceChat] rebind failed: " + t);
            }
            listening = false;
            keyButton.setText(keyLabel());
            event.use();
            return;
        }
        super.handleInputEvent(event, tickManager, perspective);
    }
}
