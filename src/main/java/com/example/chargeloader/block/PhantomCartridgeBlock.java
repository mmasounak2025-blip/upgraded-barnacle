package com.example.chargeloader.block;

import javax.annotation.Nullable;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import rbasamoyai.createbigcannons.index.CBCMunitionPropertiesHandlers;
import rbasamoyai.createbigcannons.munitions.big_cannon.propellant.BigCannonPropellantBlock;
import rbasamoyai.createbigcannons.munitions.big_cannon.propellant.BigCartridgeBlock;
import rbasamoyai.createbigcannons.munitions.big_cannon.propellant.config.BigCartridgeProperties;

/**
 * The cartridge the loader puts into a barrel. It is a Create Big Cannons big cartridge with any amount of power,
 * but it behaves exactly like that many powder charges (strength, stress, recoil, spread), and it can never be
 * turned back into an item: breaking the barrel, a worm or a quickfiring breech all produce nothing.
 * It only ever exists inside a cannon; there is no item and it is never placed in the world.
 */
public class PhantomCartridgeBlock extends BigCartridgeBlock {
    private static final ResourceLocation POWDER_ID = ResourceLocation.fromNamespaceAndPath("createbigcannons", "powder_charge");
    private static final ResourceLocation CARTRIDGE_ID = ResourceLocation.fromNamespaceAndPath("createbigcannons", "big_cartridge");

    public PhantomCartridgeBlock(Properties properties) {
        super(properties);
    }

    @Nullable
    private static BigCannonPropellantBlock powder() {
        return BuiltInRegistries.BLOCK.get(POWDER_ID) instanceof BigCannonPropellantBlock p ? p : null;
    }

    /** A dry powder charge standing in for this cartridge, used to read the real per-charge numbers. */
    private static StructureBlockInfo asPowder(StructureBlockInfo info) {
        return new StructureBlockInfo(info.pos(), BuiltInRegistries.BLOCK.get(POWDER_ID).defaultBlockState(), null);
    }

    // The real numbers come from Create Big Cannons' own powder charge, multiplied by the power of this cartridge.

    @Override
    public float getChargePower(StructureBlockInfo data) {
        BigCannonPropellantBlock p = powder();
        return p == null ? super.getChargePower(data) : p.getChargePower(asPowder(data)) * getPowerFromData(data);
    }

    @Override
    public float getStressOnCannon(StructureBlockInfo data) {
        BigCannonPropellantBlock p = powder();
        return p == null ? super.getStressOnCannon(data) : p.getStressOnCannon(asPowder(data)) * getPowerFromData(data);
    }

    @Override
    public float getSpread(StructureBlockInfo data) {
        BigCannonPropellantBlock p = powder();
        return p == null ? super.getSpread(asPowder(data)) : p.getSpread(asPowder(data)) * getPowerFromData(data);
    }

    @Override
    public float getRecoil(StructureBlockInfo data) {
        BigCannonPropellantBlock p = powder();
        return p == null ? super.getRecoil(data) : p.getRecoil(asPowder(data)) * getPowerFromData(data);
    }

    /** This block has no configuration file of its own, so borrow the real big cartridge's. */
    @Override
    public BigCartridgeProperties getProperties() {
        if (BuiltInRegistries.BLOCK.get(CARTRIDGE_ID) instanceof BigCartridgeBlock real && !(real instanceof PhantomCartridgeBlock))
            return CBCMunitionPropertiesHandlers.BIG_CARTRIDGE.getPropertiesOf(real);
        return super.getProperties();
    }

    /** Nothing is ever dropped or handed back, however the cartridge leaves the barrel. */
    @Override
    public ItemStack getExtractedItem(StructureBlockInfo info, HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }
}
