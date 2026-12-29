package plusvibe.clans;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

public class PlusClans implements ModInitializer {
    public static final String ID = "plusclans";
    public static Block CLAN_BLOCK;

    @Override
    public void onInitialize() {
        Identifier id = Identifier.fromNamespaceAndPath(ID, "clan_block");
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);

        // same strength and blast resistance as obsidian, pistons cannot move it
        CLAN_BLOCK = Registry.register(BuiltInRegistries.BLOCK, blockKey, new ClanBlock(
                BlockBehaviour.Properties.of().setId(blockKey).strength(50.0F, 1200.0F)
                        .requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK)));
        Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(
                CLAN_BLOCK, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));

        DefaultItemComponentEvents.MODIFY.register(context -> context.modify(
                Items.TOTEM_OF_UNDYING, builder -> builder.set(DataComponents.MAX_STACK_SIZE, 8)));

        PayloadTypeRegistry.playS2C().register(Net.View.TYPE, Net.View.CODEC);
        PayloadTypeRegistry.playC2S().register(Net.Action.TYPE, Net.Action.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Net.Action.TYPE,
                (payload, context) -> Clans.handle(context.player(), payload));

        // only the owner can break a clan block
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (!state.is(CLAN_BLOCK) || !(player instanceof ServerPlayer serverPlayer)) return true;
            return Clans.canBreak(serverPlayer, pos);
        });

        ServerLifecycleEvents.SERVER_STARTED.register(Clans::syncTeams);
        Protection.register();
        Border.register();
        GunMobs.register();
        PayloadTypeRegistry.playS2C().register(Net.Stats.TYPE, Net.Stats.CODEC);
        Stats.register();
        PayloadTypeRegistry.playS2C().register(Net.Locked.TYPE, Net.Locked.CODEC);
        Auth.register();
        Gear.register();
        PayloadTypeRegistry.playS2C().register(Net.Smoke.TYPE, Net.Smoke.CODEC);
        Goods.register();

        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> {
            dispatcher.register(Commands.literal("accept").executes(c -> Clans.accept(c.getSource().getPlayerOrException())));
            dispatcher.register(Commands.literal("decline").executes(c -> Clans.decline(c.getSource().getPlayerOrException())));
            dispatcher.register(Commands.literal("home").executes(c -> Clans.home(c.getSource().getPlayerOrException())));
        });
    }
}
