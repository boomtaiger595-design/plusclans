package plusvibe.clans;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * /reg and /login on dedicated servers. Until then the player is a frozen spectator.
 * Passwords are stored only as salted PBKDF2 hashes.
 */
public final class Auth extends SavedData {
    private static final int TIMEOUT_TICKS = 20 * 90;
    private static final int MAX_TRIES = 5;

    static final class Account {
        static final Codec<Account> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("name").forGetter(a -> a.name),
                Codec.STRING.fieldOf("salt").forGetter(a -> a.salt),
                Codec.STRING.fieldOf("hash").forGetter(a -> a.hash),
                Codec.STRING.fieldOf("mode").forGetter(a -> a.mode)
        ).apply(i, Account::new));

        final String name;
        String salt;
        String hash;
        /** game mode to give back after login, empty when not locked */
        String mode;

        Account(String name, String salt, String hash, String mode) {
            this.name = name;
            this.salt = salt;
            this.hash = hash;
            this.mode = mode;
        }
    }

    private static final Codec<Auth> CODEC = Account.CODEC.listOf().xmap(Auth::new, a -> a.accounts);
    private static final SavedDataType<Auth> TYPE = new SavedDataType<>(
            "plusclans_auth", Auth::new, CODEC.fieldOf("accounts").codec(), DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    private final List<Account> accounts;

    private Auth() {
        this(List.of());
    }

    private Auth(List<Account> accounts) {
        this.accounts = new ArrayList<>(accounts);
    }

    private static Auth get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    private Account find(String name) {
        for (Account account : accounts) {
            if (account.name.equalsIgnoreCase(name)) return account;
        }
        return null;
    }

    private static final class Lock {
        double x, y, z;
        int ticks;
        int tries;
    }

    private static final Map<UUID, Lock> LOCKED = new ConcurrentHashMap<>();

    public static boolean isLocked(ServerPlayer player) {
        return LOCKED.containsKey(player.getUUID());
    }

    private static MinecraftServer server(ServerPlayer player) {
        return ((ServerLevel) player.level()).getServer();
    }

    private static void tell(ServerPlayer player, String text) {
        player.displayClientMessage(Component.literal(text), false);
    }

    private static String hash(String password, String salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), Base64.getDecoder().decode(salt), 120_000, 256);
            return Base64.getEncoder().encodeToString(
                    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void join(ServerPlayer player) {
        MinecraftServer server = server(player);
        if (!server.isDedicatedServer()) return;
        Auth data = get(server);
        String name = player.getScoreboardName();
        Account account = data.find(name);
        if (account != null && !account.name.equals(name) && !account.hash.isEmpty()) {
            player.connection.disconnect(Component.literal("Use your exact nickname: " + account.name));
            return;
        }
        if (account == null) {
            account = new Account(name, "", "", "");
            data.accounts.add(account);
        }
        // keep the first saved mode if the server crashed while the player was locked
        if (account.mode.isEmpty()) account.mode = player.gameMode.getGameModeForPlayer().getName();
        data.setDirty();

        Lock lock = new Lock();
        lock.x = player.getX();
        lock.y = player.getY();
        lock.z = player.getZ();
        LOCKED.put(player.getUUID(), lock);
        player.stopRiding();
        player.setGameMode(GameType.SPECTATOR);
        darkness(player);
        ServerPlayNetworking.send(player, new Net.Locked(true));
        tell(player, account.hash.isEmpty()
                ? "Register: /reg <password> <password>"
                : "Login: /login <password>");
    }

    private static void darkness(ServerPlayer player) {
        // no particles and no icon
        player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200, 0, false, false, false));
    }

    private static void restoreMode(ServerPlayer player) {
        Auth data = get(server(player));
        Account account = data.find(player.getScoreboardName());
        if (account == null || account.mode.isEmpty()) return;
        player.setCamera(null);
        player.setGameMode(GameType.byName(account.mode, GameType.SURVIVAL));
        account.mode = "";
        data.setDirty();
    }

    private static void unlock(ServerPlayer player) {
        Lock lock = LOCKED.remove(player.getUUID());
        if (lock == null) return;
        player.connection.teleport(lock.x, lock.y, lock.z, player.getYRot(), player.getXRot());
        restoreMode(player);
        player.removeEffect(MobEffects.DARKNESS);
        ServerPlayNetworking.send(player, new Net.Locked(false));
    }

    private static int register(ServerPlayer player, String password, String again) {
        if (!isLocked(player)) return 0;
        Auth data = get(server(player));
        Account account = data.find(player.getScoreboardName());
        if (account == null) return 0;
        if (!account.hash.isEmpty()) {
            tell(player, "Already registered. Use /login <password>");
        } else if (!password.equals(again)) {
            tell(player, "Passwords do not match.");
        } else if (password.length() < 4 || password.length() > 32) {
            tell(player, "Password must be 4-32 characters.");
        } else {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);
            account.salt = Base64.getEncoder().encodeToString(salt);
            account.hash = hash(password, account.salt);
            data.setDirty();
            unlock(player);
            tell(player, "Registered! Next time use /login <password>");
        }
        return 1;
    }

    private static int login(ServerPlayer player, String password) {
        Lock lock = LOCKED.get(player.getUUID());
        if (lock == null) return 0;
        Account account = get(server(player)).find(player.getScoreboardName());
        if (account == null || account.hash.isEmpty()) {
            tell(player, "Register first: /reg <password> <password>");
        } else if (MessageDigest.isEqual(hash(password, account.salt).getBytes(), account.hash.getBytes())) {
            unlock(player);
            tell(player, "Logged in.");
        } else if (++lock.tries >= MAX_TRIES) {
            player.connection.disconnect(Component.literal("Too many wrong passwords."));
        } else {
            tell(player, "Wrong password.");
        }
        return 1;
    }

    private static int changePassword(ServerPlayer player, String password, String again) {
        if (isLocked(player)) {
            tell(player, "Log in first.");
            return 0;
        }
        Auth data = get(server(player));
        Account account = data.find(player.getScoreboardName());
        if (account == null) {
            tell(player, "No account. Passwords work only on the server.");
        } else if (!password.equals(again)) {
            tell(player, "Passwords do not match.");
        } else if (password.length() < 4 || password.length() > 32) {
            tell(player, "Password must be 4-32 characters.");
        } else {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);
            account.salt = Base64.getEncoder().encodeToString(salt);
            account.hash = hash(password, account.salt);
            data.setDirty();
            tell(player, "Password changed.");
        }
        return 1;
    }

    static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> join(handler.getPlayer()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayer player = handler.getPlayer();
            if (LOCKED.containsKey(player.getUUID())) unlock(player);
        });
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, params) -> !isLocked(sender));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (LOCKED.isEmpty()) return;
            for (ServerPlayer player : new ArrayList<>(server.getPlayerList().getPlayers())) {
                Lock lock = LOCKED.get(player.getUUID());
                if (lock == null) continue;
                if (++lock.ticks > TIMEOUT_TICKS) {
                    player.connection.disconnect(Component.literal("Login timeout."));
                    continue;
                }
                player.setCamera(null);
                if (lock.ticks % 40 == 0) darkness(player);
                if (player.distanceToSqr(lock.x, lock.y, lock.z) > 0.25) {
                    player.connection.teleport(lock.x, lock.y, lock.z, player.getYRot(), player.getXRot());
                }
            }
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> {
            dispatcher.register(Commands.literal("reg")
                    .then(Commands.argument("password", StringArgumentType.word())
                            .then(Commands.argument("again", StringArgumentType.word())
                                    .executes(c -> register(c.getSource().getPlayerOrException(),
                                            StringArgumentType.getString(c, "password"),
                                            StringArgumentType.getString(c, "again"))))));
            dispatcher.register(Commands.literal("login")
                    .then(Commands.literal("edit")
                            .then(Commands.argument("new", StringArgumentType.word())
                                    .then(Commands.argument("again", StringArgumentType.word())
                                            .executes(c -> changePassword(c.getSource().getPlayerOrException(),
                                                    StringArgumentType.getString(c, "new"),
                                                    StringArgumentType.getString(c, "again"))))))
                    .then(Commands.argument("password", StringArgumentType.word())
                            .executes(c -> login(c.getSource().getPlayerOrException(),
                                    StringArgumentType.getString(c, "password")))));
            // for a forgotten password: server console or an operator
            dispatcher.register(Commands.literal("resetpassword")
                    .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                    .then(Commands.argument("nick", StringArgumentType.word()).executes(c -> {
                        CommandSourceStack source = c.getSource();
                        Auth data = get(source.getServer());
                        Account account = data.find(StringArgumentType.getString(c, "nick"));
                        if (account == null) {
                            source.sendFailure(Component.literal("No such account."));
                            return 0;
                        }
                        account.salt = "";
                        account.hash = "";
                        data.setDirty();
                        source.sendSuccess(() -> Component.literal("Password reset."), false);
                        return 1;
                    })));
        });
    }
}
