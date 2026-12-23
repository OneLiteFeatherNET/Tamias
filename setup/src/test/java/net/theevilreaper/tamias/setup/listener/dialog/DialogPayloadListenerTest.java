package net.theevilreaper.tamias.setup.listener.dialog;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.kyori.adventure.nbt.StringBinaryTag;
import net.minestom.server.entity.Player;
import net.minestom.server.event.player.PlayerCustomClickEvent;
import net.minestom.testing.Env;
import net.minestom.testing.extension.MicrotusExtension;
import net.onelitefeather.guira.SetupDataService;
import net.theevilreaper.tamias.setup.dialog.MapDialogs;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

@ExtendWith(MicrotusExtension.class)
class DialogPayloadListenerTest {

    @Test
    void testUnknownKeyIsIgnored(@NotNull Env env) {
        Player player = env.createPlayer(env.createFlatInstance());
        DialogPayloadListener listener = new DialogPayloadListener(SetupDataService.create());

        assertDoesNotThrow(() -> listener.accept(
                new PlayerCustomClickEvent(player, Key.key("other", "dialog"), CompoundBinaryTag.empty())));
    }

    @Test
    void testPayloadWhichIsNoCompoundIsIgnored(@NotNull Env env) {
        Player player = env.createPlayer(env.createFlatInstance());
        DialogPayloadListener listener = new DialogPayloadListener(SetupDataService.create());

        assertDoesNotThrow(() -> listener.accept(
                new PlayerCustomClickEvent(player, MapDialogs.MAP_KEY, StringBinaryTag.stringBinaryTag("text"))));
    }
}
