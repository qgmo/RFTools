package mcjty.rftools.blocks.screens;

import mcjty.rftools.blocks.screens.modulesclient.helper.ScreenFont;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ScreenFontTest {

    @Test
    void latinTextUsesTheTruetypeFont() {
        assertTrue(ScreenFont.canRender("Power: 100 RF/t éü", ""));
        assertTrue(ScreenFont.canRender("", ""));
        assertTrue(ScreenFont.canRender(null, null));
    }

    @Test
    void chineseTextNeedsTheVanillaFont() {
        assertFalse(ScreenFont.canRender("能量", ""));
        assertFalse(ScreenFont.canRender("RF 能量", null));
    }

    @Test
    void additionalCharactersOfTheConfigAreKnown() {
        assertTrue(ScreenFont.canRender("€ 5", "€"));
        assertFalse(ScreenFont.canRender("€ 能", "€"));
    }
}
