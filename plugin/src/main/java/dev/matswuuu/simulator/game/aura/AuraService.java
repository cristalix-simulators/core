package dev.matswuuu.simulator.game.aura;

import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.aura.IAuraManager;
import gg.cristalix.wada.component.aura.data.AuraTexture;
import org.bukkit.entity.Player;

import java.util.Optional;

public class AuraService {

    public void setSelected(AuraPlayer auraPlayer,
                            Aura aura,
                            boolean selected) {
        aura.setSelected(selected);

        Player player = auraPlayer.getPlayer();
        IAuraManager auraManager = Wada.get().getAuraManager();
        auraManager.removeEntityAura(player.getEntityId());

        if (selected) {
            auraPlayer.setActiveAura(aura);

            TextureDisplay display = aura.getTextureDisplay();
            var visualAura = gg.cristalix.wada.component.aura.data.Aura.builder()
                    .entity(player)
                    .texture(new AuraTexture(display.getPath(), display.getHash()))
                    .bindOnlyToPlayer(true)
                    .build();
            auraManager.add(visualAura);
        } else {
            auraPlayer.setActiveAura(null);
        }
    }

    public void setLocked(AuraPlayer auraPlayer, Aura aura, boolean locked) {
        aura.setLocked(locked);
    }

}
