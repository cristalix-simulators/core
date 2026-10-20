package dev.matswuuu.simulator;

import com.google.gson.JsonObject;
import dev.matswuuu.message.JsonUtils;
import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.xdark.clientapi.io.ClientPath;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.JavaMod;
import gg.cristalix.enginex.transfer.ModTransfer;
import lombok.Getter;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.util.HashMap;
import java.util.Map;

public abstract class Mod extends JavaMod {

    private static ClientPath DATA_PATH;
    private static Mod INSTANCE;
    private final Map<Class<?>, Bean> beans = new HashMap<>();

    @Getter
    private JsonObject data;

    public Mod() {

    }

    @SuppressWarnings("unchecked")
    public static <T extends Mod> T get() {
        return (T) INSTANCE;
    }

    public abstract String getBindCategory();

    protected <T extends Bean> T registerBean(T bean) {
        beans.put(bean.getClass(), bean);
        return bean;
    }

    @SuppressWarnings("unchecked")
    public <T extends Bean> T getBean(Class<T> beanClass) {
        return (T) beans.get(beanClass);
    }

    private void initBeans() {
        for (Bean bean : beans.values()) {
            bean.init();
        }
    }

    private void destroyBeans() {
        for (Bean bean : beans.values()) {
            bean.destroy();
        }
    }

    private void loadData() {
        try (BufferedReader reader = DATA_PATH.openBufferedReader()) {
            this.data = JsonUtils.GSON.fromJson(reader, JsonObject.class);
        } catch (Exception e) {
            LoggerUtils.error("Failed to load client data. Falling back to default data", e);
            this.data = new JsonObject();
        }

        LoggerUtils.debug("Loaded client data %s", JsonUtils.PRETTY_GSON.toJson(data));
    }

    private void saveData() {
        try (BufferedWriter writer = DATA_PATH.openBufferedWriter()) {
            String string = JsonUtils.GSON.toJson(data);
            writer.write(string);
            LoggerUtils.debug("Saved client data %s", JsonUtils.PRETTY_GSON.toJson(data));
        } catch (Exception e) {
            LoggerUtils.error("Failed to save client data", e);
        }
    }

    protected void registerBeans() {

    }

    protected void registerBinds() {
    }

    public void init() {

    }

    @Override
    public void onLoad() {
        INSTANCE = this;
        DATA_PATH = ClientPath.of(Enginex.getModName() + "-data.json");
        onDisable.add(0, this::destroyBeans);
        registerBinds();
    }

    @Override
    public void asyncOnLoad() {
        try {
            loadData();

            registerBeans();
            initBeans();
            init();

            onDisable.add(this::saveData);

            SimulatorTexture.reload();
            new ModTransfer()
                    .writeString("simulator-mod")
                    .send("sim:mod-loaded");
        } catch (Exception e) {
            Enginex.sendChatMessage(Enginex.getClientApi().languageManager().getCurrentLocale()
                    .formatMessage(SimulatorI18n.of(SimulatorI18n.MOD_LOAD_ERROR)));
            LoggerUtils.error("Unexpected error occurred during mod load", e);
        }
    }

}
