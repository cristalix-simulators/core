package dev.matswuuu.simulator;

import dev.matswuuu.message.LoggerUtils;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.JavaMod;
import gg.cristalix.enginex.transfer.ModTransfer;

import java.util.HashMap;
import java.util.Map;

public abstract class Mod extends JavaMod {

    private static Mod INSTANCE;
    private final Map<Class<?>, Bean> beans = new HashMap<>();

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

    protected void registerBeans() {

    }

    protected void registerBinds() {
    }

    public void init() {

    }

    @Override
    public void onLoad() {
        INSTANCE = this;
        onDisable.add(this::destroyBeans);
        registerBinds();
    }

    @Override
    public void asyncOnLoad() {
        try {
            registerBeans();
            initBeans();
            init();

            SimulatorTexture.reload();
            new ModTransfer()
                    .writeString("simulator-mod")
                    .send("sim:mod-loaded");
        } catch (Exception e) {
            Enginex.sendChatMessage("Произошла ошибка при загрузке мода");
            LoggerUtils.error("Unexpected error occurred during mod load", e);
        }
    }

}
