package voicechat;

import necesse.engine.GlobalData;
import necesse.engine.network.client.Client;
import necesse.entity.mobs.PlayerMob;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.Mixer;
import javax.sound.sampled.TargetDataLine;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client-side voice engine. Captures the mic while push-to-talk is held and
 * ships frames to the server; plays back relayed frames with distance
 * attenuation + stereo panning relative to the local player.
 *
 * Never runs audio on a dedicated server (guarded by GlobalData.isServer()).
 */
public class VoiceEngine {
    private static VoiceEngine INSTANCE;

    public static synchronized VoiceEngine get() {
        if (INSTANCE == null) INSTANCE = new VoiceEngine();
        return INSTANCE;
    }

    private final AudioFormat monoFmt =
            new AudioFormat(VoiceMath.SAMPLE_RATE, 16, 1, true, false);
    private final ConcurrentHashMap<Integer, SpeakerChannel> channels = new ConcurrentHashMap<>();

    private volatile Client client;
    private volatile boolean pttDown;   // push-to-talk key held this tick
    private volatile boolean canTalk;   // local player exists and is alive
    private volatile int mySlot = -1;   // local player slot, for the speaking marker
    private volatile float micLevel;    // last measured RMS, 0..1 (0 when mic is closed)
    private volatile long monitorUntil; // settings panel is showing the level meter until this ms
    private volatile boolean running;
    private volatile boolean deviceDirty;
    private TargetDataLine mic;
    private Thread captureThread;

    /** The live client, or null outside a game. Used by the HUD speaker list. */
    public Client client() { return client; }

    /** Last measured microphone level as 0..100, for the settings meter. */
    public int micLevelPercent() { return VoiceMath.levelPercent(micLevel); }

    /**
     * Called every frame the settings panel is drawn: keeps the mic open (and the
     * level meter alive) for a short while. A deadline instead of a flag, so the
     * mic always closes on its own if the panel goes away for any reason.
     */
    public void pokeMonitor() { monitorUntil = System.currentTimeMillis() + MONITOR_GRACE_MS; }

    private static final long MONITOR_GRACE_MS = 500;

    /** Called every client tick from the Client.tick() patch. */
    public void onClientTick(Client c) {
        this.client = c;
        if (GlobalData.isServer()) return;

        PlayerMob me = c != null ? c.getPlayer() : null;
        boolean alive = me != null && !me.removed() && me.getHealth() > 0;
        this.canTalk = alive;
        this.mySlot = alive ? me.getPlayerSlot() : -1;
        this.pttDown = VoiceMod.PTT != null && VoiceMod.PTT.isDown();

        VoiceMod.tickUI();
        ensureCapture();

        long now = System.currentTimeMillis();
        channels.forEach((k, ch) -> {
            if (ch.isIdle(now)) { ch.close(); channels.remove(k); }
        });
        VoiceOverlay.reap();
    }

    /** Start the capture thread once; the thread owns the mic line lifecycle. */
    private synchronized void ensureCapture() {
        if (running || GlobalData.isServer()) return;
        running = true;
        captureThread = new Thread(this::captureLoop, "VoiceChat-Capture");
        captureThread.setDaemon(true);
        captureThread.start();
    }

    /**
     * Owns the mic line. Reads 20 ms frames whenever anything needs the mic
     * (push-to-talk held, open mic armed, or the settings meter is showing) and
     * decides per frame whether to ship it:
     *
     *   push-to-talk held        -> always send (manual override, even in open mic)
     *   open mic + gate open     -> send (RMS over threshold, plus hangover)
     *   otherwise                -> measure only, send nothing
     */
    private void captureLoop() {
        byte[] buf = new byte[VoiceMath.FRAME_BYTES];
        boolean micStarted = false;
        long lastAbove = 0L;
        mic = openMicLine();
        while (running) {
            if (deviceDirty) {
                deviceDirty = false;
                closeMic();
                micStarted = false;
                mic = openMicLine();
            }

            boolean voiceOn = Config.enabled && canTalk;
            boolean wantPtt = voiceOn && pttDown;
            boolean wantOpen = voiceOn && Config.openMic;
            boolean monitor = System.currentTimeMillis() < monitorUntil;
            boolean needMic = wantPtt || wantOpen || monitor;

            if (needMic && mic != null) {
                if (!micStarted) { mic.flush(); mic.start(); micStarted = true; lastAbove = 0L; }
                int off = 0;
                while (off < buf.length) {
                    int r = mic.read(buf, off, buf.length - off);
                    if (r <= 0) break;
                    off += r;
                }
                if (off == buf.length) {
                    byte[] frame = buf.clone();
                    VoiceMath.amplify(frame, Config.boostGain());

                    // Level is measured AFTER boost, so the meter and the gate
                    // both reflect what the others would actually hear.
                    float level = VoiceMath.rms(frame);
                    micLevel = level;

                    long now = System.currentTimeMillis();
                    boolean above = VoiceMath.aboveThreshold(level, Config.micThreshold);
                    if (above) lastAbove = now;
                    long msSinceAbove = lastAbove == 0L ? Long.MAX_VALUE : now - lastAbove;

                    if (VoiceMath.shouldSend(wantPtt, wantOpen, above, msSinceAbove)) send(frame);
                }
            } else {
                if (micStarted && mic != null) { mic.stop(); mic.flush(); micStarted = false; }
                micLevel = 0f;
                lastAbove = 0L;
                try { Thread.sleep(15); } catch (InterruptedException e) { break; }
            }
        }
        closeMic();
    }

