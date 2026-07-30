package voicechat;

import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;
import necesse.engine.util.LevelIdentifier;
import necesse.entity.mobs.PlayerMob;

/**
 * One 20 ms voice frame.
 *
 * Client -> server: pcm only (slot/coords ignored, server never trusts them).
 * Server -> client: server stamps the authoritative speaker slot + world position,
 *                   then relays to every other client on the same level in range.
 */
public class PacketVoice extends Packet {
    public int slot;
    public float x, y;
    public int range;      // authoritative speaking range in tiles (server -> client)
    public boolean global; // server -> client: global mode, ignore distance
    public byte[] pcm;

    /** Reconstruction constructor used by the packet registry. */
    public PacketVoice(byte[] data) {
        super(data);
        PacketReader r = new PacketReader(this);
        slot = r.getNextInt();
        x = r.getNextFloat();
        y = r.getNextFloat();
        range = r.getNextInt();
        global = r.getNextBoolean();
        int n = r.getNextInt();
        if (n < 0 || n > VoiceMath.MAX_FRAME_BYTES) n = 0;
        pcm = n > 0 ? r.getNextBytes(n) : new byte[0];
    }

    /** Send constructor. */
    public PacketVoice(int slot, float x, float y, int range, boolean global, byte[] pcm) {
        this.slot = slot;
        this.x = x;
        this.y = y;
        this.range = range;
        this.global = global;
        this.pcm = pcm;
        PacketWriter w = new PacketWriter(this);
        w.putNextInt(slot);
        w.putNextFloat(x);
        w.putNextFloat(y);
        w.putNextInt(range);
        w.putNextBoolean(global);
        w.putNextInt(pcm.length);
        w.putNextBytes(pcm);
    }

    @Override
    public void processClient(NetworkPacket p, Client client) {
        if (pcm == null || pcm.length == 0) return;
        VoiceEngine.get().onReceive(slot, x, y, range, global, pcm, client);
    }

    @Override
    public void processServer(NetworkPacket p, Server server, ServerClient client) {
        if (pcm == null || pcm.length == 0 || pcm.length > VoiceMath.MAX_FRAME_BYTES) return;
        PlayerMob pm = client.playerMob;
        if (pm == null) return;

        boolean global = Config.globalVoice;
        int rangeTiles = VoiceMath.clampRange(Config.rangeTiles);
        float sx = pm.x, sy = pm.y;

        // Authoritative slot + position + range/global stamped by the server (anti-spoof).
        PacketVoice relay = new PacketVoice(client.slot, sx, sy, rangeTiles, global, pcm);

        if (global) {
            // Everyone hears everyone, any level, any distance.
            for (ServerClient other : server.getClients()) {
                if (other == client || other.playerMob == null) continue;
                other.sendPacket(relay);
            }
            return;
        }

        LevelIdentifier lvl = client.getLevelIdentifier();
        if (lvl == null) return;
        float maxPix = rangeTiles * VoiceMath.TILE;
        float maxSq = maxPix * maxPix;
        for (ServerClient other : server.getClients()) {
            if (other == client || other.playerMob == null) continue;
            if (!other.isSamePlace(lvl)) continue;
            float dx = other.playerMob.x - sx, dy = other.playerMob.y - sy;
            if (dx * dx + dy * dy > maxSq) continue;
            other.sendPacket(relay);
        }
    }
}
