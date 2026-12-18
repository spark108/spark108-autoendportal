package ru.spark108.autoendportal;

import cpw.mods.fml.common.Loader;
import java.util.List;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.NumberInvalidException;
import net.minecraft.command.PlayerNotFoundException;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

final class AutoEndPortalCommand extends CommandBase {
    private static final String[] SUBCOMMANDS = {"set", "list", "delete", "reset", "success"};
    private final PortalEvents events;
    private final PortalPhrases phrases;

    AutoEndPortalCommand(PortalEvents events, PortalPhrases phrases) {
        this.events = events;
        this.phrases = phrases;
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
        } else if (args.length == 1 && "set".equals(args[0])) {
            EntityPlayerMP player = requirePlayer(sender);
            if (!Loader.isModLoaded("worldedit")) {
                throw phrases.error("command.worldEditMissing");
            }
            PortalData data = PortalData.get();
            PortalArea area = WorldEditSelection.register(player, data, phrases);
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
