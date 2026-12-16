package mcjty.rftools.varia;

import java.util.function.BiFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * McJtyLib has a few English texts of its own (it has no lang files). These are recognized here so that
 * the client can replace them by a translation. This class has no client code, the translator is given
 * by the caller.
 */
public class LibTexts {

    // The tooltip lines of GenericBlock.intAddInformation. Group 1 is the formatting code
    private static final Pattern ENERGY = Pattern.compile("^((?:§.)*)Energy: (-?\\d+) rf$");
    private static final Pattern INFUSED = Pattern.compile("^((?:§.)*)Infused: (-?\\d+)%$");
    private static final Pattern OWNED_CHANNEL = Pattern.compile("^((?:§.)*)Owned by: (.*) \\(channel (-?\\d+)\\)$");
    private static final Pattern OWNED = Pattern.compile("^((?:§.)*)Owned by: (.*)$");
    private static final Pattern WARNING = Pattern.compile("^((?:§.)*)Warning! Ownership not correctly set! Please place block again!$");

    public static final String KEY_ENERGY = "tooltip.rftools.lib.energy_s_rf";
    public static final String KEY_INFUSED = "tooltip.rftools.lib.infused_s";
    public static final String KEY_OWNED_CHANNEL = "tooltip.rftools.lib.owned_by_s_channel_s";
    public static final String KEY_OWNED = "tooltip.rftools.lib.owned_by_s";
    public static final String KEY_WARNING = "tooltip.rftools.lib.ownership_not_correctly_set";

    /**
     * Translate a tooltip line of a McJtyLib block. A line that is not one of the known lines is returned as it is
     */
    public static String tooltipLine(String line, BiFunction<String, Object[], String> translator) {
        if (line == null) {
            return null;
        }
        Matcher m = ENERGY.matcher(line);
        if (m.matches()) {
            return m.group(1) + translator.apply(KEY_ENERGY, new Object[]{m.group(2)});
        }
        m = INFUSED.matcher(line);
        if (m.matches()) {
            return m.group(1) + translator.apply(KEY_INFUSED, new Object[]{m.group(2)});
        }
        m = OWNED_CHANNEL.matcher(line);
        if (m.matches()) {
            return m.group(1) + translator.apply(KEY_OWNED_CHANNEL, new Object[]{m.group(2), m.group(3)});
        }
        m = OWNED.matcher(line);
        if (m.matches()) {
            return m.group(1) + translator.apply(KEY_OWNED, new Object[]{m.group(2)});
        }
        m = WARNING.matcher(line);
        if (m.matches()) {
            return m.group(1) + translator.apply(KEY_WARNING, new Object[0]);
        }
        return line;
    }

    /**
     * The lang key for a text on a widget of McJtyLib itself (side window, color selector), null if this is
     * not one of these texts
     */
    public static String widgetKey(String text) {
        if (text == null) {
            return null;
        }
        switch (text) {
            case "Open manual": return "gui.rftools.lib.open_manual";
            case "Gui style:": return "gui.rftools.lib.gui_style";
            case "s": return "gui.rftools.lib.style_button";
            case "bevel": return "gui.rftools.lib.style.bevel";
            case "bevel gradient": return "gui.rftools.lib.style.bevel_gradient";
            case "flat": return "gui.rftools.lib.style.flat";
            case "flat gradient": return "gui.rftools.lib.style.flat_gradient";
            case "thick": return "gui.rftools.lib.style.thick";
            case "Current": return "gui.rftools.lib.current";
            case "Close": return "gui.rftools.lib.close";
            default: return null;
        }
    }
}
