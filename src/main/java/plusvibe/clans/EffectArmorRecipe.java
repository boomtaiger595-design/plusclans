package plusvibe.clans;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Armor in the middle, 8 potions of one effect (or torches / diamond pickaxes) around it. */
public class EffectArmorRecipe extends CustomRecipe {
    public static final CustomRecipe.Serializer<EffectArmorRecipe> SERIALIZER =
            new CustomRecipe.Serializer<>(EffectArmorRecipe::new);

    public EffectArmorRecipe(CraftingBookCategory category) {
        super(category);
    }

    private static boolean isArmor(ItemStack stack) {
        return stack.is(ItemTags.HEAD_ARMOR) || stack.is(ItemTags.CHEST_ARMOR)
                || stack.is(ItemTags.LEG_ARMOR) || stack.is(ItemTags.FOOT_ARMOR);
    }

    /** Effects given by one ingredient, empty if it is not allowed. */
    private static Set<Holder<MobEffect>> effectsFrom(ItemStack stack) {
        Set<Holder<MobEffect>> effects = new LinkedHashSet<>();
        if (stack.is(Items.TORCH)) {
            effects.add(MobEffects.GLOWING);
        } else if (stack.is(Items.DIAMOND_PICKAXE)) {
            effects.add(MobEffects.HASTE);
        } else if (stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION)) {
            PotionContents potion = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
            for (MobEffectInstance effect : potion.getAllEffects()) {
                if (effect.getEffect().equals(MobEffects.NIGHT_VISION) || effect.getEffect().value().isInstantenous()) {
                    return Set.of();
                }
                effects.add(effect.getEffect());
            }
        }
        return effects;
    }

    private static Set<Holder<MobEffect>> find(CraftingInput input) {
        if (input.width() != 3 || input.height() != 3) return Set.of();
        ItemStack armor = input.getItem(4);
        if (!isArmor(armor) || !Gear.effectsOf(armor).isEmpty() || Gear.isPnv(armor)) return Set.of();
        Set<Holder<MobEffect>> result = null;
        for (int i = 0; i < 9; i++) {
            if (i == 4) continue;
            Set<Holder<MobEffect>> effects = effectsFrom(input.getItem(i));
            if (effects.isEmpty() || (result != null && !result.equals(effects))) return Set.of();
            result = effects;
        }
        return result;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !find(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        Set<Holder<MobEffect>> effects = find(input);
        if (effects.isEmpty()) return ItemStack.EMPTY;
        ItemStack armor = input.getItem(4).copyWithCount(1);

        List<String> ids = new ArrayList<>();
        List<Component> lines = new ArrayList<>();
        ItemLore old = armor.getOrDefault(DataComponents.LORE, ItemLore.EMPTY);
        lines.addAll(old.lines());
        for (Holder<MobEffect> effect : effects) {
            ids.add(effect.getRegisteredName());
            ChatFormatting color = effect.value().getCategory() == MobEffectCategory.HARMFUL
                    ? ChatFormatting.RED : ChatFormatting.BLUE;
            lines.add(Component.translatable(effect.value().getDescriptionId())
                    .withStyle(style -> style.withItalic(false).withColor(color)));
        }
        CompoundTag tag = armor.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putString(Gear.EFFECTS, String.join(",", ids));
        armor.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        armor.set(DataComponents.LORE, new ItemLore(lines));
        return armor;
    }

    @Override
    public RecipeSerializer<? extends CustomRecipe> getSerializer() {
        return SERIALIZER;
    }
}
