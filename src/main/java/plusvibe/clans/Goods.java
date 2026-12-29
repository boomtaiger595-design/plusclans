package plusvibe.clans;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.core.Holder;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Drinks, plants and the cigarette. */
public final class Goods {
    public static Block MARIJUANA;
    public static Block LARGE_MARIJUANA;
    private static final List<Item> ITEMS = new ArrayList<>();

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(PlusClans.ID, path);
    }

    private static Item item(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
        Item item = Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
        ITEMS.add(item);
        return item;
    }

    private static Block plant(String name, Block copy, Function<BlockBehaviour.Properties, Block> factory) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id(name));
        return Registry.register(BuiltInRegistries.BLOCK, key,
                factory.apply(BlockBehaviour.Properties.ofFullCopy(copy).setId(key).randomTicks()));
    }

    private static void drink(String name, String title, int color, Holder<MobEffect> effect, int ticks, int amplifier) {
        item(name, p -> new TitledItem(p, title, color), new Item.Properties().stacksTo(16)
                .component(DataComponents.CONSUMABLE, Consumables.defaultDrink()
                        // no particles
                        .onConsume(new ApplyStatusEffectsConsumeEffect(
                                new MobEffectInstance(effect, ticks, amplifier, false, false, true)))
                        .build()));
    }

    static void register() {
        int tenMinutes = 20 * 60 * 10;
        int tenSeconds = 20 * 10;
        // Speed III = amplifier 2
        drink("monster", "MONSTER", 0x55FFFF, MobEffects.SPEED, tenMinutes, 2);
        drink("redbull", "RED BULL", 0x5555FF, MobEffects.SPEED, tenMinutes, 2);
        drink("jagermeister", "J\u00e4germeister", 0x55FF55, MobEffects.NAUSEA, tenSeconds, 0);
        drink("jack_daniels", "JACK DANIEL'S", 0xFFFF55, MobEffects.NAUSEA, tenSeconds, 0);
        drink("baltika", "\u224b\u0411\u0430\u043b\u0442\u0438\u043a\u0430\u2779", 0xFF8C00, MobEffects.NAUSEA, tenSeconds, 0);
        drink("wine", "Carlo Rossi", 0xFF5555, MobEffects.NAUSEA, tenSeconds, 0);

        MARIJUANA = plant("marijuana", Blocks.FERN, MarijuanaBlock::new);
        LARGE_MARIJUANA = plant("large_marijuana", Blocks.LARGE_FERN, LargeMarijuanaBlock::new);
        item("marijuana", p -> new BlockItem(MARIJUANA, p), new Item.Properties().useBlockDescriptionPrefix());
        item("large_marijuana", p -> new BlockItem(LARGE_MARIJUANA, p), new Item.Properties().useBlockDescriptionPrefix());
        item("dried_marijuana", Item::new, new Item.Properties());
        item("cigarette", CigaretteItem::new, new Item.Properties().durability(6));

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(entries -> ITEMS.forEach(entries::accept));

        Feature<?> feature = new MarijuanaFeature();
        Registry.register(BuiltInRegistries.FEATURE, id("marijuana_patch"), feature);
        ResourceKey<PlacedFeature> placed = ResourceKey.create(Registries.PLACED_FEATURE, id("marijuana_patch"));
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.FOREST, Biomes.PLAINS),
                GenerationStep.Decoration.VEGETAL_DECORATION, placed);
    }
}
