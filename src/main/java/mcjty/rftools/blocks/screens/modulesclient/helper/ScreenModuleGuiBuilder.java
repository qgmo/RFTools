package mcjty.rftools.blocks.screens.modulesclient.helper;

import mcjty.lib.gui.events.BlockRenderEvent;
import mcjty.lib.gui.layout.HorizontalAlignment;
import mcjty.lib.gui.layout.HorizontalLayout;
import mcjty.lib.gui.layout.VerticalLayout;
import mcjty.lib.gui.widgets.*;
import mcjty.rftools.api.screens.FormatStyle;
import mcjty.rftools.api.screens.IModuleGuiBuilder;
import mcjty.rftools.blocks.screens.IModuleGuiChanged;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import mcjty.rftools.client.GuiLoc;
import mcjty.rftools.client.LocChoiceLabel;

public class ScreenModuleGuiBuilder implements IModuleGuiBuilder {
    private Minecraft mc;
    private Gui gui;
    private NBTTagCompound currentData;
    private IModuleGuiChanged moduleGuiChanged;

    private Panel panel;
    private List<Widget<?>> row = new ArrayList<>();

    public ScreenModuleGuiBuilder(Minecraft mc, Gui gui, NBTTagCompound currentData, IModuleGuiChanged moduleGuiChanged) {
        this.gui = gui;
        this.mc = mc;
        this.moduleGuiChanged = moduleGuiChanged;
        this.currentData = currentData;
        panel = new Panel(mc, gui).setLayout(new VerticalLayout().setVerticalMargin(3).setSpacing(1));
    }

    @Override
    public NBTTagCompound getCurrentData() {
        return currentData;
    }

    @Override
    public World getWorld() {
        return mc.player.getEntityWorld();
    }

    public Panel build() {
        nl();
        return panel;
    }

    @Override
    public ScreenModuleGuiBuilder label(String text) {
        Label label = new Label(mc, gui).setText(GuiLoc.eng(text));
        row.add(label);
        return this;
    }

    @Override
    public ScreenModuleGuiBuilder leftLabel(String text) {
        Label label = new Label(mc, gui).setText(GuiLoc.eng(text)).setHorizontalAlignment(HorizontalAlignment.ALIGN_LEFT);
        row.add(label);
        return this;
    }

    @Override
    public ScreenModuleGuiBuilder text(final String tagname, String... tooltip) {
        TextField textField = new TextField(mc, gui).setDesiredHeight(15).setTooltips(GuiLoc.engLines(tooltip)).addTextEvent((parent, newText) -> {
            currentData.setString(tagname, newText);
            moduleGuiChanged.updateData();
        });
        row.add(textField);
        if (currentData != null) {
            textField.setText(currentData.getString(tagname));
        }
        return this;
    }

    @Override
    public ScreenModuleGuiBuilder integer(final String tagname, String... tooltip) {
        TextField textField = new TextField(mc, gui).setDesiredHeight(15).setTooltips(GuiLoc.engLines(tooltip)).addTextEvent((parent, newText) -> {
            int value;
            try {
                value = Integer.parseInt(newText);
            } catch (NumberFormatException e) {
                value = 0;
            }
            currentData.setInteger(tagname, value);
            moduleGuiChanged.updateData();
        });
        row.add(textField);
        if (currentData != null) {
            if (currentData.hasKey(tagname)) {
                int dd = currentData.getInteger(tagname);
                textField.setText(Integer.toString(dd));
            }
        }
        return this;
    }

    @Override
    public ScreenModuleGuiBuilder toggle(final String tagname, String label, String... tooltip) {
        final ToggleButton toggleButton = new ToggleButton(mc, gui).setText(GuiLoc.eng(label)).setTooltips(GuiLoc.engLines(tooltip)).setDesiredHeight(14).setCheckMarker(true);
        toggleButton.addButtonEvent(parent -> {
            currentData.setBoolean(tagname, toggleButton.isPressed());
            moduleGuiChanged.updateData();
        });

        row.add(toggleButton);
        if (currentData != null) {
            toggleButton.setPressed(currentData.getBoolean(tagname));
        }
        return this;
    }

    @Override
    public ScreenModuleGuiBuilder toggleNegative(final String tagname, String label, String... tooltip) {
        final ToggleButton toggleButton = new ToggleButton(mc, gui).setText(GuiLoc.eng(label)).setTooltips(GuiLoc.engLines(tooltip)).setDesiredHeight(14).setDesiredWidth(36).setCheckMarker(true);
        toggleButton.addButtonEvent(parent -> {
            currentData.setBoolean(tagname, !toggleButton.isPressed());
            moduleGuiChanged.updateData();
        });

        row.add(toggleButton);
        if (currentData != null) {
            toggleButton.setPressed(!currentData.getBoolean(tagname));
        } else {
            toggleButton.setPressed(true);
        }
        return this;
    }

