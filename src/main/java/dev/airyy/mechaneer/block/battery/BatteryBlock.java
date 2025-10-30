package dev.airyy.mechaneer.block.battery;

import dev.airyy.mechaneer.block.generator.GeneratorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.OutgoingChatMessage;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class BatteryBlock extends Block implements EntityBlock {
    public BatteryBlock() {
        super(Properties.of()
                .strength(3.5f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.METAL)
        );
    }

    @Override
    public @NotNull InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide())
            return InteractionResult.PASS;

        BatteryBlockEntity battery = (BatteryBlockEntity) level.getBlockEntity(pos);
        if (battery == null)
            return InteractionResult.PASS;

        PlayerChatMessage chatMessage = PlayerChatMessage.unsigned(player.getUUID(), "Energy: " + battery.getEnergyStored());
        player.createCommandSourceStack().sendChatMessage(OutgoingChatMessage.create(chatMessage), false, ChatType.bind(ChatType.CHAT, player));

        return InteractionResult.SUCCESS;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BatteryBlockEntity(pos, state);
    }
}
