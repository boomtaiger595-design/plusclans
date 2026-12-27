package plusvibe.clans;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.List;

public class ClanData extends SavedData {
    public record Member(String uuid, String name, String role) {
        static final Codec<Member> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("uuid").forGetter(Member::uuid),
                Codec.STRING.fieldOf("name").forGetter(Member::name),
                Codec.STRING.fieldOf("role").forGetter(Member::role)
        ).apply(i, Member::new));
    }

    public static class Clan {
        static final Codec<Clan> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("id").forGetter(c -> c.id),
                Codec.STRING.fieldOf("name").forGetter(c -> c.name),
                Codec.STRING.fieldOf("color").forGetter(c -> c.color),
                Codec.STRING.fieldOf("dimension").forGetter(c -> c.dimension),
                BlockPos.CODEC.fieldOf("pos").forGetter(c -> c.pos),
                Member.CODEC.listOf().fieldOf("members").forGetter(c -> c.members)
        ).apply(i, Clan::new));

        final String id;
        String name;
        String color;
        final String dimension;
        final BlockPos pos;
        final List<Member> members;

        Clan(String id, String name, String color, String dimension, BlockPos pos, List<Member> members) {
            this.id = id;
            this.name = name;
            this.color = color;
            this.dimension = dimension;
            this.pos = pos;
            this.members = new ArrayList<>(members);
        }
    }

    private static final Codec<ClanData> CODEC = Clan.CODEC.listOf()
            .xmap(ClanData::new, d -> d.clans);
    private static final SavedDataType<ClanData> TYPE = new SavedDataType<>(
            "plusclans", ClanData::new, CODEC.fieldOf("clans").codec(), DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    final List<Clan> clans;

    public ClanData() {
        this(List.of());
    }

    private ClanData(List<Clan> clans) {
        this.clans = new ArrayList<>(clans);
    }

    static ClanData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }
}
