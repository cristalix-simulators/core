package dev.matswuuu.simulator.jackson;

import dev.matswuuu.config.bukkit.itemstack.ItemStackDeserializer;
import dev.matswuuu.config.bukkit.vector.VectorDeserializer;
import dev.matswuuu.config.json.StringArrayToStringDeserializer;
import dev.matswuuu.config.wada.addons.donate.mixin.*;
import dev.matswuuu.config.wada.color.ColorDeserializer;
import dev.matswuuu.message.serializer.json.ItemStackJsonSerializer;
import dev.matswuuu.simulator.AppModule;
import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.awakening.AwakeningProtectionCatalyst;
import dev.matswuuu.simulator.awakening.AwakeningTargetData;
import dev.matswuuu.simulator.awakening.persistent.AwakeningProtectionCatalystDocument;
import dev.matswuuu.simulator.core.realm.RealmIdDeserializer;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectMixin;
import dev.matswuuu.simulator.game.aura.persistent.AuraDocument;
import dev.matswuuu.simulator.game.booster.StatBoosterItem;
import dev.matswuuu.simulator.game.booster.config.BoosterItemDefinition;
import dev.matswuuu.simulator.game.booster.config.BoosterItemDefinitionMixin;
import dev.matswuuu.simulator.game.booster.persistent.StatBoosterItemDocument;
import dev.matswuuu.simulator.game.perk.Perk;
import dev.matswuuu.simulator.game.perk.VipPerk;
import dev.matswuuu.simulator.game.pet.persistent.PetDocument;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.game.resource.persistent.GameResourceDocument;
import dev.matswuuu.simulator.lootbox.LootBoxOptionMixin;
import dev.matswuuu.simulator.lootbox.option.LootBoxOption;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.reward.RewardMixin;
import dev.matswuuu.simulator.stat.*;
import dev.matswuuu.simulator.stat.config.StatDefinition;
import dev.matswuuu.simulator.stat.config.StatDefinitionMixin;
import dev.matswuuu.simulator.stat.persistent.FlatStatDocument;
import dev.matswuuu.simulator.stat.persistent.PercentStatDocument;
import dev.matswuuu.simulator.stat.range.StatRange;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.VisualObjectDataMixin;
import dev.matswuuu.simulator.visual.beam.GuardianBeamData;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.DisplayMixin;
import dev.matswuuu.simulator.visual.donate.DonateButtonData;
import dev.matswuuu.simulator.visual.text.WorldTextData;
import dev.matswuuu.simulator.visual.tutorial.TutorialButtonData;
import dev.matswuuu.simulator.visual.worlddisplay.WorldDisplayData;
import dev.matswuuu.simulator.visual.display.item.BukkitItemDisplay;
import dev.matswuuu.simulator.world.WorldEntity;
import dev.matswuuu.simulator.world.WorldEntityMixin;
import dev.matswuuu.wada.menu.donate.data.DonateCategoryData;
import dev.matswuuu.wada.menu.donate.data.DonateSettings;
import dev.matswuuu.wada.menu.donate.data.amount.ItemAmount;
import dev.matswuuu.wada.menu.donate.data.item.DonateItemData;
import dev.matswuuu.wada.menu.donate.data.price.ItemPrice;
import gg.cristalix.wada.color.Color;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import ru.cristalix.core.item.ItemStackSerializer;
import ru.cristalix.core.realm.RealmId;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.jsontype.NamedType;
import tools.jackson.databind.module.SimpleModule;

import java.util.function.Consumer;

public class ObjectMapperModule implements AppModule {

    private JsonMapper.Builder builder = JsonMapper.builder();

