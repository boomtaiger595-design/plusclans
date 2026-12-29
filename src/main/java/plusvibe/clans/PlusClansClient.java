package plusvibe.clans;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import plusvibe.clans.mixin.client.PostEffectInvoker;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.resources.Identifier;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;

public class PlusClansClient implements ClientModInitializer {
    private static Net.Stats stats;

    private static boolean locked;

    /** Creeper vision while the PNV helmet is worn. */
    private static void creeperVision(Minecraft client) {
        Identifier creeper = Identifier.withDefaultNamespace("creeper");
        boolean wear = client.player != null && Gear.isPnv(client.player.getItemBySlot(EquipmentSlot.HEAD));
        boolean active = creeper.equals(client.gameRenderer.currentPostEffect());
        if (wear && !active) {
            ((PostEffectInvoker) client.gameRenderer).plusclans$setPostEffect(creeper);
        } else if (!wear && active && client.getCameraEntity() == client.player) {
            client.gameRenderer.clearPostEffect();
        }
    }

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(PlusClansClient::creeperVision);
        ClientPlayNetworking.registerGlobalReceiver(Net.Locked.TYPE, (payload, context) -> locked = payload.locked());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> locked = false);
        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            if (!locked) return;
            var o = client.options;
            for (var key : new net.minecraft.client.KeyMapping[]{o.keyUp, o.keyDown, o.keyLeft, o.keyRight,
                    o.keyJump, o.keyShift, o.keySprint, o.keyInventory, o.keyDrop}) {
                key.setDown(false);
                while (key.consumeClick()) { }
            }
            if (client.screen instanceof AbstractContainerScreen<?>) client.setScreen(null);
        });
        ClientPlayNetworking.registerGlobalReceiver(Net.Stats.TYPE, (payload, context) -> stats = payload);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> stats = null);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(PlusClans.ID, "kd"), (graphics, delta) -> {
            Minecraft client = Minecraft.getInstance();
            Net.Stats s = stats;
            if (s == null || locked || client.options.hideGui) return;
            int bottom = graphics.guiHeight();
            graphics.drawString(client.font, "pvp K/D " + s.pvpKills() + "/" + s.pvpDeaths(), 4, bottom - 22, 0xFFFFFFFF);
            graphics.drawString(client.font, "pve K/D " + s.pveKills() + "/" + s.pveDeaths(), 4, bottom - 11, 0xFFFFFFFF);
        });
        ClientPlayNetworking.registerGlobalReceiver(Net.View.TYPE, (view, context) -> {
            Minecraft client = context.client();
            if (client.screen instanceof ClanScreen screen) {
                screen.update(view);
            } else if (view.open()) {
                client.setScreen(new ClanScreen(view));
            }
        });
    }
}
