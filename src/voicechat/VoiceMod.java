package voicechat;

import necesse.engine.GlobalData;
import necesse.engine.input.Control;
import necesse.engine.localization.message.StaticMessage;
import necesse.engine.modLoader.annotations.ModEntry;
import necesse.engine.registries.PacketRegistry;
import necesse.engine.state.MainGame;
import necesse.engine.state.State;
import necesse.engine.window.GameWindow;
import necesse.gfx.forms.components.FormInputSize;
import necesse.gfx.forms.components.FormTextButton;
import necesse.gfx.ui.ButtonColor;
import org.lwjgl.glfw.GLFW;

/**
 * Proximity voice chat for Necesse.
 *
 * init()          registers the voice packet on client AND server (same order
 *                 both sides -> matching packet IDs).
 * initResources() loads config and registers keybinds (client only).
 */
@ModEntry
public class VoiceMod {
    /** Push-to-talk. Rebindable in-game (config panel) or Settings > Controls. Default V. */
    public static Control PTT;
    /** Opens the voice config panel. Default F9. */
    public static Control SETTINGS;

    private static VoiceConfigForm openForm;
    private static FormTextButton hudButton;
    private static SpeakerListForm speakerList;

    private static boolean altAuthResolved;
    private static long altAuthValue;

    /** Test override for the Steam auth id, from -Dnecesse.altauth=<n>. 0 = disabled. */
    public static long altAuth() {
        if (!altAuthResolved) {
            altAuthResolved = true;
            try {
                String p = System.getProperty("necesse.altauth");
                if (p != null && !p.isEmpty()) altAuthValue = Long.parseLong(p.trim());
            } catch (Throwable ignored) { altAuthValue = 0L; }
        }
        return altAuthValue;
    }

    public void init() {
        PacketRegistry.registerPacket(PacketVoice.class);
        System.out.println("[VoiceChat] voice packet registered");
    }

    public void initResources() {
        if (GlobalData.isServer()) return;
        Config.load();
        PlayerVoicePrefs.load();
        try {
            PTT = Control.addModControl(new Control(
                    GLFW.GLFW_KEY_V, "voicechat_ptt",
                    new StaticMessage(Lang.t(Lang.CTRL_TALK))));
            SETTINGS = Control.addModControl(new Control(
                    GLFW.GLFW_KEY_F9, "voicechat_settings",
                    new StaticMessage(Lang.t(Lang.CTRL_SETTINGS))));
            System.out.println("[VoiceChat] controls registered (talk=V, settings=F9)");
        } catch (Throwable t) {
            System.out.println("[VoiceChat] control registration skipped: " + t);
        }
    }

    /** Called each client tick from VoiceEngine; keybind toggle + persistent HUD widgets. */
    public static void tickUI() {
        try {
            if (SETTINGS != null && SETTINGS.isPressed()) toggleConfig();
            ensureHudButton();
            ensureSpeakerList();
        } catch (Throwable ignored) {}
    }

    /** Keep a small "Voz" button on the HUD so config is reachable without F9. */
    private static void ensureHudButton() {
        State s = GlobalData.getCurrentState();
        if (!(s instanceof MainGame)) { hudButton = null; return; }
        MainGame mg = (MainGame) s;
        try {
            if (hudButton != null && mg.formManager.getComponents().contains(hudButton)) return;
            hudButton = new FormTextButton(Lang.t(Lang.HUD), 4, 140, 54, FormInputSize.SIZE_20, ButtonColor.BASE);
            hudButton.onClicked(e -> toggleConfig());
            mg.formManager.addComponent(hudButton);
        } catch (Throwable t) {
            hudButton = null;
        }
    }

    /** Keep the "who is talking" panel mounted right under the HUD button. */
    private static void ensureSpeakerList() {
        State s = GlobalData.getCurrentState();
        if (!(s instanceof MainGame)) { speakerList = null; return; }
        MainGame mg = (MainGame) s;
        try {
            if (speakerList != null && mg.formManager.getComponents().contains(speakerList)) return;
            speakerList = new SpeakerListForm();
            mg.formManager.addComponent(speakerList);
        } catch (Throwable t) {
            speakerList = null;
        }
    }

    private static void toggleConfig() {
        State s = GlobalData.getCurrentState();
        if (!(s instanceof MainGame)) return;
        MainGame mg = (MainGame) s;
        if (openForm != null) { closeConfig(); return; }
        try {
            openForm = new VoiceConfigForm();
            mg.formManager.addComponent(openForm);
            openForm.setPosMiddle(GameWindow.expectedAdjustedInterfaceWidth / 2,
                                  GameWindow.expectedAdjustedInterfaceHeight / 2);
        } catch (Throwable t) {
            System.out.println("[VoiceChat] open config failed: " + t);
            openForm = null;
        }
    }

    public static void closeConfig() {
        if (openForm == null) return;
        State s = GlobalData.getCurrentState();
        if (s instanceof MainGame) {
            try { ((MainGame) s).formManager.removeComponent(openForm); } catch (Throwable ignored) {}
        }
        openForm = null;
        Config.save();
    }

    public void dispose() {
        try { VoiceEngine.get().shutdown(); } catch (Throwable ignored) {}
    }
}
