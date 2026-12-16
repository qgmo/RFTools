package mcjty.rftools.items.builder;

import mcjty.lib.container.InventoryHelper;
import mcjty.rftools.RFTools;
import mcjty.rftools.blocks.builder.BuilderConfiguration;
import mcjty.rftools.blocks.builder.BuilderTileEntity;
import mcjty.rftools.shapes.Shape;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import net.minecraft.client.resources.I18n;
import mcjty.rftools.client.GuiLoc;
import mcjty.rftools.varia.LocText;

public enum ShapeCardType {
    CARD_UNKNOWN(-2),          // Not known yet
    CARD_SPACE(-1),            // Not a shape card but a space card instead

    CARD_SHAPE(0, "def", false, false, false, BuilderTileEntity::buildBlock, null,
            () -> BuilderConfiguration.builderRfPerOperation.get(),
            "This item can be configured as a shape. You",
            "can then use it in the shield projector to make",
            "a shield of that shape or in the builder to",
            "actually build the shape") {
        @Override
        public void addHudLog(List<String> list, InventoryHelper inventoryHelper) {
            list.add("    " + LocText.of("hud.rftools.card.shape"));
            ItemStack shapeCard = inventoryHelper.getStackInSlot(BuilderTileEntity.SLOT_TAB);
            if (!shapeCard.isEmpty()) {
                Shape shape = ShapeCardItem.getShape(shapeCard);
                if (shape != null) {
                    list.add("    " + LocText.of("gui.rftools.choice." + LocText.choiceKey(shape.getDescription())));
                }
            }
        }
    },

    CARD_VOID(1, "void", false, false, false, BuilderTileEntity::voidBlock, "hud.rftools.card.void",
            () -> (BuilderConfiguration.builderRfPerQuarry.get() * (int) BuilderConfiguration.voidShapeCardFactor.get()),
            "This item will cause the builder to void",
            "all blocks in the configured space."),

    CARD_QUARRY(2, "quarry", true, false, false, BuilderTileEntity::quarryBlock, "hud.rftools.card.quarry",
            () -> BuilderConfiguration.builderRfPerQuarry.get(),
            "This item will cause the builder to quarry",
            "all blocks in the configured space and replace",
            "them with %s."),

    CARD_QUARRY_SILK(3, "quarry_silk", true, false, false, BuilderTileEntity::silkQuarryBlock, "hud.rftools.card.quarry_silk",
            () -> (int) (BuilderConfiguration.builderRfPerQuarry.get() * BuilderConfiguration.silkquarryShapeCardFactor.get()),
            "This item will cause the builder to quarry",
            "all blocks in the configured space and replace",
            "them with %s.",
            "Blocks are harvested with silk touch"),

    CARD_QUARRY_FORTUNE(4, "quarry_fortune", true, false, true, BuilderTileEntity::quarryBlock, "hud.rftools.card.quarry_fortune",
            () -> (int) (BuilderConfiguration.builderRfPerQuarry.get() * BuilderConfiguration.fortunequarryShapeCardFactor.get()),
            "This item will cause the builder to quarry",
            "all blocks in the configured space and replace",
            "them with %s.",
            "Blocks are harvested with fortune"),

    CARD_QUARRY_CLEAR(5, "quarry_clear", true, true, false, BuilderTileEntity::quarryBlock, "hud.rftools.card.quarry",
            () -> BuilderConfiguration.builderRfPerQuarry.get(),
            "This item will cause the builder to quarry",
            "all blocks in the configured space"),

    CARD_QUARRY_CLEAR_SILK(6, "quarry_clear_silk", true, true, false, BuilderTileEntity::silkQuarryBlock, "hud.rftools.card.quarry_silk",
            () -> (int) (BuilderConfiguration.builderRfPerQuarry.get() * BuilderConfiguration.silkquarryShapeCardFactor.get()),
            "This item will cause the builder to quarry",
            "all blocks in the configured space.",
            "Blocks are harvested with silk touch"),

    CARD_QUARRY_CLEAR_FORTUNE(7, "quarry_clear_fortune", true, true, true, BuilderTileEntity::quarryBlock, "hud.rftools.card.quarry_fortune",
            () -> (int) (BuilderConfiguration.builderRfPerQuarry.get() * BuilderConfiguration.fortunequarryShapeCardFactor.get()),
            "This item will cause the builder to quarry",
            "all blocks in the configured space.",
            "Blocks are harvested with fortune"),

    CARD_PUMP(8, "pump", false, false, false, BuilderTileEntity::pumpBlock, "hud.rftools.card.pump",
            () -> BuilderConfiguration.builderRfPerLiquid.get(),
            "This item will cause the builder to collect",
            "all liquids in the configured space.",
            "The liquid will be replaced with %s."),

    CARD_PUMP_CLEAR(9, "pump_clear", false, true, false, BuilderTileEntity::pumpBlock, "hud.rftools.card.pump",
            () -> BuilderConfiguration.builderRfPerLiquid.get(),
            "This item will cause the builder to collect",
            "all liquids in the configured space.",
            "The liquid will be removed from the world"),

