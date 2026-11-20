package dev.matswuuu.simulator.permission.config;

import lombok.Data;
import org.apache.commons.lang3.StringUtils;
import ru.cristalix.core.GlobalSerializers;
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

    private static String firstNonBlank(String first, String second) {
        return StringUtils.isBlank(first) ? second : first;
    }

    /**
     * Builds the profile shown for a player in the given group. A player's own Cristalix profile
     * takes precedence over group prefixes in tab, chat and display names, so the group's values
     * must be written into the profile itself. Configured values win, then the group's values; with
     * {@code allowMerge}, cosmetics the group does not define (name format, suffixes) are kept from
     * the existing profile.
     */
    public CustomProfile toProfile(IGroup group, CustomProfile existing) {
        CustomProfile merged = allowMerge && existing != null ? existing : CustomProfile.EMPTY;

        CustomProfileProperties source = new CustomProfileProperties();
        source.setNameFormat(firstNonBlank(nameFormat, merged.getNameFormat()));
        source.setChatPrefix(firstNonBlank(chatPrefix, group.getPrefixColor() + group.getPrefix()));
        source.setChatSuffix(firstNonBlank(chatSuffix, merged.getChatSuffix()));
        source.setChatColor(firstNonBlank(chatColor, group.getChatMessageColor()));
        source.setTabPrefix(firstNonBlank(tabPrefix, group.getTabPrefixColor() + group.getTabPrefix()));
        source.setTabSuffix(firstNonBlank(tabSuffix, merged.getTabSuffix()));
        source.setTabPriority(tabPriority != 0 ? tabPriority : group.getPriority());

        String json = GlobalSerializers.toJson(source);
        return CustomProfile.parse(json);
    }

}
