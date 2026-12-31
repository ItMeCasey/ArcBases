package com.itmecasey.arcbases.block;

import com.itmecasey.arcbases.ArcBasesConfig;
import com.itmecasey.arcbases.ArcGlowColor;
import com.itmecasey.arcbases.DoorMode;
import com.itmecasey.arcbases.DoorStateLogic;
import com.itmecasey.arcbases.ModContent;
import com.itmecasey.arcbases.compat.ArcEffectsCompat;
import com.itmecasey.barelycore.api.storage.BarelyCoreBattery;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;

/** Shared block entity for Arc Bulkhead Doors and Arc Blast Shutters (MC 1.x). */
public class ArcDoorBlockEntity extends BlockEntity {
    private static final String TAG_ENERGY = "Energy";
    private static final String TAG_OWNER = "Owner";
    private static final String TAG_MODE = "Mode";
    private static final String TAG_COLOR = "GlowColor";
    private static final String TAG_MANUAL_OPEN = "ManualOpen";
    private static final String TAG_OPEN = "Open";
    private static final String TAG_STATUS = "Status";

    private UUID owner;
    private DoorMode mode = DoorMode.PROXIMITY;
    private ArcGlowColor glowColor = ArcGlowColor.CYAN;
    private boolean manualOpen;
    private boolean open;
    private float openProgress;
    private float prevOpenProgress;
    private DoorStateLogic.StatusColor statusColor = DoorStateLogic.StatusColor.RED;
    private AABB cachedProximityBox;
    private double cachedProximityRadius = -1.0;
    private boolean lastNearby;
    private BarelyCoreBattery battery = new BarelyCoreBattery(10000, 500, 0, this::setChanged);

