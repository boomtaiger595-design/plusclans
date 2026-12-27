package plusvibe.clans;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import plusvibe.clans.ClanData.Clan;

/** Soul fire particles along the claim border. Each player only gets the points near them. */
public final class Border {
    private static final int STEP = 2;
    private static final int VIEW = 48;
    private static int ticks;

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++ticks % 20 != 0) return;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                ServerLevel level = (ServerLevel) player.level();
                String dimension = level.dimension().identifier().toString();
                for (Clan clan : ClanData.get(server).clans) {
                    if (clan.dimension.equals(dimension)) draw(level, player, clan);
                }
            }
        });
    }

    private static void draw(ServerLevel level, ServerPlayer player, Clan clan) {
        int r = Clans.RADIUS;
        double x1 = clan.pos.getX() - r, x2 = clan.pos.getX() + r + 1;
        double y1 = clan.pos.getY() - r, y2 = clan.pos.getY() + r + 1;
        double z1 = clan.pos.getZ() - r, z2 = clan.pos.getZ() + r + 1;

        // the 12 edges of the cube
        for (double y : new double[]{y1, y2}) {
            for (double z : new double[]{z1, z2}) line(level, player, x1, y, z, x2, y, z);
            for (double x : new double[]{x1, x2}) line(level, player, x, y, z1, x, y, z2);
        }
        for (double x : new double[]{x1, x2}) {
            for (double z : new double[]{z1, z2}) line(level, player, x, y1, z, x, y2, z);
        }

        // extra line on the walls at player height, so the border is visible on the ground
        double y = Math.floor(player.getY()) + 1;
        if (y > y1 && y < y2) {
            for (double z : new double[]{z1, z2}) line(level, player, x1, y, z, x2, y, z);
            for (double x : new double[]{x1, x2}) line(level, player, x, y, z1, x, y, z2);
        }
    }

    private static void line(ServerLevel level, ServerPlayer player,
                             double ax, double ay, double az, double bx, double by, double bz) {
        double length = Math.abs(bx - ax) + Math.abs(by - ay) + Math.abs(bz - az);
        for (double d = 0; d <= length; d += STEP) {
            double t = d / length;
            double x = ax + (bx - ax) * t, y = ay + (by - ay) * t, z = az + (bz - az) * t;
            if (player.distanceToSqr(x, y, z) > VIEW * VIEW) continue;
            level.sendParticles(player, ParticleTypes.SOUL_FIRE_FLAME, true, true, x, y, z, 1, 0, 0, 0, 0);
        }
    }
}
