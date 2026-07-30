package voicechat;

/**
 * Pure, deterministic audio + proximity math. No game classes, no I/O.
 * Everything here is unit-tested by test/VoiceMathTest.java.
 */
public final class VoiceMath {
    // --- audio format ---
    public static final int   SAMPLE_RATE   = 16000;            // Hz, mono voice
    public static final int   FRAME_SAMPLES = SAMPLE_RATE / 50; // 20 ms = 320 samples
    public static final int   FRAME_BYTES   = FRAME_SAMPLES * 2;// 16-bit mono
    public static final int   MAX_FRAME_BYTES = 4096;           // server-side abuse guard

    // --- world / proximity ---
    public static final float TILE               = 32f; // Necesse world units per tile
    public static final int   DEFAULT_RANGE_TILES = 18; // silence beyond this radius
    public static final int   MIN_RANGE_TILES     = 6;
    public static final int   MAX_RANGE_TILES     = 64;
    /** Fraction of the max range that stays at full volume. */
    public static final float FULL_RANGE_FRACTION = 0.3f;

    // --- open mic (voice activation) gate ---
    public static final int  MIN_THRESHOLD_PCT     = 0;
    public static final int  MAX_THRESHOLD_PCT     = 50;
    public static final int  DEFAULT_THRESHOLD_PCT = 6;
    /** Keep transmitting this long after the level drops, so word tails survive. */
    public static final long GATE_HANGOVER_MS = 350;

    private VoiceMath() {}

    public static int clampThreshold(int pct) {
        return pct < MIN_THRESHOLD_PCT ? MIN_THRESHOLD_PCT
             : (pct > MAX_THRESHOLD_PCT ? MAX_THRESHOLD_PCT : pct);
    }

    /** RMS of a 16-bit little-endian MONO frame, normalized to 0..1. */
    public static float rms(byte[] mono) {
        if (mono == null || mono.length < 2) return 0f;
        int n = mono.length / 2;
        double sum = 0;
        for (int i = 0; i < n; i++) {
            int s = (short) ((mono[i * 2] & 0xFF) | (mono[i * 2 + 1] << 8));
            double v = s / 32768.0;
            sum += v * v;
        }
        return (float) Math.sqrt(sum / n);
    }

    /** RMS as an integer percent 0..100, for the UI level meter. */
    public static int levelPercent(float rms) {
        int p = Math.round(rms * 100f);
        return p < 0 ? 0 : (p > 100 ? 100 : p);
    }

    /** True when the frame is loud enough to open the voice-activation gate. */
    public static boolean aboveThreshold(float rms, int thresholdPct) {
        return rms * 100f >= clampThreshold(thresholdPct);
    }

    /**
     * Gate state with hangover: open while loud, and for GATE_HANGOVER_MS after
     * the last loud frame. msSinceAbove is measured from that last loud frame.
     */
    public static boolean gateOpen(boolean above, long msSinceAbove) {
        return above || msSinceAbove < GATE_HANGOVER_MS;
    }

    /**
     * The whole per-frame send decision, as a pure function of the capture state.
     * Push-to-talk is a manual override that always wins, so holding the key works
     * even with open mic armed and the gate shut.
     */
    public static boolean shouldSend(boolean pttHeld, boolean openMic, boolean above, long msSinceAbove) {
        return pttHeld || (openMic && gateOpen(above, msSinceAbove));
    }

    // --- playback jitter buffer ---
    /**
     * Frames to bank before playback starts (4 x 20 ms = 80 ms of cushion).
     * Without a cushion the output line is written to the instant each frame
     * arrives, so it sits near empty and every network hiccup drains it dry -
     * which is heard as stuttering.
     */
    public static final int PREROLL_FRAMES = 4;

    /**
     * Whether a speaker belongs in the HUD "who is talking" list.
     *
     * The list means "who I can hear": audible people are listed, and so are
     * people muted on purpose (so you can see they are talking at you), but never
     * anyone out of earshot, and never anyone silenced merely by a volume slider
     * sitting at zero.
     */
    public static boolean shouldList(boolean inRange, boolean audible, boolean muted) {
        return inRange && (audible || muted);
    }

    // --- per-player volume (scoreboard control) ---
    public static final int MIN_PLAYER_VOLUME     = 0;
    public static final int MAX_PLAYER_VOLUME     = 200;
    public static final int DEFAULT_PLAYER_VOLUME = 100;
    /** Clicks snap to this step, so dragging lands on round numbers. */
    public static final int PLAYER_VOLUME_STEP    = 5;

