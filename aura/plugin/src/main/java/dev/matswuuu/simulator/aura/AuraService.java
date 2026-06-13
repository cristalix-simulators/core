package dev.matswuuu.simulator.aura;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.visual.TextureDisplay;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.aura.IAuraManager;
import gg.cristalix.wada.component.aura.data.AuraAnimation;
import gg.cristalix.wada.component.aura.data.AuraTexture;
import org.bukkit.entity.Player;

public class AuraService {

    public void setSelected(AuraPlayer auraPlayer,
                            Aura aura,
                            boolean selected) {
        IAuraManager auraManager = Wada.get().getAuraManager();

        Player player = auraPlayer.getPlayer();
        auraManager.removeEntityAura(player.getEntityId());

        if (selected) {
            TextureDisplay display = aura.getTextureDisplay();
            AuraTexture texture = new AuraTexture(display.getPath(), display.getHash());
            gg.cristalix.wada.component.aura.data.Aura visualAura = gg.cristalix.wada.component.aura.data.Aura.builder()
                    .entity(player)
                    .texture(texture)
                    .build();
            auraManager.add(visualAura);
        }
    }

    public void setLocked(AuraPlayer auraPlayer,
                          Aura aura,
                          boolean locked) {

    }

}
