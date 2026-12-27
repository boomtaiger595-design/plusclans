package plusvibe.clans;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.List;

public final class Net {
    public record View(BlockPos pos, String name, String color, List<String> names, List<String> roles,
                       String message, boolean owner, boolean open) implements CustomPacketPayload {
        public static final Type<View> TYPE = new Type<>(Identifier.fromNamespaceAndPath(PlusClans.ID, "view"));
        public static final StreamCodec<RegistryFriendlyByteBuf, View> CODEC = CustomPacketPayload.codec(
                (p, buf) -> {
                    buf.writeBlockPos(p.pos);
                    buf.writeUtf(p.name);
                    buf.writeUtf(p.color);
                    buf.writeCollection(p.names, (b, s) -> b.writeUtf(s));
                    buf.writeCollection(p.roles, (b, s) -> b.writeUtf(s));
                    buf.writeUtf(p.message);
                    buf.writeBoolean(p.owner);
                    buf.writeBoolean(p.open);
                },
                buf -> new View(buf.readBlockPos(), buf.readUtf(), buf.readUtf(),
                        buf.readList(FriendlyByteBuf::readUtf), buf.readList(FriendlyByteBuf::readUtf),
                        buf.readUtf(), buf.readBoolean(), buf.readBoolean()));

        @Override
        public Type<View> type() {
            return TYPE;
        }
    }

    public record Action(BlockPos pos, boolean rename, String text) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(Identifier.fromNamespaceAndPath(PlusClans.ID, "action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = CustomPacketPayload.codec(
                (p, buf) -> {
                    buf.writeBlockPos(p.pos);
                    buf.writeBoolean(p.rename);
                    buf.writeUtf(p.text);
                },
                buf -> new Action(buf.readBlockPos(), buf.readBoolean(), buf.readUtf()));

        @Override
        public Type<Action> type() {
            return TYPE;
        }
    }
}