    /** Ship one boosted frame and light up our own speaking indicator. */
    private void send(byte[] frame) {
        Client c = client;
        if (c == null || c.network == null) return;
        try { c.network.sendPacket(new PacketVoice(-1, 0f, 0f, 0, false, frame)); }
        catch (Exception ignored) { return; }
        VoiceOverlay.mark(mySlot);
    }

    private TargetDataLine openMicLine() {
        DataLine.Info info = new DataLine.Info(TargetDataLine.class, monoFmt);
        try {
            String dev = Config.micDevice;
            if (dev != null && !dev.isEmpty()) {
                for (Mixer.Info mi : AudioSystem.getMixerInfo()) {
                    if (mi.getName().equals(dev)) {
                        Mixer m = AudioSystem.getMixer(mi);
                        if (m.isLineSupported(info)) {
                            TargetDataLine l = (TargetDataLine) m.getLine(info);
                            l.open(monoFmt, VoiceMath.FRAME_BYTES * 8);
                            System.out.println("[VoiceChat] mic opened: " + dev);
                            return l;
                        }
                    }
                }
                System.out.println("[VoiceChat] mic '" + dev + "' unavailable, using default");
            }
            if (!AudioSystem.isLineSupported(info)) {
                System.out.println("[VoiceChat] no compatible mic; capture disabled");
                return null;
            }
            TargetDataLine l = (TargetDataLine) AudioSystem.getLine(info);
            l.open(monoFmt, VoiceMath.FRAME_BYTES * 8);
            System.out.println("[VoiceChat] mic opened: system default (" + VoiceMath.SAMPLE_RATE + "Hz)");
            return l;
        } catch (Exception e) {
            System.out.println("[VoiceChat] mic open failed: " + e);
            return null;
        }
    }

    private void closeMic() {
        if (mic != null) {
            try { mic.stop(); mic.close(); } catch (Exception ignored) {}
            mic = null;
        }
    }

    /** Change input device from the config UI; capture thread reopens on next loop. */
    public void setDevice(String deviceName) {
        Config.micDevice = deviceName;
        Config.save();
        deviceDirty = true;
    }

    /** Input mixers that can supply our capture format, by display name. */
    public static List<String> listInputDevices() {
        ArrayList<String> out = new ArrayList<>();
        AudioFormat fmt = new AudioFormat(VoiceMath.SAMPLE_RATE, 16, 1, true, false);
        DataLine.Info info = new DataLine.Info(TargetDataLine.class, fmt);
        for (Mixer.Info mi : AudioSystem.getMixerInfo()) {
            try {
                Mixer m = AudioSystem.getMixer(mi);
                if (m.isLineSupported(info) && !out.contains(mi.getName())) out.add(mi.getName());
            } catch (Exception ignored) {}
        }
        return out;
    }

    /** Called from PacketVoice.processClient for each relayed frame. */
    public void onReceive(int slot, float x, float y, int range, boolean global, byte[] pcm, Client c) {
        if (GlobalData.isServer()) return;

        // Distance first: the server only relays to people in range, but the client
        // recomputes attenuation against its OWN copy of the positions, so there is a
        // thin band at the edge where a frame arrives already inaudible.
        float distanceGain, pan;
        PlayerMob me = c != null ? c.getPlayer() : null;
        if (global || me == null) {
            // Global mode (or no local player yet): full volume, centered.
            distanceGain = 1f;
            pan = 0f;
        } else {
            float maxTiles = VoiceMath.clampRange(range > 0 ? range : VoiceMath.DEFAULT_RANGE_TILES);
            float dist = VoiceMath.distanceTiles(x, y, me.x, me.y);
            distanceGain = VoiceMath.attenuation(dist, maxTiles);
            pan = VoiceMath.pan(x, me.x, maxTiles);
        }

        long auth = authOf(c, slot);
        boolean muted = PlayerVoicePrefs.isMuted(auth);
        float gain = distanceGain * Config.gain() * PlayerVoicePrefs.gain(auth);

        // The HUD list must mean "who I can hear". Someone silenced by a volume
        // slider is not listed; someone I deliberately muted is, so I know they are
        // talking at me. Nobody out of earshot is listed either way.
        if (VoiceMath.shouldList(distanceGain > 0f, gain > 0f, muted)) VoiceOverlay.mark(slot);

        if (gain <= 0f) return;

        float[] g = VoiceMath.channelGains(gain, pan);
        byte[] stereo = VoiceMath.toStereo(pcm, g[0], g[1]);
        channels.computeIfAbsent(slot, k -> new SpeakerChannel()).enqueue(stereo);
    }

    /** Authentication id behind a player slot, or 0 when it can't be resolved. */
    public static long authOf(Client c, int slot) {
        if (c == null || slot < 0) return 0L;
        try {
            necesse.engine.network.client.ClientClient cc = c.getClient(slot);
            return cc == null ? 0L : cc.authentication;
        } catch (Throwable t) {
            return 0L;
        }
    }

    public void shutdown() {
        running = false;
        if (captureThread != null) captureThread.interrupt();
        closeMic();
        channels.values().forEach(SpeakerChannel::close);
        channels.clear();
    }
}
