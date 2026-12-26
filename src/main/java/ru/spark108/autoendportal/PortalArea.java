package ru.spark108.autoendportal;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

final class PortalArea {
    final int id;
    final ResourceKey<Level> dimension;
    final int y;
    final int minX;
    final int minZ;
    final int maxX;
    final int maxZ;

    // Non-cuboid selections store runs of selected Z coordinates, ordered by X and then by Z.
    private final int[] rows;
    long placedChunks;
    boolean deleting;

    PortalArea(int id, ResourceKey<Level> dimension, int y, int minX, int minZ, int maxX, int maxZ, int[] rows) {
        this.id = id;
        this.dimension = dimension;
        this.y = y;
        this.minX = minX;
        this.minZ = minZ;
        this.maxX = maxX;
        this.maxZ = maxZ;
        this.rows = rows;
    }

    PortalArea(CompoundTag tag) {
        this(tag.getInt("Id"), readDimension(tag), tag.getInt("Y"),
                tag.getInt("MinX"), tag.getInt("MinZ"), tag.getInt("MaxX"),
                tag.getInt("MaxZ"), tag.contains("Rows", Tag.TAG_INT_ARRAY) ? tag.getIntArray("Rows") : null);
        placedChunks = tag.getLong("PlacedChunks");
        deleting = tag.getBoolean("Deleting");
    }

    private static ResourceKey<Level> readDimension(CompoundTag tag) {
        if (tag.contains("Dimension", Tag.TAG_INT)) {
            // Legacy modded IDs have no universal mapping. Keep them distinct from the Overworld.
            int id = tag.getInt("Dimension");
            return switch (id) {
                case -1 -> Level.NETHER;
                case 0 -> Level.OVERWORLD;
                case 1 -> Level.END;
                default -> ResourceKey.create(Registries.DIMENSION,
                        ResourceLocation.fromNamespaceAndPath(AutoEndPortalMod.ID, "legacy/" + id));
            };
        }
        return ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(tag.getString("Dimension")));
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Id", id);
        tag.putString("Dimension", dimension.location().toString());
        tag.putInt("Y", y);
        tag.putInt("MinX", minX);
        tag.putInt("MinZ", minZ);
        tag.putInt("MaxX", maxX);
        tag.putInt("MaxZ", maxZ);
        if (rows != null) {
            tag.putIntArray("Rows", rows);
        }
        tag.putLong("PlacedChunks", placedChunks);
        tag.putBoolean("Deleting", deleting);
        return tag;
    }

    private int chunkWidth() {
        return (maxX >> 4) - (minX >> 4) + 1;
    }

    boolean isComplete() {
        long chunkCount = (long) chunkWidth() * ((maxZ >> 4) - (minZ >> 4) + 1);
        return placedChunks == chunkCount;
    }

    int blockX(long chunkIndex) {
        return ((minX >> 4) + (int) (chunkIndex % chunkWidth())) << 4;
    }

    int blockZ(long chunkIndex) {
        return ((minZ >> 4) + (int) (chunkIndex / chunkWidth())) << 4;
    }

    boolean contains(int x, int z) {
        if (x < minX || x > maxX || z < minZ || z > maxZ) {
            return false;
        }
        if (rows == null) {
            return true;
        }

        int low = 0;
        int high = rows.length / 3;
        while (low < high) {
            int middle = (low + high) >>> 1;
            int index = middle * 3;
            if (rows[index] < x || (rows[index] == x && rows[index + 2] < z)) {
                low = middle + 1;
            } else {
                high = middle;
            }
        }
        int index = low * 3;
        return index < rows.length && rows[index] == x && rows[index + 1] <= z;
    }

    boolean hasPlacedBlock(int x, int z) {
        long chunkIndex = ((z >> 4) - (minZ >> 4)) * (long) chunkWidth() + (x >> 4) - (minX >> 4);
        return chunkIndex < placedChunks && contains(x, z);
    }
}
