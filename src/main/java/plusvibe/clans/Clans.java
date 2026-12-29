package plusvibe.clans;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import plusvibe.clans.ClanData.Clan;
import plusvibe.clans.ClanData.Member;

public final class Clans {
    static final int RADIUS = 100;
    static final int LIMIT = 8;
    static final int NAME_LIMIT = 12;

    private static String shortName(String name) {
        return name.length() > NAME_LIMIT ? name.substring(0, NAME_LIMIT) : name;
    }
    /** invited player uuid -> clan id */
    private static final Map<String, String> INVITES = new HashMap<>();

    private static MinecraftServer server(ServerPlayer player) {
        return ((ServerLevel) player.level()).getServer();
    }

    private static String dim(Level level) {
        return level.dimension().identifier().toString();
    }

    private static void tell(ServerPlayer player, String text) {
        player.displayClientMessage(Component.literal(text), false);
    }

    private static Clan ofPlayer(MinecraftServer server, ServerPlayer player) {
        String uuid = player.getStringUUID();
        for (Clan clan : ClanData.get(server).clans) {
            for (Member m : clan.members) {
                if (m.uuid().equals(uuid)) return clan;
            }
        }
        return null;
    }

    private static Clan atBlock(MinecraftServer server, Level level, BlockPos pos) {
        for (Clan clan : ClanData.get(server).clans) {
            if (clan.pos.equals(pos) && clan.dimension.equals(dim(level))) return clan;
        }
        return null;
    }

    private static boolean isOwner(Clan clan, ServerPlayer player) {
        return clan.members.stream().anyMatch(m -> m.role().equals("owner") && m.uuid().equals(player.getStringUUID()));
    }

    static boolean canPlace(ServerPlayer player, BlockPos pos) {
        MinecraftServer server = server(player);
        if (ofPlayer(server, player) != null) {
            tell(player, "You are already in a clan!");
            return false;
        }
        for (Clan clan : ClanData.get(server).clans) {
            if (clan.dimension.equals(dim(player.level()))
                    && Math.abs(clan.pos.getX() - pos.getX()) <= RADIUS * 2
                    && Math.abs(clan.pos.getY() - pos.getY()) <= RADIUS * 2
                    && Math.abs(clan.pos.getZ() - pos.getZ()) <= RADIUS * 2) {
                tell(player, "Too close to another clan!");
                return false;
            }
        }
        return true;
    }

    static void create(ServerPlayer player, BlockPos pos) {
        MinecraftServer server = server(player);
        List<Member> members = new ArrayList<>();
        members.add(new Member(player.getStringUUID(), player.getScoreboardName(), "owner"));
        ClanData data = ClanData.get(server);
        data.clans.add(new Clan(UUID.randomUUID().toString().substring(0, 8),
                shortName(player.getScoreboardName()), "white", dim(player.level()), pos.immutable(), members));
        data.setDirty();
        syncTeams(server);
        tell(player, "Clan created! Right-click the block to manage it.");
    }

    static boolean canBreak(ServerPlayer player, BlockPos pos) {
        Clan clan = atBlock(server(player), player.level(), pos);
        if (clan == null || isOwner(clan, player)) return true;
        tell(player, "Only the clan owner can break this block!");
        return false;
    }

    static void disband(ServerLevel level, BlockPos pos) {
        MinecraftServer server = level.getServer();
        Clan clan = atBlock(server, level, pos);
        if (clan == null) return;
        ClanData data = ClanData.get(server);
        data.clans.remove(clan);
        data.setDirty();
        INVITES.values().removeIf(clan.id::equals);
        syncTeams(server);
        server.getPlayerList().broadcastSystemMessage(Component.literal("Clan " + clan.name + " has been disbanded."), false);
    }

    static void open(ServerPlayer player, BlockPos pos) {
        Clan clan = atBlock(server(player), player.level(), pos);
        if (clan == null) return;
        if (clan.members.stream().noneMatch(m -> m.uuid().equals(player.getStringUUID()))) {
            tell(player, "This is not your clan.");
            return;
        }
        send(player, clan, "", true);
    }

    private static void send(ServerPlayer player, Clan clan, String message, boolean open) {
        List<String> names = new ArrayList<>();
        List<String> roles = new ArrayList<>();
        for (Member m : clan.members) {
            names.add(m.name());
            roles.add(m.role());
        }
        ServerPlayNetworking.send(player, new Net.View(clan.pos, clan.name, clan.color, names, roles,
                message, isOwner(clan, player), open));
    }

    static void handle(ServerPlayer player, Net.Action action) {
        MinecraftServer server = server(player);
        if (Auth.isLocked(player)) return;
        Clan clan = atBlock(server, player.level(), action.pos());
        if (clan == null || action.pos().distToCenterSqr(player.getX(), player.getY(), player.getZ()) > 100) return;
        if (!isOwner(clan, player)) {
            send(player, clan, "Only the owner can do that.", false);
            return;
        }
        String reply;
        if (action.rename()) {
            String name = action.text().trim();
            if (name.isEmpty() || name.length() > NAME_LIMIT) {
                reply = "Name must be 1-12 characters.";
            } else {
                clan.name = name;
                reply = "Clan renamed.";
            }
        } else {
            reply = command(server, player, clan, action.text().trim());
        }
        ClanData.get(server).setDirty();
        syncTeams(server);
        send(player, clan, reply, false);
    }

