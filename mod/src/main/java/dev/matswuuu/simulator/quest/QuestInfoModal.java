package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.number.BigNumber;

import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.menu.AbstractModal;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestData;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.Reward;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.reward.RewardDescription;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.simple.SimpleAnimation;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.mask.Mask;
import gg.cristalix.enginex.event.HoverEvent;
import gg.cristalix.enginex.event.element.LayoutRescaleEvent;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.List;

public class QuestInfoModal extends AbstractModal {

    private static final double WIDTH = 450;

    private static final String PIN_GLYPH = "\uE40E";
    private static final String UNPIN_GLYPH = "\uE40F";
    private static final String PIN_TOOLTIP = SimulatorI18n.of(SimulatorI18n.QUEST_TOOLTIP_PIN);
    private static final String UNPIN_TOOLTIP = SimulatorI18n.of(SimulatorI18n.QUEST_TOOLTIP_UNPIN);

    private final QuestMenuManager manager;
    private final VerticalLayout requirementLayout;
    private final HorizontalLayout rewardLayout;
    private final Text pinText;
    /** The quest on screen, so a pin click knows what to toggle. Set in {@link #setData}. */
    private String currentQuestId;

    public QuestInfoModal(QuestMenuManager manager) {
        this.manager = manager;
        this.requirementLayout = new VerticalLayout();
        this.rewardLayout = new HorizontalLayout()
                .setSpacing(10);

        // The glyph says which action is available, unlike the HUD card where unpinning disables
        // the whole card: here both states are live actions, so the glyph stays clickable either
        // way. Enablement is reserved for whether a HUD card exists at all, which setData decides.
        this.pinText = new Text(UNPIN_GLYPH)
                .setColor(AbstractMenu.TEXT_PRIMARY)
                .setPos(new V3(-14, 0))
                .setOriginAndAlign(Relative.RIGHT);
        // One-arg setTooltip on purpose: the two-arg overload's boolean is isTooltipChatScreenOnly,
        // so passing true hides the tooltip everywhere except while the chat screen is open. This
        // mirrors QuestHudElement#unpinText.
        pinText.setTooltip(UNPIN_TOOLTIP);
        pinText.registerEvent(MouseLeftClickEvent.class,
                event -> onPinClick(currentQuestId));
        // The two directions use different easings on purpose: the out curve is the one for
        // appearing and the in curve the one for returning, so the way back does not replay the
        // entrance timing backwards — which is what a single shared curve would do.
        pinText.registerEvent(HoverEvent.class, event -> {
            boolean hover = event.isHover();
            SimpleAnimation.playColor(
                    pinText,
                    hover ? AbstractMenu.TEXT_HOVER : AbstractMenu.TEXT_PRIMARY,
                    Animation.DEFAULT_ANIMATION_SPEED,
                    hover ? Animation.DEFAULT_OUT_ANIMATION : Animation.DEFAULT_IN_ANIMATION
            );
        });

        Mask requirementMask = new Mask()
                .setOutlineColor(AbstractMenu.outlineColor(AbstractMenu.BACKGROUND_COLOR))
                .addChild(requirementLayout);
        requirementLayout.registerEvent(LayoutRescaleEvent.class,
                event -> requirementMask.setSize(requirementLayout.getSize()));

        VerticalLayout layout = new VerticalLayout()
                .setInset(14)
                .setSpacing(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(
                        AbstractMenu.getBlock(SimulatorI18n.of(SimulatorI18n.QUEST_REQUIREMENTS), WIDTH, requirementMask),
                        AbstractMenu.getBlock(SimulatorI18n.of(SimulatorI18n.QUEST_REWARDS_COMPLETION), WIDTH, rewardLayout)
                );
        root.addChild(layout);
    }

    /**
     * Fills the modal with a quest. Both blocks are rebuilt from scratch, so the one instance
     * the menu keeps can be reopened on a different quest without carrying anything over.
     */
    public void setData(QuestData quest) {
        setRequirements(quest.getRequirements());
        setRewards(quest.getRewards());
        setHeader(quest.getDisplayName());

        this.currentQuestId = quest.getId();
        // setHeader swaps in a brand new Header and detaches the previous one from root, so the pin
        // control has to go onto the new header's background to be on screen: exactly once, and not
        // left parented to an element nobody renders any more.
        header.getBackgroundCarved().addChild(pinText);
        updatePin(quest.getId());
        // A card exists on the HUD only for a quest the player holds, whose requirements resolved,
        // and which they have not finished — so the pin control is live only in that case. The
        // resolved half is not redundant with the rest: the placeholder the server substitutes for a
        // quest whose requirements it could not resolve (QuestMenu#toPlaceholderQuestData) sends an
        // empty list, which QuestData#isCompleted reads as unfinished, while QuestHudProvider#snapshot
        // throws on that same quest and HudService#collect drops the whole quest-hud entry for it. A
        // pin control left enabled there is a live click that changes nothing and persists an id the
        // player cannot clear. QuestDefinition#requirements is @NotEmpty, so non-empty is exactly
        // "resolved".
        List<RequirementData> requirements = quest.getRequirements();
        pinText.setEnabled(quest.isAccepted()
                && requirements != null
                && !requirements.isEmpty()
                && !quest.isCompleted());
    }

    /**
     * Pins or unpins, then re-reads: the toggle lives in the manager, so this element cannot know the
     * new state without asking.
     */
    private void onPinClick(String questId) {
        manager.togglePin(questId);
        updatePin(questId);
    }

    private void updatePin(String questId) {
        boolean pinned = manager.isPinned(questId);
        // A pinned quest offers unpin and an unpinned one offers pin, so the glyph and the tooltip
        // read from the same boolean: the glyph says which action is available, and the tooltip
        // spells it out.
        pinText.setValue(pinned ? UNPIN_GLYPH : PIN_GLYPH);
        pinText.setTooltip(pinned ? UNPIN_TOOLTIP : PIN_TOOLTIP);
    }

    private void setRequirements(List<RequirementData> requirements) {
        requirementLayout.clearChildren();
        for (RequirementData requirement : requirements) {
            int index = requirementLayout.getChildCount();

            RequirementDescription description = requirement.getDescription();
            Text keyText = new Text(description.getDisplayName())
                    .setPos(new V3(14, 0))
                    .setOriginAndAlign(Relative.LEFT);
            Text valueText = new Text(requirement.getProgressText())
                    .setPos(new V3(-14, 0))
                    .setOriginAndAlign(Relative.RIGHT);

            double labelWidth = Math.max(1, (WIDTH - 28 - valueText.getScaledSizeX() - 14) / 2);
            keyText.setClientAutoSkip(labelWidth);

            Rectangle entry = new Rectangle()
                    .setSize(new V3(WIDTH, Math.max(32, keyText.getScaledSizeY() + 14)))
                    .setColor(index % 2 == 0 ? AbstractMenu.ROW_BACKGROUND : AbstractMenu.ROW_BACKGROUND_ALTERNATE)
                    .addChild(keyText, valueText);
            requirementLayout.addChild(entry);
        }
    }

    private void setRewards(List<Reward> rewards) {
        rewardLayout.clearChildren();
        for (Reward reward : rewards) {
            CarvedRectangle icon = rewardIcon(reward);
            RewardDescription description = reward.getDescription();
            Tooltip.add(icon, () -> Tooltip.update(
                    description.getDisplayName(),
                    description.getEffectiveLore(),
                    description.getDescription()
            ));
            rewardLayout.addChild(icon);
        }
    }

    static CarvedRectangle rewardIcon(Reward reward) {
        CompoundDisplay display = new CompoundDisplay()
                .setSize(new V3(48, 48))
                .setOriginAndAlign(Relative.CENTER)
                .apply(reward.getDisplay());
        CarvedRectangle icon = new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(64, 64))
                .addChild(display);
        BigNumber quantity = reward.getQuantity();
        if (quantity != null && quantity.greaterThan(1)) {
            icon.addChild(new Text("x" + quantity.getFormatted())
                    .setScale(0.8)
                    .setShadow(true)
                    .setInteractive(false)
                    .setOriginAndAlign(Relative.BOTTOM_RIGHT)
                    .setPos(new V3(-4, -4)));
        }
        return icon;
    }

}
