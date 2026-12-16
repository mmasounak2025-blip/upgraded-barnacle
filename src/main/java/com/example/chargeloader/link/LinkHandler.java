package com.example.chargeloader.link;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.example.chargeloader.ChargeLoaderMod;
import com.example.chargeloader.block.ChargeLoaderBlock;
import com.example.chargeloader.block.ChargeLoaderBlockEntity;
import com.example.chargeloader.block.ChargeRackBlock;
import com.example.chargeloader.block.ChargeRackBlockEntity;
import com.simibubi.create.AllItems;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import rbasamoyai.createbigcannons.cannon_control.ControlPitchContraption;

/**
 * Linking with the wrench, in this order: rack, then loader, then cannon mount.
 * Wrenching a loader on its own (no rack selected) just selects it, so you can re-link its mount.
 * Sneak + wrench still dismantles the blocks as usual.
 */
@EventBusSubscriber(modid = ChargeLoaderMod.MOD_ID)
public class LinkHandler {
    private enum Kind { RACK, LOADER }

    private record Pending(Kind kind, ResourceKey<Level> dimension, BlockPos pos) {}

    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!AllItems.WRENCH.isIn(event.getItemStack())) return;

        Player player = event.getEntity();
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        Object block = level.getBlockState(pos).getBlock();

        // 1) Wrench on a rack: select it.
        if (block instanceof ChargeRackBlock) {
            if (player.isShiftKeyDown()) return;
            cancel(event);
            if (!level.isClientSide) {
                PENDING.put(player.getUUID(), new Pending(Kind.RACK, level.dimension(), pos.immutable()));
                message(player, "message.chargeloader.rack_selected");
            }
            return;
        }

        // 2) Wrench on a loader: link the selected rack to it, or just select the loader.
        if (block instanceof ChargeLoaderBlock) {
            if (player.isShiftKeyDown()) return;
            cancel(event);
            if (level.isClientSide) return;
            if (!(level.getBlockEntity(pos) instanceof ChargeLoaderBlockEntity loader)) return;

            Pending pending = PENDING.get(player.getUUID());
            if (pending != null && pending.kind() == Kind.RACK && pending.dimension() == level.dimension()) {
                if (!(level.getBlockEntity(pending.pos()) instanceof ChargeRackBlockEntity)) {
                    PENDING.remove(player.getUUID());
                    message(player, "message.chargeloader.stale");
                    return;
                }
                if (!loader.isWithinRange(pending.pos())) {
                    message(player, "message.chargeloader.rack_too_far");
                    return;
                }
                loader.setRackPos(pending.pos());
                PENDING.put(player.getUUID(), new Pending(Kind.LOADER, level.dimension(), pos.immutable()));
                message(player, "message.chargeloader.rack_linked");
            } else {
                PENDING.put(player.getUUID(), new Pending(Kind.LOADER, level.dimension(), pos.immutable()));
                message(player, "message.chargeloader.loader_selected");
            }
            return;
        }

        // 3) Wrench on a cannon mount.
        if (level.isClientSide) return;
        Pending pending = PENDING.get(player.getUUID());
        if (pending == null) return;
        BlockEntity mount = level.getBlockEntity(pos);
        if (!(mount instanceof ControlPitchContraption)) return; // not a mount: normal wrench behaviour

        cancel(event);
        if (pending.kind() == Kind.RACK) {
            message(player, "message.chargeloader.need_loader");
            return;
        }
        if (pending.dimension() != level.dimension()
                || !(level.getBlockEntity(pending.pos()) instanceof ChargeLoaderBlockEntity loader)) {
            PENDING.remove(player.getUUID());
            message(player, "message.chargeloader.stale");
            return;
        }
        if (!loader.isWithinRange(pos)) {
            message(player, "message.chargeloader.too_far");
            return;
        }
        loader.setMountPos(pos.immutable());
        PENDING.remove(player.getUUID());
        player.displayClientMessage(
                Component.translatable("message.chargeloader.linked", pos.getX(), pos.getY(), pos.getZ()), true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PENDING.remove(event.getEntity().getUUID());
    }

    private static void message(Player player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }

    private static void cancel(PlayerInteractEvent.RightClickBlock event) {
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }
}
