package com.cbchp.golden.cleaning;

import java.text.Normalizer;
import java.util.Locale;

/** Builds match keys from names: lower-case, accents and punctuation removed. Display names are untouched. */
public final class NameNormalizer {

    private NameNormalizer() {
    }

    public static String matchKey(String name) {
        if (name == null) {
            return null;
        }
        String decomposed = Normalizer.normalize(name, Normalizer.Form.NFD);
        String key = decomposed.replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z]", "");
        return key.isEmpty() ? null : key;
    }
}
