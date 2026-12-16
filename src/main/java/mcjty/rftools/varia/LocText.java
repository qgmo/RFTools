package mcjty.rftools.varia;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Predicate;

/**
 * Texts that are made on the server but are shown by the client (hud log, status lines, names of
 * dimensions and so on) travel as normal strings. To let the client show them in its own language the
 * server puts a lang key and the arguments in the string instead of the English text:
 *
 * <pre>  START key (SEP argument)* END</pre>
 *
 * Such a part can be anywhere in a string (for example after formatting codes or indentation) and an
 * argument can contain such a part again. The client replaces every part by its translation (see
 * {@code GuiLoc.decode}). A string without such a part is not changed, so texts of players and of
 * other mods pass unharmed.
 */
public class LocText {

    public static final char START = '\u0001';
    public static final char SEP = '\u0002';
    public static final char END = '\u0003';

    /** Parts nested deeper than this are not translated */
    public static final int MAX_DEPTH = 6;

    /**
     * Longer texts are not translated, only the control characters are removed. The texts that the server
     * makes are far shorter, and the work to find the parts grows with the square of the length
     */
    public static final int MAX_DECODE_LENGTH = 1024;

    /** Only keys of this mod are translated: every key the server sends has this in it */
    public static final String KEY_MARK = ".rftools.";

    /**
     * Make the string for a translated text. The arguments are converted with String.valueOf and may
     * be the result of an other of() call
     */
    public static String of(String key, Object... args) {
        StringBuilder builder = new StringBuilder();
        builder.append(START).append(strip(key));
        if (args != null) {
            for (Object arg : args) {
                builder.append(SEP).append(String.valueOf(arg));
            }
        }
        builder.append(END);
        return builder.toString();
    }

    /** Separates the key from the text that is shown if the client has no translation for the key */
    public static final char OR = '\u0004';

    /**
     * Same as of(key) but if the client does not have this key the fallback text is shown
     */
    public static String orElse(String key, String fallback) {
        return String.valueOf(START) + strip(key) + OR + strip(fallback) + END;
    }

