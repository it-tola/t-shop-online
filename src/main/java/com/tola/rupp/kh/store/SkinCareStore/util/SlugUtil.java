package com.tola.rupp.kh.store.SkinCareStore.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public final class SlugUtil {

    private static final Pattern NONLATIN = Pattern.compile("[^\\w-]");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");
    private static final Pattern MULTIDASH = Pattern.compile("-+");

    private SlugUtil() {}

    public static String toSlug(String input) {
        return toSlug(input, 50);
    }

    public static String toSlug(String input, int maxLength) {
        if (input == null || input.isBlank()) {
            return "";
        }
        String trimmed = input.trim();
        String nowhitespace = WHITESPACE.matcher(trimmed).replaceAll("-");
        String normalized = Normalizer.normalize(nowhitespace, Normalizer.Form.NFD);
        String slug = NONLATIN.matcher(normalized).replaceAll("");
        slug = MULTIDASH.matcher(slug).replaceAll("-");
        slug = slug.toLowerCase(Locale.ENGLISH);

        if (slug.startsWith("-")) {
            slug = slug.substring(1);
        }
        if (slug.endsWith("-")) {
            slug = slug.substring(0, slug.length() - 1);
        }

        // If stripped out (e.g. non-Latin scripts), fallback to raw trimmed string with spaces replaced
        if (slug.isBlank()) {
            slug = trimmed.replaceAll("[\\s]+", "-").toLowerCase();
        }

        if (slug.length() > maxLength) {
            slug = slug.substring(0, maxLength);
            if (slug.endsWith("-")) {
                slug = slug.substring(0, slug.length() - 1);
            }
        }
        return slug;
    }
}
