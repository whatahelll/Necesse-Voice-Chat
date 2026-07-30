package voicechat;

import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.engine.network.client.ClientClient;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.forms.components.lists.FormScoreboardList;
import net.bytebuddy.asm.Advice;

/**
 * Draws the mute + volume control into every scoreboard (TAB) row, after the
 * game has drawn the nickname and latency bars.
 *
 * The row's ClientClient is a private field of ScoreElement; @Advice.FieldValue
 * reads it directly because the advice is inlined into that class, so private
 * access is legal and costs nothing per frame.
 */
@ModMethodPatch(target = FormScoreboardList.ScoreElement.class, name = "draw",
        arguments = { FormScoreboardList.class, TickManager.class, PlayerMob.class, int.class })
public class ScoreboardDrawPatch {
    @Advice.OnMethodExit
    public static void onExit(@Advice.This Object element,
                              @Advice.Argument(0) FormScoreboardList list,
                              @Advice.FieldValue("player") ClientClient player) {
        try {
            necesse.engine.input.InputEvent move = null;
            if (element instanceof necesse.gfx.forms.components.lists.FormListElement) {
                move = ((necesse.gfx.forms.components.lists.FormListElement<?>) element).getMoveEvent();
            }
            ScoreboardVoiceControl.draw(list, player, move);
        } catch (Throwable ignored) {}
    }
}
