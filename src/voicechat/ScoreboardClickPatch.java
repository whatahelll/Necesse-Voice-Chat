package voicechat;

import necesse.engine.input.InputEvent;
import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.engine.network.client.ClientClient;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.forms.components.lists.FormScoreboardList;
import net.bytebuddy.asm.Advice;

/**
 * Handles clicks on the mute icon / volume bar in a scoreboard row.
 *
 * The event arrives in row-local coordinates: FormGeneralList remaps it with
 * InputEvent.OffsetHudEvent before calling onClick, the same way the game's own
 * latency-bar hover test relies on.
 */
@ModMethodPatch(target = FormScoreboardList.ScoreElement.class, name = "onClick",
        arguments = { FormScoreboardList.class, int.class, InputEvent.class, PlayerMob.class })
public class ScoreboardClickPatch {
    @Advice.OnMethodExit
    public static void onExit(@Advice.Argument(0) FormScoreboardList list,
                              @Advice.Argument(2) InputEvent event,
                              @Advice.FieldValue("player") ClientClient player) {
        try {
            if (ScoreboardVoiceControl.onClick(list, player, event)) event.use();
        } catch (Throwable ignored) {}
    }
}
