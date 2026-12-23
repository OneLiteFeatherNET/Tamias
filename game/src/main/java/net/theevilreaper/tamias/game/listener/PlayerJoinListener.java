package net.theevilreaper.tamias.game.listener;

import net.theevilreaper.xerus.api.phase.Phase;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.event.player.AsyncPlayerConfigurationEvent;
import net.minestom.server.instance.Instance;
import net.theevilreaper.tamias.game.phase.LobbyPhase;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * @author theEvilReaper
 * @version 1.0.0
 * @since 1.0.0
 **/
public final class PlayerJoinListener implements Consumer<AsyncPlayerConfigurationEvent> {

    static final Component GAME_STARTED = Component.text("The game has already started! Unable to join!", NamedTextColor.RED);
    private static final Component FULL_SERVER = Component.text("Unable to join because the server is full!", NamedTextColor.RED);
    private final Set<Player> joinedPlayers = new HashSet<>();
    private final int maxPlayers;
    private final Supplier<@Nullable Phase> phaseSupplier;
    private final Supplier<Instance> instanceSupplier;

    public PlayerJoinListener(
            Supplier<@Nullable Phase> phaseSupplier,
            Supplier<Instance> instanceSupplier,
            int maxPlayers
    ) {
        this.phaseSupplier = phaseSupplier;
        this.instanceSupplier = instanceSupplier;
        this.maxPlayers = maxPlayers;
    }

    @Override
    public void accept(AsyncPlayerConfigurationEvent event) {
        Player player = event.getPlayer();
        if (!(phaseSupplier.get() instanceof LobbyPhase)) {
            player.kick(GAME_STARTED);
            return;
        }

        if (!reserveSlot(player)) {
            player.kick(FULL_SERVER);
            return;
        }

        event.setSpawningInstance(instanceSupplier.get());
    }

    /**
     * Reserves a slot for the player. Every player is configured in an own thread and only counts as online once the
     * configuration is done, so the players who are still loading must be counted as well.
     *
     * @param player the player who wants to join
     * @return true if the player has a slot, false if the server is full
     */
    private synchronized boolean reserveSlot(Player player) {
        this.joinedPlayers.removeIf(joinedPlayer -> !joinedPlayer.isOnline());
        if (this.joinedPlayers.contains(player)) return true;
        if (this.joinedPlayers.size() >= this.maxPlayers) return false;
        return this.joinedPlayers.add(player);
    }
}
