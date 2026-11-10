package dev.matswuuu.simulator.permission.config;

import lombok.Data;
import org.apache.commons.lang3.StringUtils;
import ru.cristalix.core.GlobalSerializers;
import ru.cristalix.core.permissions.BaseGroup;
import ru.cristalix.core.permissions.CustomProfile;
import ru.cristalix.core.permissions.IGroup;

@Data
public class CustomProfileProperties {

    private String nameFormat;
    private String chatPrefix;
    private String chatSuffix;
    private String chatColor;
    private String tabPrefix;
    private String tabSuffix;
    private int tabPriority;
    private boolean allowMerge = true;

    private static String mergeValue(String existingValue, String configuredValue) {
        return StringUtils.isBlank(existingValue) ? configuredValue : existingValue;
    }

    public CustomProfile toProfile(CustomProfile existing) {
        CustomProfileProperties source = this;
        if (allowMerge && existing != null && existing != CustomProfile.EMPTY) {
            CustomProfileProperties merged = new CustomProfileProperties();
            merged.setNameFormat(mergeValue(existing.getNameFormat(), nameFormat));
            merged.setChatPrefix(mergeValue(existing.getChatPrefix(), chatPrefix));
            merged.setChatSuffix(mergeValue(existing.getChatSuffix(), chatSuffix));
            merged.setChatColor(mergeValue(existing.getChatColor(), chatColor));
            merged.setTabPrefix(mergeValue(existing.getTabPrefix(), tabPrefix));
            merged.setTabSuffix(mergeValue(existing.getTabSuffix(), tabSuffix));
            merged.setTabPriority(existing.getTabPriority() != 0 ? existing.getTabPriority() : tabPriority);
            merged.setAllowMerge(allowMerge);
            source = merged;
        }

        String json = GlobalSerializers.toJson(source);
        return CustomProfile.parse(json);
    }

}
