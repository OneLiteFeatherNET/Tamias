package net.theevilreaper.tamias.setup.listener.map;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.network.packet.server.play.SystemChatPacket;
import net.minestom.server.utils.Direction;
import net.minestom.testing.Collector;
import net.minestom.testing.Env;
import net.minestom.testing.TestConnection;
import net.minestom.testing.extension.MicrotusExtension;
import net.onelitefeather.guira.SetupDataService;
import net.onelitefeather.guira.event.SetupFinishEvent;
import net.theevilreaper.aves.map.MapEntry;
import net.theevilreaper.tamias.setup.MapDataTestBase;
import net.theevilreaper.tamias.setup.data.GameData;
import net.theevilreaper.tamias.setup.map.MapDataCategory;
import net.theevilreaper.tamias.setup.util.SetupMessages;
import net.theevilreaper.tamias.setup.util.SetupTags;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(MicrotusExtension.class)
class SetupFinishListenerTest extends MapDataTestBase {

    @Test
    void testSetupFinishHandling(@NotNull Env env) {
        Player player = env.createPlayer(env.createFlatInstance());

        SetupDataService dataService = SetupDataService.create();
        FakeSetupData setupData = new FakeSetupData(player, testMapEntry);
        dataService.add(player.getUuid(), setupData);

        AtomicBoolean switched = new AtomicBoolean(false);
        SetupFinishListener listener = new SetupFinishListener(p -> switched.set(true), dataService::remove);

        listener.accept(new SetupFinishEvent(setupData));

        assertTrue(setupData.saved, "save() must be called on finish");
        assertTrue(setupData.reset, "reset() must be called on finish");
        assertTrue(switched.get(), "the player must be switched back to another instance");
        assertTrue(dataService.get(player.getUuid()).isEmpty(), "the stale setup data entry must be removed from the service");
    }

    @Test
    void testIncompleteSetupIsNotFinished(@NotNull Env env, @TempDir Path directory) {
        Instance instance = env.createFlatInstance();
        TestConnection connection = env.createConnection();
        Player player = connection.connect(instance);
        player.setTag(SetupTags.SETUP_TAG, (byte) 1);
        SetupDataService dataService = SetupDataService.create();
        GameData setupData = new GameData(player, MapEntry.of(directory));
        setupData.setPosition(MapDataCategory.SPAWN, player);
        dataService.add(player.getUuid(), setupData);
        AtomicBoolean switched = new AtomicBoolean(false);
        Collector<SystemChatPacket> messages = connection.trackIncoming(SystemChatPacket.class);

        new SetupFinishListener(_ -> switched.set(true), dataService::remove).accept(new SetupFinishEvent(setupData));

        assertFalse(Files.exists(directory.resolve("map.json")), "an incomplete map must not leave a file behind");
        assertFalse(switched.get(), "the player must stay in the setup");
        assertTrue(player.hasTag(SetupTags.SETUP_TAG));
        assertTrue(dataService.get(player.getUuid()).isPresent(), "the collected data must be kept");
        messages.assertSingle(packet -> assertEquals(SetupMessages.getMissingData(List.of(
                MapDataCategory.SURVIVOR, MapDataCategory.SURVIVOR_DIRECTION, MapDataCategory.BOMBER_SPAWN,
                MapDataCategory.AREA_LOWER_CORNER, MapDataCategory.AREA_UPPER_CORNER
        )), packet.message()));

        env.destroyInstance(instance, true);
    }

    @Test
    void testCompleteSetupIsSaved(@NotNull Env env, @TempDir Path directory) throws IOException {
        Instance instance = env.createFlatInstance();
        Player player = env.createPlayer(instance, new Pos(0, 40, 0));
        SetupDataService dataService = SetupDataService.create();
        GameData setupData = new GameData(player, MapEntry.of(directory));
        for (MapDataCategory category : List.of(MapDataCategory.SPAWN, MapDataCategory.SURVIVOR,
                MapDataCategory.BOMBER_SPAWN, MapDataCategory.AREA_LOWER_CORNER)) {
            setupData.setPosition(category, player);
        }
        setupData.setDirection(MapDataCategory.SURVIVOR_DIRECTION, player, Direction.NORTH);
        setupData.setPosition(MapDataCategory.AREA_UPPER_CORNER, player);
        assertEquals(List.of(MapDataCategory.AREA_LOWER_CORNER, MapDataCategory.AREA_UPPER_CORNER), setupData.missingData(),
                "two equal corners are no area");
        player.teleport(new Pos(5, 40, 5)).join();
        setupData.setPosition(MapDataCategory.AREA_UPPER_CORNER, player);
        dataService.add(player.getUuid(), setupData);

        new SetupFinishListener(_ -> {}, dataService::remove).accept(new SetupFinishEvent(setupData));

        assertTrue(Files.size(directory.resolve("map.json")) > 0);
        assertTrue(dataService.get(player.getUuid()).isEmpty());

        env.destroyInstance(instance, true);
    }

    private static final class FakeSetupData extends GameData {

        private boolean saved;
        private boolean reset;

        private FakeSetupData(Player player, MapEntry mapEntry) {
            super(player, mapEntry);
        }

        @Override
        public List<MapDataCategory> missingData() {
            return List.of();
        }

        @Override
        public void save() {
            this.saved = true;
        }

        @Override
        public void reset() {
            this.reset = true;
        }
    }
}