    public ObjectMapperModule() {
        configure(b -> {
            SimpleModule module = new SimpleModule();
            module.setSerializerModifier(new BackingFieldSerializerModifier());
            module.addDeserializer(String.class, new StringArrayToStringDeserializer());
            module.addSerializer(BigNumber.class, new BidNumberSerializer());
            module.addDeserializer(BigNumber.class, new BidNumberDeserializer());
            module.addSerializer(ItemStack.class, new ItemStackJsonSerializer());
            module.addDeserializer(RealmId.class, new RealmIdDeserializer());
            module.addDeserializer(Color.class, new ColorDeserializer());
            module.addDeserializer(Vector.class, new VectorDeserializer());
            module.addDeserializer(ItemStack.class, new ItemStackDeserializer());
            b.addModule(module);

            b.addMixIn(Display.class, DisplayMixin.class);

            b.addMixIn(GameObject.class, GameObjectMixin.class);
            b.addMixIn(BoosterItemDefinition.class, BoosterItemDefinitionMixin.class);
            b.addMixIn(Stat.class, StatMixin.class);
            b.addMixIn(StatRange.class, StatRangeMixin.class);
            b.addMixIn(StatDefinition.class, StatDefinitionMixin.class);

            b.addMixIn(LootBoxOption.class, LootBoxOptionMixin.class);
            b.addMixIn(VisualObjectData.class, VisualObjectDataMixin.class);
            b.addMixIn(WorldEntity.class, WorldEntityMixin.class);
            b.addMixIn(Reward.class, RewardMixin.class);

            b.addMixIn(dev.matswuuu.wada.visual.display.Display.class, dev.matswuuu.config.wada.addons.donate.mixin.DisplayMixin.class);
            b.addMixIn(ItemAmount.class, ItemAmountMixin.class);
            b.addMixIn(ItemPrice.class, ItemPriceMixin.class);
            b.addMixIn(DonateItemData.class, DonateItemDataMixin.class);
            b.addMixIn(DonateCategoryData.class, DonateCategoryDataMixin.class);
            b.addMixIn(DonateSettings.class, DonateSettingsMixin.class);

            b.registerSubtypes(
                    new NamedType(BukkitItemDisplay.class, BukkitItemDisplay.TYPE),

                    new NamedType(DonateButtonData.class, DonateButtonData.TYPE),
                    new NamedType(WorldTextData.class, WorldTextData.TYPE),
                    new NamedType(TutorialButtonData.class, TutorialButtonData.TYPE),
                    new NamedType(GuardianBeamData.class, GuardianBeamData.TYPE),
                    new NamedType(AwakeningTargetData.class, AwakeningTargetData.TYPE),
                    new NamedType(WorldDisplayData.class, WorldDisplayData.TYPE),

                    new NamedType(GameResource.class, GameResource.TYPE),
                    new NamedType(Aura.class, Aura.TYPE),
                    new NamedType(Pet.class, Pet.TYPE),
                    new NamedType(Perk.class, Perk.TYPE),
                    new NamedType(VipPerk.class, VipPerk.TYPE),
                    new NamedType(StatBoosterItem.class, StatBoosterItem.TYPE),
                    new NamedType(AwakeningProtectionCatalyst.class, AwakeningProtectionCatalyst.TYPE),

                    new NamedType(FlatStatDocument.class, FlatStat.TYPE),
                    new NamedType(PercentStatDocument.class, PercentStat.TYPE),
                    new NamedType(GameResourceDocument.class, GameResource.TYPE),
                    new NamedType(AuraDocument.class, Aura.TYPE),
                    new NamedType(PetDocument.class, Pet.TYPE),
                    new NamedType(StatBoosterItemDocument.class, StatBoosterItem.TYPE),
                    new NamedType(AwakeningProtectionCatalystDocument.class, AwakeningProtectionCatalyst.TYPE)
            );
        });
    }

    public ObjectMapperModule configure(Consumer<JsonMapper.Builder> configurer) {
        if (builder == null) {
            throw new IllegalStateException("json mapper is already initialized");
        }
        configurer.accept(builder);
        return this;
    }

    public JsonMapper buildMapper() {
        JsonMapper jsonMapper = builder.build();
        builder = null;
        return jsonMapper;
    }

}
