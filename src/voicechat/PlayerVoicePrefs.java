package voicechat;


import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-player playback settings: mute flag and volume multiplier, set from the
 * scoreboard (TAB) and applied client-side when their frames arrive.
 *
 * Keyed by the player's authentication id (their Steam id), not the slot: slots
 * are reassigned every session, the auth id is stable, so muting someone sticks
 * across reconnects. Muting is purely local - nothing is sent to the server and
 * the other player is never told.
 *
 * Stored in voicechat-players.cfg, one line per player: {@code <auth>=<volume>,<muted>}.
 * Only non-default entries are written, so the file stays small and readable.
 */
public final class PlayerVoicePrefs {
    private static final Map<Long, Integer> volumes = new ConcurrentHashMap<>();
    private static final Set<Long> muted = ConcurrentHashMap.newKeySet();

    private PlayerVoicePrefs() {}

    /** Same cfg directory as the main config; see Config.clientFile. */
    private static File file() {
        return Config.clientFile("voicechat-players.cfg");
    }

    /** 0 is "no player" (unauthenticated / not resolved yet) and is never stored. */
    private static boolean valid(long auth) { return auth != 0L; }

    public static boolean isMuted(long auth) {
        return valid(auth) && muted.contains(auth);
    }

    public static void setMuted(long auth, boolean value) {
        if (!valid(auth)) return;
        if (value) muted.add(auth); else muted.remove(auth);
        save();
    }

    /** Returns the new state, for the caller to reflect immediately. */
    public static boolean toggleMuted(long auth) {
        boolean next = !isMuted(auth);
        setMuted(auth, next);
        return next;
    }

    /** Per-player volume percent; defaults to 100 for anyone never touched. */
    public static int volume(long auth) {
        if (!valid(auth)) return VoiceMath.DEFAULT_PLAYER_VOLUME;
        Integer v = volumes.get(auth);
        return v == null ? VoiceMath.DEFAULT_PLAYER_VOLUME : v;
    }

    public static void setVolume(long auth, int percent) {
        if (!valid(auth)) return;
        int v = VoiceMath.clampPlayerVolume(percent);
        if (v == VoiceMath.DEFAULT_PLAYER_VOLUME) volumes.remove(auth);
        else volumes.put(auth, v);
        save();
    }

    /** Playback multiplier for this player: 0 when muted. */
    public static float gain(long auth) {
        if (!valid(auth)) return 1f;
        if (isMuted(auth)) return 0f;
        return volume(auth) / 100f;
    }

    public static void load() {
        volumes.clear();
        muted.clear();
        File f = file();
        if (!f.exists()) return;
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                int eq = line.indexOf('=');
                if (eq < 0) continue;
                try {
                    long auth = Long.parseLong(line.substring(0, eq).trim());
                    String[] parts = line.substring(eq + 1).trim().split(",");
                    int vol = VoiceMath.clampPlayerVolume(Integer.parseInt(parts[0].trim()));
                    boolean isMuted = parts.length > 1 && Boolean.parseBoolean(parts[1].trim());
                    if (!valid(auth)) continue;
                    if (vol != VoiceMath.DEFAULT_PLAYER_VOLUME) volumes.put(auth, vol);
                    if (isMuted) muted.add(auth);
                } catch (Exception ignored) {}
            }
            System.out.println("[VoiceChat] player prefs loaded ("
                    + muted.size() + " muted, " + volumes.size() + " custom volumes)");
        } catch (Exception e) {
            System.out.println("[VoiceChat] player prefs load failed: " + e);
        }
    }

    public static void save() {
        try (BufferedWriter w = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file()), StandardCharsets.UTF_8))) {
            java.util.HashSet<Long> all = new java.util.HashSet<>(volumes.keySet());
            all.addAll(muted);
            for (Long auth : all) {
                w.write(auth + "=" + volume(auth) + "," + isMuted(auth));
                w.newLine();
            }
        } catch (Exception e) {
            System.out.println("[VoiceChat] player prefs save failed: " + e);
        }
    }
}
