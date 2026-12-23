package net.theevilreaper.tamias.setup.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.tag.PreProcess;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.minestom.server.utils.Direction;
import net.theevilreaper.tamias.common.util.Messages;
import net.theevilreaper.tamias.setup.map.MapDataCategory;
import org.jetbrains.annotations.Contract;

import java.util.List;
import java.util.stream.Collectors;

public class SetupMessages extends Messages {

    public static final Component SELECT_MAP_FIRST;
    public static final Component NOT_ON_GROUND;
    public static final Component NO_SPACE_SEPARATOR;
    public static final Component TELEPORT_CLICK;
    public static final Component DELETE_CLICK;
    public static final Component CYCLE_CLICK;

    static {
        SELECT_MAP_FIRST = Messages.withPrefix(Component.text("Please select a map first before executing this function", NamedTextColor.RED));
        NOT_ON_GROUND = Messages.withPrefix(Component.text("You have to stand on the ground to set an area corner", NamedTextColor.RED));
        NO_SPACE_SEPARATOR = Component.text("»", NamedTextColor.GRAY);

        TELEPORT_CLICK = NO_SPACE_SEPARATOR
                .append(Component.space())
                .append(Component.text("Left", NamedTextColor.GREEN))
                .append(Component.space())
                .append(Component.text("click", NamedTextColor.GRAY))
                .append(Component.space())
                .append(Component.text("->", NamedTextColor.GRAY))
                .append(Component.space())
                .append(Component.text("teleport", NamedTextColor.GREEN));
        DELETE_CLICK = NO_SPACE_SEPARATOR
                .append(Component.space())
                .append(Component.text("Right", NamedTextColor.RED))
                .append(Component.space())
                .append(Component.text("click", NamedTextColor.GRAY))
                .append(Component.space())
                .append(Component.text("->", NamedTextColor.GRAY))
                .append(Component.space())
                .append(Component.text("delete", NamedTextColor.RED));
        CYCLE_CLICK = NO_SPACE_SEPARATOR
                .append(Component.space())
                .append(Component.text("Left", NamedTextColor.GREEN))
                .append(Component.space())
                .append(Component.text("click", NamedTextColor.GRAY))
                .append(Component.space())
                .append(Component.text("->", NamedTextColor.GRAY))
                .append(Component.space())
                .append(Component.text("next direction", NamedTextColor.GREEN));
    }

    @Contract(value = "_ -> new", pure = true)
    public static Component getInvalidFace(String face) {
        PreProcess facePreProcess = Tag.preProcessParsed(face);
        TagResolver faceTag = TagResolver.builder().tag("face", (argumentQueue, context) -> facePreProcess).build();
        return Messages.withMini("<red>You are looking in an invalid direction! <gray>(<gold><face><gray>)", faceTag);
    }

    /**
     * Returns the confirmation message shown after a position was captured for a category.
     *
     * @param category the category the position was captured for
     * @return the confirmation message
     */
    @Contract(value = "_ -> new", pure = true)
    public static Component getPositionSet(MapDataCategory category) {
        return Messages.withPrefix(Component.text(category.getName() + " position set.", NamedTextColor.GREEN));
    }

    /**
     * Returns the message shown when the map can't be saved yet.
     *
     * @param missingData the data which must be set first
     * @return the message with the names of the missing data
     */
    @Contract(value = "_ -> new", pure = true)
    public static Component getMissingData(List<MapDataCategory> missingData) {
        String names = missingData.stream().map(MapDataCategory::getName).collect(Collectors.joining(", "));
        return Messages.withPrefix(Component.text("The map can't be saved yet. Missing: " + names, NamedTextColor.RED));
    }

    /**
     * Returns the confirmation message shown after a direction was set for a category.
     *
     * @param category  the category the direction was set for
     * @param direction the direction that was set
     * @return the confirmation message
     */
    @Contract(value = "_, _ -> new", pure = true)
    public static Component getDirectionSet(MapDataCategory category, Direction direction) {
        return Messages.withPrefix(Component.text(category.getName() + " direction set to " + direction.name() + ".", NamedTextColor.GREEN));
    }
}
