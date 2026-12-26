package ru.spark108.autoendportal;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;

public class PortalData extends SavedData {
    private static final String NAME = AutoEndPortalMod.ID + "_portals";
    private static final int CHUNKS_PER_TICK = 4;
    private static final Factory<PortalData> FACTORY = new Factory<>(PortalData::new, PortalData::load);

    private final Map<Integer, PortalArea> portals = new LinkedHashMap<>();
    private final Deque<PortalArea> work = new ArrayDeque<>();
    private boolean dragonDefeated;
    private int nextId = 1;

    static PortalData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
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
        setDirty();
        return true;
    }

    PortalArea add(ServerLevel world, int y, int minX, int minZ, int maxX, int maxZ, int[] rows) {
        PortalArea area = new PortalArea(nextId++, world.dimension(), y, minX, minZ, maxX, maxZ, rows);
        portals.put(area.id, area);
        if (dragonDefeated) {
            updateChunk(world, area);
        }
        if (needsWork(area)) {
            work.addLast(area);
        }
        setDirty();
        return area;
    }

    Collection<PortalArea> getPortals() {
        return portals.values();
    }

    boolean containsPortalBlock(ResourceKey<Level> dimension, int x, int y, int z) {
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
        setDirty();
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

    void updatePortals(MinecraftServer server) {
        for (int i = 0; i < CHUNKS_PER_TICK && !work.isEmpty(); i++) {
            PortalArea area = work.removeFirst();
            ServerLevel world = server.getLevel(area.dimension);
            if (world != null) {
                updateChunk(world, area);
                setDirty();
            }

            if (area.deleting && area.placedChunks == 0) {
                portals.remove(area.id);
            } else if (needsWork(area)) {
                work.addLast(area);
            }
        }
    }

    private void updateChunk(ServerLevel world, PortalArea area) {
        boolean removing = area.deleting || !dragonDefeated;
        long chunkIndex = removing ? area.placedChunks - 1 : area.placedChunks;
        int chunkX = area.blockX(chunkIndex);
        int chunkZ = area.blockZ(chunkIndex);

        for (int x = Math.max(chunkX, area.minX); x <= Math.min(chunkX + 15, area.maxX); x++) {
            for (int z = Math.max(chunkZ, area.minZ); z <= Math.min(chunkZ + 15, area.maxZ); z++) {
                if (!area.contains(x, z)) {
                    continue;
                }
                BlockPos pos = new BlockPos(x, area.y, z);
                if (!removing) {
                    world.setBlock(pos, Blocks.END_PORTAL.defaultBlockState(), Block.UPDATE_ALL);
                } else if (world.getBlockState(pos).is(Blocks.END_PORTAL) && !isShared(area, x, z)) {
                    world.removeBlock(pos, false);
                }
            }
        }
        area.placedChunks += removing ? -1 : 1;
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

    static PortalData load(CompoundTag tag, HolderLookup.Provider registries) {
        PortalData data = new PortalData();
        data.dragonDefeated = tag.getBoolean("DragonDefeated");
        data.nextId = Math.max(1, tag.getInt("NextId"));
        ListTag entries = tag.getList("Portals", Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            PortalArea area = new PortalArea(entries.getCompound(i));
            data.portals.put(area.id, area);
            data.nextId = Math.max(data.nextId, area.id + 1);
        }
        data.rebuildWork();
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean("DragonDefeated", dragonDefeated);
        tag.putInt("NextId", nextId);
        ListTag entries = new ListTag();
        for (PortalArea area : portals.values()) {
            entries.add(area.save());
        }
        tag.put("Portals", entries);
        return tag;
    }
}