    CARD_PUMP_LIQUID(10, "liquid", false, false, false, BuilderTileEntity::placeLiquidBlock, "hud.rftools.card.liquid",
            () -> BuilderConfiguration.builderRfPerLiquid.get(),
            "This item will cause the builder to place",
            "liquids from an tank on top/bottom into the world.");

    private static String getDirtOrCobbleName() {
        IBlockState state = BuilderConfiguration.getQuarryReplace();
        Block block = state.getBlock();
        Item item = Item.getItemFromBlock(block);
        if(item == Items.AIR || !item.getHasSubtypes()) {
            return block.getLocalizedName();
        } else {
            return new ItemStack(item, 1, block.getMetaFromState(state)).getDisplayName(); // TODO see if this can be made less fragile
        }
    }

    private final int damage;
    private final Supplier<Integer> rfNeeded;
    private final ModelResourceLocation modelResourceLocation;
    private final ShapeCardType.SingleBlockHandler singleBlockHandler;
    private final String hudLogEntry;
    private final boolean quarry, clearing, fortune;
    private final List<String> information;

    private static final Map<Integer, ShapeCardType> SHAPE_TYPE_MAP;

    static {
        SHAPE_TYPE_MAP = new HashMap<>(ShapeCardType.values().length);
        for (ShapeCardType type : ShapeCardType.values()) {
            SHAPE_TYPE_MAP.put(type.damage, type);
        }
    }

    public static ShapeCardType fromDamage(int damage) {
        return SHAPE_TYPE_MAP.get(damage);
    }

    private ShapeCardType(int damage) {
        this(damage, null, false, false, false, BuilderTileEntity::suspend, null, () -> 0);
    }

    private ShapeCardType(int damage, String resourceSuffix, boolean quarry, boolean clearing, boolean fortune, ShapeCardType.SingleBlockHandler singleBlockHandler, String hudLogEntry, Supplier<Integer> rfNeeded, String... information) {
        this.damage = damage;
        this.modelResourceLocation = resourceSuffix == null ? null : new ModelResourceLocation(RFTools.MODID + ":shape_card_" + resourceSuffix, "inventory");
        this.quarry = quarry;
        this.clearing = clearing;
        this.fortune = fortune;
        this.rfNeeded = rfNeeded;
        this.singleBlockHandler = singleBlockHandler;
        this.hudLogEntry = hudLogEntry;
        this.information = Arrays.asList(information);
    }

    public int getDamage() {
        return damage;
    }

    public boolean isQuarry() {
        return quarry;
    }

    public boolean isClearing() {
        return clearing;
    }

    public boolean isFortune() {
        return fortune;
    }

    public int getRfNeeded() {
        return rfNeeded.get();
    }

    public ModelResourceLocation getModelResourceLocation() {
        return modelResourceLocation;
    }

    public void addHudLog(List<String> list, InventoryHelper inventoryHelper) {
        if(hudLogEntry != null) {
            list.add("    " + LocText.of(hudLogEntry));
        }
        if(isClearing()) {
            list.add("    " + LocText.of("hud.rftools.card.clearing"));
        }
    }

    public void addInformation(List<String> list) {
        if (!information.isEmpty()) {
            // The description is looked up with the English text as identification. %s is the replacement block
            String english = org.apache.commons.lang3.StringUtils.join(information, '\n');
            String key = GuiLoc.engKey(english);
            String text = I18n.hasKey(key) ? I18n.format(key, getDirtOrCobbleName()) : english.replace("%s", getDirtOrCobbleName());
            for (String line : org.apache.commons.lang3.StringUtils.split(text, '\n')) {
                list.add(TextFormatting.WHITE + line);
            }
        }
        list.add(I18n.format("tooltip.rftools.max_area_sx_sx_s", BuilderConfiguration.maxBuilderDimension.get(), Math.min(256, BuilderConfiguration.maxBuilderDimension.get()), BuilderConfiguration.maxBuilderDimension.get()));
        list.add(I18n.format("tooltip.rftools.base_cost_s_rf_t_per_block", rfNeeded.get()));
        list.add(I18n.format(this == CARD_SHAPE ? "tooltip.rftools.final_cost_depends_on_infusion_level" : "tooltip.rftools.final_cost_depends_on_infusion_level_and_block_hardness"));
    }

    public boolean handleSingleBlock(BuilderTileEntity te, int rfNeeded, BlockPos srcPos, IBlockState srcState, IBlockState pickState) {
        return singleBlockHandler.handleSingleBlock(te, rfNeeded, srcPos, srcState, pickState);
    }

    @FunctionalInterface
    public interface SingleBlockHandler {
        public boolean handleSingleBlock(BuilderTileEntity te, int rfNeeded, BlockPos srcPos, IBlockState srcState, IBlockState pickState);
    }
}
