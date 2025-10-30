package dev.airyy.mechaneer.block.battery;

import dev.airyy.mechaneer.Registration;
import dev.airyy.mechaneer.capability.AdaptedEnergyStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.Lazy;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.NotNull;

public class BatteryBlockEntity extends BlockEntity {

    public static final String ENERGY_TAG = "Energy";

    public static final int MAX_TRANSFER = 1_000;
    public static final int CAPACITY = 1_000_000;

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

    public BatteryBlockEntity(BlockPos pos, BlockState blockState) {
        super(Registration.BATTERY_BLOCK_ENTITY.get(), pos, blockState);
    }

    @NotNull
    private EnergyStorage createEnergyStorage() {
        return new EnergyStorage(CAPACITY, MAX_TRANSFER, MAX_TRANSFER);
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Energy", energy.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains(ENERGY_TAG)) {
            energy.deserializeNBT(tag.get(ENERGY_TAG));
        }
    }

    public int getEnergyStored() {
        return energy.getEnergyStored();
    }

    public IEnergyStorage getEnergyHandler() {
        return energyHandler.get();
    }
}
