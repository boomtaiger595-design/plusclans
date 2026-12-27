package plusvibe.clans;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public class ClanScreen extends Screen {
    private static final int W = 300;
    private static final int H = 180;

    private Net.View view;
    private EditBox commandBox;
    private EditBox nameBox;

    public ClanScreen(Net.View view) {
        super(Component.literal("Clan"));
        this.view = view;
    }

    void update(Net.View newView) {
        this.view = newView;
    }

    @Override
    protected void init() {
        int left = (width - W) / 2;
        int top = (height - H) / 2;

        commandBox = new EditBox(font, left + 8, top + 20, W - 56, 18, Component.literal("Command"));
        commandBox.setMaxLength(80);
        commandBox.setHint(Component.literal("/add <nick> <role>"));
        addRenderableWidget(commandBox);
        addRenderableWidget(Button.builder(Component.literal("OK"), b -> runCommand())
                .bounds(left + W - 44, top + 19, 36, 20).build());

        nameBox = new EditBox(font, left + 8, top + H - 28, 130, 18, Component.literal("Clan name"));
        nameBox.setMaxLength(24);
        nameBox.setValue(view.name());
        addRenderableWidget(nameBox);
        addRenderableWidget(Button.builder(Component.literal("Save"), b -> rename())
                .bounds(left + 142, top + H - 29, 36, 20).build());
    }

    private void runCommand() {
        if (commandBox.getValue().isBlank()) return;
        ClientPlayNetworking.send(new Net.Action(view.pos(), false, commandBox.getValue()));
        commandBox.setValue("");
    }

    private void rename() {
        ClientPlayNetworking.send(new Net.Action(view.pos(), true, nameBox.getValue()));
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 257 || event.key() == 335) { // Enter
            if (commandBox.isFocused()) {
                runCommand();
                return true;
            }
            if (nameBox.isFocused()) {
                rename();
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int left = (width - W) / 2;
        int top = (height - H) / 2;
        g.fill(left, top, left + W, top + H, 0xF0202020);
        super.render(g, mouseX, mouseY, delta);

        ChatFormatting format = ChatFormatting.getByName(view.color());
        Integer rgb = format == null ? null : format.getColor();
        int color = 0xFF000000 | (rgb == null ? 0xFFFFFF : rgb);

        g.drawString(font, view.name(), left + 8, top + 7, color);
        g.drawString(font, "Members " + view.names().size() + "/8", left + 188, top + 46, 0xFFFFFFFF);
        for (int i = 0; i < view.names().size(); i++) {
            String role = view.roles().get(i);
            String icon = role.equals("owner") ? "\u2654 " : role.equals("warrior") ? "\u2694 " : "";
            g.drawString(font, icon + view.names().get(i), left + 188, top + 60 + i * 12, color);
        }
        g.drawWordWrap(font, Component.literal(view.message()), left + 8, top + 48, 170, 0xFFFFFF55);
        g.drawString(font, "Clan name:", left + 8, top + H - 40, 0xFFAAAAAA);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
