package ru.spark108.autoendportal;

import net.minecraft.nbt.NBTTagCompound;

final class PortalArea {
    final int id;
    final int dimension;
    final int y;
    final int minX;
    final int minZ;
    final int maxX;
    final int maxZ;

    // Non-cuboid selections store runs of selected Z coordinates, ordered by X and then by Z.
    private final int[] rows;
    long placedChunks;
    boolean deleting;

    PortalArea(int id, int dimension, int y, int minX, int minZ, int maxX, int maxZ, int[] rows) {
        this.id = id;
        this.dimension = dimension;
        this.y = y;
        this.minX = minX;
        this.minZ = minZ;
        this.maxX = maxX;
        this.maxZ = maxZ;
        this.rows = rows;
    }

    PortalArea(NBTTagCompound tag) {
        this(tag.getInteger("Id"), tag.getInteger("Dimension"), tag.getInteger("Y"),
                tag.getInteger("MinX"), tag.getInteger("MinZ"), tag.getInteger("MaxX"),
                tag.getInteger("MaxZ"), tag.hasKey("Rows", 11) ? tag.getIntArray("Rows") : null);
        placedChunks = tag.getLong("PlacedChunks");
        deleting = tag.getBoolean("Deleting");
    }

    NBTTagCompound save() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("Id", id);
        tag.setInteger("Dimension", dimension);
        tag.setInteger("Y", y);
        tag.setInteger("MinX", minX);
        tag.setInteger("MinZ", minZ);
        tag.setInteger("MaxX", maxX);
        tag.setInteger("MaxZ", maxZ);
        if (rows != null) {
            tag.setIntArray("Rows", rows);
        }
        tag.setLong("PlacedChunks", placedChunks);
        tag.setBoolean("Deleting", deleting);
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
