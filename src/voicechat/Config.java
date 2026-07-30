package voicechat;

import necesse.engine.Settings;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

/**
 * Client-side voice settings, persisted to voicechat.cfg in the game client dir.
 * Simple key=value lines so it is trivially inspectable and diffable.
 */
public final class Config {
    public static boolean enabled = true;   // transmit mic while push-to-talk held
    public static int     volume  = 100;    // playback gain for others, 0..200 %
    public static int     micBoost = 100;   // capture gain for own mic, 100..400 %
    public static String  micDevice = null; // null/empty = system default input
    public static int     rangeTiles = VoiceMath.DEFAULT_RANGE_TILES; // host-authoritative
    public static boolean globalVoice = false; // host-authoritative: everyone hears everyone
    public static boolean showIcon = true;     // client-side: draw the speaking icon
    public static boolean openMic = false;     // transmit on voice activation, no push-to-talk
    public static int     micThreshold = VoiceMath.DEFAULT_THRESHOLD_PCT; // open-mic gate, % RMS
    public static boolean showSpeakerList = true; // HUD list of who is talking right now

    private Config() {}

    private static File file() {
        return clientFile("voicechat.cfg");
    }

    /**
     * Resolves one of our config files inside the game's cfg directory.
     *
     * Deliberately NOT Settings.clientDir(): despite the name it returns the
     * settings FILE (GlobalData.cfgPath() + "settings.cfg"), so using it as a
     * parent directory yields ".../cfg/settings.cfg/voicechat.cfg" and every
     * single save fails with FileNotFoundException. That silently ate every
     * setting this mod ever wrote. GlobalData.cfgPath() is the real directory.
     * Pinned by ConfigPathTest.
     */
    public static File clientFile(String name) {
        return new File(cfgDir(), name);
    }

    private static File cfgDir() {
        // -Dvoicechat.cfgdir lets the gate tests round-trip without touching the
        // real client dir. Unset in normal play.
        String override = System.getProperty("voicechat.cfgdir");
        if (override != null && !override.isEmpty()) return new File(override);
        try {
            String p = necesse.engine.GlobalData.cfgPath();
            if (p != null && !p.isEmpty() && !p.startsWith("null")) {
                File d = new File(p);
                if (d.isDirectory() || d.mkdirs()) return d;
            }
        } catch (Throwable ignored) {}
        return new File(System.getProperty("user.home", "."));
    }

    public static void load() {
        File f = file();
        if (!f.exists()) return;
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                int i = line.indexOf('=');
                if (i < 0) continue;
                String k = line.substring(0, i).trim();
                String v = line.substring(i + 1).trim();
                switch (k) {
                    case "enabled":   enabled = Boolean.parseBoolean(v); break;
                    case "volume":    try { volume = clampVol(Integer.parseInt(v)); } catch (Exception ignored) {} break;
                    case "micBoost":  try { micBoost = clampBoost(Integer.parseInt(v)); } catch (Exception ignored) {} break;
                    case "rangeTiles": try { rangeTiles = VoiceMath.clampRange(Integer.parseInt(v)); } catch (Exception ignored) {} break;
                    case "globalVoice": globalVoice = Boolean.parseBoolean(v); break;
                    case "showIcon": showIcon = Boolean.parseBoolean(v); break;
                    case "openMic": openMic = Boolean.parseBoolean(v); break;
                    case "micThreshold": try { micThreshold = VoiceMath.clampThreshold(Integer.parseInt(v)); } catch (Exception ignored) {} break;
                    case "showSpeakerList": showSpeakerList = Boolean.parseBoolean(v); break;
                    case "micDevice": micDevice = v.isEmpty() ? null : v; break;
                    default: break;
                }
            }
            System.out.println("[VoiceChat] config loaded (enabled=" + enabled
                    + " volume=" + volume + " mic=" + (micDevice == null ? "default" : micDevice) + ")");
        } catch (Exception e) {
            System.out.println("[VoiceChat] config load failed: " + e);
        }
    }

    public static void save() {
        try (BufferedWriter w = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file()), StandardCharsets.UTF_8))) {
            w.write("enabled=" + enabled);       w.newLine();
            w.write("volume=" + volume);         w.newLine();
            w.write("micBoost=" + micBoost);     w.newLine();
            w.write("rangeTiles=" + rangeTiles); w.newLine();
            w.write("globalVoice=" + globalVoice); w.newLine();
            w.write("showIcon=" + showIcon);     w.newLine();
            w.write("openMic=" + openMic);       w.newLine();
            w.write("micThreshold=" + micThreshold); w.newLine();
            w.write("showSpeakerList=" + showSpeakerList); w.newLine();
            w.write("micDevice=" + (micDevice == null ? "" : micDevice)); w.newLine();
        } catch (Exception e) {
            System.out.println("[VoiceChat] config save failed: " + e);
        }
    }

    public static int clampVol(int v) { return v < 0 ? 0 : (v > 200 ? 200 : v); }
    public static int clampBoost(int v) { return v < 100 ? 100 : (v > 400 ? 400 : v); }

    /** Playback multiplier from the volume percent. */
    public static float gain() { return volume / 100f; }

    /** Capture multiplier from the mic boost percent. */
    public static float boostGain() { return micBoost / 100f; }
}
