package dev.matswuuu.simulator.admin;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.matswuuu.message.JsonUtils;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.xdark.clientapi.entity.FakeEntityArmorStand;
import dev.xdark.clientapi.event.chat.ChatSend;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.element.screen.type.GuiScreenResize;
import gg.cristalix.enginex.math.MutableV3;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.WorldContext;
import gg.cristalix.enginex.util.TextUtil;

import java.util.Arrays;
import java.util.List;

public class ModelPreviewer implements Bean {

    private static final String PREFIX = ".";
    private FakeEntityArmorStand entity;
    private ModelDisplay modelDisplay = new ModelDisplay();
    private WorldBedrockModel bbModel;

    @Override
    public void init() {
        Enginex.registerEvent(ChatSend.class, event -> {
            String message = event.getMessage();
            if (!message.startsWith(PREFIX)) return;

            String[] parts = message.split(" ");
            String commandName = parts[0].substring(1);

            try {
                switch (commandName) {
                    case "help":
                        event.setCancelled(true);
                        printHelp();
                        break;
                    case "spawn":
                        event.setCancelled(true);
                        String path = parts[1];
                        spawnModel(path);
                        break;
                    case "menu":
                        event.setCancelled(true);
                        openMenu(parts[1]);
                        break;
                    case "texture":
                        event.setCancelled(true);
                        String texture = parts[1];
                        setTexture(texture);
                        break;
                    case "animation":
                        event.setCancelled(true);
                        String animation = parts[1];
                        setAnimation(animation);
                        break;
                    case "basesize":
                        event.setCancelled(true);
                        double baseSize = Double.parseDouble(parts[1]);
                        setBaseSize(baseSize);
                        break;
                    case "pos":
                        event.setCancelled(true);
                        double posX = Double.parseDouble(parts[1]);
                        double posY = Double.parseDouble(parts[2]);
                        setPos(posX, posY);
                        break;
                    case "rotation":
                        event.setCancelled(true);
                        double x = Double.parseDouble(parts[1]);
                        double y = Double.parseDouble(parts[2]);
                        double z = Double.parseDouble(parts[3]);
                        setRotation(x, y, z);
                        break;
                    case "scale":
                        event.setCancelled(true);
                        double scale = Double.parseDouble(parts[1]);
                        setScale(scale);
                        break;
                    case "info":
                        event.setCancelled(true);
                        printModelInfo();
                        break;
                }
            } catch (Exception e) {
                Enginex.sendChatMessage(e.getMessage());
            }
        });
    }

    private void spawnModel(String path) {
        if (entity != null) {
            entity.remove();
        }
        if (bbModel != null) {
            WorldContext.remove(bbModel);
        }

        MutableV3 pos = Enginex.getGameSettings().getInterpolatedPlayerPos();

        entity = Enginex.getClientApi().entityProvider().newFakeArmorStand(Enginex.getWorld());
        entity.setSize(5, 5);
        bbModel = new WorldBedrockModel(path);
        bbModel.setPos(new V3(pos).add(5, 0, 5));

        modelDisplay = new ModelDisplay();
        modelDisplay.setPath(path);
        entity.teleport(pos.getX(), pos.getY(), pos.getZ());
        entity.updateCustomNbt(nbt -> nbt.put("bedrockModel2", path));
        entity.spawn();

        WorldContext.add(bbModel);
    }

    private void openMenu(String path) {
        List<V3> sizes = Arrays.asList(new V3(48, 48), new V3(64, 64), new V3(96, 96), new V3(128, 128));

        modelDisplay.setPath(path);
        HorizontalLayout layout = new HorizontalLayout()
                .setSpacing(28)
                .setInset(28)
                .setColor(Palette.BLACK)
                .setOriginAndAlign(Relative.CENTER);

        for (V3 size : sizes) {
            CompoundDisplay display = new CompoundDisplay()
                    .setSize(size)
                    .setModel(modelDisplay);

            VerticalLayout displayLayout = new VerticalLayout()
                    .setOutlineColor(Palette.RED)
                    .setOriginAndAlign(Relative.CENTER)
                    .addChild(display);

            Text sizeText = new Text(size.getX() + "x" + size.getY());
            VerticalLayout layout2 = new VerticalLayout()
                    .setSpacing(8)
                    .setOriginAndAlign(Relative.CENTER)
                    .addChild(displayLayout, sizeText);

            layout.addChild(layout2);
        }

        GuiScreenResize<?> menu = new GuiScreenResize<>(new VerticalLayout());
        menu.getRootElement().addChild(layout);
        menu.open();
    }

