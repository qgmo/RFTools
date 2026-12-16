package mcjty.rftools.varia;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.BiFunction;

import static org.junit.jupiter.api.Assertions.*;

class LocTextTest {

    // Shows what the translator was asked: key[arg,arg]
    private static final BiFunction<String, Object[], String> SHOW = (key, args) -> key + Arrays.toString(args);

    private static final BiFunction<String, Object[], String> LANG = (key, args) -> {
        switch (key) {
            case "hud.charged": return "充能：" + args[0];
            case "hud.chunk": return "区块：" + args[0] + " / " + args[1];
            case "choice.copy": return "复制";
            case "hud.card": return "空间卡：" + args[0];
            case "hud.error": return "找不到方块！\n或者没有容器";
            default: return key;
        }
    };

    @Test
    void plainTextIsNotChanged() {
        String text = "§9Some text, 100% plain";
        assertSame(text, LocText.decode(text, SHOW));
        assertNull(LocText.decode(null, SHOW));
        assertFalse(LocText.isEncoded(text));
    }

    @Test
    void keyWithoutArguments() {
        assertEquals("a.b[]", LocText.decode(LocText.of("a.b"), SHOW));
    }

    @Test
    void keyWithArguments() {
        assertEquals("a.b[1, x y]", LocText.decode(LocText.of("a.b", 1, "x y"), SHOW));
        assertEquals("区块：3 / 12", LocText.decode(LocText.of("hud.chunk", 3, 12), LANG));
    }

    @Test
    void textAroundTheKeyIsKept() {
        String line = "§a    " + LocText.of("hud.charged", 5) + " !";
        assertEquals("§a    充能：5 !", LocText.decode(line, LANG));
    }

    @Test
    void severalKeysInOneText() {
        String line = LocText.of("a") + " - " + LocText.of("b", 2);
        assertEquals("a[] - b[2]", LocText.decode(line, SHOW));
    }

    @Test
    void argumentCanBeTranslatedToo() {
        String line = LocText.of("hud.card", LocText.of("choice.copy"));
        assertEquals("空间卡：复制", LocText.decode(line, LANG));
    }

    @Test
    void controlCharactersInNamesAreRemoved() {
        String name = "bad" + LocText.START + "key" + LocText.SEP + "x" + LocText.END + LocText.OR + "name";
        assertEquals("badkeyxname", LocText.strip(name));
        assertEquals("a[badkeyxname]", LocText.decode(LocText.of("a", LocText.strip(name)), SHOW));
        assertEquals("", LocText.strip(null));
        String clean = "clean";
        assertSame(clean, LocText.strip(clean));
    }

    @Test
    void partThatIsNotClosedIsShownWithoutControlCharacters() {
        assertEquals("a.b", LocText.decode(LocText.START + "a.b", SHOW));
        assertEquals("x y", LocText.decode("x" + LocText.END + " y" + LocText.SEP, SHOW));
    }

    @Test
    void nestingIsLimited() {
        String text = "deep";
        for (int i = 0; i < LocText.MAX_DEPTH + 3; i++) {
            text = LocText.of("k", text);
        }
        // Does not fail and does not contain control characters
        String decoded = LocText.decode(text, SHOW);
        assertFalse(LocText.isEncoded(decoded));
        assertEquals(-1, decoded.indexOf(LocText.SEP));
        assertEquals(-1, decoded.indexOf(LocText.END));
    }

    @Test
    void orElseCarriesTheFallback() {
        String text = LocText.orElse("gui.dim.overworld", "overworld") + " (0)";
        String decoded = LocText.decode(text, (key, args) -> key.substring(key.indexOf(LocText.OR) + 1));
        assertEquals("overworld (0)", decoded);
        assertEquals("gui.dim.overworld", LocText.decode(text, (key, args) -> key.substring(0, key.indexOf(LocText.OR))).replace(" (0)", ""));
    }

    @Test
    void choiceKey() {
        assertEquals("top_dome", LocText.choiceKey("Top Dome"));
        assertEquals("gr_plus", LocText.choiceKey("Gr+"));
        assertEquals("dimension_x_y_z", LocText.choiceKey("<dimension> <x> <y> <z>"));
        assertEquals("name_size", LocText.choiceKey("<name>,<size>"));
    }

    @Test
    void linesWithoutKeysAreReturnedAsTheyAre() {
        List<String> lines = Arrays.asList("a", "b");
        assertSame(lines, LocText.decodeLines(lines, SHOW));
        assertNull(LocText.decodeLines(null, SHOW));
    }

    @Test
    void translationOfSeveralLinesKeepsColorAndIndentation() {
        List<String> lines = Arrays.asList(
                "§9" + LocText.of("hud.charged", 1),
                "plain",
                "§c  " + LocText.of("hud.error"));
        assertEquals(Arrays.asList(
                "§9充能：1",
                "plain",
                "§c  找不到方块！",
                "§c  或者没有容器"), LocText.decodeLines(lines, LANG));
    }

    @Test
    void emptyListStaysEmpty() {
        assertEquals(Collections.emptyList(), LocText.decodeLines(Collections.emptyList(), SHOW));
    }

    // ---- texts that a player can get into a translated field (a name with control characters) ----

    private static final java.util.Map<String, String> CLIENT_LANG = new java.util.HashMap<>();

