package voicechat;

import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.engine.network.client.Client;
import net.bytebuddy.asm.Advice;

/**
 * Injects a call at the end of Client.tick() to drive push-to-talk state,
 * mic capture, and playback channel reaping on the game thread.
 */
@ModMethodPatch(target = Client.class, name = "tick", arguments = {})
public class ClientTickPatch {
    @Advice.OnMethodExit
    public static void onExit(@Advice.This Client client) {
        try {
            VoiceEngine.get().onClientTick(client);
        } catch (Throwable ignored) {}
    }
}