    private void setTexture(String texture) {
        if (entity != null) {
            entity.updateCustomNbt(nbt -> nbt.put("bedrockTexture", texture));
        }
        bbModel.setTexture(texture);
        modelDisplay.setTexturePath(texture);
    }

    private void setAnimation(String animation) {
        if (entity != null) {
            entity.updateCustomNbt(nbt -> nbt.put("animation", animation));
        }
        if (bbModel != null) {
            bbModel.setAnimation(animation);
        }
        modelDisplay.setAnimation(animation);
    }

    private void setBaseSize(double baseSize) {
        modelDisplay.setBaseSize(baseSize);
    }

    private void setPos(double x, double y) {
        modelDisplay.setPos(new double[]{x, y});
    }

    private void setRotation(double x, double y, double z) {
        if (entity != null) {
            entity.setYaw((float) x - 180);
            entity.setPitch((float) y - 180);
        }
        if (bbModel != null) {
            bbModel.setRotation(new V3(x, y, z));
        }
        modelDisplay.setRotation(new double[]{x, y, z});
    }

    private void setScale(double scale) {
        if (entity != null) {
            entity.scale(scale, scale, scale);
        }
        if (bbModel != null) {
            bbModel.setScale(scale);
        }
        modelDisplay.setScale((float) scale);
    }

    private void printHelp() {
        Enginex.sendChatMessage(PREFIX + TextUtil.getLocalizedText(SimulatorI18n.ADMIN_HELP_SPAWN));
        Enginex.sendChatMessage(PREFIX + TextUtil.getLocalizedText(SimulatorI18n.ADMIN_HELP_MENU));
        Enginex.sendChatMessage(PREFIX + TextUtil.getLocalizedText(SimulatorI18n.ADMIN_HELP_TEXTURE));
        Enginex.sendChatMessage(PREFIX + TextUtil.getLocalizedText(SimulatorI18n.ADMIN_HELP_ANIMATION));
        Enginex.sendChatMessage(PREFIX + TextUtil.getLocalizedText(SimulatorI18n.ADMIN_HELP_ROTATION));
        Enginex.sendChatMessage(PREFIX + TextUtil.getLocalizedText(SimulatorI18n.ADMIN_HELP_BASE_SIZE));
        Enginex.sendChatMessage(PREFIX + TextUtil.getLocalizedText(SimulatorI18n.ADMIN_HELP_POS));
        Enginex.sendChatMessage(PREFIX + TextUtil.getLocalizedText(SimulatorI18n.ADMIN_HELP_SCALE));
        Enginex.sendChatMessage(PREFIX + TextUtil.getLocalizedText(SimulatorI18n.ADMIN_HELP_INFO));
        Enginex.sendChatMessage(PREFIX + TextUtil.getLocalizedText(SimulatorI18n.ADMIN_HELP_HELP));
    }

    private JsonArray toArray(double[] array) {
        JsonArray jsonArray = new JsonArray();
        for (double v : array) {
            jsonArray.add(v);
        }
        return jsonArray;
    }

    private void printModelInfo() {
        JsonObject json = new JsonObject();
        json.addProperty("path", modelDisplay.getPath());
        json.addProperty("texturePath", modelDisplay.getTexturePath());
        json.addProperty("animation", modelDisplay.getAnimation());
        json.addProperty("scale", modelDisplay.getScale());
        json.addProperty("baseSize", modelDisplay.getBaseSize());
        json.add("pos", toArray(modelDisplay.getPos()));
        json.add("rotation", toArray(modelDisplay.getRotation()));

        String prettyJson = JsonUtils.PRETTY_GSON.toJson(json);
        for (String s : prettyJson.split("\n")) {
            Enginex.sendChatMessage("§k" + s);
        }
        Enginex.log("\n" + prettyJson + "\n");
    }

}