    /**
     * Remove the control characters from a text that is not under our control (names given by players)
     * so that it can be safely used as an argument
     */
    public static String strip(String text) {
        if (text == null) {
            return "";
        }
        if (text.indexOf(START) < 0 && text.indexOf(SEP) < 0 && text.indexOf(END) < 0 && text.indexOf(OR) < 0) {
            return text;
        }
        StringBuilder builder = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c != START && c != SEP && c != END && c != OR) {
                builder.append(c);
            }
        }
        return builder.toString();
    }

    /**
     * The part of a lang key that is made from the English id of a choice ("Top Dome" gives "top_dome")
     */
    public static String choiceKey(String id) {
        return id.replace("+", "_plus").replace("-", "_minus").replaceAll("[^A-Za-z0-9]+", "_").replaceAll("^_+|_+$", "").toLowerCase(java.util.Locale.ROOT);
    }

    public static boolean isEncoded(String text) {
        return text != null && text.indexOf(START) >= 0;
    }

    /**
     * Replace all the translated parts in the text. The translator gets the key and the (already decoded)
     * arguments. A part that is not correctly closed is copied as it is, without the control characters
     */
    public static String decode(String text, BiFunction<String, Object[], String> translator) {
        if (text == null || (text.indexOf(START) < 0 && text.indexOf(SEP) < 0 && text.indexOf(END) < 0 && text.indexOf(OR) < 0)) {
            return text;
        }
        if (text.length() > MAX_DECODE_LENGTH) {
            return strip(text);
        }
        return decode(text, translator, 0);
    }

    /**
     * Translate one part on the client: 'hasKey' tells if the client has a translation for a key and
     * 'format' formats that translation with the arguments.
     * <p>
     * The key and the arguments come over the network and a player can get them there (a name with the
     * control characters in it, set with a modified client). So a key is only formatted when it is a key of
     * this mod that the client really has: a text that is not a known key is shown as it is and is never
     * used as a format string. (Minecraft formats a missing key itself, with String.format: a key like
     * "%999999999s" would use up the memory of every client that gets to see it.)
     */
    public static String translate(String key, Object[] args, Predicate<String> hasKey, BiFunction<String, Object[], String> format) {
        int or = key.indexOf(OR);
        if (or >= 0) {
            // Key with a text to show if there is no translation
            // This form is used for names (of dimensions, of blocks of any mod): no arguments
            String realKey = key.substring(0, or);
            return hasKey.test(realKey) ? format.apply(realKey, new Object[0]) : key.substring(or + 1);
        }
        if (isKnown(key, hasKey)) {
            return format.apply(key, args);
        }
        if (args == null || args.length == 0) {
            return key;
        }
        StringBuilder builder = new StringBuilder(key);
        for (Object arg : args) {
            builder.append(' ').append(arg);
        }
        return builder.toString();
    }

    private static boolean isKnown(String key, Predicate<String> hasKey) {
        return key.contains(KEY_MARK) && hasKey.test(key);
    }

    private static String decode(String text, BiFunction<String, Object[], String> translator, int depth) {
        StringBuilder result = new StringBuilder(text.length());
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c != START) {
                if (c != SEP && c != END && c != OR) {
                    result.append(c);
                }
                i++;
                continue;
            }
            int end = findEnd(text, i);
            if (end < 0 || depth >= MAX_DEPTH) {
                // Not closed or too deep: show what is there without the control characters
                i++;
                continue;
            }
            List<String> parts = splitTopLevel(text, i + 1, end);
            String key = parts.get(0);
            Object[] args = new Object[parts.size() - 1];
            for (int a = 1; a < parts.size(); a++) {
                args[a - 1] = decode(parts.get(a), translator, depth + 1);
            }
            result.append(translator.apply(key, args));
            i = end + 1;
        }
        return result.toString();
    }

    // Index of the END that closes the START at index 'start', -1 if there is none
    private static int findEnd(String text, int start) {
        int depth = 0;
        for (int i = start; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == START) {
                depth++;
            } else if (c == END) {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    // Split text[from, to) on the separators that are not inside a nested part
    private static List<String> splitTopLevel(String text, int from, int to) {
        List<String> parts = new ArrayList<>();
        int depth = 0;
        int last = from;
        for (int i = from; i < to; i++) {
            char c = text.charAt(i);
            if (c == START) {
                depth++;
            } else if (c == END) {
                depth--;
            } else if (c == SEP && depth == 0) {
                parts.add(text.substring(last, i));
                last = i + 1;
            }
        }
        parts.add(text.substring(last, to));
        return parts;
    }

    /**
     * Decode a list of lines. A decoded text of several lines (separated with \n) gives several lines, each
     * one starts with the formatting codes and the indentation the original line started with
     */
    public static List<String> decodeLines(List<String> lines, BiFunction<String, Object[], String> translator) {
        if (lines == null) {
            return null;
        }
        boolean encoded = false;
        for (String line : lines) {
            if (isEncoded(line)) {
                encoded = true;
                break;
            }
        }
        if (!encoded) {
            return lines;
        }
        List<String> result = new ArrayList<>(lines.size());
        for (String line : lines) {
            if (!isEncoded(line)) {
                result.add(line);
                continue;
            }
            String prefix = line.substring(0, prefixLength(line));
            String decoded = decode(line.substring(prefix.length()), translator);
            int from = 0;
            while (true) {
                int nl = decoded.indexOf('\n', from);
                if (nl < 0) {
                    result.add(prefix + decoded.substring(from));
                    break;
                }
                result.add(prefix + decoded.substring(from, nl));
                from = nl + 1;
            }
        }
        return result;
    }

    // Length of the formatting codes (§x) and spaces a line starts with
    private static int prefixLength(String line) {
        int i = 0;
        while (i < line.length()) {
            char c = line.charAt(i);
            if (c == ' ') {
                i++;
            } else if (c == '§' && i + 1 < line.length()) {
                i += 2;
            } else {
                break;
            }
        }
        return i;
    }
}
