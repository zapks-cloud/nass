package com.zapks.nass;

/** Tidies raw Tesseract output: invisible marks, ragged line endings, runaway blank lines. */
public final class TextNormalizer {

    private TextNormalizer() {
    }

    public static String clean(String raw) {
        if (raw == null) {
            return "";
        }
        String text = raw.replace("\uFEFF", "")
                .replace("\u00AD", "")
                .replace("\r\n", "\n")
                .replace('\r', '\n');
        StringBuilder out = new StringBuilder(text.length());
        int blankRun = 0;
        for (String line : text.split("\n", -1)) {
            String trimmed = trimEnd(line);
            if (trimmed.isEmpty()) {
                blankRun++;
                if (blankRun > 1) {
                    continue;
                }
            } else {
                blankRun = 0;
            }
            out.append(trimmed).append('\n');
        }
        String result = out.toString().trim();
        return result;
    }

    public static int countWords(String text) {
        if (text == null || text.trim().isEmpty()) {
            return 0;
        }
        return text.trim().split("\\s+").length;
    }

    private static String trimEnd(String value) {
        int end = value.length();
        while (end > 0 && Character.isWhitespace(value.charAt(end - 1))) {
            end--;
        }
        return value.substring(0, end);
    }
}
