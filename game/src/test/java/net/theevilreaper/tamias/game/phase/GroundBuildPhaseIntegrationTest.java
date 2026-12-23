package net.theevilreaper.tamias.game.phase;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.event.Event;
import net.minestom.server.event.EventDispatcher;
import net.minestom.server.event.EventListener;
import net.minestom.server.instance.Instance;
import net.minestom.testing.Env;
import net.minestom.testing.extension.MicrotusExtension;
import net.theevilreaper.tamias.common.event.AreaBuildProgressEvent;
import net.theevilreaper.tamias.common.event.AreaSpawnTriggerEvent;
import net.theevilreaper.tamias.game.round.event.RoundPrepareEvent;
import net.theevilreaper.tamias.game.round.event.RoundStartEvent;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(MicrotusExtension.class)
class GroundBuildPhaseIntegrationTest {

    private static final Duration TIMEOUT = Duration.ofMinutes(1);

    @Test
    void testRoundIsPreparedOnEveryStart(@NotNull Env env) {
        List<Class<? extends Event>> calledEvents = new ArrayList<>();
        trackEvent(env, calledEvents, AreaSpawnTriggerEvent.class);
        trackEvent(env, calledEvents, RoundPrepareEvent.class);
        trackEvent(env, calledEvents, RoundStartEvent.class);
        GroundBuildPhase phase = new GroundBuildPhase(CompletableFuture::new, null, () -> {});

        phase.start();
        phase.finish();
        phase.setFinished(false);
        phase.start();

        List<Class<? extends Event>> roundPreparation = List.of(AreaSpawnTriggerEvent.class, RoundPrepareEvent.class, RoundStartEvent.class);
        List<Class<? extends Event>> expected = new ArrayList<>(roundPreparation);
        expected.addAll(roundPreparation);
        assertEquals(expected, calledEvents);
    }

    @Test
    void testPhaseWaitsForTheTntAfterTheGround(@NotNull Env env) {
        CompletableFuture<Void> tntLanded = new CompletableFuture<>();
        AtomicBoolean tntDropped = new AtomicBoolean();
        CompletableFuture<Void> groundBuilt = new CompletableFuture<>();
        GroundBuildPhase phase = new GroundBuildPhase(() -> groundBuilt, () -> {
            tntDropped.set(true);
            return tntLanded;
        }, () -> {}, Duration.ZERO, Duration.ZERO, TIMEOUT);

        phase.start();
        env.tickWhile(() -> !tntDropped.get(), Duration.ofSeconds(5));
        assertTrue(tntDropped.get());

        groundBuilt.complete(null);
        assertFalse(phase.isFinished(), "The phase must wait until every TNT block has landed");

        tntLanded.complete(null);
        assertTrue(phase.isFinished());
    }

    @Test
    void testPhaseWaitsForTheGroundAfterTheTnt(@NotNull Env env) {
        AtomicBoolean tntDropped = new AtomicBoolean();
        CompletableFuture<Void> groundBuilt = new CompletableFuture<>();
        GroundBuildPhase phase = new GroundBuildPhase(() -> groundBuilt, () -> {
            tntDropped.set(true);
            return CompletableFuture.completedFuture(null);
        }, () -> {}, Duration.ZERO, Duration.ZERO, TIMEOUT);

        phase.start();
        env.tickWhile(() -> !tntDropped.get(), Duration.ofSeconds(5));
        assertFalse(phase.isFinished(), "The phase must wait until the ground is built");

        groundBuilt.complete(null);
        assertTrue(phase.isFinished());
    }

    @Test
    void testFinishCancelsTheDelayedPlacements(@NotNull Env env) {
        AtomicBoolean groundStarted = new AtomicBoolean();
        AtomicBoolean groundReset = new AtomicBoolean();
        GroundBuildPhase phase = new GroundBuildPhase(() -> {
            groundStarted.set(true);
            return new CompletableFuture<>();
        }, () -> CompletableFuture.completedFuture(null), () -> groundReset.set(true), Duration.ofMillis(100), Duration.ZERO, TIMEOUT);

        phase.start();
        phase.finish();
        env.tickWhile(() -> !groundStarted.get(), Duration.ofMillis(500));

        assertFalse(groundStarted.get());
        assertFalse(groundReset.get(), "The ground was never started, so there is nothing to reset");
    }

