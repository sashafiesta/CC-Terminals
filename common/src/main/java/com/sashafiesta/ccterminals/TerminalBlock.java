package com.sashafiesta.ccterminals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import com.mojang.serialization.MapCodec;
import dan200.computercraft.shared.computer.terminal.TerminalState;
import dan200.computercraft.shared.platform.PlatformHelper;
import org.jspecify.annotations.Nullable;

import java.util.function.Supplier;

public class TerminalBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final EnumProperty<TerminalDisplayState> STATE =
        EnumProperty.create("state", TerminalDisplayState.class);

    private static final MapCodec<TerminalBlock> CODEC = simpleCodec(p ->
        new TerminalBlock(p, () -> null, false)
    );

    private final Supplier<BlockEntityType<TerminalBlockEntity>> blockEntityType;
    private final boolean colour;

    public TerminalBlock(Properties properties, Supplier<BlockEntityType<TerminalBlockEntity>> blockEntityType, boolean colour) {
        super(properties);
        this.blockEntityType = blockEntityType;
        this.colour = colour;
        registerDefaultState(stateDefinition.any()
            .setValue(FACING, Direction.NORTH)
            .setValue(STATE, TerminalDisplayState.ON));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, STATE);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TerminalBlockEntity(blockEntityType.get(), pos, state, colour);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return (l, p, s, be) -> ((TerminalBlockEntity) be).serverTick();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof TerminalBlockEntity be) {
            var terminalState = TerminalState.create(be.getTerminal());
            var data = new TerminalContainerData(be.isColour(), terminalState);
            PlatformHelper.get().openMenu(player, be.getDisplayName(), be, data);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
