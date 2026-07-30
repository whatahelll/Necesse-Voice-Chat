package voicechat;

import necesse.engine.GameAuth;
import necesse.engine.modLoader.annotations.ModMethodPatch;
import net.bytebuddy.asm.Advice;

/**
 * TEST AID (inert by default). When the JVM is started with
 * {@code -Dnecesse.altauth=<number>}, this overrides the Steam authentication id
 * for THIS process so a second client on the same Steam account can join the
 * same server (the server rejects duplicate auth as "already playing").
 *
 * No flag set -> no effect, normal identity. The tagged client becomes a
 * separate character keyed by the alt id.
 */
@ModMethodPatch(target = GameAuth.class, name = "getAuthentication", arguments = {})
public class AltAuthPatch {
    @Advice.OnMethodExit
    public static void onExit(@Advice.Return(readOnly = false) long ret) {
        long alt = VoiceMod.altAuth();
        if (alt != 0L) ret = alt;
    }
}
