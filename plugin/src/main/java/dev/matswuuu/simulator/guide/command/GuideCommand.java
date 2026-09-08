package dev.matswuuu.simulator.guide.command;

import dev.matswuuu.simulator.guide.GuideMenu;
import dev.matswuuu.simulator.guide.GuideService;
import ru.cristalix.core.commander.BukkitCommand;

public class GuideCommand extends BukkitCommand {

    public GuideCommand(GuideService guideService, GuideMenu guideMenu) {
        super("guide");
        addSubCommand(new StartGuideCommand(guideService));
        addSubCommand(new SkipGuideCommand(guideService));
        addSubCommand(new MenuGuideCommand(guideMenu));
    }

}
