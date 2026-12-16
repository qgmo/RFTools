package mcjty.rftools.varia;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.function.BiFunction;

import static org.junit.jupiter.api.Assertions.*;

class LibTextsTest {

    private static final BiFunction<String, Object[], String> SHOW = (key, args) -> key + Arrays.toString(args);

    @Test
    void energyLine() {
        assertEquals("§a" + LibTexts.KEY_ENERGY + "[12000]", LibTexts.tooltipLine("§aEnergy: 12000 rf", SHOW));
    }

    @Test
    void infusedLine() {
        assertEquals("§e" + LibTexts.KEY_INFUSED + "[37]", LibTexts.tooltipLine("§eInfused: 37%", SHOW));
    }

    @Test
    void ownerLines() {
        assertEquals("§e" + LibTexts.KEY_OWNED + "[Steve]", LibTexts.tooltipLine("§eOwned by: Steve", SHOW));
        assertEquals("§e" + LibTexts.KEY_OWNED_CHANNEL + "[Steve, 3]", LibTexts.tooltipLine("§eOwned by: Steve (channel 3)", SHOW));
        assertEquals("§c" + LibTexts.KEY_WARNING + "[]", LibTexts.tooltipLine("§cWarning! Ownership not correctly set! Please place block again!", SHOW));
    }

    @Test
    void otherLinesAreNotTouched() {
        for (String line : new String[]{"", "Energy", "Energy: lots rf", "§fSome Energy: 10 rf", "Infused: 10", "拥有者"}) {
            assertSame(line, LibTexts.tooltipLine(line, SHOW));
        }
        assertNull(LibTexts.tooltipLine(null, SHOW));
    }

    @Test
    void widgetTexts() {
        assertEquals("gui.rftools.lib.open_manual", LibTexts.widgetKey("Open manual"));
        assertEquals("gui.rftools.lib.style.flat_gradient", LibTexts.widgetKey("flat gradient"));
        assertNull(LibTexts.widgetKey("Something else"));
        assertNull(LibTexts.widgetKey(null));
    }
}
