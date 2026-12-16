package com.example.chargeloader.compat;

import java.lang.reflect.Field;

import javax.annotation.Nullable;

import com.example.chargeloader.ChargeLoaderMod;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import rbasamoyai.createbigcannons.cannon_control.ControlPitchContraption;
import rbasamoyai.createbigcannons.cannon_control.cannon_mount.CannonMountBlockEntity;
import rbasamoyai.createbigcannons.cannon_control.contraption.AbstractMountedCannonContraption;
import rbasamoyai.createbigcannons.cannon_control.contraption.PitchOrientedContraptionEntity;

/** The only place that touches Create Big Cannons internals that are not public. */
public final class CannonAccess {
    private static final Field START_POS = locateStartPos();

    private CannonAccess() {}

    private static Field locateStartPos() {
        try {
            Field f = AbstractMountedCannonContraption.class.getDeclaredField("startPos");
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException | RuntimeException e) {
            ChargeLoaderMod.LOGGER.error("Could not find AbstractMountedCannonContraption.startPos; "
                    + "the loader will refuse to work. Create Big Cannons probably changed.", e);
            return null;
        }
    }

    /** First barrel block after the closed end: the position loading starts from (local contraption coordinates). */
    @Nullable
    public static BlockPos startPos(AbstractMountedCannonContraption contraption) {
        if (START_POS == null) return null;
        try {
            return (BlockPos) START_POS.get(contraption);
        } catch (IllegalAccessException | ClassCastException e) {
            return null;
        }
    }

    /** The assembled cannon attached to a cannon mount (normal or fixed), or null. */
    @Nullable
    public static PitchOrientedContraptionEntity findContraption(Level level, BlockEntity mountBe) {
        if (mountBe instanceof CannonMountBlockEntity mount) {
            if (!mount.isRunning()) return null;
            return mount.getContraption();
        }
        if (mountBe instanceof ControlPitchContraption mount) {
            AABB box = new AABB(mountBe.getBlockPos()).inflate(48.0);
            for (PitchOrientedContraptionEntity e : level.getEntitiesOfClass(PitchOrientedContraptionEntity.class, box)) {
                if (mount.isAttachedTo(e)) return e;
            }
        }
        return null;
    }
}
