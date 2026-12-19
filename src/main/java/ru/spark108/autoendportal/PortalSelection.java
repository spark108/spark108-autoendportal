package ru.spark108.autoendportal;

import java.util.stream.IntStream;
import net.minecraft.world.WorldServer;
import ru.spark108.core.selection.Selection;

final class PortalSelection {
    private PortalSelection() {
    }

    static PortalArea register(Selection selection, WorldServer world, PortalData data, PortalPhrases phrases) {
        int y = selection.minY;
        if (y != selection.maxY || (!selection.isCuboid() && !selection.isCylinder())) {
            throw phrases.error("command.selectionShape");
        }
        if (y < 0 || y >= world.getHeight() || selection.minX < -30000000 || selection.minZ < -30000000
                || selection.maxX >= 30000000 || selection.maxZ >= 30000000) {
            throw phrases.error("command.selectionBounds");
        }

        int[] rows = selection.isCuboid() ? null : selectedRows(selection, y);
        if (rows != null && rows.length == 0) {
            throw phrases.error("command.selectionMissing");
        }
        return data.add(world, y, selection.minX, selection.minZ, selection.maxX, selection.maxZ, rows);
    }

    private static int[] selectedRows(Selection selection, int y) {
        IntStream.Builder rows = IntStream.builder();
        for (int x = selection.minX; x <= selection.maxX; x++) {
            int startZ = selection.minZ;
            boolean inRun = false;
            for (int z = selection.minZ; z <= selection.maxZ; z++) {
                if (selection.contains(x, y, z)) {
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
                rows.add(x).add(startZ).add(selection.maxZ);
            }
        }
        return rows.build().toArray();
    }
}
