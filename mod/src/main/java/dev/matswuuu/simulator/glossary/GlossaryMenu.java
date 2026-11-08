package dev.matswuuu.simulator.glossary;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import gg.cristalix.enginex.element.selector.Switcher;
import gg.cristalix.enginex.event.element.SwitcherUpdateEvent;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class GlossaryMenu extends AbstractMenu {

    private final Map<String, GlossaryPage> pages = new LinkedHashMap<>();
    private final Map<String, Function<String, GlossaryPage>> pageFactories = new LinkedHashMap<>();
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

    public void registerPage(String categoryId, Function<String, GlossaryPage> factory) {
        pageFactories.put(categoryId, factory);
    }

    public void setCategories(Map<String, String> categories) {
        setCategories(categories, null, null);
    }

    /**
     * Rebuilds the pages and opens {@code category} with {@code selectedObject} selected. An unknown
     * or {@code null} category opens the first one.
     */
    public void setCategories(Map<String, String> categories, String category, String selectedObject) {
        removePages();
        activePage = null;

        for (Map.Entry<String, String> entry : categories.entrySet()) {
            Function<String, GlossaryPage> factory = pageFactories.get(entry.getKey());
            GlossaryPage page = factory == null
                    ? new GlossaryPage(entry.getKey())
                    : factory.apply(entry.getKey());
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

        GlossaryPage initialPage = category == null ? null : pages.get(category);
        if (initialPage != null) {
            initialPage.setInitialSelection(selectedObject);
        }
        categorySwitcher.setSelectedInstant(initialPage == null ? 0 : categoryIds.indexOf(category), true);
        setHeader(SimulatorI18n.of(SimulatorI18n.GLOSSARY_TITLE));
    }

    private void removePages() {
        for (GlossaryPage page : pages.values()) {
            getRootElement().removeChild(page);
        }
        pages.clear();
        categoryIds.clear();
    }

    private void switchPage(String categoryId) {
        GlossaryPage page = pages.get(categoryId);
        if (activePage != null) {
            activePage.setEnabled(false);
        }
        activePage = page;
        page.setEnabled(true);
        page.loadInitial();
    }

}