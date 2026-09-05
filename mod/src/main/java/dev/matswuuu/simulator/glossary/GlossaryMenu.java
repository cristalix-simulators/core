package dev.matswuuu.simulator.glossary;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.element.selector.Switcher;
import gg.cristalix.enginex.event.element.SwitcherUpdateEvent;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class GlossaryMenu extends AbstractMenu {

    private final Map<String, GlossaryPage> pages = new LinkedHashMap<>();
    private final List<String> categoryIds = new ArrayList<>();

    private Switcher categorySwitcher;
    private GlossaryPage activePage;

    public GlossaryMenu() {
        categorySwitcher();
        getRootElement()
                .addChild(categorySwitcher);
    }

    public void categorySwitcher() {
        this.categorySwitcher = new Switcher("");
        categorySwitcher.registerEvent(SwitcherUpdateEvent.class,
                event -> switchPage(categoryIds.get(event.getIndex())));
    }

    public void setCategories(Map<String, String> categories) {
        categoryIds.clear();
        pages.clear();

        for (Map.Entry<String, String> entry : categories.entrySet()) {
            GlossaryPage page = new GlossaryPage(entry.getKey());
            page.setEnabled(false);
            pages.put(entry.getKey(), page);
            categoryIds.add(entry.getKey());
            getRootElement().addChild(page);
        }

        List<String> names = new ArrayList<>(categories.values());
        categorySwitcher.setNames(names);
        categorySwitcher.setSize(new V3(1244, 38));

        double sizeX = categorySwitcher.getSizeX() / categorySwitcher.getSwitcherElements().size();
        categorySwitcher.getSwitcherElements().forEach(element -> element.setSizeX(sizeX));
        categorySwitcher.setSelectedInstant(0, true);
        setHeader("Глоссарий");
    }

    private void switchPage(String categoryId) {
        GlossaryPage page = pages.get(categoryId);
        if (page == null || page == activePage) {
            return;
        }

        if (activePage != null) {
            activePage.setEnabled(false);
        }
        activePage = page;
        page.setEnabled(true);
        page.loadInitial();
    }

}