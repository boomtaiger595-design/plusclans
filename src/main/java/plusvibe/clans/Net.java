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

    public record Locked(boolean locked) implements CustomPacketPayload {
        public static final Type<Locked> TYPE = new Type<>(Identifier.fromNamespaceAndPath(PlusClans.ID, "locked"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Locked> CODEC = CustomPacketPayload.codec(
                (p, buf) -> buf.writeBoolean(p.locked),
                buf -> new Locked(buf.readBoolean()));

        @Override
        public Type<Locked> type() {
            return TYPE;
        }
    }

    public record Smoke(double x, double y, double z) implements CustomPacketPayload {
        public static final Type<Smoke> TYPE = new Type<>(Identifier.fromNamespaceAndPath(PlusClans.ID, "smoke"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Smoke> CODEC = CustomPacketPayload.codec(
                (p, buf) -> {
                    buf.writeDouble(p.x);
                    buf.writeDouble(p.y);
                    buf.writeDouble(p.z);
                },
                buf -> new Smoke(buf.readDouble(), buf.readDouble(), buf.readDouble()));

        @Override
        public Type<Smoke> type() {
            return TYPE;
        }
    }

    public record Stats(int pvpKills, int pvpDeaths, int pveKills, int pveDeaths) implements CustomPacketPayload {
        public static final Type<Stats> TYPE = new Type<>(Identifier.fromNamespaceAndPath(PlusClans.ID, "stats"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Stats> CODEC = CustomPacketPayload.codec(
                (p, buf) -> {
                    buf.writeVarInt(p.pvpKills);
                    buf.writeVarInt(p.pvpDeaths);
                    buf.writeVarInt(p.pveKills);
                    buf.writeVarInt(p.pveDeaths);
                },
                buf -> new Stats(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

        @Override
        public Type<Stats> type() {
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
