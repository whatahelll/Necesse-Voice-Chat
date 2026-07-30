package voicechat;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Playback for one remote speaker: its own stereo output line + a small jitter
 * queue drained on a dedicated thread. The OS mixer sums concurrent channels.
 */
public class SpeakerChannel {
    private static final AudioFormat STEREO =
            new AudioFormat(VoiceMath.SAMPLE_RATE, 16, 2, true, false);

    private final BlockingQueue<byte[]> queue = new LinkedBlockingQueue<>(64);
    private SourceDataLine line;
    private Thread thread;
    private volatile boolean open;
    private volatile long lastActivity = System.currentTimeMillis();
    private volatile int underruns;

    SpeakerChannel() {
        try {
            DataLine.Info info = new DataLine.Info(SourceDataLine.class, STEREO);
            line = (SourceDataLine) AudioSystem.getLine(info);
            line.open(STEREO, VoiceMath.FRAME_BYTES * 2 * 8);
            line.start();
            open = true;
            thread = new Thread(this::loop, "VoiceChat-Play");
            thread.setDaemon(true);
            thread.start();
        } catch (Exception e) {
            System.out.println("[VoiceChat] playback init failed: " + e);
            open = false;
        }
    }

    /** Queue an already gain/pan-applied stereo frame. Drops oldest on overflow. */
    void enqueue(byte[] stereo) {
        if (!open) return;
        lastActivity = System.currentTimeMillis();
        if (!queue.offer(stereo)) {
            queue.poll();
            queue.offer(stereo);
        }
    }

    /**
     * Drains the queue into the output line, keeping a cushion of buffered audio
     * in front of the playback cursor.
     *
     * The cushion is the whole point: the sender produces 20 ms frames at a steady
     * rate but they arrive jittery (network + server tick), while the line consumes
     * at a fixed rate. Writing each frame the moment it lands keeps the line near
     * empty, so any late frame drains it and you hear a stutter. So: bank
     * PREROLL_FRAMES before starting, and whenever the line does run dry, rebuild
     * the cushion instead of limping along empty.
     */
    private void loop() {
        boolean priming = true;
        while (open) {
            try {
                if (!priming && VoiceMath.lineDry(line.available(), line.getBufferSize())) {
                    priming = true;
                    underruns++;
                }
                if (!VoiceMath.playbackReady(priming, queue.size())) {
                    Thread.sleep(5);
                    continue;
                }
                priming = false;

                byte[] f = queue.poll(200, TimeUnit.MILLISECONDS);
                if (f == null) { priming = true; continue; } // speaker stopped: re-arm
                line.write(f, 0, f.length);
            } catch (InterruptedException e) {
                break;
            } catch (Exception e) {
                break;
            }
        }
    }

    /** Times the line drained mid-speech. Non-zero means jitter is outrunning the cushion. */
    int underruns() { return underruns; }

    boolean isIdle(long now) {
        return now - lastActivity > 3000 && queue.isEmpty();
    }

    void close() {
        // Logged once per channel teardown (3 s after a speaker goes quiet), so the
        // game log says whether stuttering was the cushion draining or something else.
        if (underruns > 0) System.out.println("[VoiceChat] playback underruns: " + underruns);
        open = false;
        if (thread != null) thread.interrupt();
        if (line != null) {
            try { line.stop(); line.flush(); line.close(); } catch (Exception ignored) {}
        }
    }
}
