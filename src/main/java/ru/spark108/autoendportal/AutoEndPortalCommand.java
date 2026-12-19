package ru.spark108.autoendportal;

import java.util.Arrays;
import java.util.List;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.NumberInvalidException;
import net.minecraft.command.PlayerNotFoundException;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.spark108.core.selection.Selection;
import ru.spark108.core.selection.SelectionManager;

final class AutoEndPortalCommand extends CommandBase {
    private static final Logger LOGGER = LogManager.getLogger(AutoEndPortalMod.ID);
    private static final String[] SUBCOMMANDS = {"pos1", "pos2", "clear", "set", "list", "delete", "reset", "success"};
    private final PortalEvents events;
    private final PortalPhrases phrases;
    private final SelectionManager selections;

    AutoEndPortalCommand(PortalEvents events, PortalPhrases phrases, SelectionManager selections) {
        this.events = events;
        this.phrases = phrases;
        this.selections = selections;
    }

    @Override
    public String getCommandName() {
        return "autoendportal";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return phrases.text("command.usage").replace("%", "%%");
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 0) {
            showHelp(sender);
        } else if ("pos1".equals(args[0]) || "pos2".equals(args[0]) || args.length == 1 && "clear".equals(args[0])) {
            changeSelection(requirePlayer(sender), args);
        } else if (args.length == 1 && "set".equals(args[0])) {
            EntityPlayerMP player = requirePlayer(sender);
            PortalData data = PortalData.get();
            PortalArea area = registerSelection(player, data);
            String message = "command.setWaiting";
            if (data.isDragonDefeated()) {
                message = area.isComplete() ? "command.setActive" : "command.setBuilding";
            }
            sender.addChatMessage(phrases.message(message, "id", area.id));
        } else if (args.length == 1 && "list".equals(args[0])) {
            list(sender);
        } else if (args.length == 1 && "reset".equals(args[0])) {
            PortalData data = PortalData.get();
            data.resetDragonDefeated();
            data.updatePortals();
            sender.addChatMessage(phrases.message("command.reset"));
        } else if (args.length == 1 && "success".equals(args[0])) {
            EntityPlayerMP player = requirePlayer(sender);
            if (!events.recordVictory(player)) {
                throw phrases.error("command.alreadyDefeated");
            }
            PortalData.get().updatePortals();
        } else if (args.length == 2 && "delete".equals(args[0])) {
            int id;
            try {
                id = parseIntBounded(sender, args[1], 1, Integer.MAX_VALUE);
            } catch (NumberInvalidException e) {
                throw new NumberInvalidException("%s", phrases.text("command.invalidId"));
            }
            if (!PortalData.get().delete(id)) {
                throw phrases.error("command.unknownId", "id", id);
            }
            sender.addChatMessage(phrases.message("command.deleted", "id", id));
        } else {
            throw new WrongUsageException("%s", phrases.text("command.usage"));
        }
    }

    private PortalArea registerSelection(EntityPlayerMP player, PortalData data) {
        try {
            Selection selected = selections.getSelection(player);
            if (selected == null) {
                throw phrases.error(selections.hasWorldEdit() ? "command.selectionMissing" : "command.nativeSelectionMissing");
            }
            return PortalSelection.register(selected, player.getServerForPlayer(), data, phrases);
        } catch (IllegalStateException e) {
            throw worldEditError(e);
        }
    }

    private void changeSelection(EntityPlayerMP player, String[] args) {
        try {
            String subcommand = args[0];
            if ("clear".equals(subcommand)) {
                if (selections.clearSelection(player)) {
                    player.addChatMessage(phrases.message("command.selectionCleared"));
                }
                return;
            }

            ChunkCoordinates point = selections.setPosition(player, "pos1".equals(subcommand),
                    Arrays.copyOfRange(args, 1, args.length));
            if (point != null) {
                player.addChatMessage(phrases.message("command.positionSet", "position", subcommand,
                        "x", point.posX, "y", point.posY, "z", point.posZ));
            }
        } catch (IllegalArgumentException e) {
            throw new WrongUsageException("%s", phrases.text("command.usage"));
        } catch (IllegalStateException e) {
            throw worldEditError(e);
        }
    }

    private CommandException worldEditError(IllegalStateException failure) {
        LOGGER.warn("Could not access WorldEdit", failure);
        return phrases.error("command.worldEditUnavailable");
    }

    private EntityPlayerMP requirePlayer(ICommandSender sender) {
        if (!(sender instanceof EntityPlayerMP)) {
            throw new PlayerNotFoundException("%s", phrases.text("command.playerOnly"));
        }
        return (EntityPlayerMP) sender;
    }

    private void showHelp(ICommandSender sender) {
        IChatComponent heading = phrases.message("command.help.heading");
        heading.getChatStyle().setColor(EnumChatFormatting.AQUA);
        sender.addChatMessage(heading);

        for (String subcommand : SUBCOMMANDS) {
            String arguments = "delete".equals(subcommand) ? " <id>" : "";
            IChatComponent usage = new ChatComponentText("  /" + getCommandName() + " " + subcommand + arguments);
            usage.getChatStyle().setColor(EnumChatFormatting.WHITE);
            IChatComponent description = new ChatComponentText(" — ")
                    .appendSibling(phrases.message("command.help." + subcommand));
            description.getChatStyle().setColor(EnumChatFormatting.GRAY);
            sender.addChatMessage(usage.appendSibling(description));
        }
    }

    private void list(ICommandSender sender) {
        PortalData data = PortalData.get();
        boolean empty = true;
        for (PortalArea area : data.getPortals()) {
            if (area.deleting) {
                continue;
            }
            String state = "waiting";
            if (data.isDragonDefeated()) {
                state = area.isComplete() ? "active" : "building";
            } else if (area.placedChunks > 0) {
                state = "deactivating";
            }
            sender.addChatMessage(phrases.message("command.listEntry", "id", area.id, "dimension", area.dimension,
                    "minX", area.minX, "y", area.y, "minZ", area.minZ, "maxX", area.maxX, "maxZ", area.maxZ,
                    "state", phrases.text("command.state." + state)));
            empty = false;
        }
        if (empty) {
            sender.addChatMessage(phrases.message("command.listEmpty"));
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, SUBCOMMANDS);
        }
        if (args.length == 2 && "delete".equals(args[0])) {
            String[] ids = PortalData.get().getPortals().stream()
                    .filter(area -> !area.deleting)
                    .map(area -> Integer.toString(area.id))
                    .toArray(String[]::new);
            return getListOfStringsMatchingLastWord(args, ids);
        }
        return null;
    }
}
