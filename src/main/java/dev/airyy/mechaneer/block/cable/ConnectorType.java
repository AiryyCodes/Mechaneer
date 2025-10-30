package dev.airyy.mechaneer.block.cable;

import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

public enum ConnectorType implements StringRepresentable {
    NONE,
    CABLE,
    BLOCK;

    @Override
    @NotNull
    public String getSerializedName() {
        return name().toLowerCase();
    }
}
