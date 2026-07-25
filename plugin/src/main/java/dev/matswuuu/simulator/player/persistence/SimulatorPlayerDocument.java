package dev.matswuuu.simulator.player.persistence;

import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.game.aura.persistent.AuraDocument;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.game.resource.persistent.GameResourceDocument;
import dev.matswuuu.simulator.lootbox.persistent.PlayerLootBoxStoreDocument;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.game.pet.persistent.PetDocument;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.Data;

import java.util.*;
import java.util.stream.Collectors;

@Data
public abstract class SimulatorPlayerDocument<T extends SimulatorPlayer> {

    private UUID id;
    private Map<String, Integer> purchasedDonate = new HashMap<>();
    private Set<GameResourceDocument> resources = new HashSet<>();
    private List<AuraDocument> auras = new ArrayList<>();
    private List<PetDocument> pets = new ArrayList<>();
    private PlayerLootBoxStoreDocument lootBoxStore;

    protected abstract T createPlayer(UUID playerId);

    public void write(T simulatorPlayer) {
        setId(simulatorPlayer.getId());
        setPurchasedDonate(simulatorPlayer.getPurchasedDonate());
        setAuras(simulatorPlayer.getAuras().stream()
                .map(GameObjectDocument::<Aura, AuraDocument>from)
                .toList());
        setPets(simulatorPlayer.getPets().stream()
                .map(GameObjectDocument::<Pet, PetDocument>from)
                .toList());
        setResources(simulatorPlayer.getResources().values().stream()
                .map(GameObjectDocument::<GameResource, GameResourceDocument>from)
                .collect(Collectors.toSet()));
        setLootBoxStore(PlayerLootBoxStoreDocument.from(simulatorPlayer.getLootBoxStore()));
    }

    public T read() {
        T simulatorPlayer = createPlayer(id);
        simulatorPlayer.setPurchasedDonate(purchasedDonate);
        simulatorPlayer.setResources(resources.stream()
                .collect(Collectors.toMap(GameResourceDocument::getName, GameResourceDocument::to)));
        simulatorPlayer.setAuras(auras.stream()
                .map(AuraDocument::to)
                .collect(Collectors.toList()));
        simulatorPlayer.setPets(pets.stream()
                .map(PetDocument::to)
                .collect(Collectors.toList()));
        if (lootBoxStore != null) {
            simulatorPlayer.setLootBoxStore(PlayerLootBoxStoreDocument.to(lootBoxStore));
        }
        return simulatorPlayer;
    }

}
