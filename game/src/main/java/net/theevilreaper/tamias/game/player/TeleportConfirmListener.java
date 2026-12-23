package net.theevilreaper.tamias.game.player;

import net.minestom.server.entity.Player;
import net.minestom.server.listener.PlayerPositionListener;
import net.minestom.server.listener.manager.PacketPlayListenerConsumer;
import net.minestom.server.network.packet.client.play.ClientTeleportConfirmPacket;

/**
 * Handles the confirmation of a teleport like Minestom does, but marks the player while it is processed.
 * The confirmation contains the position of the client and Minestom processes it like a movement packet. Without the
 * mark a small deviation from the teleport target would count as a movement of the player.
 *
 * @author theEvilReaper
 * @version 1.0.0
 * @see TamiasPlayer#isConfirmingTeleport()
 * @since 1.0.0
 */
public final class TeleportConfirmListener implements PacketPlayListenerConsumer<ClientTeleportConfirmPacket> {

    @Override
    public void accept(ClientTeleportConfirmPacket packet, Player player) {
        if (player instanceof TamiasPlayer tamiasPlayer) {
            tamiasPlayer.confirmTeleport(() -> PlayerPositionListener.teleportConfirmListener(packet, player));
            return;
        }
        PlayerPositionListener.teleportConfirmListener(packet, player);
    }
}
