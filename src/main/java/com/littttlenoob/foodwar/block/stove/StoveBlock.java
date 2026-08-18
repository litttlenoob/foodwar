package com.littttlenoob.foodwar.block.stove;

import com.littttlenoob.foodwar.blockentity.StoveBlockEntity;
import com.littttlenoob.foodwar.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import static com.littttlenoob.foodwar.util.ItemDropper.dropItemDouble;


public class StoveBlock extends BaseEntityBlock {

    // --- data ---
    public static final EnumProperty<Direction> FACING;
    public static final BooleanProperty LIT;
    static {
        FACING = HorizontalDirectionalBlock.FACING;
        LIT = BlockStateProperties.LIT;
    }
    public static final MapCodec<StoveBlock> CODEC = simpleCodec(StoveBlock::new);

    // --- Facing ---
    public StoveBlock(BlockBehaviour.Properties properties) {
        super(properties);
        // 默认方块状态
        this.registerDefaultState(
                this.stateDefinition.any()
                        .setValue(FACING, Direction.NORTH)
                        .setValue(LIT, false)
        );
    }
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }
    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
        return new StoveBlockEntity(worldPosition, blockState);
    }


    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(10) == 0) {
            level.playLocalSound(
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS,
                    0.5F +random.nextFloat(), random.nextFloat() * 0.7F + 0.6F, false
            );
        }
        if (random.nextInt(5) == 0) {
            for (int i = 0; i < random.nextInt(1) + 1; i++) {
                level.addParticle(
                        ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        pos.getX() + 0.5 + random.nextDouble() / 3.0 * (random.nextBoolean() ? 1 : -1),
                        pos.getY() + random.nextDouble() + random.nextDouble(),
                        pos.getZ() + 0.5 + random.nextDouble() / 3.0 * (random.nextBoolean() ? 1 : -1),
                        0.0, 0.07, 0.0
                );
            }
        }
    }

    // 放入物品
    @Override
    protected InteractionResult useItemOn(
            ItemStack heldStack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hitResult
    ) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        // StoveBlockEntity判断
        if (blockEntity instanceof StoveBlockEntity stove) {
            // 服务端判断
            if (level instanceof ServerLevel serverLevel) {
                if (hand==InteractionHand.MAIN_HAND) {
                    // 主手空手且炉灶非空判断
                    if (player.getMainHandItem().isEmpty() && !stove.getItem().isEmpty()) {
                        boolean success = stove.takeItem(player);
                        if (success) {
                            return InteractionResult.SUCCESS;
                        }
                    }
                    // 手持物品且炉灶空判断
                    if (!heldStack.isEmpty() && stove.getItem().isEmpty()) {
                        boolean success = stove.placeFood(serverLevel, heldStack);
                        if (success) {
                            return InteractionResult.SUCCESS;
                        }
                    }
                }
            }
        }

        return InteractionResult.PASS;
    }

    @Override
    public BlockState playerWillDestroy(
            Level level,
            BlockPos pos,
            BlockState state,
            Player player
    ) {
        if (level instanceof ServerLevel serverLevel) {
            BlockEntity blockEntity =level.getBlockEntity(pos);
            if (blockEntity instanceof StoveBlockEntity stove) {
                ItemStack dropItem = stove.getItem();
                Vec3 doublePos = pos.getCenter();
                if (!dropItem.isEmpty()) {
                    dropItemDouble(serverLevel, doublePos.add(0, 0.5, 0), dropItem);
                }
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlockEntities.STOVE.get(), StoveBlockEntity::serverTick);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }
}