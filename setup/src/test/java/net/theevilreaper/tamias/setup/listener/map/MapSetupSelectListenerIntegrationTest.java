package net.theevilreaper.tamias.setup.listener.map;

import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.testing.Env;
import net.minestom.testing.extension.MicrotusExtension;
import net.onelitefeather.guira.SetupDataService;
import net.onelitefeather.guira.data.SetupData;
import net.theevilreaper.aves.map.MapEntry;
import net.theevilreaper.tamias.setup.event.PlayerMapSelectEvent;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

@ExtendWith(MicrotusExtension.class)
class MapSetupSelectListenerIntegrationTest {

    private static final Duration TELEPORT_WAIT = Duration.ofMillis(3500);

    @Test
    void testPlayerIsTeleportedToTheSelectedMap(@NotNull Env env, @TempDir Path directory) {
        Instance lobby = env.createFlatInstance();
        Player player = env.createPlayer(lobby);

        env.process().eventHandler().addListener(PlayerMapSelectEvent.class, new MapSetupSelectListener(SetupDataService.create()));

        env.process().eventHandler().call(new PlayerMapSelectEvent(player, MapEntry.of(directory), false));
        env.tickWhile(() -> player.getInstance() == lobby, Duration.ofSeconds(10));

        assertNotSame(lobby, player.getInstance());

        env.destroyInstance(player.getInstance(), true);
        env.destroyInstance(lobby);
    }

    @Test
    void testRemovedSetupIsNotTeleported(@NotNull Env env, @TempDir Path directory) {
        Instance lobby = env.createFlatInstance();
        Player player = env.createPlayer(lobby);
        SetupDataService dataService = SetupDataService.create();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        env.process().exception().setExceptionHandler(failure::set);
        env.process().eventHandler().addListener(PlayerMapSelectEvent.class, new MapSetupSelectListener(dataService));

        env.process().eventHandler().call(new PlayerMapSelectEvent(player, MapEntry.of(directory), false));
        // The same steps as on a disconnect
        dataService.remove(player.getUuid()).ifPresent(SetupData::reset);
        env.tickWhile(() -> failure.get() == null && player.getInstance() == lobby, TELEPORT_WAIT);

        assertNull(failure.get(), "the closed map must not be used anymore");
        assertSame(lobby, player.getInstance());

        env.destroyInstance(lobby, true);
    }
}
