package com.example.chargeloader.menu;

import javax.annotation.Nullable;

import com.example.chargeloader.ChargeLoaderMod;
import com.example.chargeloader.block.ChargeLoaderBlockEntity;
import com.example.chargeloader.block.LoaderStatus;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/** The loader holds no items: this menu only shows status and lets you set the charge count. */
public class ChargeLoaderMenu extends AbstractContainerMenu {
    public static final int BTN_MINUS_8 = 0;
    public static final int BTN_MINUS_1 = 1;
    public static final int BTN_PLUS_1 = 2;
    public static final int BTN_PLUS_8 = 3;

    private final ContainerLevelAccess access;
    private final ContainerData data;
    @Nullable
    private final ChargeLoaderBlockEntity blockEntity;

    /** Client side. */
    public ChargeLoaderMenu(int id, Inventory playerInv, RegistryFriendlyByteBuf buf) {
        this(id, new SimpleContainerData(5), ContainerLevelAccess.NULL, null);
        buf.readBlockPos();
    }

    /** Server side. */
    public ChargeLoaderMenu(int id, Inventory playerInv, ChargeLoaderBlockEntity be) {
        this(id, be.getContainerData(), ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()), be);
    }

    private ChargeLoaderMenu(int id, ContainerData data, ContainerLevelAccess access,
                             @Nullable ChargeLoaderBlockEntity be) {
        super(ChargeLoaderMod.CHARGE_LOADER_MENU.get(), id);
        this.access = access;
        this.data = data;
        this.blockEntity = be;
        addDataSlots(data);
    }

    public int getTarget() {
        return data.get(0);
    }

    public LoaderStatus getStatus() {
        return LoaderStatus.byOrdinal(data.get(1));
    }

    public int getPercent() {
        return data.get(2);
    }

    public int getRpm() {
        return data.get(3);
    }

    /** Seconds for one full load at the current speed, in tenths of a second (0 if the shaft is not turning). */
    public int getEtaTenths() {
        return data.get(4);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (blockEntity == null) return false;
        int delta = switch (id) {
            case BTN_MINUS_8 -> -8;
            case BTN_MINUS_1 -> -1;
            case BTN_PLUS_1 -> 1;
            case BTN_PLUS_8 -> 8;
            default -> 0;
        };
        if (delta == 0) return false;
        blockEntity.setTargetCharges(blockEntity.getTargetCharges() + delta);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ChargeLoaderMod.CHARGE_LOADER.get());
    }
}