    @Override
    public ScreenModuleGuiBuilder color(final String tagname, String... tooltip) {
        ColorSelector colorSelector = new ColorSelector(mc, gui).setTooltips(GuiLoc.engLines(tooltip))
                .setDesiredWidth(20).setDesiredHeight(14).addChoiceEvent((parent, newColor) -> {
                    currentData.setInteger(tagname, newColor);
                    moduleGuiChanged.updateData();
                });
        row.add(colorSelector);
        if (currentData != null) {
            int currentColor = currentData.getInteger(tagname);
            if (currentColor != 0) {
                colorSelector.setCurrentColor(currentColor);
            }
        }
        return this;
    }

    @Override
    public IModuleGuiBuilder choices(String tagname, String tooltip, String... choices) {
        ChoiceLabel choiceLabel = new LocChoiceLabel(mc, gui).setTooltips(GuiLoc.engLines(tooltip))
                .setDesiredWidth(50).setDesiredHeight(14);
        for (String s : choices) {
            choiceLabel.addChoices(s);
        }
        choiceLabel.addChoiceEvent((parent, newChoice) -> {
            currentData.setString(tagname, newChoice);
            moduleGuiChanged.updateData();
        });
        row.add(choiceLabel);
        if (currentData != null) {
            String currentChoice = currentData.getString(tagname);
            if (!currentChoice.isEmpty()) {
                choiceLabel.setChoice(currentChoice);
            }
        }
        return this;
    }

    @Override
    public IModuleGuiBuilder choices(String tagname, Choice... choices) {
        // The name gives these choices their own translations (gui.rftools.choice.<tagname>.<choice>)
        ChoiceLabel choiceLabel = new LocChoiceLabel(mc, gui).setName(tagname)
                .setDesiredWidth(50).setDesiredHeight(14);
        Map<String, Integer> choicesMap = new HashMap<>(choices.length);
        for (int i = 0; i < choices.length; ++i) {
            Choice c = choices[i];
            String name = c.getName();
            choicesMap.put(name, i);
            choiceLabel.addChoices(name);
            choiceLabel.setChoiceTooltip(name, GuiLoc.engLines(c.getTooltips()));
        }
        choiceLabel.addChoiceEvent((parent, newChoice) -> {
            currentData.setInteger(tagname, choicesMap.get(newChoice));
            moduleGuiChanged.updateData();
        });
        row.add(choiceLabel);
        if (currentData != null) {
            int currentChoice = currentData.getInteger(tagname);
            if (currentChoice < choices.length && currentChoice >= 0) {
                choiceLabel.setChoice(choices[currentChoice].getName());
            }
        }
        return this;
    }

    @Override
    public ScreenModuleGuiBuilder format(String tagname) {
        ChoiceLabel label = setupFormatCombo(mc, gui, tagname, currentData, moduleGuiChanged);
        row.add(label);
        return this;
    }

    @Override
    public ScreenModuleGuiBuilder mode(String componentName) {
        ChoiceLabel label = setupModeCombo(mc, gui, componentName, currentData, moduleGuiChanged);
        row.add(label);
        return this;
    }

    @Override
    public ScreenModuleGuiBuilder block(String tagnamePos) {
        String monitoring;
        if (currentData.hasKey(tagnamePos + "x")) {
            int dim;
            if (currentData.hasKey(tagnamePos + "dim")) {
                dim = currentData.getInteger(tagnamePos + "dim");
            } else {
                // For compatibility reasons.
                dim = currentData.getInteger("dim");
            }
            World world = getWorld();
            if (dim == world.provider.getDimension()) {
                int x = currentData.getInteger(tagnamePos+"x");
                int y = currentData.getInteger(tagnamePos+"y");
                int z = currentData.getInteger(tagnamePos+"z");
                monitoring = GuiLoc.blockName(currentData.getString(tagnamePos+"key"), currentData.getString(tagnamePos+"name"));
                Block block = world.getBlockState(new BlockPos(x, y, z)).getBlock();
                row.add(new BlockRender(mc, gui).setRenderItem(block).setDesiredWidth(20));
                row.add(new Label(mc, gui).setText(x + "," + y + "," + z).setHorizontalAlignment(HorizontalAlignment.ALIGN_LEFT).setDesiredWidth(150));
            } else {
                monitoring = GuiLoc.eng("<unreachable>");
            }
        } else {
            monitoring = GuiLoc.eng("<not set>");
        }
        row.add(new Label(mc, gui).setText(monitoring));

        return this;
    }

