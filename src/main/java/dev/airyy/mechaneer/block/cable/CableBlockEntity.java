package dev.airyy.mechaneer.block.cable;

import dev.airyy.mechaneer.Registration;
import dev.airyy.mechaneer.capability.AdaptedEnergyStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.profiling.ActiveProfiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.Lazy;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.spongepowered.asm.util.perf.Profiler;

import javax.annotation.Nonnull;
import java.util.*;
import java.util.function.Consumer;

public class CableBlockEntity extends BlockEntity {

    public static final String ENERGY_TAG = "Energy";

    public static final int MAX_TRANSFER = 100;
    public static final int CAPACITY = 1000;

    private Set<BlockPos> outputs = null;

    private final EnergyStorage energy = createEnergyStorage();
    private final Lazy<IEnergyStorage> energyHandler = Lazy.of(() -> new AdaptedEnergyStorage(energy) {
        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            return 0;
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            setChanged();
            return super.receiveEnergy(maxReceive, simulate);
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    });

    public CableBlockEntity(BlockPos pos, BlockState state) {
        super(Registration.CABLE_BLOCK_ENTITY.get(), pos, state);
    }

    private void checkOutputs() {
        level.getProfiler().push("CableBlockEntity_checkOutputs");
        if (outputs != null) return;
        if (level == null) {
            outputs = Set.of();
            return;
        }

        Set<BlockPos> out = new HashSet<>();
        traverse(worldPosition, cable -> {
            for (Direction direction : Direction.values()) {
                BlockPos p = cable.getBlockPos().relative(direction);
                BlockEntity te = level.getBlockEntity(p);
                if (te == null || te instanceof CableBlockEntity) continue;
                IEnergyStorage handler = level.getCapability(Capabilities.EnergyStorage.BLOCK, p, null);
                if (handler != null && handler.canReceive()) {
                    out.add(p);
                }
            }
        });

        outputs = java.util.Collections.unmodifiableSet(out);

        level.getProfiler().pop();
    }

    public void markDirty() {
        if (level == null) return;
        traverse(worldPosition, cable -> cable.outputs = null);
    }

    // Iterative BFS traversal to avoid recursion and repeated consumer on same position
    private void traverse(BlockPos start, Consumer<CableBlockEntity> consumer) {
        if (level == null) return;

        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.addLast(start);
        visited.add(start);

        while (!queue.isEmpty()) {
            BlockPos pos = queue.removeFirst();
            BlockEntity be = level.getBlockEntity(pos);
            if (!(be instanceof CableBlockEntity cable)) continue;

            consumer.accept(cable);

            for (Direction direction : Direction.values()) {
                BlockPos np = pos.relative(direction);
                if (visited.add(np)) { // add returns true if not already present
                    BlockEntity neighbor = level.getBlockEntity(np);
                    if (neighbor instanceof CableBlockEntity) {
                        queue.addLast(np);
                    }
                }
            }
        }
    }

    public void tickServer() {
        if (level == null) return;

        int stored = energy.getEnergyStored();
        if (stored <= 0) return;

        checkOutputs();
        if (outputs == null || outputs.isEmpty()) return;

        // Collect live handlers and prune invalid cached positions
        List<IEnergyStorage> handlers = new ArrayList<>();
        Set<BlockPos> invalid = new HashSet<>();
        for (BlockPos p : outputs) {
            IEnergyStorage handler = level.getCapability(Capabilities.EnergyStorage.BLOCK, p, null);
            if (handler == null || !handler.canReceive()) {
                invalid.add(p);
            } else {
                handlers.add(handler);
            }
        }

        if (!invalid.isEmpty()) {
            Set<BlockPos> newOutputs = new HashSet<>(outputs);
            newOutputs.removeAll(invalid);
            outputs = newOutputs.isEmpty() ? null : java.util.Collections.unmodifiableSet(newOutputs);
        }

        if (handlers.isEmpty()) return;

        int remaining = energy.getEnergyStored();

        // Distribute fairly: each pass compute a per-handler allotment (<= MAX_TRANSFER),
        // simulate with that allotment, send actual energy, prune handlers that can't accept more.
        while (remaining > 0 && !handlers.isEmpty()) {
            int per = Math.min(MAX_TRANSFER, Math.max(1, remaining / handlers.size()));

            Map<IEnergyStorage, Integer> willAccept = new LinkedHashMap<>();
            Iterator<IEnergyStorage> it = handlers.iterator();
            while (it.hasNext()) {
                IEnergyStorage h = it.next();
                int accept = h.receiveEnergy(per, true);
                if (accept <= 0) {
                    it.remove();
                } else {
                    willAccept.put(h, Math.min(accept, per));
                }
            }

            if (willAccept.isEmpty()) break;

            int sentThisRound = 0;
            for (Map.Entry<IEnergyStorage, Integer> entry : willAccept.entrySet()) {
                if (remaining <= 0) break;
                IEnergyStorage h = entry.getKey();
                int want = Math.min(entry.getValue(), remaining);
                int actuallyReceived = h.receiveEnergy(want, false);
                if (actuallyReceived > 0) {
                    energy.extractEnergy(actuallyReceived, false);
                    remaining -= actuallyReceived;
                    sentThisRound += actuallyReceived;
                }
            }

            if (sentThisRound == 0) break;

            // Remove handlers that can no longer accept any energy
            Iterator<IEnergyStorage> pruneIt = handlers.iterator();
            while (pruneIt.hasNext()) {
                IEnergyStorage h = pruneIt.next();
                if (h.receiveEnergy(1, true) <= 0) pruneIt.remove();
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put(ENERGY_TAG, energy.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains(ENERGY_TAG)) {
            energy.deserializeNBT(tag.get(ENERGY_TAG));
        }
    }

    @Nonnull
    private EnergyStorage createEnergyStorage() {
        return new EnergyStorage(CAPACITY, MAX_TRANSFER, MAX_TRANSFER);
    }

    public IEnergyStorage getEnergyHandler() {
        return energyHandler.get();
    }
}
