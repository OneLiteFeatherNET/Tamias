package net.theevilreaper.tamias.setup.listener.map;

import net.minestom.server.entity.Player;
import net.onelitefeather.guira.data.SetupData;
import net.onelitefeather.guira.event.SetupFinishEvent;
import net.theevilreaper.aves.util.functional.PlayerConsumer;
import net.theevilreaper.tamias.setup.data.InstanceSetupData;
import net.theevilreaper.tamias.setup.map.MapDataCategory;
import net.theevilreaper.tamias.setup.util.SetupMessages;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

public class SetupFinishListener implements Consumer<SetupFinishEvent> {

    private final PlayerConsumer instanceSwitcher;
    private final Function<UUID, Optional<SetupData>> dataRemover;

    public SetupFinishListener(PlayerConsumer instanceSwitcher, Function<UUID, Optional<SetupData>> dataRemover) {
        this.instanceSwitcher = instanceSwitcher;
        this.dataRemover = dataRemover;
    }

    @Override
    public void accept(SetupFinishEvent event) {
        if (!(event.getData() instanceof InstanceSetupData instanceSetupData)) return;
        Player player = instanceSetupData.getPlayer();
        List<MapDataCategory> missingData = instanceSetupData.missingData();
        if (!missingData.isEmpty()) {
            player.sendMessage(SetupMessages.getMissingData(missingData));
            return;
        }
        instanceSetupData.save();
        this.instanceSwitcher.accept(player);
        instanceSetupData.reset();
        this.dataRemover.apply(instanceSetupData.getId());
    }
}
