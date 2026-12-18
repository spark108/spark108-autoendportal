package ru.spark108.autoendportal;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.block.BlockEndPortal;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.MapStorage;
import net.minecraftforge.common.DimensionManager;

public class PortalData extends WorldSavedData {
    private static final String NAME = AutoEndPortalMod.ID + "_portals";
    private static final int CHUNKS_PER_TICK = 4;

    private final Map<Integer, PortalArea> portals = new LinkedHashMap<>();
    private final Deque<PortalArea> work = new ArrayDeque<>();
    private boolean dragonDefeated;
    private int nextId = 1;

    public PortalData(String name) {
        super(name);
    }

    static PortalData get() {
        MapStorage storage = DimensionManager.getWorld(0).mapStorage;
        PortalData data = (PortalData) storage.loadData(PortalData.class, NAME);
        if (data == null) {
            data = new PortalData(NAME);
            storage.setData(NAME, data);
        }
        return data;
    }

    boolean isDragonDefeated() {
        return dragonDefeated;
    }

    boolean recordDragonDefeated() {
        return setDragonDefeated(true);
    }

    void resetDragonDefeated() {
        setDragonDefeated(false);
    }

    private boolean setDragonDefeated(boolean defeated) {
        if (dragonDefeated == defeated) {
            return false;
        }
        dragonDefeated = defeated;
        rebuildWork();
        markDirty();
        return true;
    }

    PortalArea add(WorldServer world, int y, int minX, int minZ, int maxX, int maxZ, int[] rows) {
        PortalArea area = new PortalArea(nextId++, world.provider.dimensionId, y, minX, minZ, maxX, maxZ, rows);
        portals.put(area.id, area);
        if (dragonDefeated) {
            updateChunk(world, area);
        }
        if (needsWork(area)) {
            work.addLast(area);
        }
        markDirty();
        return area;
    }

    Collection<PortalArea> getPortals() {
        return portals.values();
    }

    boolean containsPortalBlock(int dimension, int x, int y, int z) {
        for (PortalArea area : portals.values()) {
            if (!area.deleting && area.dimension == dimension && area.y == y && area.contains(x, z)) {
                return true;
            }
        }
        return false;
    }

    boolean delete(int id) {
        PortalArea area = portals.get(id);
        if (area == null || area.deleting) {
            return false;
        }

        if (area.placedChunks == 0) {
            work.remove(area);
            portals.remove(id);
        } else {
            if (!needsWork(area)) {
                work.addLast(area);
            }
            area.deleting = true;
        }
        markDirty();
        return true;
    }

    private boolean needsWork(PortalArea area) {
        return area.deleting || !dragonDefeated ? area.placedChunks > 0 : !area.isComplete();
    }

    private void rebuildWork() {
        work.clear();
        for (PortalArea area : portals.values()) {
            if (needsWork(area)) {
                work.addLast(area);
            }
        }
    }

    void updatePortals() {
        for (int i = 0; i < CHUNKS_PER_TICK && !work.isEmpty(); i++) {
            PortalArea area = work.removeFirst();
            if (DimensionManager.isDimensionRegistered(area.dimension)) {
                WorldServer world = MinecraftServer.getServer().worldServerForDimension(area.dimension);
                if (world != null && world.provider.dimensionId == area.dimension) {
                    updateChunk(world, area);
                    markDirty();
                }
            }

            if (area.deleting && area.placedChunks == 0) {
                portals.remove(area.id);
            } else if (needsWork(area)) {
                work.addLast(area);
            }
        }
    }

    private void updateChunk(WorldServer world, PortalArea area) {
        boolean removing = area.deleting || !dragonDefeated;
        long chunkIndex = removing ? area.placedChunks - 1 : area.placedChunks;
        int chunkX = area.blockX(chunkIndex);
        int chunkZ = area.blockZ(chunkIndex);

        // Vanilla ordinarily removes newly placed end portals outside the Overworld.
        boolean previous = BlockEndPortal.field_149948_a;
        BlockEndPortal.field_149948_a = true;
        try {
            for (int x = Math.max(chunkX, area.minX); x <= Math.min(chunkX + 15, area.maxX); x++) {
                for (int z = Math.max(chunkZ, area.minZ); z <= Math.min(chunkZ + 15, area.maxZ); z++) {
                    if (!area.contains(x, z)) {
                        continue;
                    }
                    if (!removing) {
                        world.setBlock(x, area.y, z, Blocks.end_portal, 0, 3);
                    } else if (world.getBlock(x, area.y, z) == Blocks.end_portal && !isShared(area, x, z)) {
                        world.setBlockToAir(x, area.y, z);
                    }
                }
            }
            area.placedChunks += removing ? -1 : 1;
        } finally {
            BlockEndPortal.field_149948_a = previous;
        }
    }

    private boolean isShared(PortalArea area, int x, int z) {
        for (PortalArea other : portals.values()) {
            if (other != area && !other.deleting && other.dimension == area.dimension && other.y == area.y
                    && other.hasPlacedBlock(x, z)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        dragonDefeated = tag.getBoolean("DragonDefeated");
        nextId = Math.max(1, tag.getInteger("NextId"));
        portals.clear();
        NBTTagList entries = tag.getTagList("Portals", 10);
        for (int i = 0; i < entries.tagCount(); i++) {
            PortalArea area = new PortalArea(entries.getCompoundTagAt(i));
            portals.put(area.id, area);
        }
        rebuildWork();
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        tag.setBoolean("DragonDefeated", dragonDefeated);
        tag.setInteger("NextId", nextId);
        NBTTagList entries = new NBTTagList();
        for (PortalArea area : portals.values()) {
            entries.appendTag(area.save());
        }
        tag.setTag("Portals", entries);
    }
}
