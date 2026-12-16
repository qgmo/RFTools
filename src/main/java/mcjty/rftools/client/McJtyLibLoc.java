package mcjty.rftools.client;

import mcjty.lib.blocks.GenericBlock;
import mcjty.lib.gui.GenericGuiContainer;
import mcjty.lib.gui.GuiItemScreen;
import mcjty.lib.gui.GuiSideWindow;
import mcjty.lib.gui.Window;
import mcjty.lib.gui.WindowManager;
import mcjty.lib.gui.widgets.AbstractContainerWidget;
import mcjty.lib.gui.widgets.AbstractLabel;
import mcjty.lib.gui.widgets.Widget;
import mcjty.lib.varia.Logging;
import mcjty.rftools.varia.LibTexts;
import net.minecraft.block.Block;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * McJtyLib has no lang files, its own texts are English: the tooltip lines of all blocks (energy, infusing,
 * owner), the side window of every gui (manual and style buttons) and the color selector. They are
 * translated here from the outside: the tooltip lines when the tooltip is made and the widgets right
 * before a gui is drawn.
 */
@SideOnly(Side.CLIENT)
public class McJtyLibLoc {

    private static Field containerSideWindow;
    private static Field containerWindowManager;
    private static Field itemScreenSideWindow;
    private static Field managerModalWindows;
    private static boolean failed = false;

    private static final Map<String, String> DYE_KEYS = new HashMap<>();

    static {
        for (EnumDyeColor color : EnumDyeColor.values()) {
            // The color selector uses the internal name of the dye as tooltip. Vanilla has the names of the colors
            DYE_KEYS.put(color.getDyeColorName(), "item.fireworksCharge." + color.getUnlocalizedName());
        }
    }

    private static String format(String key, Object[] args) {
        return I18n.format(key, args);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemBlock)) {
            return;
        }
        Block block = ((ItemBlock) stack.getItem()).getBlock();
        if (!(block instanceof GenericBlock)) {
            return;
        }
        List<String> tooltip = event.getToolTip();
        // Line 0 is the name of the item (can be given by a player)
        for (int i = 1; i < tooltip.size(); i++) {
            String line = tooltip.get(i);
            String translated = LibTexts.tooltipLine(line, McJtyLibLoc::format);
            if (translated != line) {
                tooltip.set(i, translated);
            }
        }
    }

    @SubscribeEvent
    public void onDrawScreen(GuiScreenEvent.DrawScreenEvent.Pre event) {
        GuiScreen gui = event.getGui();
        if (failed || gui == null) {
            return;
        }
        try {
            if (gui instanceof GenericGuiContainer) {
                init();
                localize((GuiSideWindow) containerSideWindow.get(gui));
                WindowManager manager = (WindowManager) containerWindowManager.get(gui);
                if (manager != null) {
                    // The color selector is a modal window
                    for (Object window : new ArrayList<>((List<?>) managerModalWindows.get(manager))) {
                        localize(((Window) window).getToplevel());
                    }
                }
            } else if (gui instanceof GuiItemScreen) {
                init();
                localize((GuiSideWindow) itemScreenSideWindow.get(gui));
            }
        } catch (Exception e) {
            // Without this these few texts stay English
            failed = true;
            Logging.getLogger().warn("Could not translate the McJtyLib widgets: " + e);
        }
    }

    private static void init() throws NoSuchFieldException {
        if (containerSideWindow == null) {
            containerSideWindow = field(GenericGuiContainer.class, "sideWindow");
            containerWindowManager = field(GenericGuiContainer.class, "windowManager");
            itemScreenSideWindow = field(GuiItemScreen.class, "sideWindow");
            managerModalWindows = field(WindowManager.class, "modalWindows");
        }
    }

    private static Field field(Class<?> cls, String name) throws NoSuchFieldException {
        Field field = cls.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static void localize(GuiSideWindow sideWindow) {
        if (sideWindow != null && sideWindow.getWindow() != null) {
            localize(sideWindow.getWindow().getToplevel());
        }
    }

    private static String translate(String text) {
        String key = LibTexts.widgetKey(text);
        if (key == null) {
            key = DYE_KEYS.get(text);
        }
        return key != null && I18n.hasKey(key) ? I18n.format(key) : text;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void localize(Widget<?> widget) {
        if (widget == null) {
            return;
        }
        if (widget instanceof AbstractLabel) {
            AbstractLabel<?> label = (AbstractLabel<?>) widget;
            String text = label.getText();
            String translated = translate(text);
            if (translated != text) {
                label.setText(translated);
            }
        }
        List<String> tooltips = widget.getTooltips();
        if (tooltips != null) {
            String[] translated = null;
            for (int i = 0; i < tooltips.size(); i++) {
                String text = tooltips.get(i);
                String t = translate(text);
                if (t != text) {
                    if (translated == null) {
                        translated = tooltips.toArray(new String[0]);
                    }
                    translated[i] = t;
                }
            }
            if (translated != null) {
                ((Widget) widget).setTooltips(translated);
            }
        }
        if (widget instanceof AbstractContainerWidget) {
            for (Widget<?> child : ((AbstractContainerWidget<?>) widget).getChildren()) {
                localize(child);
            }
        }
    }
}
