package ru.spark108.autoendportal;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import ru.spark108.core.selection.Selection;
import ru.spark108.core.selection.SelectionManager;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

final class AutoEndPortalCommand {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String[] SUBCOMMANDS = {"pos1", "pos2", "clear", "set", "list", "delete", "reset", "success"};
    private final PortalEvents events;
    private final PortalPhrases phrases;
    private final SelectionManager selections;

    AutoEndPortalCommand(PortalEvents events, PortalPhrases phrases, SelectionManager selections) {
        this.events = events;
        this.phrases = phrases;
        this.selections = selections;
    }

    void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(literal("autoendportal")
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .executes(context -> showHelp(context.getSource()))
                .then(position("pos1"))
                .then(position("pos2"))
                .then(literal("clear").executes(context -> clear(requirePlayer(context.getSource()))))
                .then(literal("set").executes(context -> set(context.getSource())))
                .then(literal("list").executes(context -> list(context.getSource())))
                .then(literal("delete")
                        .executes(context -> { throw phrases.error("command.usage"); })
                        .then(argument("id", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                        PortalData.get(context.getSource().getServer()).getPortals().stream()
                                                .filter(area -> !area.deleting)
                                                .map(area -> Integer.toString(area.id)), builder))
                                .executes(context -> delete(context.getSource(), StringArgumentType.getString(context, "id")))))
                .then(literal("reset").executes(context -> reset(context.getSource())))
                .then(literal("success").executes(context -> success(context.getSource()))));
    }

    private LiteralArgumentBuilder<CommandSourceStack> position(String name) {
        return literal(name)
                .executes(context -> setPosition(requirePlayer(context.getSource()), name))
                .then(argument("arguments", StringArgumentType.greedyString())
                        .executes(context -> setPosition(requirePlayer(context.getSource()), name,
                                StringArgumentType.getString(context, "arguments").split(" +"))));
    }

    private int setPosition(ServerPlayer player, String name, String... arguments) throws CommandSyntaxException {
        try {
            BlockPos point = selections.setPosition(player, name.equals("pos1"), arguments);
            if (point != null) {
                player.sendSystemMessage(phrases.message("command.positionSet", "position", name,
                        "x", point.getX(), "y", point.getY(), "z", point.getZ()));
            }
            return 1;
        } catch (IllegalArgumentException e) {
            throw phrases.error("command.usage");
        } catch (IllegalStateException e) {
            throw worldEditError(e);
        }
    }

    private int clear(ServerPlayer player) throws CommandSyntaxException {
        try {
            if (selections.clearSelection(player)) {
                player.sendSystemMessage(phrases.message("command.selectionCleared"));
            }
            return 1;
        } catch (IllegalStateException e) {
            throw worldEditError(e);
        }
    }

    private int set(CommandSourceStack sender) throws CommandSyntaxException {
        ServerPlayer player = requirePlayer(sender);
        Selection selected;
        try {
            selected = selections.getSelection(player);
            if (selected == null) {
                throw phrases.error(selections.hasWorldEdit() ? "command.selectionMissing" : "command.nativeSelectionMissing");
            }
        } catch (IllegalStateException e) {
            throw worldEditError(e);
        }
        PortalData data = PortalData.get(sender.getServer());
        PortalArea area = PortalSelection.register(selected, player.serverLevel(), data, phrases);
        String message = data.isDragonDefeated()
                ? (area.isComplete() ? "command.setActive" : "command.setBuilding")
                : "command.setWaiting";
        sender.sendSuccess(() -> phrases.message(message, "id", area.id), false);
        return area.id;
    }

    private int delete(CommandSourceStack sender, String input) throws CommandSyntaxException {
        int id;
        try {
            id = Integer.parseInt(input);
        } catch (NumberFormatException e) {
            throw phrases.error("command.invalidId");
        }
        if (id < 1) {
            throw phrases.error("command.invalidId");
        }
        if (!PortalData.get(sender.getServer()).delete(id)) {
            throw phrases.error("command.unknownId", "id", id);
        }
        sender.sendSuccess(() -> phrases.message("command.deleted", "id", id), false);
        return 1;
    }

    private int reset(CommandSourceStack sender) {
        PortalData data = PortalData.get(sender.getServer());
        data.resetDragonDefeated();
        data.updatePortals(sender.getServer());
        sender.sendSuccess(() -> phrases.message("command.reset"), false);
        return 1;
    }

    private int success(CommandSourceStack sender) throws CommandSyntaxException {
        if (!events.recordVictory(sender.getServer(), requirePlayer(sender))) {
            throw phrases.error("command.alreadyDefeated");
        }
        PortalData.get(sender.getServer()).updatePortals(sender.getServer());
        return 1;
    }

    private CommandSyntaxException worldEditError(IllegalStateException failure) {
        LOGGER.warn("Could not access WorldEdit", failure);
        return phrases.error("command.worldEditUnavailable");
    }

    private ServerPlayer requirePlayer(CommandSourceStack sender) throws CommandSyntaxException {
        if (sender.getPlayer() == null) {
            throw phrases.error("command.playerOnly");
        }
        return sender.getPlayer();
    }

    private int showHelp(CommandSourceStack sender) {
        sender.sendSuccess(() -> phrases.message("command.help.heading").withStyle(ChatFormatting.AQUA), false);
        for (String subcommand : SUBCOMMANDS) {
            String arguments = "delete".equals(subcommand) ? " <id>" : "";
            MutableComponent usage = Component.literal("  /autoendportal " + subcommand + arguments)
                    .withStyle(ChatFormatting.WHITE);
            Component description = Component.literal(" — ").withStyle(ChatFormatting.GRAY)
                    .append(phrases.message("command.help." + subcommand));
            sender.sendSuccess(() -> usage.append(description), false);
        }
        return 1;
    }

    private int list(CommandSourceStack sender) {
        PortalData data = PortalData.get(sender.getServer());
        int count = 0;
        for (PortalArea area : data.getPortals()) {
            if (area.deleting) {
                continue;
            }
            String state;
            if (data.isDragonDefeated()) {
                state = area.isComplete() ? "active" : "building";
            } else {
                state = area.placedChunks > 0 ? "deactivating" : "waiting";
            }
            sender.sendSuccess(() -> phrases.message("command.listEntry", "id", area.id,
                    "dimension", area.dimension.location(), "minX", area.minX, "y", area.y,
                    "minZ", area.minZ, "maxX", area.maxX, "maxZ", area.maxZ,
                    "state", phrases.text("command.state." + state)), false);
            count++;
        }
        if (count == 0) {
            sender.sendSuccess(() -> phrases.message("command.listEmpty"), false);
        }
        return count;
    }
}