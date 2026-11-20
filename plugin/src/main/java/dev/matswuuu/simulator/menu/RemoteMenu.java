package dev.matswuuu.simulator.menu;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.wada.WadaAddons;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.common.menu.icon.AbstractIcon;
import gg.cristalix.wada.component.menu.selection.common.Selection;
import gg.cristalix.wada.component.menu.selection.common.SelectionButton;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class RemoteMenu {

    private final Map<String, RemoteMenuEntry> entries = new LinkedHashMap<>();

    public void register(RemoteMenuEntry entry) {
        Objects.requireNonNull(entry, "entry");
        if (entries.containsKey(entry.id())) {
            throw new IllegalStateException("Duplicate remote menu entry: %s".formatted(entry.id()));
        }
        entries.put(entry.id(), entry);
    }

    public Collection<RemoteMenuEntry> getEntries() {
        return Collections.unmodifiableCollection(entries.values());
    }

    public void open(SimulatorPlayer simulatorPlayer) {
        if (!simulatorPlayer.isVip()) {
            WadaAddons.get().getMenuManager().getDonateMenu()
                    .openItem("subscription-7d", simulatorPlayer.getPlayer());
            return;
        }

        List<SelectionButton> buttons = entries.values().stream()
                .filter(entry -> entry.availability().test(simulatorPlayer))
                .map(this::toButton)
                .toList();

        Selection selection = Selection.builder()
                .title(SimulatorI18n.of(SimulatorI18n.MENU_REMOTE_TITLE))
                .buttons(buttons)
                .build();

        Wada.get().getMenuManager().open(selection, simulatorPlayer.getPlayer());
    }

    public void openSubmenu(SimulatorPlayer simulatorPlayer,
                            String title,
                            Collection<RemoteMenuEntry> submenuEntries) {
        List<SelectionButton> buttons = submenuEntries.stream()
                .filter(entry -> entry.availability().test(simulatorPlayer))
                .map(this::toButton)
                .toList();

        Selection selection = Selection.builder()
                .title(title)
                .buttons(buttons)
                .build();

        Wada.get().getMenuManager().open(selection, simulatorPlayer.getPlayer());
    }

    private SelectionButton toButton(RemoteMenuEntry entry) {
        SelectionButton.Builder builder = SelectionButton.builder()
                .headerText(entry.headerText())
                .subText(entry.subText())
                .overlayLabel(entry.overlayLabel());

        if (entry.tooltip() != null && !entry.tooltip().isBlank()) {
            builder.tooltip(entry.tooltip());
        }
        if (entry.icon() != null) {
            builder.icon(entry.icon());
        }

        builder.onPlayerClick((player, _, _) -> {
            SimulatorPlayer target = SimulatorPlayer.get(player.getUniqueId());
            if (target != null) {
                entry.opener().accept(target);
            }
        });

        return builder.build();
    }

    public record RemoteMenuEntry(
            String id,
            String headerText,
            String subText,
            String tooltip,
            String overlayLabel,
            AbstractIcon icon,
            Predicate<SimulatorPlayer> availability,
            Consumer<SimulatorPlayer> opener
    ) {

        public RemoteMenuEntry {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(opener, "opener");
            if (headerText == null) headerText = "";
            if (subText == null) subText = "";
            if (tooltip == null) tooltip = "";
            if (overlayLabel == null) overlayLabel = "";
            if (availability == null) availability = _ -> true;
        }

        public RemoteMenuEntry(String id,
                               String headerText,
                               String subText,
                               Consumer<SimulatorPlayer> opener) {
            this(id, headerText, subText, "", "", null, null, opener);
        }

        public RemoteMenuEntry(String id,
                               String headerText,
                               String subText,
                               Predicate<SimulatorPlayer> availability,
                               Consumer<SimulatorPlayer> opener) {
            this(id, headerText, subText, "", "", null, availability, opener);
        }

        public RemoteMenuEntry(String id,
                               String headerText,
                               String subText,
                               String tooltip,
                               AbstractIcon icon,
                               Consumer<SimulatorPlayer> opener) {
            this(id, headerText, subText, tooltip, "", icon, null, opener);
        }

    }

}
