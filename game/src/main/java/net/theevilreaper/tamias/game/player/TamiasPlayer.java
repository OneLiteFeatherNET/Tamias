package net.theevilreaper.tamias.game.player;

import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.Metadata;
import net.minestom.server.entity.MetadataDef;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.packet.server.play.DestroyEntitiesPacket;
import net.minestom.server.network.packet.server.play.EntityAnimationPacket;
import net.minestom.server.network.packet.server.play.EntityAttributesPacket;
import net.minestom.server.network.packet.server.play.EntityEquipmentPacket;
import net.minestom.server.network.packet.server.play.EntityMetaDataPacket;
import net.minestom.server.network.packet.server.play.EntityStatusPacket;
import net.minestom.server.network.packet.server.play.SpawnEntityPacket;
import net.minestom.server.network.packet.server.play.SwingAnimationPacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.minestom.server.property.ServerProperties;
import net.theevilreaper.tamias.common.player.PermissionAwarePlayer;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * The {@link TamiasPlayer} can be disguised for its viewers without changing the server-side entity type.
 * <p>
 * While disguised, viewers receive a different entity under this player's own entity id. Minestom keeps sending
 * the player's movement packets under that id, so the disguise follows the player without any extra sync.
 *
 * @author theEvilReaper
 * @version 1.0.0
 * @since 1.0.0
 */
public final class TamiasPlayer extends PermissionAwarePlayer {

    // Longer than the ExplodeBar countdown (2.5-2.75 s): the client discards a primed TNT on its own once the fuse
    // runs out, the server hides the bomber at the explosion anyway
    static final int PRIMED_FUSE_TIME = 60;
    public static final BoundingBox DISGUISE_BOUNDING_BOX = new BoundingBox(0.98, 0.98, 0.98);
    // The tick of the packet and one late tick
    private static final int MOVEMENT_EXPIRY_TICKS = 2;
    /**
     * How far the position history reaches back, see {@link #getPositionMillisAgo(long)}.
     */
    public static final long POSITION_HISTORY_MILLIS = 250;

    private final BoundingBox playerBoundingBox;
    private DisguiseState disguiseState = DisguiseState.NONE;
    private RoundRole startRole = RoundRole.NONE;
    private int roundWins;
    private int kills;
    private int hits;
    private int roundKills;
    private int roundHits;
    private Vec knownMovement = Vec.ZERO;
    private int ticksWithoutMovement;
    private boolean confirmingTeleport;
    // Newest first, the position at the end of each of the last ticks
    private final Pos[] positionHistory = new Pos[(int) (POSITION_HISTORY_MILLIS / millisPerTick()) + 1];
    private int recordedPositions;

    /**
     * {@inheritDoc}
     */
    public TamiasPlayer(PlayerConnection playerConnection, GameProfile gameProfile) {
        super(playerConnection, gameProfile);
        this.playerBoundingBox = getBoundingBox();
    }

    /**
     * Changes what viewers see in place of this player.
     * Current viewers get the old entity destroyed and the new disguise (or the player, or nothing) spawned.
     *
     * @param state the new disguise state
     */
    public void setDisguise(DisguiseState state) {
        if (this.disguiseState == state) return;

        List<Player> currentViewers = List.copyOf(getViewers());
        DestroyEntitiesPacket destroyPacket = new DestroyEntitiesPacket(List.of(getEntityId()));
        currentViewers.forEach(viewer -> viewer.sendPacket(destroyPacket));

        this.disguiseState = state;
        setBoundingBox(state == DisguiseState.NONE ? this.playerBoundingBox : DISGUISE_BOUNDING_BOX);

        currentViewers.forEach(this::updateNewViewer);
    }

    /**
     * Minestom replaces the bounding box by a pose box while sneaking (or swimming, gliding), viewers never see
     * that pose on a disguise. Without this a sneaking bomber would shrink to 0.6 blocks and eggs would fly through the TNT.
     */
    @Override
    public BoundingBox getBoundingBox() {
        return this.disguiseState == DisguiseState.NONE ? super.getBoundingBox() : DISGUISE_BOUNDING_BOX;
    }

    /**
     * Returns the current disguise state.
     *
     * @return the disguise state
     */
    public DisguiseState getDisguiseState() {
        return this.disguiseState;
    }

    /**
     * Sets the role this player had when the current round started.
     *
     * @param startRole the role at round start
     */
    public void setStartRole(RoundRole startRole) {
        this.startRole = startRole;
    }

    /**
     * Returns the role this player had when the current round started.
     *
     * @return the role at round start
     */
    public RoundRole getStartRole() {
        return this.startRole;
    }

