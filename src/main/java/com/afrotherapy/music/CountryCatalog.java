package com.afrotherapy.music;

import java.util.Map;

public final class CountryCatalog {

    public static final Map<String, String> NAMES = Map.ofEntries(
            Map.entry("AO", "Angola"),
            Map.entry("BE", "Belgium"),
            Map.entry("BR", "Brazil"),
            Map.entry("CD", "DR Congo"),
            Map.entry("CI", "Côte d'Ivoire"),
            Map.entry("CV", "Cabo Verde"),
            Map.entry("DE", "Germany"),
            Map.entry("DM", "Dominica"),
            Map.entry("FR", "France"),
            Map.entry("GB", "United Kingdom"),
            Map.entry("GH", "Ghana"),
            Map.entry("GP", "Guadeloupe"),
            Map.entry("HT", "Haiti"),
            Map.entry("JM", "Jamaica"),
            Map.entry("KE", "Kenya"),
            Map.entry("MQ", "Martinique"),
            Map.entry("MZ", "Mozambique"),
            Map.entry("NG", "Nigeria"),
            Map.entry("NL", "Netherlands"),
            Map.entry("PT", "Portugal"),
            Map.entry("SN", "Senegal"),
            Map.entry("TT", "Trinidad and Tobago"),
            Map.entry("TZ", "Tanzania"),
            Map.entry("US", "United States"),
            Map.entry("ZA", "South Africa")
    );

    private CountryCatalog() {
    }

    public static boolean known(String code) {
        return code != null && NAMES.containsKey(code);
    }

    public static String name(String code) {
        if (!known(code)) {
            return null;
        }
        return NAMES.get(code);
    }

    public static String flag(String code) {
        if (!known(code)) {
            return "";
        }
        StringBuilder flag = new StringBuilder();
        for (char character : code.toCharArray()) {
            flag.appendCodePoint(0x1F1E6 + (character - 'A'));
        }
        return flag.toString();
    }
}
