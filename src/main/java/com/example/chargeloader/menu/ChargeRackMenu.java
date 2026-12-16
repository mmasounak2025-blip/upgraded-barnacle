package com.example.chargeloader.menu;

import com.example.chargeloader.ChargeLoaderMod;
import com.example.chargeloader.block.ChargeRackBlockEntity;
import com.example.chargeloader.block.RackInventory;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

public class ChargeRackMenu extends AbstractContainerMenu {
    private final ContainerLevelAccess access;

    /** Client side. */
    public ChargeRackMenu(int id, Inventory playerInv, RegistryFriendlyByteBuf buf) {
        this(id, playerInv, new RackInventory(null), ContainerLevelAccess.NULL);
        buf.readBlockPos();
    }

    /** Server side. */
    public ChargeRackMenu(int id, Inventory playerInv, ChargeRackBlockEntity be) {
        this(id, playerInv, be.getInventory(), ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()));
    }

    private ChargeRackMenu(int id, Inventory playerInv, IItemHandler handler, ContainerLevelAccess access) {
        super(ChargeLoaderMod.CHARGE_RACK_MENU.get(), id);
        this.access = access;

        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++)
                addSlot(new SlotItemHandler(handler, r * 9 + c, 8 + 18 * c, 18 + 18 * r));

        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++)
                addSlot(new Slot(playerInv, 9 + r * 9 + c, 8 + 18 * c, 85 + 18 * r));
        for (int c = 0; c < 9; c++)
            addSlot(new Slot(playerInv, c, 8 + 18 * c, 143));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < RackInventory.SLOTS) {
            if (!moveItemStackTo(stack, RackInventory.SLOTS, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, RackInventory.SLOTS, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ChargeLoaderMod.CHARGE_RACK.get());
    }
}