    public static int clampPlayerVolume(int pct) {
        return pct < MIN_PLAYER_VOLUME ? MIN_PLAYER_VOLUME
             : (pct > MAX_PLAYER_VOLUME ? MAX_PLAYER_VOLUME : pct);
    }

    /**
     * Volume for a click at `offset` pixels into a `barWidth`-wide bar, snapped
     * to PLAYER_VOLUME_STEP. Clicking the far left gives 0 (silent), the far
     * right gives MAX_PLAYER_VOLUME.
     */
    public static int volumeFromBarClick(int offset, int barWidth) {
        if (barWidth <= 0) return DEFAULT_PLAYER_VOLUME;
        float frac = offset / (float) barWidth;
        int raw = Math.round(frac * MAX_PLAYER_VOLUME);
        int snapped = Math.round(raw / (float) PLAYER_VOLUME_STEP) * PLAYER_VOLUME_STEP;
        return clampPlayerVolume(snapped);
    }

    /** Filled pixels of the volume bar for a given percent. */
    public static int barFillWidth(int volumePct, int barWidth) {
        if (barWidth <= 0) return 0;
        int v = clampPlayerVolume(volumePct);
        return Math.round(barWidth * (v / (float) MAX_PLAYER_VOLUME));
    }

    /** True when playback may run: either already flowing, or the cushion is full. */
    public static boolean playbackReady(boolean priming, int queuedFrames) {
        return !priming || queuedFrames >= PREROLL_FRAMES;
    }

    /**
     * The output line has drained completely, i.e. we underran and the next write
     * lands on an empty buffer. `available` is the line's writable free space.
     */
    public static boolean lineDry(int available, int bufferSize) {
        return bufferSize > 0 && available >= bufferSize;
    }

    public static int clampRange(int tiles) {
        return tiles < MIN_RANGE_TILES ? MIN_RANGE_TILES
             : (tiles > MAX_RANGE_TILES ? MAX_RANGE_TILES : tiles);
    }

    /** Distance in tiles between two world-pixel positions. */
    public static float distanceTiles(float ax, float ay, float bx, float by) {
        float dx = (ax - bx) / TILE, dy = (ay - by) / TILE;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    /** Linear distance falloff for a given max range: 1.0 near, 0.0 at/after maxTiles. */
    public static float attenuation(float distTiles, float maxTiles) {
        float full = maxTiles * FULL_RANGE_FRACTION;
        if (distTiles <= full)     return 1f;
        if (distTiles >= maxTiles) return 0f;
        return 1f - (distTiles - full) / (maxTiles - full);
    }

    /** Stereo pan in [-1,1] from horizontal offset (speaker relative to listener). */
    public static float pan(float speakerX, float listenerX, float maxTiles) {
        float p = ((speakerX - listenerX) / TILE) / maxTiles;
        return Math.max(-1f, Math.min(1f, p));
    }

    /**
     * Balance panning law: center (pan=0) keeps both channels at full gain,
     * panning right attenuates the left channel and vice-versa.
     * Returns {leftGain, rightGain}.
     */
    public static float[] channelGains(float gain, float pan) {
        float l = gain * (pan > 0 ? 1f - pan : 1f);
        float r = gain * (pan < 0 ? 1f + pan : 1f);
        return new float[] { l, r };
    }

    /** Convert a 16-bit little-endian MONO frame to stereo with per-channel gain. */
    public static byte[] toStereo(byte[] mono, float lGain, float rGain) {
        int n = mono.length / 2;
        byte[] out = new byte[n * 4];
        for (int i = 0; i < n; i++) {
            int s = (short) ((mono[i * 2] & 0xFF) | (mono[i * 2 + 1] << 8));
            int l = clamp16((int) (s * lGain));
            int r = clamp16((int) (s * rGain));
            out[i * 4]     = (byte) (l & 0xFF);
            out[i * 4 + 1] = (byte) ((l >> 8) & 0xFF);
            out[i * 4 + 2] = (byte) (r & 0xFF);
            out[i * 4 + 3] = (byte) ((r >> 8) & 0xFF);
        }
        return out;
    }

    /** Amplify a 16-bit little-endian MONO frame in place by gain, with clipping. */
    public static void amplify(byte[] mono, float gain) {
        if (gain == 1f) return;
        for (int i = 0; i + 1 < mono.length; i += 2) {
            int s = (short) ((mono[i] & 0xFF) | (mono[i + 1] << 8));
            int v = clamp16((int) (s * gain));
            mono[i]     = (byte) (v & 0xFF);
            mono[i + 1] = (byte) ((v >> 8) & 0xFF);
        }
    }

    static int clamp16(int v) {
        return v > 32767 ? 32767 : (v < -32768 ? -32768 : v);
    }
}
