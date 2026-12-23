package net.theevilreaper.tamias.game.listener;

import net.minestom.server.entity.Player;
import net.minestom.server.event.player.PlayerSpawnEvent;
import net.minestom.server.instance.Instance;
import net.minestom.testing.Env;
import net.theevilreaper.tamias.game.phase.GroundBuildPhase;
import net.theevilreaper.tamias.game.phase.LobbyPhase;
import net.theevilreaper.tamias.game.player.TamiasPlayerTestBase;
import net.theevilreaper.tamias.game.util.phase.LobbyPhaseData;
import net.theevilreaper.xerus.api.phase.Phase;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerSpawnListenerIntegrationTest extends TamiasPlayerTestBase {

    private final AtomicInteger spawns = new AtomicInteger();

    @Test
    void testPlayerSpawnsInTheLobby(@NotNull Env env) {
        Instance instance = env.createFlatInstance();
        Player player = env.createPlayer(instance);

        spawn(new LobbyPhase(new LobbyPhaseData(_ -> {}, 2, 2, 60)), player, instance, true);

        assertTrue(player.isOnline());
        assertEquals(1, spawns.get());

        env.destroyInstance(instance, true);
    }

    @Test
    void testPlayerWhoLoadsLongerThanTheLobbyIsKicked(@NotNull Env env) {
        Instance instance = env.createFlatInstance();
        Player player = env.createPlayer(instance);

        spawn(buildPhase(), player, instance, true);

        assertFalse(player.isOnline(), "the round has started without the player");
        assertEquals(0, spawns.get());

        env.destroyInstance(instance, true);
    }

    @Test
    void testLaterSpawnsDuringTheGameAreAllowed(@NotNull Env env) {
        Instance instance = env.createFlatInstance();
        Player player = env.createPlayer(instance);

        spawn(buildPhase(), player, instance, false);

        assertTrue(player.isOnline());

        env.destroyInstance(instance, true);
    }

    private void spawn(@NotNull Phase phase, @NotNull Player player, @NotNull Instance instance, boolean firstSpawn) {
        new PlayerSpawnListener(() -> phase, _ -> spawns.incrementAndGet(), _ -> {})
                .accept(new PlayerSpawnEvent(player, instance, firstSpawn));
    }

    private static @NotNull GroundBuildPhase buildPhase() {
        return new GroundBuildPhase(CompletableFuture::new, CompletableFuture::new, () -> {});
    }
}
