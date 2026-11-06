package dev.matswuuu.simulator.settings.persistence;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import lombok.Data;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type"
)
@Data
public class PlayerSettingsDocument<T extends SimulatorPlayerSettings> {

    private boolean hidePlayers = true;
    private boolean hidePinnedQuestsOnNotifications = true;
    private boolean hideDecorativeBlocks;
    private boolean hideDecorativeNpc;
    private boolean disableNpcModel;
    private boolean hideHints;
    private SimulatorPlayerSettings.Hide auras = SimulatorPlayerSettings.Hide.NONE;
    private SimulatorPlayerSettings.Hide pets = SimulatorPlayerSettings.Hide.NONE;
    private double speedMultiplier = 1;

    public PlayerSettingsDocument() {

    }

    public PlayerSettingsDocument<T> write(T settings) {
        setHidePlayers(settings.isHidePlayers());
        setHidePinnedQuestsOnNotifications(settings.isHidePinnedQuestsOnNotifications());
        setHideDecorativeBlocks(settings.isHideDecorativeBlocks());
        setHideDecorativeNpc(settings.isHideDecorativeNpc());
        setDisableNpcModel(settings.isDisableNpcModel());
        setHideHints(settings.isHideHints());
        setAuras(settings.getAuras());
        setPets(settings.getPets());
        setSpeedMultiplier(settings.getSpeedMultiplier());
        return this;
    }

    @SuppressWarnings("unchecked")
    public T read(SimulatorPlayer simulatorPlayer) {
        T settings = (T) simulatorPlayer.createSettings();
        settings.setHidePlayers(isHidePlayers());
        settings.setHidePinnedQuestsOnNotifications(isHidePinnedQuestsOnNotifications());
        settings.setHideDecorativeBlocks(isHideDecorativeBlocks());
        settings.setHideDecorativeNpc(isHideDecorativeNpc());
        settings.setDisableNpcModel(isDisableNpcModel());
        settings.setHideHints(isHideHints());
        settings.setAuras(getAuras());
        settings.setPets(getPets());
        settings.setSpeedMultiplier(getSpeedMultiplier());
        return settings;
    }

}
