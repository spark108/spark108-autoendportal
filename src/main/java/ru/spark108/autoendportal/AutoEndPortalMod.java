package ru.spark108.autoendportal;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import ru.spark108.core.Spark108Core;

@Mod(AutoEndPortalMod.ID)
public final class AutoEndPortalMod {
    public static final String ID = "spark108autoendportal";
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister<BlockEntityType<?>> TILES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, ID);

    public static final DeferredBlock<PortalFrameBlock> FRAME =
            BLOCKS.register("end_portal_frame", PortalFrameBlock::new);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PortalFrameTile>> FRAME_TILE =
            TILES.register("portal_frame", () -> BlockEntityType.Builder.of(PortalFrameTile::new, FRAME.get()).build(null));
    public static final DeferredHolder<EntityType<?>, EntityType<PortalFrameCollider>> COLLIDER =
            ENTITIES.register("portal_frame_collider", () -> EntityType.Builder
                    .<PortalFrameCollider>of(PortalFrameCollider::new, MobCategory.MISC)
                    .sized(3.75F, 4.25F).fireImmune().noSave().noSummon()
                    .clientTrackingRange(10).updateInterval(Integer.MAX_VALUE)
                    .build(ID + ":portal_frame_collider"));

    private final PortalEvents events;
    private final PortalPhrases phrases;

    public AutoEndPortalMod(IEventBus modBus) {
        ITEMS.registerSimpleBlockItem(FRAME);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TILES.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener(AutoEndPortalMod::addToTab);

        phrases = PortalPhrases.register();
        events = new PortalEvents(PortalConfig.register(), phrases);
        NeoForge.EVENT_BUS.register(events);
        NeoForge.EVENT_BUS.addListener(this::registerCommands);
    }

    private static void addToTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.FUNCTIONAL_BLOCKS)) {
            event.accept(FRAME.get());
        }
    }

    private void registerCommands(RegisterCommandsEvent event) {
        new AutoEndPortalCommand(events, phrases, Spark108Core.getSelectionManager()).register(event.getDispatcher());
    }
}
