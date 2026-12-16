package com.example.chargeloader.block;

import javax.annotation.Nullable;

import com.example.chargeloader.ChargeLoaderMod;
import com.simibubi.create.AllItems;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import rbasamoyai.createbigcannons.CreateBigCannons;
import rbasamoyai.createbigcannons.config.CBCConfigs;
import rbasamoyai.createbigcannons.munitions.ShellExplosion;
import rbasamoyai.createbigcannons.munitions.big_cannon.AbstractBigCannonProjectile;

public class ChargeRackBlock extends Block implements EntityBlock {
    /** Two high explosive shells' worth (a CBC HE shell is 8.0 by default). */
    public static final float EXPLOSION_POWER = 16.0f;

    public ChargeRackBlock(Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ChargeRackBlockEntity(pos, state);
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (AllItems.WRENCH.isIn(player.getMainHandItem())) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof ChargeRackBlockEntity be && player instanceof ServerPlayer sp) {
            sp.openMenu(be, buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide
                && level.getBlockEntity(pos) instanceof ChargeRackBlockEntity be) {
            be.dropContents();
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    /**
     * Create Big Cannons calls this on the block that a big cannon projectile hits (it is how powder charges
     * ignite). If there is any propellant inside, the whole rack blows up with a fixed power of 16.
     */
    @Override
    public void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (level.isClientSide) return;
        if (!(projectile instanceof AbstractBigCannonProjectile)) return;
        BlockPos pos = hit.getBlockPos();
        if (!(level.getBlockEntity(pos) instanceof ChargeRackBlockEntity rack) || !rack.hasPropellant()) return;

        rack.clearContents(); // the contents go up with the rack, nothing drops
        level.removeBlock(pos, false);

        ShellExplosion explosion = new ShellExplosion(level, projectile, null,
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                EXPLOSION_POWER, EXPLOSION_POWER, false,
                CBCConfigs.server().munitions.damageRestriction.get().explosiveInteraction());
        CreateBigCannons.handleCustomExplosion(level, explosion);
    }
}
