package plusvibe.clans;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

public class PlusClansClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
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