    @Test
    void testFinishResetsTheStartedGround(@NotNull Env env) {
        AtomicBoolean groundStarted = new AtomicBoolean();
        AtomicBoolean groundReset = new AtomicBoolean();
        GroundBuildPhase phase = new GroundBuildPhase(() -> {
            groundStarted.set(true);
            return new CompletableFuture<>();
        }, CompletableFuture::new, () -> groundReset.set(true), Duration.ZERO, Duration.ZERO, TIMEOUT);

        phase.start();
        env.tickWhile(() -> !groundStarted.get(), Duration.ofSeconds(5));
        phase.finish();

        assertTrue(groundReset.get());
    }

    @Test
    void testPhaseFinishesWhenTheTntNeverLands(@NotNull Env env) {
        AtomicBoolean groundReset = new AtomicBoolean();
        GroundBuildPhase phase = new GroundBuildPhase(() -> CompletableFuture.completedFuture(null), CompletableFuture::new,
                () -> groundReset.set(true), Duration.ZERO, Duration.ZERO, Duration.ofMillis(100));

        phase.start();
        env.tickWhile(() -> !phase.isFinished(), Duration.ofSeconds(5));

        assertTrue(phase.isFinished(), "A stuck TNT block must not block the game forever");
        assertTrue(groundReset.get(), "The remaining placements must be stopped");
    }

    @Test
    void testPhaseFinishesWhenThePlacementFails(@NotNull Env env) {
        env.process().exception().setExceptionHandler(_ -> {});
        GroundBuildPhase phase = new GroundBuildPhase(() -> {
            throw new IllegalStateException("broken placement");
        }, () -> CompletableFuture.completedFuture(null), () -> {}, Duration.ZERO, Duration.ZERO, Duration.ofMillis(100));

        phase.start();
        env.tickWhile(() -> !phase.isFinished(), Duration.ofSeconds(5));

        assertTrue(phase.isFinished());
    }

    @Test
    void testTimeoutOfAFinishedRunDoesNotEndTheNextOne(@NotNull Env env) throws InterruptedException {
        GroundBuildPhase phase = new GroundBuildPhase(() -> CompletableFuture.completedFuture(null),
                () -> CompletableFuture.completedFuture(null), () -> {}, Duration.ZERO, Duration.ZERO, Duration.ofMillis(200));
        phase.start();
        env.tickWhile(() -> !phase.isFinished(), Duration.ofSeconds(5));
        assertTrue(phase.isFinished());

        phase.setFinished(false);
        Thread.sleep(300);
        env.tick();

        assertFalse(phase.isFinished(), "The timeout must be cancelled once the phase is done");
    }

    @Test
    void testBuildProgressIsShownInTheExpBar(@NotNull Env env) {
        Instance instance = env.createFlatInstance();
        Player player = env.createPlayer(instance, Pos.ZERO);
        GroundBuildPhase phase = new GroundBuildPhase(CompletableFuture::new, () -> CompletableFuture.completedFuture(null),
                () -> {}, Duration.ofMinutes(1), Duration.ZERO, TIMEOUT);

        phase.start();
        EventDispatcher.call(new AreaBuildProgressEvent(0.5));

        assertEquals(50, player.getLevel());
        assertEquals(0.5f, player.getExp());

        phase.finish();
        env.destroyInstance(instance, true);
    }

    private <T extends Event> void trackEvent(@NotNull Env env, @NotNull List<Class<? extends Event>> calledEvents, @NotNull Class<T> eventClass) {
        env.process().eventHandler().addListener(EventListener.of(eventClass, _ -> calledEvents.add(eventClass)));
    }
}
