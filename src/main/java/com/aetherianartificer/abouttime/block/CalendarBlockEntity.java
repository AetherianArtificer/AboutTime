package com.aetherianartificer.abouttime.block;

import com.aetherianartificer.abouttime.AboutTimeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class CalendarBlockEntity extends BlockEntity {
    public CalendarBlockEntity(BlockPos pos, BlockState state) {
        super(AboutTimeRegistry.CALENDAR_BE.get(), pos, state);
    }
}