    /**
     * Adds a won round to this player's stats.
     */
    public void addRoundWin() {
        this.roundWins++;
    }

    /**
     * Returns the amount of rounds this player has won.
     *
     * @return the won rounds
     */
    public int getRoundWins() {
        return this.roundWins;
    }

    /**
     * Adds a kill (a survivor converted by this player's explosion) to this player's stats.
     */
    public void addKill() {
        this.kills++;
        this.roundKills++;
    }

    /**
     * Returns the amount of survivors this player has converted as a bomber.
     *
     * @return the kills
     */
    public int getKills() {
        return this.kills;
    }

    /**
     * Adds a hit (an egg which made a bomber explode) to this player's stats.
     */
    public void addHit() {
        this.hits++;
        this.roundHits++;
    }

    /**
     * Returns the amount of bombers this player has hit as a survivor.
     *
     * @return the hits
     */
    public int getHits() {
        return this.hits;
    }

    /**
     * Resets the kills and hits of the current round. The totals of the game are kept.
     */
    public void resetRoundStats() {
        this.roundKills = 0;
        this.roundHits = 0;
    }

    /**
     * Returns the amount of survivors this player has converted in the current round.
     *
     * @return the kills of the current round
     */
    public int getRoundKills() {
        return this.roundKills;
    }

    /**
     * Returns the amount of bombers this player has hit in the current round.
     *
     * @return the hits of the current round
     */
    public int getRoundHits() {
        return this.roundHits;
    }

    /**
     * Returns the movement of the last movement packet, in blocks per client tick.
     * Projectiles use it as the movement of their shooter, the way vanilla uses the movement the client reported.
     *
     * @return the movement of the last movement packet, zero after a teleport or without recent movement
     */
    public Vec getKnownMovement() {
        return this.knownMovement;
    }

    /**
     * Returns the position this player had the given time ago, rounded to whole ticks.
     * Requests older than the history return the oldest known position, without any recorded tick the current one.
     *
     * @param millis how far to look back in milliseconds
     * @return the position at that time
     */
    public Pos getPositionMillisAgo(long millis) {
        if (this.recordedPositions == 0) return getPosition();
        int ticks = (int) Math.round(Math.max(0, millis) / (double) millisPerTick());
        return this.positionHistory[Math.min(ticks, this.recordedPositions - 1)];
    }

    private static long millisPerTick() {
        return 1000L / ServerProperties.SERVER_TICKS_PER_SECOND.get();
    }

    /**
     * Minestom moves a player through this method for every movement packet, teleports set the position directly.
     * The difference of one packet is the movement of one client tick. Measuring per server tick instead would double
     * or lose the movement whenever the network delivers two packets in one tick and none in the next.
     * A packet which only changes the view (using an item does that too) keeps the known movement.
     * The position of a teleport confirmation is no movement, see {@link TeleportConfirmListener}.
     */
    @Override
    public void refreshPosition(Pos newPosition, boolean ignoreView, boolean sendPackets) {
        final Pos previousPosition = getPosition();
        super.refreshPosition(newPosition, ignoreView, sendPackets);
        if (this.confirmingTeleport) return;
        final Pos position = getPosition();
        if (position.samePoint(previousPosition)) return;
        this.knownMovement = position.sub(previousPosition).asVec();
        this.ticksWithoutMovement = 0;
    }

    /**
     * Runs the given handling of a teleport confirmation, {@link #isConfirmingTeleport()} is true meanwhile.
     *
     * @param handling the handling of the confirmation
     */
    void confirmTeleport(Runnable handling) {
        this.confirmingTeleport = true;
        try {
            handling.run();
        } finally {
            this.confirmingTeleport = false;
        }
    }

    /**
     * Returns if a teleport confirmation of this player is processed right now. A
     * {@link net.minestom.server.event.player.PlayerMoveEvent} called meanwhile is no step of the player.
     *
     * @return true while a confirmation is processed
     */
    public boolean isConfirmingTeleport() {
        return this.confirmingTeleport;
    }

    /**
     * A teleport is no movement, the positions before it must not be hit by an explosion.
     */
    @Override
    public CompletableFuture<Void> teleport(Pos position, Vec velocity, long[] chunks, int flags, boolean shouldConfirm) {
        this.knownMovement = Vec.ZERO;
        clearPositionHistory();
        return super.teleport(position, velocity, chunks, flags, shouldConfirm);
    }

    /**
     * Changing the instance sets the position without a teleport, the positions in the old instance are forgotten.
     */
    @Override
    public CompletableFuture<Void> setInstance(Instance instance, Pos spawnPosition) {
        clearPositionHistory();
        return super.setInstance(instance, spawnPosition);
    }

