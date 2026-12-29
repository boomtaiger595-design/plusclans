package plusvibe.clans;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.List;

/** pvp = players, pve = mobs. */
public final class Stats extends SavedData {
    static final class Row {
        static final Codec<Row> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("uuid").forGetter(r -> r.uuid),
                Codec.INT.fieldOf("pvpKills").forGetter(r -> r.pvpKills),
                Codec.INT.fieldOf("pvpDeaths").forGetter(r -> r.pvpDeaths),
                Codec.INT.fieldOf("pveKills").forGetter(r -> r.pveKills),
                Codec.INT.fieldOf("pveDeaths").forGetter(r -> r.pveDeaths)
        ).apply(i, Row::new));

        final String uuid;
        int pvpKills, pvpDeaths, pveKills, pveDeaths;

        Row(String uuid, int pvpKills, int pvpDeaths, int pveKills, int pveDeaths) {
            this.uuid = uuid;
            this.pvpKills = pvpKills;
            this.pvpDeaths = pvpDeaths;
            this.pveKills = pveKills;
            this.pveDeaths = pveDeaths;
        }
    }

    private static final Codec<Stats> CODEC = Row.CODEC.listOf().xmap(Stats::new, s -> s.rows);
    private static final SavedDataType<Stats> TYPE = new SavedDataType<>(
            "plusclans_stats", Stats::new, CODEC.fieldOf("players").codec(), DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    private final List<Row> rows;

    private Stats() {
        this(List.of());
    }

    private Stats(List<Row> rows) {
        this.rows = new ArrayList<>(rows);
    }

    private static Stats get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    private Row row(ServerPlayer player) {
        String uuid = player.getStringUUID();
        for (Row row : rows) {
            if (row.uuid.equals(uuid)) return row;
        }
        Row row = new Row(uuid, 0, 0, 0, 0);
        rows.add(row);
        return row;
    }

    private static void update(ServerPlayer player) {
        Stats stats = get(((ServerLevel) player.level()).getServer());
        Row row = stats.row(player);
        stats.setDirty();
        ServerPlayNetworking.send(player, new Net.Stats(row.pvpKills, row.pvpDeaths, row.pveKills, row.pveDeaths));
    }

    static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> update(handler.getPlayer()));

        ServerLivingEntityEvents.AFTER_DEATH.register((victim, source) -> {
            if (!(victim.level() instanceof ServerLevel level)) return;
            Entity killer = source.getEntity() != null ? source.getEntity() : victim.getKillCredit();
            Stats stats = get(level.getServer());
            if (victim instanceof ServerPlayer player) {
                if (killer instanceof ServerPlayer other && other != player) {
                    stats.row(player).pvpDeaths++;
                    stats.row(other).pvpKills++;
                    update(other);
                } else if (killer instanceof Mob) {
                    stats.row(player).pveDeaths++;
                }
                update(player);
            } else if (victim instanceof Mob && killer instanceof ServerPlayer player) {
                stats.row(player).pveKills++;
                update(player);
            }
        });
    }
}
