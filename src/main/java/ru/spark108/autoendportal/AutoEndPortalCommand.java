package ru.spark108.autoendportal;

import cpw.mods.fml.common.Loader;
import java.util.List;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentTranslation;

final class AutoEndPortalCommand extends CommandBase {
    static final String KEY = "commands.autoendportal.";

    @Override
    public String getCommandName() {
        return "autoendportal";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return KEY + "usage";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 1 && "set".equals(args[0])) {
            EntityPlayerMP player = getCommandSenderAsPlayer(sender);
            if (!Loader.isModLoaded("worldedit")) {
                throw new CommandException(KEY + "worldedit_missing");
            }
            PortalData data = PortalData.get();
            PortalArea area = WorldEditSelection.register(player, data);
            String message = "set_waiting";
            if (data.isDragonDefeated()) {
                message = area.isComplete() ? "set_active" : "set_building";
            }
            sender.addChatMessage(new ChatComponentTranslation(KEY + message, area.id));
        } else if (args.length == 1 && "list".equals(args[0])) {
            list(sender);
        } else if (args.length == 2 && "delete".equals(args[0])) {
            int id = parseIntBounded(sender, args[1], 1, Integer.MAX_VALUE);
            if (!PortalData.get().delete(id)) {
                throw new CommandException(KEY + "unknown_id", id);
            }
            sender.addChatMessage(new ChatComponentTranslation(KEY + "deleted", id));
        } else {
            throw new WrongUsageException(getCommandUsage(sender));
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
            }
            sender.addChatMessage(new ChatComponentTranslation(KEY + "entry", area.id, area.dimension,
                    area.minX, area.y, area.minZ, area.maxX, area.y, area.maxZ,
                    new ChatComponentTranslation(KEY + state)));
            empty = false;
        }
        if (empty) {
            sender.addChatMessage(new ChatComponentTranslation(KEY + "empty"));
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, "set", "list", "delete");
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