    private void clearPositionHistory() {
        Arrays.fill(this.positionHistory, null);
        this.recordedPositions = 0;
    }

    /**
     * Forgets the known movement once the client sent no movement for a whole tick. A tick without a packet alone is
     * kept, the packets of the next tick can still be delayed by the network.
     * Records the position at the end of this tick for {@link #getPositionMillisAgo(long)}.
     */
    @Override
    public void update(long time) {
        super.update(time);
        if (++this.ticksWithoutMovement > MOVEMENT_EXPIRY_TICKS) {
            this.knownMovement = Vec.ZERO;
        }
        System.arraycopy(this.positionHistory, 0, this.positionHistory, 1, this.positionHistory.length - 1);
        this.positionHistory[0] = getPosition();
        this.recordedPositions = Math.min(this.recordedPositions + 1, this.positionHistory.length);
    }

    @Override
    public void updateNewViewer(Player viewer) {
        switch (this.disguiseState) {
            case NONE -> super.updateNewViewer(viewer);
            case HIDDEN -> {
                // Viewers must not see anything
            }
            case TNT_BLOCK, PRIMED_TNT -> {
                viewer.sendPacket(getSpawnPacket());
                viewer.sendPacket(createDisguiseMetadataPacket());
            }
        }
    }

    @Override
    protected SpawnEntityPacket getSpawnPacket() {
        return switch (this.disguiseState) {
            case TNT_BLOCK -> createDisguiseSpawnPacket(EntityType.FALLING_BLOCK, Block.TNT.stateId());
            case PRIMED_TNT -> createDisguiseSpawnPacket(EntityType.TNT, 0);
            case NONE, HIDDEN -> super.getSpawnPacket();
        };
    }

    /**
     * Every viewer-bound packet of this player passes through here (movement packets excepted, which Minestom
     * sends separately and which the disguise is meant to receive).
     * While disguised, player-only packets would not match the disguise entity's schema on the client,
     * so they are dropped and player metadata is replaced by the disguise metadata.
     */
    @Override
    public void sendPacketToViewers(SendablePacket packet) {
        switch (this.disguiseState) {
            case NONE -> super.sendPacketToViewers(packet);
            case HIDDEN -> {
                // Viewers must not receive anything about this player
            }
            case TNT_BLOCK, PRIMED_TNT -> {
                if (packet instanceof EntityMetaDataPacket) {
                    super.sendPacketToViewers(createDisguiseMetadataPacket());
                    return;
                }
                if (isPlayerOnlyPacket(packet)) return;
                super.sendPacketToViewers(packet);
            }
        }
    }

    /**
     * Minestom uses this on respawn to re-show the player directly on each viewer's connection,
     * bypassing {@link #sendPacketToViewers(SendablePacket)}.
     */
    @Override
    protected void showPlayer(PlayerConnection connection) {
        switch (this.disguiseState) {
            case NONE -> super.showPlayer(connection);
            case HIDDEN -> {
                // Viewers must not see anything
            }
            case TNT_BLOCK, PRIMED_TNT -> {
                connection.sendPacket(getSpawnPacket());
                connection.sendPacket(createDisguiseMetadataPacket());
            }
        }
    }

    private static boolean isPlayerOnlyPacket(SendablePacket packet) {
        return packet instanceof EntityEquipmentPacket
                || packet instanceof EntityAttributesPacket
                || packet instanceof EntityAnimationPacket
                || packet instanceof SwingAnimationPacket
                || packet instanceof EntityStatusPacket;
    }

    private SpawnEntityPacket createDisguiseSpawnPacket(EntityType type, int data) {
        Pos position = getPosition();
        return new SpawnEntityPacket(getEntityId(), getUuid(), type, position, 0f, data, Vec.ZERO);
    }

    /**
     * Creates the only metadata viewers may see while this player is disguised.
     * Without the no-gravity flag the client would let the falling block / primed TNT drop between movement packets.
     *
     * @return the metadata packet for the current disguise
     */
    EntityMetaDataPacket createDisguiseMetadataPacket() {
        Map<Integer, Metadata.Entry<?>> entries = new HashMap<>();
        entries.put(MetadataDef.HAS_NO_GRAVITY.index(), Metadata.Boolean(true));
        if (this.disguiseState == DisguiseState.PRIMED_TNT) {
            entries.put(MetadataDef.PrimedTnt.FUSE_TIME.index(), Metadata.VarInt(PRIMED_FUSE_TIME));
        }
        return new EntityMetaDataPacket(getEntityId(), entries);
    }
}
