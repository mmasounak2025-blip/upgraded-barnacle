package com.example.chargeloader.block;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import javax.annotation.Nullable;

import com.example.chargeloader.ChargeLoaderMod;
import com.example.chargeloader.compat.CannonAccess;
import com.example.chargeloader.menu.ChargeLoaderMenu;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.phys.Vec3;
import rbasamoyai.createbigcannons.cannon_control.ControlPitchContraption;
import rbasamoyai.createbigcannons.cannon_control.contraption.MountedBigCannonContraption;
import rbasamoyai.createbigcannons.cannon_control.contraption.PitchOrientedContraptionEntity;
import rbasamoyai.createbigcannons.cannons.big_cannons.BigCannonBlock;
import rbasamoyai.createbigcannons.cannons.big_cannons.IBigCannonBlockEntity;
import rbasamoyai.createbigcannons.munitions.big_cannon.BigCannonMunitionBlock;
import rbasamoyai.createbigcannons.munitions.big_cannon.ProjectileBlock;
import rbasamoyai.createbigcannons.munitions.big_cannon.propellant.BigCartridgeBlock;

public class ChargeLoaderBlockEntity extends KineticBlockEntity implements MenuProvider {
    public static final int MAX_CHARGES = 64;
    public static final double RANGE = 10.0;
    /** At 256 RPM, 15 charges take 200 ticks (10 s). Time is proportional to charges and inversely to RPM. */
    public static final float REFERENCE_RPM = 256.0f;
    public static final float TICKS_PER_CHARGE = 40.0f / 3.0f;
    /** Stress units per RPM (a mechanical press is 8 as well): 2048 SU at 256 RPM. */
    public static final float STRESS_IMPACT = 8.0f;

    private int targetCharges = 1;
    /**
     * Rack and mount are stored as OFFSETS from this block, not as world coordinates. When a structure is moved,
     * rebuilt or reprinted (Sable sub-levels, the Aeronautics toolgun's blueprints, ...) its absolute coordinates
     * change but the arrangement stays the same, so the links survive.
     */
    @Nullable
    private BlockPos rackOffset;
    @Nullable
    private BlockPos mountOffset;
    private float progress;

    // runtime-only state
    private LoaderStatus status = LoaderStatus.NO_RACK;
    private int percent;
    private Analysis cached;
    private int cacheTicks;

