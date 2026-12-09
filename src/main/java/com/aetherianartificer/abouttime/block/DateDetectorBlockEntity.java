package com.aetherianartificer.abouttime.block;

import com.aetherianartificer.abouttime.AboutTimeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class DateDetectorBlockEntity extends BlockEntity {
    public DateDetectorBlockEntity(BlockPos pos, BlockState state) {
        super(AboutTimeRegistry.DATE_DETECTOR_BE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state) {
        if (level.getGameTime() % 20L != 0L) return;
        int target = DateDetectorBlock.computeSignal(level.getServer(), state.getValue(DateDetectorBlock.MODE));
        if (target != state.getValue(DateDetectorBlock.POWER)) {
            level.setBlock(pos, state.setValue(DateDetectorBlock.POWER, target), 3);
        }
    }
}