    private static String command(MinecraftServer server, ServerPlayer owner, Clan clan, String line) {
        String[] args = line.split("\\s+");
        String cmd = args[0].toLowerCase().replace("/", "");
        if (cmd.equals("color")) {
            ChatFormatting color = args.length > 1 ? ChatFormatting.getByName(args[1]) : null;
            if (color == null || !color.isColor()) {
                return "Colors: red, dark_red, gold, yellow, green, dark_green, aqua, dark_aqua, blue, dark_blue, light_purple, dark_purple, white, gray, dark_gray, black";
            }
            clan.color = color.getName();
            return "Color changed.";
        }
        if (args.length < 2) return "Use: /add, /promote, /kick <nick>, /color <color>";

        Member target = clan.members.stream().filter(m -> m.name().equalsIgnoreCase(args[1])).findFirst().orElse(null);
        String role = args.length > 2 ? args[2].toLowerCase() : "member";
        if (!role.equals("member") && !role.equals("warrior")) return "Roles: member, warrior";

        switch (cmd) {
            case "add" -> {
                ServerPlayer invited = server.getPlayerList().getPlayerByName(args[1]);
                if (invited == null) return "Player is not online.";
                if (ofPlayer(server, invited) != null) return "Player is already in a clan.";
                if (clan.members.size() >= LIMIT) return "Clan is full (8/8).";
                INVITES.put(invited.getStringUUID(), clan.id + ":" + role);
                tell(invited, "You are invited to clan " + clan.name + ". Type /accept or /decline");
                return "Invite sent.";
            }
            case "promote" -> {
                if (target == null || target.role().equals("owner")) return "No such member.";
                clan.members.set(clan.members.indexOf(target), new Member(target.uuid(), target.name(), role));
                return target.name() + " is now " + role + ".";
            }
            case "kick" -> {
                if (target == null || target.role().equals("owner")) return "No such member.";
                clan.members.remove(target);
                return target.name() + " was kicked.";
            }
            default -> {
                return "Unknown command.";
            }
        }
    }

    static int accept(ServerPlayer player) {
        MinecraftServer server = server(player);
        String invite = INVITES.remove(player.getStringUUID());
        if (invite == null || ofPlayer(server, player) != null) {
            tell(player, "You have no invite.");
            return 0;
        }
        String[] parts = invite.split(":");
        for (Clan clan : ClanData.get(server).clans) {
            if (clan.id.equals(parts[0]) && clan.members.size() < LIMIT) {
                clan.members.add(new Member(player.getStringUUID(), player.getScoreboardName(), parts[1]));
                ClanData.get(server).setDirty();
                syncTeams(server);
                tell(player, "You joined " + clan.name + "!");
                return 1;
            }
        }
        tell(player, "Clan is full or gone.");
        return 0;
    }

    static int decline(ServerPlayer player) {
        tell(player, INVITES.remove(player.getStringUUID()) == null ? "You have no invite." : "Invite declined.");
        return 1;
    }

    static int home(ServerPlayer player) {
        MinecraftServer server = server(player);
        Clan clan = ofPlayer(server, player);
        if (clan == null) {
            tell(player, "You are not in a clan.");
            return 0;
        }
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(clan.dimension)));
        if (level == null) return 0;
        player.teleportTo(level, clan.pos.getX() + 0.5, clan.pos.getY() + 1.0, clan.pos.getZ() + 0.5,
                Set.of(), player.getYRot(), player.getXRot(), true);
        return 1;
    }

    /** Scoreboard teams give the colored names and icons above heads. */
    static void syncTeams(MinecraftServer server) {
        Scoreboard board = server.getScoreboard();
        for (PlayerTeam team : new ArrayList<>(board.getPlayerTeams())) {
            if (team.getName().startsWith("pc_")) board.removePlayerTeam(team);
        }
        for (Clan clan : ClanData.get(server).clans) {
            ChatFormatting color = ChatFormatting.getByName(clan.color);
            for (Member m : clan.members) {
                String teamName = "pc_" + clan.id + "_" + m.role();
                PlayerTeam team = board.getPlayerTeam(teamName);
                if (team == null) {
                    team = board.addPlayerTeam(teamName);
                    team.setColor(color == null ? ChatFormatting.WHITE : color);
                    String icon = m.role().equals("owner") ? "\u2654 " : m.role().equals("warrior") ? "\u2694 " : "";
                    team.setPlayerPrefix(Component.literal(icon));
                    team.setDisplayName(Component.literal(shortName(clan.name)));
                }
                board.addPlayerToTeam(m.name(), team);
            }
        }
    }
}