    public ArcDoorBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.DOOR_ENTITY, pos, state);
    }

    public BarelyCoreBattery battery() {
        int cap = ArcBasesConfig.doorEnergyCapacity();
        if (battery.capacity() != cap) {
            int kept = Math.min(battery.amount(), cap);
            battery = new BarelyCoreBattery(cap, 500, 0, this::setChanged);
            battery.set(kept);
        }
        return battery;
    }

    public boolean isPowered() {
        return battery().amount() >= Math.max(1, ArcBasesConfig.doorEnergyPerMove());
    }

    public boolean isOpen() {
        return open;
    }

    public float openProgress(float partialTick) {
        return prevOpenProgress + (openProgress - prevOpenProgress) * partialTick;
    }

    public DoorMode mode() {
        return mode;
    }

    public ArcGlowColor glowColor() {
        return glowColor;
    }

    public DoorStateLogic.StatusColor statusColor() {
        return statusColor;
    }

    public UUID owner() {
        return owner;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        sync();
    }

    public boolean isOwnerOrCreative(Player player) {
        return player.isCreative() || owner == null || owner.equals(player.getUUID());
    }

    public void toggleManual(Level level, BlockPos pos) {
        manualOpen = !manualOpen;
        sync();
    }

    public DoorMode cycleMode() {
        mode = mode.next();
        if (level instanceof ServerLevel sl) {
            ArcEffectsCompat.emitDoorPulse(sl, worldPosition);
        }
        sync();
        return mode;
    }

    public void setGlowColor(ArcGlowColor color) {
        this.glowColor = color;
        sync();
    }

    public static void tick(Level level, BlockPos pos, BlockState state, ArcDoorBlockEntity be) {
        if (state.getValue(ArcElectricDoorBlock.HALF) != DoubleBlockHalf.LOWER) {
            return;
        }
        be.prevOpenProgress = be.openProgress;
        if (level.isClientSide) {
            be.openProgress = DoorStateLogic.stepProgress(be.openProgress, be.open, 0.14F);
            return;
        }
        boolean powered = be.isPowered();
        boolean redstone = level.hasNeighborSignal(pos) || level.hasNeighborSignal(pos.above());
        boolean nearby = false;
        if (powered && be.mode == DoorMode.PROXIMITY) {
            if (((level.getGameTime() + pos.hashCode()) % 5) == 0 || be.cachedProximityBox == null) {
                double r = ArcBasesConfig.doorProximityRadius();
                if (be.cachedProximityBox == null || be.cachedProximityRadius != r) {
                    be.cachedProximityRadius = r;
                    be.cachedProximityBox = new AABB(pos).inflate(r, r * 0.65, r);
                }
                be.lastNearby = !level.getEntitiesOfClass(Player.class, be.cachedProximityBox, be::isOwnerOrCreative).isEmpty();
            }
            nearby = be.lastNearby;
        }
        DoorStateLogic.Decision decision = DoorStateLogic.evaluate(powered, be.mode, redstone, be.manualOpen, nearby);
        boolean changed = (decision.shouldOpen() != be.open) || (decision.statusColor() != be.statusColor);
        be.statusColor = decision.statusColor();
        if (decision.shouldOpen() != be.open) {
            be.consumeMoveEnergy();
            be.updateOpenState(level, pos, decision.shouldOpen());
        }
        be.openProgress = DoorStateLogic.stepProgress(be.openProgress, be.open, 0.14F);
        if (changed) {
            be.sync();
        }
    }

    private void consumeMoveEnergy() {
        int cost = ArcBasesConfig.doorEnergyPerMove();
        if (cost > 0 && battery().amount() > 0) {
            battery().set(Math.max(0, battery().amount() - cost));
        }
    }

    private void updateOpenState(Level level, BlockPos pos, boolean shouldOpen) {
        this.open = shouldOpen;
        BlockState lower = level.getBlockState(pos);
        if (lower.getBlock() instanceof ArcElectricDoorBlock) {
            level.setBlock(pos, lower.setValue(ArcElectricDoorBlock.OPEN, shouldOpen), Block.UPDATE_ALL);
            BlockPos upperPos = pos.above();
            BlockState upper = level.getBlockState(upperPos);
            if (upper.getBlock() instanceof ArcElectricDoorBlock) {
                level.setBlock(upperPos, upper.setValue(ArcElectricDoorBlock.OPEN, shouldOpen), Block.UPDATE_ALL);
            }
        }
        level.playSound(null, pos, shouldOpen ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE,
                SoundSource.BLOCKS, 0.8F, shouldOpen ? 1.1F : 0.85F);
        if (level instanceof ServerLevel sl) {
            ArcEffectsCompat.emitDoorPulse(sl, pos);
        }
        com.itmecasey.arcbases.script.ArcBasesScriptApi.fireDoorToggle(level, pos, shouldOpen);
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void loadCommon(CompoundTag in) {
        String ownerStr = in.getString(TAG_OWNER);
        if (!ownerStr.isEmpty()) {
            try {
                owner = UUID.fromString(ownerStr);
            } catch (IllegalArgumentException ignored) {
                owner = null;
            }
        } else {
            owner = null;
        }
        mode = DoorMode.fromId(in.contains(TAG_MODE) ? in.getString(TAG_MODE) : DoorMode.PROXIMITY.id());
        ArcGlowColor prevColor = glowColor;
        glowColor = ArcGlowColor.fromDyeName(in.contains(TAG_COLOR) ? in.getString(TAG_COLOR) : ArcGlowColor.CYAN.id());
        if (glowColor != prevColor && level != null && level.isClientSide) {
            BlockState cur = getBlockState();
            level.sendBlockUpdated(worldPosition, cur, cur, Block.UPDATE_ALL_IMMEDIATE);
            BlockPos above = worldPosition.above();
            BlockState up = level.getBlockState(above);
            if (up.getBlock() instanceof ArcElectricDoorBlock) {
                level.sendBlockUpdated(above, up, up, Block.UPDATE_ALL_IMMEDIATE);
            }
        }
        manualOpen = in.getBoolean(TAG_MANUAL_OPEN);
        open = in.getBoolean(TAG_OPEN);
        String statusStr = in.contains(TAG_STATUS) ? in.getString(TAG_STATUS) : DoorStateLogic.StatusColor.RED.name();
        try {
            statusColor = DoorStateLogic.StatusColor.valueOf(statusStr);
        } catch (IllegalArgumentException ignored) {
            statusColor = DoorStateLogic.StatusColor.RED;
        }
        openProgress = open ? 1.0F : 0.0F;
        prevOpenProgress = openProgress;
    }

    @Override
    protected void saveAdditional(CompoundTag out, HolderLookup.Provider registries) {
        super.saveAdditional(out, registries);
        out.putInt(TAG_ENERGY, battery().amount());
        if (owner != null) {
            out.putString(TAG_OWNER, owner.toString());
        }
        out.putString(TAG_MODE, mode.id());
        out.putString(TAG_COLOR, glowColor.id());
        out.putBoolean(TAG_MANUAL_OPEN, manualOpen);
        out.putBoolean(TAG_OPEN, open);
        out.putString(TAG_STATUS, statusColor.name());
    }

    @Override
    protected void loadAdditional(CompoundTag in, HolderLookup.Provider registries) {
        super.loadAdditional(in, registries);
        battery = new BarelyCoreBattery(ArcBasesConfig.doorEnergyCapacity(), 500, 0, this::setChanged);
        battery.set(Math.min(battery.capacity(), in.getInt(TAG_ENERGY)));
        loadCommon(in);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
