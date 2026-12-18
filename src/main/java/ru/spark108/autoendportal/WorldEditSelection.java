package ru.spark108.autoendportal;

import com.sk89q.worldedit.IncompleteRegionException;
import com.sk89q.worldedit.Vector;
import com.sk89q.worldedit.forge.ForgeWorldEdit;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.regions.Region;
import java.util.stream.IntStream;
import net.minecraft.entity.player.EntityPlayerMP;

final class WorldEditSelection {
    private WorldEditSelection() {
    }

    static PortalArea register(EntityPlayerMP player, PortalData data, PortalPhrases phrases) {
        ForgeWorldEdit worldEdit = ForgeWorldEdit.inst;
        Region selection;
        try {
            selection = worldEdit.getSession(player).getSelection(worldEdit.getWorld(player.worldObj));
        } catch (IncompleteRegionException e) {
            throw phrases.error("command.selectionMissing");
        }

        Vector min = selection.getMinimumPoint();
        Vector max = selection.getMaximumPoint();
        int y = min.getBlockY();
        if (y != max.getBlockY()) {
            throw phrases.error("command.selectionHeight");
        }
        int minX = min.getBlockX();
        int minZ = min.getBlockZ();
        int maxX = max.getBlockX();
        int maxZ = max.getBlockZ();
        if (y < 0 || y >= player.worldObj.getHeight() || minX < -30000000 || minZ < -30000000
                || maxX >= 30000000 || maxZ >= 30000000) {
            throw phrases.error("command.selectionBounds");
        }

        int[] rows = null;
        if (!(selection instanceof CuboidRegion)) {
            rows = selectedRows(selection, y, minX, minZ, maxX, maxZ);
            if (rows.length == 0) {
                throw phrases.error("command.selectionMissing");
            }
        }
        return data.add(player.getServerForPlayer(), y, minX, minZ, maxX, maxZ, rows);
    }

    private static int[] selectedRows(Region selection, int y, int minX, int minZ, int maxX, int maxZ) {
        IntStream.Builder rows = IntStream.builder();
        for (int x = minX; x <= maxX; x++) {
            int startZ = minZ;
            boolean inRun = false;
            for (int z = minZ; z <= maxZ; z++) {
                if (selection.contains(new Vector(x, y, z))) {
                    if (!inRun) {
                        startZ = z;
                        inRun = true;
                    }
                } else if (inRun) {
                    rows.add(x).add(startZ).add(z - 1);
                    inRun = false;
                }
            }
            if (inRun) {
                rows.add(x).add(startZ).add(maxZ);
            }
        }
        return rows.build().toArray();
    }
}
