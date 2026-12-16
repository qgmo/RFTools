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
}
