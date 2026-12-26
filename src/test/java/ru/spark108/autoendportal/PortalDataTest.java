package ru.spark108.autoendportal;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PortalDataTest {
    private static final ResourceKey<Level> CUSTOM = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath("example", "other/world"));

    @Test
    void savedCylinderRetainsItsMaskAndPartialProgressAcrossNegativeChunks() {
        PortalArea area = new PortalArea(7, CUSTOM, -62, -1, -1, 1, 1,
                new int[] {-1, 0, 0, 0, -1, 1, 1, 0, 0});
        area.placedChunks = 2;

        PortalArea loaded = new PortalArea(area.save());
        assertSame(CUSTOM, loaded.dimension);
        assertEquals(-62, loaded.y);
        assertEquals(-16, loaded.blockX(0));
        assertEquals(-16, loaded.blockZ(0));
        assertEquals(0, loaded.blockX(1));
        assertEquals(-16, loaded.blockZ(1));
        assertFalse(loaded.contains(-1, -1));
        assertFalse(loaded.contains(1, 1));
        assertTrue(loaded.hasPlacedBlock(0, -1));
        assertTrue(loaded.contains(-1, 0));
        assertFalse(loaded.hasPlacedBlock(-1, 0));
        assertFalse(loaded.isComplete());
        loaded.placedChunks = 4;
        assertTrue(loaded.isComplete());
        assertTrue(loaded.hasPlacedBlock(-1, 0));
    }

    @Test
    void victoryAndPendingDeletionSurviveWorldReload() {
        PortalArea active = new PortalArea(3, CUSTOM, -20, -32, 1, 15, 2, null);
        active.placedChunks = 3;
        PortalArea waiting = new PortalArea(8, CUSTOM, 80, 0, 0, 0, 0, null);
        ListTag areas = new ListTag();
        areas.add(active.save());
        areas.add(waiting.save());
        CompoundTag tag = new CompoundTag();
        tag.putInt("NextId", 11);
        tag.put("Portals", areas);

        PortalData data = PortalData.load(tag, RegistryAccess.EMPTY);
        assertTrue(data.containsPortalBlock(CUSTOM, -32, -20, 1));
        assertFalse(data.containsPortalBlock(Level.OVERWORLD, -32, -20, 1));
        assertFalse(data.containsPortalBlock(CUSTOM, -32, -19, 1));
        assertTrue(data.delete(8));
        assertFalse(data.delete(8));
        assertTrue(data.recordDragonDefeated());
        assertFalse(data.recordDragonDefeated());
        assertTrue(data.delete(3));
        assertFalse(data.containsPortalBlock(CUSTOM, -32, -20, 1));
        assertTrue(data.isDirty());

        CompoundTag saved = data.save(new CompoundTag(), RegistryAccess.EMPTY);
        assertEquals(11, saved.getInt("NextId"));
        assertEquals(1, saved.getList("Portals", Tag.TAG_COMPOUND).size());
        PortalData restored = PortalData.load(saved, RegistryAccess.EMPTY);
        assertTrue(restored.isDragonDefeated());
        assertFalse(restored.recordDragonDefeated());
        assertFalse(restored.delete(3));
        PortalArea deleting = restored.getPortals().iterator().next();
        assertTrue(deleting.deleting);
        assertEquals(3L, deleting.placedChunks);
        restored.resetDragonDefeated();
        assertFalse(restored.isDragonDefeated());
        assertTrue(restored.recordDragonDefeated());
    }

    @Test
    void numericVanillaDimensionsMigrateToNamespacedKeys() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Dimension", -1);
        assertSame(Level.NETHER, new PortalArea(tag).dimension);
        tag.putInt("Dimension", 0);
        assertSame(Level.OVERWORLD, new PortalArea(tag).dimension);
        tag.putInt("Dimension", 1);
        assertEquals("minecraft:the_end", new PortalArea(tag).save().getString("Dimension"));
    }
}
