package net.theevilreaper.tamias;

import net.hollowcube.minestom.extensions.ExtensionBootstrap;
import net.minestom.server.MinecraftServer;
import net.minestom.server.network.packet.client.play.ClientTeleportConfirmPacket;
import net.theevilreaper.tamias.common.bootstrap.ServiceBootstrap;
import net.theevilreaper.tamias.common.permission.LuckPermsSupport;
import net.theevilreaper.tamias.game.Tamias;
import net.theevilreaper.tamias.game.player.TamiasPlayer;
import net.theevilreaper.tamias.game.player.TeleportConfirmListener;

public class TamiasLauncher {

    static void main() {
        // minestom-extensions loads platform extensions - the CloudNet bridge and our
        // :bridge permission extension among them - from the extensions/ folder. Running
        // standalone simply loads none. This also performs MinecraftServer.init(Auth), which is the
        // only point at which Velocity forwarding can still be turned on.
        ExtensionBootstrap bootstrap = ExtensionBootstrap.init(ServiceBootstrap.resolveAuth());
        // Every player must be a TamiasPlayer - EntityHelper relies on it for the bomber disguise
        MinecraftServer.getConnectionManager().setPlayerProvider(TamiasPlayer::new);
        MinecraftServer.getPacketListenerManager().setPlayListener(ClientTeleportConfirmPacket.class, new TeleportConfirmListener());
        LuckPermsSupport.bootstrap();
        Tamias tamias = new Tamias();
        tamias.initialize();
        ServiceBootstrap.installShutdownHandling();
        bootstrap.start(ServiceBootstrap.resolveBindHost(), ServiceBootstrap.resolveBindPort());
    }
}
