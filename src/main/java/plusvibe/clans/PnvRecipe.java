package plusvibe.clans;

import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** Netherite helmet -> PNV. Enchantments of the helmet are kept. */
public class PnvRecipe extends CustomRecipe {
    public static final CustomRecipe.Serializer<PnvRecipe> SERIALIZER = new CustomRecipe.Serializer<>(PnvRecipe::new);

    public PnvRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        if (input.width() != 3 || input.height() != 3) return false;
        for (int i = 0; i < 3; i++) {
            if (!input.getItem(i).is(Items.AMETHYST_SHARD) || !input.getItem(6 + i).is(Items.LIME_STAINED_GLASS)) return false;
        }
        ItemStack helmet = input.getItem(4);
        return input.getItem(3).is(Items.IRON_INGOT) && input.getItem(5).is(Items.IRON_INGOT)
                && helmet.is(Items.NETHERITE_HELMET) && !Gear.isPnv(helmet) && Gear.effectsOf(helmet).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack helmet = input.getItem(4).copyWithCount(1);
        CompoundTag tag = helmet.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putBoolean(Gear.PNV, true);
        helmet.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        helmet.set(DataComponents.ITEM_NAME, Component.literal("PNV").withStyle(ChatFormatting.GREEN));
        return helmet;
    }

    @Override
    public RecipeSerializer<? extends CustomRecipe> getSerializer() {
        return SERIALIZER;
    }
}