    static {
        CLIENT_LANG.put("gui.rftools.name_dimension_s_s", "%s（维度 %s）");
        CLIENT_LANG.put("screen.rftools.not_dialed", "<未拨号>");
        CLIENT_LANG.put("gui.rftools.dim.overworld", "主世界");
        CLIENT_LANG.put("item.other.name", "别的模组 %s");
        CLIENT_LANG.put("tile.chest.name", "箱子");
    }

    // What Minecraft does: a key without translation is formatted itself (Locale.formatMessage)
    private static String minecraftFormat(String key, Object[] args) {
        String pattern = CLIENT_LANG.getOrDefault(key, key);
        try {
            return String.format(pattern, args);
        } catch (java.util.IllegalFormatException e) {
            return "Format error: " + pattern;
        }
    }

    private static final int[] formatCalls = new int[1];

    private static final BiFunction<String, Object[], String> CLIENT = (key, args) ->
            LocText.translate(key, args, CLIENT_LANG::containsKey, (k, a) -> {
                formatCalls[0]++;
                return minecraftFormat(k, a);
            });

    @Test
    void knownKeyIsFormatted() {
        assertEquals("基地（维度 0）", LocText.decode(LocText.of("gui.rftools.name_dimension_s_s", "基地", 0), CLIENT));
        assertEquals("<未拨号>", LocText.decode(LocText.of("screen.rftools.not_dialed"), CLIENT));
    }

    @Test
    void unknownKeyIsNeverUsedAsFormatString() {
        // A receiver named like this (with a modified client) would make String.format build a text of
        // a thousand million spaces on every client that draws the name
        String name = LocText.START + "%1$999999999s" + LocText.SEP + "x" + LocText.END;
        formatCalls[0] = 0;
        String shown = LocText.decode(name, CLIENT);
        assertEquals(0, formatCalls[0], "an unknown key must not be formatted");
        assertEquals("%1$999999999s x", shown);

        // Also not when it looks like one of our keys
        name = LocText.START + "hud.rftools.%1$999999999s" + LocText.SEP + "x" + LocText.END;
        shown = LocText.decode(name, CLIENT);
        assertEquals(0, formatCalls[0]);
        assertEquals("hud.rftools.%1$999999999s x", shown);
    }

    @Test
    void keysOfOthersAreNotTranslated() {
        formatCalls[0] = 0;
        assertEquals("item.other.name x", LocText.decode(LocText.of("item.other.name", "x"), CLIENT));
        assertEquals(0, formatCalls[0]);
    }

    @Test
    void wrongArgumentsDoNotFail() {
        // Too few and too many arguments, and arguments with a percent sign
        assertEquals("Format error: %s（维度 %s）", LocText.decode(LocText.of("gui.rftools.name_dimension_s_s"), CLIENT));
        assertEquals("a（维度 b）", LocText.decode(LocText.of("gui.rftools.name_dimension_s_s", "a", "b", "c"), CLIENT));
        assertEquals("100%s%d（维度 %n）", LocText.decode(LocText.of("gui.rftools.name_dimension_s_s", "100%s%d", "%n"), CLIENT));
    }

    @Test
    void fallbackOfUnknownKeyIsNotFormatted() {
        formatCalls[0] = 0;
        assertEquals("%999999999s (7)", LocText.decode(LocText.orElse("gui.rftools.dim.nosuch", "%999999999s") + " (7)", CLIENT));
        assertEquals(0, formatCalls[0]);
        assertEquals("主世界 (0)", LocText.decode(LocText.orElse("gui.rftools.dim.overworld", "overworld") + " (0)", CLIENT));
    }

    @Test
    void strippedNameIsShownAsItIs() {
        // What the server does with the name of a receiver before it goes into a translated field
        String name = LocText.START + "%1$999999999s" + LocText.SEP + "x" + LocText.END;
        assertEquals("%1$999999999sx（维度 3）", LocText.decode(LocText.of("gui.rftools.name_dimension_s_s", LocText.strip(name), 3), CLIENT));
        assertEquals("%1$999999999sx", LocText.decode(LocText.strip(name), CLIENT));
    }

    @Test
    void tooLongTextIsNotTranslated() {
        StringBuilder builder = new StringBuilder();
        while (builder.length() <= LocText.MAX_DECODE_LENGTH) {
            builder.append(LocText.START);
        }
        builder.append(LocText.of("screen.rftools.not_dialed"));
        formatCalls[0] = 0;
        assertEquals("screen.rftools.not_dialed", LocText.decode(builder.toString(), CLIENT));
        assertEquals(0, formatCalls[0]);
    }

    @Test
    void strayControlCharactersAreRemoved() {
        assertEquals("ab", LocText.decode("a" + LocText.OR + "b", CLIENT));
        assertEquals("abc", LocText.decode("a" + LocText.SEP + "b" + LocText.END + "c", CLIENT));
    }

    @Test
    void nameWithFallbackCanBeAKeyOfAnyMod() {
        // Names of blocks (BlockNames.encode): the key of the block with the English name of the server
        formatCalls[0] = 0;
        assertEquals("箱子", LocText.decode(LocText.orElse("tile.chest.name", "Chest"), CLIENT));
        assertEquals("Mystery Box", LocText.decode(LocText.orElse("tile.mystery.name", "Mystery Box"), CLIENT));
        // Arguments are not passed to a name
        assertEquals("别的模组 %s", LocText.decode(LocText.START + "item.other.name" + LocText.OR + "x" + LocText.SEP + "%999999999s" + LocText.END, CLIENT).replace("Format error: ", ""));
        assertEquals(2, formatCalls[0]);
    }
}
