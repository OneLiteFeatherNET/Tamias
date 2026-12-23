package net.theevilreaper.tamias.setup.listener.map;

import net.onelitefeather.guira.SetupDataService;
import net.theevilreaper.aves.map.MapEntry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.timer.Task;
import net.theevilreaper.tamias.common.util.Messages;
import net.theevilreaper.tamias.setup.data.InstanceSetupData;
import net.theevilreaper.tamias.setup.data.SetupDataFactory;
import net.theevilreaper.tamias.setup.event.PlayerMapSelectEvent;
import net.theevilreaper.tamias.setup.util.SetupTags;

import java.time.temporal.ChronoUnit;
import java.util.function.Consumer;

public final class MapSetupSelectListener implements Consumer<PlayerMapSelectEvent> {

    private final SetupDataService setupDataService;

    public MapSetupSelectListener(SetupDataService setupDataService) {
        this.setupDataService = setupDataService;
    }

    @Override
    public void accept(PlayerMapSelectEvent event) {
        Player player = event.getPlayer();

        if (player.hasTag(SetupTags.SETUP_TAG)) {
            return;
        }

        /*if (setupData != null && setupData.hasMap()) {
            // If this condition is reached the setup is fucked up
            player.sendMessage("You already have a map selected");
        }*/

        MapEntry mapEntry = event.getMapEntry();
        InstanceSetupData data = SetupDataFactory.create(player, mapEntry, event.isLobbyMode());

        Component message = Messages.withPrefix(Component.text("You selected the map: ", NamedTextColor.GRAY))
                .append(Component.text(mapEntry.getDirectoryRoot().getFileName().toString(), NamedTextColor.AQUA));
        player.sendMessage(message);

        player.setGameMode(GameMode.CREATIVE);
        player.setAllowFlying(true);
        player.setFlying(true);

        this.setupDataService.add(player.getUuid(), data);

        player.setTag(SetupTags.SETUP_TAG, (byte) 1);
        // The player can leave or finish the setup during the delay, the map is closed then
        getTeleportTask(() -> this.setupDataService.get(player.getUuid())
                .filter(current -> current == data)
                .ifPresent(_ -> data.teleport(player))
        ).schedule();
    }

    private Task.Builder getTeleportTask(Runnable runnable) {
        return MinecraftServer.getSchedulerManager().buildTask(runnable).delay(3, ChronoUnit.SECONDS);
    }
}
