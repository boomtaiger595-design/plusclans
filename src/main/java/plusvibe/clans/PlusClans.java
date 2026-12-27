package plusvibe.clans;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class PlusClans implements ModInitializer {
    public static final String ID = "plusclans";

    @Override
    public void onInitialize() {
        Identifier id = Identifier.fromNamespaceAndPath(ID, "clan_block");
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);

        // same strength and blast resistance as obsidian
        Block clanBlock = Registry.register(BuiltInRegistries.BLOCK, blockKey, new Block(
                BlockBehaviour.Properties.of().setId(blockKey).strength(50.0F, 1200.0F).requiresCorrectToolForDrops()));
        Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(
                clanBlock, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));

        DefaultItemComponentEvents.MODIFY.register(context -> context.modify(
                Items.TOTEM_OF_UNDYING, builder -> builder.set(DataComponents.MAX_STACK_SIZE, 8)));
    }
}
