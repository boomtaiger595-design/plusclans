package plusvibe.clans;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Item with a fixed bold colored name. */
public class TitledItem extends Item {
    private final Component title;

    public TitledItem(Properties properties, String title, int color) {
        super(properties);
        this.title = Component.literal(title)
                .withStyle(style -> style.withColor(color).withBold(true).withItalic(false));
    }

    @Override
    public Component getName(ItemStack stack) {
        return title;
    }
}
