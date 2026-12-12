package com.tdtu.studentmanagement.util;

import java.text.Collator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Text helpers for Vietnamese names: searching without accents and sorting by given name. */
public final class TextUtil {

    /** Vietnamese alphabet order: a < ă < â < b ... d < đ ... (accents taken into account). */
    private static final Collator VI_COLLATOR = createCollator();

    /** Vietnamese name order: by given name first, then by the full name (family + middle name). */
    public static final Comparator<String> VIETNAMESE_NAME_ORDER = (a, b) -> {
        int byGiven = VI_COLLATOR.compare(givenName(a), givenName(b));
        return byGiven != 0 ? byGiven : VI_COLLATOR.compare(a.trim(), b.trim());
    };

    private TextUtil() {
    }

    private static Collator createCollator() {
        Collator collator = Collator.getInstance(Locale.forLanguageTag("vi-VN"));
        collator.setStrength(Collator.SECONDARY);
        return collator;
    }

    /** Given name = last word: "Nguyễn Văn An" -> "An". */
    public static String givenName(String name) {
        String trimmed = name.trim();
        return trimmed.substring(trimmed.lastIndexOf(' ') + 1);
    }

    /** Lower case, no Vietnamese accents: "Nguyễn Đức" -> "nguyen duc". Used for searching. */
    public static String normalize(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replace('đ', 'd').replace('Đ', 'D')
                .toLowerCase(Locale.ROOT)
                .trim();
    }

    /** "Nguyen Van An" -> "NA" */
    public static String initials(String name) {
        List<String> parts = new ArrayList<>();
        for (String part : name.trim().split("\\s+")) {
            if (!part.isEmpty()) parts.add(part);
        }
        if (parts.isEmpty()) return "?";
        String first = parts.get(0).substring(0, 1);
        if (parts.size() == 1) return first.toUpperCase(Locale.ROOT);
        String last = parts.get(parts.size() - 1).substring(0, 1);
        return (first + last).toUpperCase(Locale.ROOT);
    }
}
