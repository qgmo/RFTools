package mcjty.rftools.blocks.screens.modulesclient.helper;

import mcjty.lib.font.TrueTypeFont;
import mcjty.rftools.api.screens.ModuleRenderInfo;
import mcjty.rftools.blocks.screens.ScreenConfiguration;

/**
 * The truetype font of the screens only has the characters 0-255 and the ones in the config option
 * 'additionalCharacters'. Other characters (Chinese for example) would simply not be drawn, so a text with
 * such characters is drawn with the vanilla font instead. Both fonts use the same coordinates.
 */
public class ScreenFont {

    /**
     * The truetype font to draw this text with, or null if the vanilla font has to be used
     */
    public static TrueTypeFont select(ModuleRenderInfo renderInfo, String text) {
        TrueTypeFont font = renderInfo.font;
        if (font == null) {
            return null;
        }
        return canRender(text, ScreenConfiguration.additionalCharacters.get()) ? font : null;
    }

    /**
     * True if the truetype font has all the characters of this text
     */
    public static boolean canRender(String text, String additionalCharacters) {
        if (text == null) {
            return true;
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= 256 && (additionalCharacters == null || additionalCharacters.indexOf(c) < 0)) {
                return false;
            }
        }
        return true;
    }
}
