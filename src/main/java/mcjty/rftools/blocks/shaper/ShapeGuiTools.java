package mcjty.rftools.blocks.shaper;

import net.minecraft.client.resources.I18n;

import mcjty.lib.gui.layout.PositionalLayout;
import mcjty.lib.gui.widgets.Panel;
import mcjty.lib.gui.widgets.ToggleButton;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import mcjty.rftools.client.GuiLoc;

public class ShapeGuiTools {

    public static ToggleButton createAxisButton(Gui gui, Panel toplevel, int x, int y) {
        ToggleButton showAxis = new ToggleButton(Minecraft.getMinecraft(), gui).setCheckMarker(true)
                .setTooltips(GuiLoc.lines("gui.rftools.enable_axis_rendering_in_the_preview"))
                .setText(I18n.format("gui.rftools.btn.axis")).setLayoutHint(new PositionalLayout.PositionalHint(x, y, 24, 16));
        showAxis.setPressed(true);
        toplevel.addChild(showAxis);
        return showAxis;
    }

    public static ToggleButton createBoxButton(Gui gui, Panel toplevel, int x, int y) {
        ToggleButton showAxis = new ToggleButton(Minecraft.getMinecraft(), gui).setCheckMarker(true)
                .setTooltips(GuiLoc.lines("gui.rftools.enable_preview_of_the_outer_bounds"))
                .setText(I18n.format("gui.rftools.btn.box")).setLayoutHint(new PositionalLayout.PositionalHint(x, y, 24, 16));
        showAxis.setPressed(true);
        toplevel.addChild(showAxis);
        return showAxis;
    }

    public static ToggleButton createScanButton(Gui gui, Panel toplevel, int x, int y) {
        ToggleButton showAxis = new ToggleButton(Minecraft.getMinecraft(), gui).setCheckMarker(true)
                .setTooltips(GuiLoc.lines("gui.rftools.show_a_visual_scanline_wherever_the_preview"))
                .setText(I18n.format("gui.rftools.btn.scanline")).setLayoutHint(new PositionalLayout.PositionalHint(x, y, 24, 16));
        showAxis.setPressed(true);
        toplevel.addChild(showAxis);
        return showAxis;
    }
}