    @Override
    public IModuleGuiBuilder ghostStack(String tagname) {
        ItemStack stack = ItemStack.EMPTY;
        if (currentData.hasKey(tagname)) {
            stack = new ItemStack(currentData.getCompoundTag(tagname));
        }

        BlockRender blockRender = new BlockRender(mc, gui).setRenderItem(stack).setDesiredWidth(18).setDesiredHeight(18).setFilledRectThickness(1).setFilledBackground(0xff555555);
        row.add(blockRender);
        blockRender.addSelectionEvent(new BlockRenderEvent() {
            @Override
            public void select(Widget<?> widget) {
                ItemStack holding = Minecraft.getMinecraft().player.inventory.getItemStack();
                if (holding.isEmpty()) {
                    currentData.removeTag(tagname);
                    blockRender.setRenderItem(null);
                } else {
                    ItemStack copy = holding.copy();
                    copy.setCount(1);
                    blockRender.setRenderItem(copy);
                    NBTTagCompound tc = new NBTTagCompound();
                    copy.writeToNBT(tc);
                    currentData.setTag(tagname, tc);
                }
                moduleGuiChanged.updateData();
            }

            @Override
            public void doubleClick(Widget<?> widget) {

            }
        });

        return this;
    }

    @Override
    public ScreenModuleGuiBuilder nl() {
        if (row.size() == 1) {
            panel.addChild(row.get(0).setDesiredHeight(16));
            row.clear();
        } else if (!row.isEmpty()) {
            Panel rowPanel = new Panel(mc, gui).setLayout(new HorizontalLayout()).setDesiredHeight(16);
            for (Widget<?> widget : row) {
                rowPanel.addChild(widget);
            }
            panel.addChild(rowPanel);
            row.clear();
        }

        return this;
    }

    private static ChoiceLabel setupFormatCombo(Minecraft mc, Gui gui, String tagname, final NBTTagCompound currentData, final IModuleGuiChanged moduleGuiChanged) {
        final String modeFull = FormatStyle.MODE_FULL.getName();
        final String modeCompact = FormatStyle.MODE_COMPACT.getName();
        final String modeCommas = FormatStyle.MODE_COMMAS.getName();
        final ChoiceLabel modeButton = new LocChoiceLabel(mc, gui).setDesiredWidth(58).setDesiredHeight(14).addChoices(modeFull, modeCompact, modeCommas).
                setChoiceTooltip(modeFull, GuiLoc.lines("gui.rftools.full_format_3123555")).
                setChoiceTooltip(modeCompact, GuiLoc.lines("gui.rftools.compact_format_3_1m")).
                setChoiceTooltip(modeCommas, GuiLoc.lines("gui.rftools.comma_format_3_123_555")).
                addChoiceEvent((parent, newChoice) -> {
//                    currentData.setInteger(tagname, FormatStyle.getStyle(newChoice).ordinal());
                    currentData.setString(tagname, FormatStyle.getStyle(newChoice).getName());
                    moduleGuiChanged.updateData();
                });

        //FormatStyle currentFormat = FormatStyle.values()[currentData.getInteger(tagname)];
        FormatStyle currentFormat = FormatStyle.getStyle(currentData.getString(tagname));
        modeButton.setChoice(currentFormat.getName());

        return modeButton;
    }

    private static ChoiceLabel setupModeCombo(Minecraft mc, Gui gui, final String componentName, final NBTTagCompound currentData, final IModuleGuiChanged moduleGuiChanged) {
        String modeNone = "None";
        final String modePertick = componentName + "/t";
        final String modePct = componentName + "%";
        final ChoiceLabel modeButton = new LocChoiceLabel(mc, gui).setDesiredWidth(50).setDesiredHeight(14).addChoices(modeNone, componentName, modePertick, modePct).
                setChoiceTooltip(modeNone, GuiLoc.lines("gui.rftools.no_text_is_shown")).
                setChoiceTooltip(componentName, GuiLoc.lines("gui.rftools.show_the_amount_of", componentName)).
                setChoiceTooltip(modePertick, GuiLoc.lines("gui.rftools.show_the_average_tick", componentName)).
                setChoiceTooltip(modePct, GuiLoc.lines("gui.rftools.show_the_amount_of_as_a_percentage", componentName)).
                addChoiceEvent((parent, newChoice) -> {
                    if (componentName.equals(newChoice)) {
                        currentData.setBoolean("showdiff", false);
                        currentData.setBoolean("showpct", false);
                        currentData.setBoolean("hidetext", false);
                    } else if (modePertick.equals(newChoice)) {
                        currentData.setBoolean("showdiff", true);
                        currentData.setBoolean("showpct", false);
                        currentData.setBoolean("hidetext", false);
                    } else if (modePct.equals(newChoice)) {
                        currentData.setBoolean("showdiff", false);
                        currentData.setBoolean("showpct", true);
                        currentData.setBoolean("hidetext", false);
                    } else {
                        currentData.setBoolean("showdiff", false);
                        currentData.setBoolean("showpct", false);
                        currentData.setBoolean("hidetext", true);
                    }
                    moduleGuiChanged.updateData();
                });


        if (currentData.getBoolean("hidetext")) {
            modeButton.setChoice(modeNone);
        } else if (currentData.getBoolean("showdiff")) {
            modeButton.setChoice(modePertick);
        } else if (currentData.getBoolean("showpct")) {
            modeButton.setChoice(modePct);
        } else {
            modeButton.setChoice(componentName);
        }

        return modeButton;
    }
}
