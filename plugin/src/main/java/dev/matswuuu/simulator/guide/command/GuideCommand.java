package dev.matswuuu.simulator.guide.command;

import dev.matswuuu.simulator.guide.GuideService;
import ru.cristalix.core.commander.BukkitCommand;

public class GuideCommand extends BukkitCommand {

    public GuideCommand(GuideService guideService) {
        super("guide");
        addSubCommand(new StartGuideCommand(guideService));
        addSubCommand(new SkipGuideCommand(guideService));
    }

}
