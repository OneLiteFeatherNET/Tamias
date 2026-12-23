package net.theevilreaper.tamias.game.listener;

import net.minestom.server.entity.Player;
import net.minestom.server.event.player.AsyncPlayerConfigurationEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.minestom.testing.Env;
import net.theevilreaper.tamias.game.phase.GroundBuildPhase;
import net.theevilreaper.tamias.game.phase.LobbyPhase;
import net.theevilreaper.tamias.game.player.TamiasPlayer;
import net.theevilreaper.tamias.game.player.TamiasPlayerTestBase;
import net.theevilreaper.tamias.game.util.phase.LobbyPhaseData;
import net.theevilreaper.xerus.api.phase.Phase;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerJoinListenerIntegrationTest extends TamiasPlayerTestBase {

    @Test
    void testPlayersWhichAreStillLoadingCountForTheLimit(@NotNull Env env) {
        Instance instance = env.createFlatInstance();
        PlayerJoinListener listener = createListener(lobbyPhase(), instance);

        assertSame(instance, join(listener, createPlayer()).getSpawningInstance());
        assertSame(instance, join(listener, createPlayer()).getSpawningInstance());
        AsyncPlayerConfigurationEvent rejected = join(listener, createPlayer());

        assertNull(rejected.getSpawningInstance());
        assertFalse(rejected.getPlayer().isOnline(), "the third player must be kicked, only two are allowed");

        env.destroyInstance(instance, true);
    }

    @Test
    void testLeavingWhileLoadingFreesTheSlot(@NotNull Env env) {
        Instance instance = env.createFlatInstance();
        PlayerJoinListener listener = createListener(lobbyPhase(), instance);
        Player leavingPlayer = createPlayer();
        join(listener, leavingPlayer);
        join(listener, createPlayer());

        leavingPlayer.getPlayerConnection().disconnect();

        assertSame(instance, join(listener, createPlayer()).getSpawningInstance());

        env.destroyInstance(instance, true);
    }

    @Test
    void testRepeatedConfigurationNeedsNoSecondSlot(@NotNull Env env) {
        Instance instance = env.createFlatInstance();
        PlayerJoinListener listener = createListener(lobbyPhase(), instance);
        Player player = createPlayer();
        join(listener, player);
        join(listener, createPlayer());

        assertSame(instance, join(listener, player).getSpawningInstance());
        assertTrue(player.isOnline());

        env.destroyInstance(instance, true);
    }

    @Test
    void testPlayerIsKickedOutsideOfTheLobby(@NotNull Env env) {
        Instance instance = env.createFlatInstance();
        GroundBuildPhase buildPhase = new GroundBuildPhase(CompletableFuture::new, CompletableFuture::new, () -> {});

        assertFalse(join(createListener(buildPhase, instance), createPlayer()).getPlayer().isOnline());
        assertFalse(join(createListener(null, instance), createPlayer()).getPlayer().isOnline());

        env.destroyInstance(instance, true);
    }

    private static @NotNull PlayerJoinListener createListener(@Nullable Phase phase, @NotNull Instance instance) {
        return new PlayerJoinListener(() -> phase, () -> instance, 2);
    }

    private static @NotNull LobbyPhase lobbyPhase() {
        return new LobbyPhase(new LobbyPhaseData(_ -> {}, 2, 2, 60));
    }

    private static @NotNull AsyncPlayerConfigurationEvent join(@NotNull PlayerJoinListener listener, @NotNull Player player) {
        AsyncPlayerConfigurationEvent event = new AsyncPlayerConfigurationEvent(player, true);
        listener.accept(event);
        return event;
    }

    private static @NotNull Player createPlayer() {
        UUID uuid = UUID.randomUUID();
        return new TamiasPlayer(new LoadingConnection(), new GameProfile(uuid, uuid.toString().substring(0, 8)));
    }

    /**
     * The connection of a player who has not reached the play state yet.
     */
    private static final class LoadingConnection extends PlayerConnection {

        @Override
        public void sendPacket(@NotNull SendablePacket packet) {
            // The packets are not relevant for the join
        }

        @Override
        public @NotNull SocketAddress getRemoteAddress() {
            return new InetSocketAddress(0);
        }
    }
}
