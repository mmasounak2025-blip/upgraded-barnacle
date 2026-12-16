package com.example.chargeloader;

import org.slf4j.Logger;

import com.example.chargeloader.block.ChargeLoaderBlock;
import com.example.chargeloader.block.ChargeLoaderBlockEntity;
import com.example.chargeloader.block.ChargeRackBlock;
import com.example.chargeloader.block.ChargeRackBlockEntity;
import com.example.chargeloader.block.PhantomCartridgeBlock;
import com.example.chargeloader.menu.ChargeLoaderMenu;
import com.example.chargeloader.menu.ChargeRackMenu;
import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(ChargeLoaderMod.MOD_ID)
public class ChargeLoaderMod {
    public static final String MOD_ID = "chargeloader";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MOD_ID);

    public static final DeferredBlock<ChargeLoaderBlock> CHARGE_LOADER = BLOCKS.registerBlock(
            "charge_loader", ChargeLoaderBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .noOcclusion());

    public static final DeferredItem<BlockItem> CHARGE_LOADER_ITEM =
            ITEMS.registerSimpleBlockItem("charge_loader", CHARGE_LOADER);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ChargeLoaderBlockEntity>> CHARGE_LOADER_BE =
            BLOCK_ENTITIES.register("charge_loader", () ->
                    BlockEntityType.Builder.of(ChargeLoaderBlockEntity::new, CHARGE_LOADER.get()).build(null));

    public static final DeferredHolder<MenuType<?>, MenuType<ChargeLoaderMenu>> CHARGE_LOADER_MENU =
            MENUS.register("charge_loader", () ->
                    IMenuTypeExtension.create((id, inv, buf) -> new ChargeLoaderMenu(id, inv, buf)));

    /** Exists only inside cannons (no item, never placed): the cartridge the loader fills the barrel with. */
    public static final DeferredBlock<PhantomCartridgeBlock> PHANTOM_CARTRIDGE = BLOCKS.registerBlock(
            "phantom_cartridge", PhantomCartridgeBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(1.0f)
                    .noLootTable());

    public static final DeferredBlock<ChargeRackBlock> CHARGE_RACK = BLOCKS.registerBlock(
            "charge_rack", ChargeRackBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops());

    public static final DeferredItem<BlockItem> CHARGE_RACK_ITEM =
            ITEMS.registerSimpleBlockItem("charge_rack", CHARGE_RACK);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ChargeRackBlockEntity>> CHARGE_RACK_BE =
            BLOCK_ENTITIES.register("charge_rack", () ->
                    BlockEntityType.Builder.of(ChargeRackBlockEntity::new, CHARGE_RACK.get()).build(null));

    public static final DeferredHolder<MenuType<?>, MenuType<ChargeRackMenu>> CHARGE_RACK_MENU =
            MENUS.register("charge_rack", () ->
                    IMenuTypeExtension.create((id, inv, buf) -> new ChargeRackMenu(id, inv, buf)));

    public ChargeLoaderMod(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(this::registerCapabilities);
        modBus.addListener(this::buildCreativeTabs);
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        // Lets hoppers, chutes, funnels and belts fill the rack (slot filters still apply).
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CHARGE_RACK_BE.get(),
                (be, side) -> be.getInventory());
    }

    private void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(CHARGE_LOADER_ITEM);
            event.accept(CHARGE_RACK_ITEM);
        }
    }
}
