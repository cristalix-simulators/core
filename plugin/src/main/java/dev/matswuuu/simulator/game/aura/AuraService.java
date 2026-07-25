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
        IAuraManager auraManager = Wada.get().getAuraManager();

        Player player = auraPlayer.getPlayer();
        auraManager.removeEntityAura(player.getEntityId());

        if (selected) {
            TextureDisplay display = (TextureDisplay) aura.getTextureDisplay();
            AuraTexture texture = Optional.ofNullable(AuraTexture.getByName(display.getPath()))
                    .orElseGet(() -> new AuraTexture(display.getPath(), display.getHash()));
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
