package dev.matswuuu.simulator.util;

import lombok.experimental.UtilityClass;

@UtilityClass
public class CommandUtils {

    private static final String EN_LAYOUT = "qwertyuiop[]asdfghjkl;'zxcvbnm,./`";
    private static final String RU_LAYOUT = "йцукенгшщзхъфывапролджэячсмитьбю.ё";

    /**
     * Converts each name as if it was typed with Russian keyboard layout.
     * For example {@code "worlds"} becomes {@code "цщкдвы"}.
     *
     * @param names original command names in English layout
     * @return converted names in Russian layout, 1:1 with input order
     */
    public String[] getAliases(String... names) {
        if (names == null) {
            return new String[0];
        }
        String[] aliases = new String[names.length];
        for (int i = 0; i < names.length; i++) {
            aliases[i] = toLayout(names[i], EN_LAYOUT, RU_LAYOUT);
        }
        return aliases;
    }

    /**
     * Returns source names followed by their Russian keyboard layout variants.
     * For example {@code "battlepass", "bp"} becomes
     * {@code "battlepass", "bp", "ифеедузфыы", "из"}.
     *
     * @param names original command names in English layout
     * @return source names plus converted names in Russian layout
     */
    public String[] getAllAliases(String... names) {
        if (names == null) {
            return new String[0];
        }
        String[] aliases = getAliases(names);
        String[] all = new String[names.length + aliases.length];
        System.arraycopy(names, 0, all, 0, names.length);
        System.arraycopy(aliases, 0, all, names.length, aliases.length);
        return all;
    }

    private String toLayout(String name,
                            String sourceLayout,
                            String targetLayout) {
        if (name == null) {
            return null;
        }
        StringBuilder result = new StringBuilder(name.length());
        for (int i = 0; i < name.length(); i++) {
            char original = name.charAt(i);
            char lower = Character.toLowerCase(original);
            int index = sourceLayout.indexOf(lower);
            if (index == -1) {
                result.append(original);
            } else if (Character.isUpperCase(original)) {
                result.append(Character.toUpperCase(targetLayout.charAt(index)));
            } else {
                result.append(targetLayout.charAt(index));
            }
        }
        return result.toString();
    }

}