    private final ContainerData containerData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> targetCharges;
                case 1 -> status.ordinal();
                case 2 -> percent;
                case 3 -> Math.round(Math.abs(getSpeed()));
                case 4 -> { // seconds per full load at the current speed, in tenths; 0 if not turning
                    float rpm = Math.abs(getSpeed());
                    yield rpm < 1.0f ? 0 : Math.round(targetCharges * TICKS_PER_CHARGE / (rpm / REFERENCE_RPM) / 2.0f);
                }
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return 5;
        }
    };

    public ChargeLoaderBlockEntity(BlockPos pos, BlockState state) {
        super(ChargeLoaderMod.CHARGE_LOADER_BE.get(), pos, state);
    }

    // ------------------------------------------------------------------ accessors

    public ContainerData getContainerData() {
        return containerData;
    }

    public int getTargetCharges() {
        return targetCharges;
    }

    public void setTargetCharges(int value) {
        this.targetCharges = Mth.clamp(value, 1, MAX_CHARGES);
        this.cached = null;
        this.progress = 0;
        setChanged();
    }

    @Nullable
    private BlockPos rackPos() {
        return rackOffset == null ? null : worldPosition.offset(rackOffset);
    }

    @Nullable
    private BlockPos mountPos() {
        return mountOffset == null ? null : worldPosition.offset(mountOffset);
    }

    public void setRackPos(@Nullable BlockPos pos) {
        this.rackOffset = pos == null ? null : pos.subtract(worldPosition);
        this.cached = null;
        this.progress = 0;
        setChanged();
    }

    public void setMountPos(@Nullable BlockPos pos) {
        this.mountOffset = pos == null ? null : pos.subtract(worldPosition);
        this.cached = null;
        this.progress = 0;
        setChanged();
    }

    public boolean isWithinRange(BlockPos other) {
        return Vec3.atCenterOf(worldPosition).distanceToSqr(Vec3.atCenterOf(other)) <= RANGE * RANGE;
    }

    /** This machine is a heavy consumer: 8 SU per RPM, applied whenever it is connected to a network. */
    @Override
    public float calculateStressApplied() {
        this.lastStressApplied = STRESS_IMPACT;
        return STRESS_IMPACT;
    }

    // ------------------------------------------------------------------ ticking

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) return;

        if (cached == null || --cacheTicks <= 0) {
            cached = analyse(level);
            cacheTicks = 4;
        }
        Analysis a = cached;
        LoaderStatus newStatus = a.status;
        int newPercent = 0;

        if (a.status == LoaderStatus.READY && a.plan != null) {
            float speed = Math.abs(getSpeed());
            float required = a.plan.charges() * TICKS_PER_CHARGE;
            if (speed < 1.0f) {
                newStatus = LoaderStatus.NO_POWER; // progress is kept while stalled
                newPercent = Mth.clamp((int) (100f * progress / required), 0, 100);
            } else {
                newStatus = LoaderStatus.LOADING;
                progress += speed / REFERENCE_RPM;
                if (progress >= required) {
                    progress = 0;
                    cached = null;
                    if (!perform(level)) newStatus = LoaderStatus.CANNON_NOT_EMPTY;
                } else {
                    newPercent = Mth.clamp((int) (100f * progress / required), 0, 100);
                }
            }
        } else {
            progress = 0;
        }
        this.status = newStatus;
        this.percent = newPercent;
    }

    // ------------------------------------------------------------------ analysis

    private record Plan(PitchOrientedContraptionEntity entity, MountedBigCannonContraption cannon, Direction dir,
                        BlockPos[] chain, RackInventory rack, int[] propellantSlots, int shellSlot) {
        int charges() {
            return propellantSlots.length;
        }
    }

    private record Analysis(LoaderStatus status, @Nullable Plan plan) {
        static Analysis of(LoaderStatus status) {
            return new Analysis(status, null);
        }
    }

    /** Adds rack slot indices (one entry per item) to out, starting at count; returns the new count. */
    private static int take(RackInventory inv, int wanted, int[] out, int count, boolean cartridges) {
        for (int s = 0; s < inv.getSlots() && count < wanted; s++) {
            ItemStack st = inv.getStackInSlot(s);
            if (st.isEmpty() || !RackInventory.isPropellant(st) || RackInventory.isCartridge(st) != cartridges) continue;
            for (int k = 0; k < st.getCount() && count < wanted; k++) {
                out[count] = s;
                count++;
            }
        }
        return count;
    }

    /** True for the burnt-out cartridge our loader put in: a phantom cartridge that is no longer filled. */
    private static boolean isSpentPhantom(BlockState state) {
        return state.getBlock() instanceof PhantomCartridgeBlock && !state.getValue(BigCartridgeBlock.FILLED);
    }

    /** Sends the barrel blocks that were just emptied to the clients. */
    private static void syncCleared(Set<BlockPos> cleared, PitchOrientedContraptionEntity entity,
                                    MountedBigCannonContraption cannon) {
        if (!cleared.isEmpty()) BigCannonBlock.writeAndSyncMultipleBlockData(cleared, entity, cannon);
    }

    private Analysis analyse(Level level) {
        BlockPos rackPos = rackPos();
        BlockPos mountPos = mountPos();

        // --- rack
        if (rackPos == null) return Analysis.of(LoaderStatus.NO_RACK);
        if (!level.isLoaded(rackPos)) return Analysis.of(LoaderStatus.RACK_MISSING);
        if (!isWithinRange(rackPos)) return Analysis.of(LoaderStatus.RACK_OUT_OF_RANGE);
        if (!(level.getBlockEntity(rackPos) instanceof ChargeRackBlockEntity rackBe))
            return Analysis.of(LoaderStatus.RACK_MISSING);
        RackInventory rack = rackBe.getInventory();

        // --- mount and cannon
        if (mountPos == null) return Analysis.of(LoaderStatus.NO_LINK);
        if (!level.isLoaded(mountPos)) return Analysis.of(LoaderStatus.MOUNT_MISSING);
        if (!isWithinRange(mountPos)) return Analysis.of(LoaderStatus.OUT_OF_RANGE);

        BlockEntity mountBe = level.getBlockEntity(mountPos);
        if (!(mountBe instanceof ControlPitchContraption)) return Analysis.of(LoaderStatus.MOUNT_MISSING);

        PitchOrientedContraptionEntity entity = CannonAccess.findContraption(level, mountBe);
        if (entity == null || !entity.isAlive()) return Analysis.of(LoaderStatus.NOT_ASSEMBLED);
        if (!(entity.getContraption() instanceof MountedBigCannonContraption cannon) || cannon.isDropMortar())
            return Analysis.of(LoaderStatus.NOT_BIG_CANNON);

        Direction dir = cannon.initialOrientation();
        BlockPos start = CannonAccess.startPos(cannon);
        if (start == null) return Analysis.of(LoaderStatus.NOT_BIG_CANNON);

        // Walk the barrel exactly the way Create Big Cannons does when it fires.
        BlockPos[] chain = new BlockPos[16];
        int chainLen = 0;
        BlockPos p = start;
        Set<BlockPos> spent = new HashSet<>();
        while (chainLen < 256 && cannon.presentBlockEntities.get(p) instanceof IBigCannonBlockEntity cbe) {
            BlockState inBarrel = cbe.cannonBehavior().block().state();
            // The empty cartridge left behind after a shot is ours and has no item form: make it vanish.
            if (isSpentPhantom(inBarrel)) {
                cbe.cannonBehavior().removeBlock();
                spent.add(p);
            } else if (!inBarrel.isAir()) {
                syncCleared(spent, entity, cannon);
                return Analysis.of(LoaderStatus.CANNON_NOT_EMPTY);
            }
            if (chainLen == chain.length) chain = Arrays.copyOf(chain, chainLen * 2);
            chain[chainLen] = p;
            chainLen++;
            p = p.relative(dir);
        }
        syncCleared(spent, entity, cannon);
        if (chainLen == 0) return Analysis.of(LoaderStatus.NOT_BIG_CANNON);

        int wanted = targetCharges;
        if (chainLen < 2) return Analysis.of(LoaderStatus.BARREL_TOO_SHORT); // one cartridge + one shell
        chain = Arrays.copyOf(chain, chainLen);

        // Only powder charges are used: one rack item per charge. (Real big cartridges in the rack are ignored.)
        int[] slots = new int[wanted];
        int got = take(rack, wanted, slots, 0, false);
        if (got < wanted) return Analysis.of(LoaderStatus.NO_PROPELLANT);

        int shellSlot = -1;
        for (int s = 0; s < rack.getSlots(); s++) {
            ItemStack st = rack.getStackInSlot(s);
            if (!st.isEmpty() && RackInventory.isShell(st)) {
                shellSlot = s;
                break;
            }
        }
        if (shellSlot < 0) return Analysis.of(LoaderStatus.NO_SHELL);
        Block shellBlock = Block.byItem(rack.getStackInSlot(shellSlot).getItem());
        if (shellBlock instanceof ProjectileBlock<?> pb && pb.getExpectedSize() != 1)
            return Analysis.of(LoaderStatus.BAD_SHELL);

        return new Analysis(LoaderStatus.READY, new Plan(entity, cannon, dir, chain, rack, slots, shellSlot));
    }

    // ------------------------------------------------------------------ loading

    /** Re-checks everything, then writes the charges and the shell into the cannon and takes them from the rack. */
    private boolean perform(Level level) {
        Analysis fresh = analyse(level);
        if (fresh.status() != LoaderStatus.READY || fresh.plan() == null) return false;
        Plan plan = fresh.plan();
        RackInventory rack = plan.rack();
        int n = plan.charges();

        // The barrel gets ONE big cartridge whose power equals the number of charges, then the shell.
        StructureBlockInfo[] infos = new StructureBlockInfo[2];
        try {
            BlockState cartridgeState = ChargeLoaderMod.PHANTOM_CARTRIDGE.get().defaultBlockState()
                    .setValue(DirectionalBlock.FACING, plan.dir())
                    .setValue(BigCartridgeBlock.FILLED, true);
            CompoundTag cartridgeTag = new CompoundTag();
            cartridgeTag.putInt("Power", n);
            infos[0] = new StructureBlockInfo(plan.chain()[0], cartridgeState, cartridgeTag);

            ItemStack shell = rack.getStackInSlot(plan.shellSlot()).copyWithCount(1);
            BigCannonMunitionBlock sm = (BigCannonMunitionBlock) Block.byItem(shell.getItem());
            infos[1] = sm.getHandloadingInfo(shell, plan.chain()[1], plan.dir(), level.registryAccess());
        } catch (RuntimeException e) {
            ChargeLoaderMod.LOGGER.warn("Could not build the cartridge or the shell for the cannon", e);
            return false;
        }

        // Validate everything first so we never half-load a cannon.
        for (int i = 0; i < 2; i++) {
            IBigCannonBlockEntity cbe = (IBigCannonBlockEntity) plan.cannon().presentBlockEntities.get(plan.chain()[i]);
            if (cbe == null || infos[i] == null || !cbe.cannonBehavior().canLoadBlock(infos[i])) return false;
        }

        Set<BlockPos> changed = new HashSet<>();
        for (int i = 0; i < 2; i++) {
            BlockPos pos = plan.chain()[i];
            IBigCannonBlockEntity cbe = (IBigCannonBlockEntity) plan.cannon().presentBlockEntities.get(pos);
            cbe.cannonBehavior().loadBlock(infos[i]);
            changed.add(pos);
        }
        for (int slot : plan.propellantSlots()) rack.extractItem(slot, 1, false);
        rack.extractItem(plan.shellSlot(), 1, false);

        BigCannonBlock.writeAndSyncMultipleBlockData(changed, plan.entity(), plan.cannon());

        var sound = infos[1].state().getSoundType();
        level.playSound(null, worldPosition, sound.getPlaceSound(), SoundSource.BLOCKS, 1.0f, 0.7f);
        setChanged();
        return true;
    }

    // ------------------------------------------------------------------ saving

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putInt("TargetCharges", targetCharges);
        tag.putFloat("Progress", progress);
        if (rackOffset != null)
            tag.putIntArray("RackOffset", new int[] { rackOffset.getX(), rackOffset.getY(), rackOffset.getZ() });
        if (mountOffset != null)
            tag.putIntArray("MountOffset", new int[] { mountOffset.getX(), mountOffset.getY(), mountOffset.getZ() });
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        targetCharges = tag.contains("TargetCharges") ? Mth.clamp(tag.getInt("TargetCharges"), 1, MAX_CHARGES) : 1;
        progress = tag.getFloat("Progress");
        rackOffset = readOffset(tag, "RackOffset", "RackPos");
        mountOffset = readOffset(tag, "MountOffset", "MountPos");
        cached = null;
    }

    /** Reads an offset; older saves stored absolute positions, which are converted using this block's position. */
    @Nullable
    private BlockPos readOffset(CompoundTag tag, String key, String legacyKey) {
        if (tag.contains(key)) {
            int[] a = tag.getIntArray(key);
            if (a.length == 3) return new BlockPos(a[0], a[1], a[2]);
        }
        if (tag.contains(legacyKey)) return BlockPos.of(tag.getLong(legacyKey)).subtract(worldPosition);
        return null;
    }

    // ------------------------------------------------------------------ menu

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.chargeloader.charge_loader");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new ChargeLoaderMenu(id, playerInventory, this);
    }
}
