package mcjty.rftools.varia;

import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;

/**
 * The name of a block or an item, made on the server for a client. A dedicated server only knows the English
 * names, so where the name is simply the translation of a lang key the key goes to the client as well and
 * the client shows the name in its own language. This class has no client code.
 */
public class BlockNames {

    /**
     * The lang key of the name of this stack. Empty if the name is not the plain translation of a key (a name
     * given by a player, items that make their name in an other way): then only the name itself can be shown
     */
    @SuppressWarnings("deprecation")
    public static String key(ItemStack stack) {
        if (stack == null || stack.isEmpty() || stack.hasDisplayName()) {
            return "";
        }
        try {
            String key = stack.getUnlocalizedName() + ".name";
            if (!net.minecraft.util.text.translation.I18n.canTranslate(key)) {
                return "";
            }
            return net.minecraft.util.text.translation.I18n.translateToLocal(key).trim().equals(stack.getDisplayName()) ? key : "";
        } catch (RuntimeException e) {
            return "";
        }
    }

    /**
     * Same for the block at a position (the same stack as BlockTools.getReadableName uses)
     */
    public static String key(World world, BlockPos pos) {
        try {
            IBlockState state = world.getBlockState(pos);
            return key(state.getBlock().getItem(world, pos, state));
        } catch (RuntimeException e) {
            return "";
        }
    }

    /**
     * The name as it travels in a string that the client decodes (GuiLoc.decode): the key with the English
     * name to fall back on, or only the name
     */
    public static String encode(String key, String name) {
        return key == null || key.isEmpty() ? LocText.strip(name) : LocText.orElse(key, name);
    }

    /**
     * The name for a chat message
     */
    public static ITextComponent component(ItemStack stack) {
        String key = key(stack);
        return key.isEmpty() ? new TextComponentString(stack.getDisplayName()) : new TextComponentTranslation(key);
    }
}
