package com.example.chargeloader.block;

import javax.annotation.Nullable;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.items.ItemStackHandler;
import rbasamoyai.createbigcannons.munitions.big_cannon.ProjectileBlock;
import rbasamoyai.createbigcannons.munitions.big_cannon.propellant.BigCannonPropellantBlock;
import rbasamoyai.createbigcannons.munitions.big_cannon.propellant.BigCartridgeBlock;

/** 27 slots (a chest). Propellant of any kind, but only ONE type of shell at a time. */
public class RackInventory extends ItemStackHandler {
    public static final int SLOTS = 27;

    @Nullable
    private final ChargeRackBlockEntity owner;

    public RackInventory(@Nullable ChargeRackBlockEntity owner) {
        super(SLOTS);
        this.owner = owner;
    }

    public static boolean isPropellant(ItemStack stack) {
        return Block.byItem(stack.getItem()) instanceof BigCannonPropellantBlock;
    }

    public static boolean isCartridge(ItemStack stack) {
        return Block.byItem(stack.getItem()) instanceof BigCartridgeBlock;
    }

    public static boolean isShell(ItemStack stack) {
        return Block.byItem(stack.getItem()) instanceof ProjectileBlock<?>;
    }

    /** The shell stack that defines which shell type this rack currently holds (empty if none). */
    public ItemStack shellPrototype() {
        for (int i = 0; i < getSlots(); i++) {
            ItemStack st = getStackInSlot(i);
            if (!st.isEmpty() && isShell(st)) return st;
        }
        return ItemStack.EMPTY;
    }

    public boolean hasPropellant() {
        for (int i = 0; i < getSlots(); i++) {
            ItemStack st = getStackInSlot(i);
            if (!st.isEmpty() && isPropellant(st)) return true;
        }
        return false;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        if (isPropellant(stack)) return true;
        if (isShell(stack)) {
            ItemStack proto = shellPrototype();
            return proto.isEmpty() || ItemStack.isSameItemSameComponents(proto, stack);
        }
        return false;
    }

    @Override
    protected void onContentsChanged(int slot) {
        if (owner != null) owner.setChanged();
    }
}
