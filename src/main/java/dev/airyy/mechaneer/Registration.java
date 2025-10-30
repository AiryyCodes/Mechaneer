package dev.airyy.mechaneer;

import dev.airyy.mechaneer.block.battery.BatteryBlock;
import dev.airyy.mechaneer.block.battery.BatteryBlockEntity;
import dev.airyy.mechaneer.block.cable.CableBlock;
import dev.airyy.mechaneer.block.cable.CableBlockEntity;
import dev.airyy.mechaneer.block.generator.GeneratorBlock;
import dev.airyy.mechaneer.block.generator.GeneratorBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

import static dev.airyy.mechaneer.Mechaneer.MODID;

public class Registration {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredBlock<GeneratorBlock> GENERATOR_BLOCK = BLOCKS.register("generator_block", GeneratorBlock::new);
    public static final DeferredItem<Item> GENERATOR_BLOCK_ITEM = ITEMS.register("generator_block", () -> new BlockItem(GENERATOR_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockEntityType<GeneratorBlockEntity>> GENERATOR_BLOCK_ENTITY = BLOCK_ENTITIES.register("generator_block",
            () -> BlockEntityType.Builder.of(GeneratorBlockEntity::new, GENERATOR_BLOCK.get()).build(null));

    public static final DeferredBlock<BatteryBlock> BATTERY_BLOCK = BLOCKS.register("battery_block", BatteryBlock::new);
    public static final DeferredItem<Item> BATTERY_BLOCK_ITEM = ITEMS.register("battery_block", () -> new BlockItem(BATTERY_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockEntityType<BatteryBlockEntity>> BATTERY_BLOCK_ENTITY = BLOCK_ENTITIES.register("battery_block",
            () -> BlockEntityType.Builder.of(BatteryBlockEntity::new, BATTERY_BLOCK.get()).build(null));

    public static final DeferredBlock<CableBlock> CABLE_BLOCK = BLOCKS.register("cable", CableBlock::new);
    public static final DeferredItem<Item> CABLE_BLOCK_ITEM = ITEMS.register("cable", () -> new BlockItem(CABLE_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockEntityType<CableBlockEntity>> CABLE_BLOCK_ENTITY = BLOCK_ENTITIES.register("cable",
            () -> BlockEntityType.Builder.of(CableBlockEntity::new, CABLE_BLOCK.get()).build(null));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("mechaneer", () -> CreativeModeTab.builder()
            .title(Component.translatable("tab.mechaneer"))
            .withTabsBefore(CreativeModeTabs.COMBAT)
            .icon(() -> CABLE_BLOCK_ITEM.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(GENERATOR_BLOCK_ITEM.get());
                output.accept(BATTERY_BLOCK_ITEM.get());
                output.accept(CABLE_BLOCK_ITEM.get());
            }).build());

    public static void init(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        TABS.register(modEventBus);
    }
}
