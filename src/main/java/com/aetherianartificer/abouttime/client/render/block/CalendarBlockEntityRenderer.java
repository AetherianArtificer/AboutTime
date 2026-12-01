package com.aetherianartificer.abouttime.client.render.block;

import com.aetherianartificer.abouttime.block.CalendarBlock;
import com.aetherianartificer.abouttime.block.CalendarBlockEntity;
import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import org.joml.Matrix4f;

public class CalendarBlockEntityRenderer implements BlockEntityRenderer<CalendarBlockEntity> {

    private static final float BANNER_X1 = -5.5f, BANNER_X2 = 5.5f;
    private static final float BANNER_Y1 =  2.5f, BANNER_Y2 = 5.5f;
    private static final float TILE_X1 = -5.5f,  TILE_X2 = 5.5f;
    private static final float TILE_Y1 = -5.5f,  TILE_Y2 = 2.5f;

    private static final int MONTH_FG = 0xFFF8E8C6;
    private static final int DAY_FG   = 0xFF1A1208;

    private static final float TEXT_Z_OFFSET = 0.05f;
    private static final float MONTH_TEXT_SCALE = 3.0f / 9.0f;
    private static final float DAY_TEXT_SCALE   = 5.0f / 9.0f;
    private static final float TEXT_INSET = 0.5f;
    private static final float DAY_OPTICAL_NUDGE = 0.5f * DAY_TEXT_SCALE; // offsets unused font descender height
    private static final float FACE_SCALE = 1.0f / 16.0f;
    // Matches the 3D tile protrusion in calendar_wall.json (z=14.5) and calendar_floor.json (y=0.5).
    private static final float WALL_FACE_DEPTH  = -0.40625f;
    private static final float FLOOR_FACE_DEPTH = -0.46875f;

    private final Font font;

    public CalendarBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.font = ctx.getFont();
    }

    @Override
    public void render(CalendarBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int light, int overlay) {
        CalendarClientStore.Snapshot snap = CalendarClientStore.get();
        if (snap == null) return;

        BlockState state = be.getBlockState();
        AttachFace face = state.getValue(CalendarBlock.ATTACH_FACE);
        Direction facing = state.getValue(CalendarBlock.FACING);

        String monthName = snap.monthComponent().getString();
        String dayStr = Integer.toString(snap.dayOfMonth());

        poseStack.pushPose();
        poseStack.translate(0.5, 0.5, 0.5);
        orientToFace(poseStack, face, facing);
        poseStack.scale(FACE_SCALE, FACE_SCALE, FACE_SCALE);

        poseStack.pushPose();
        poseStack.translate(0, 0, TEXT_Z_OFFSET);
        poseStack.scale(1f, -1f, 1f);

        drawCenteredText(poseStack, buffers, monthName,
                (BANNER_Y1 + BANNER_Y2) * 0.5f, MONTH_TEXT_SCALE,
                (BANNER_X2 - BANNER_X1) - 2f * TEXT_INSET, MONTH_FG, light);
        drawCenteredText(poseStack, buffers, dayStr,
                (TILE_Y1 + TILE_Y2) * 0.5f + DAY_OPTICAL_NUDGE, DAY_TEXT_SCALE,
                (TILE_X2 - TILE_X1) - 2f * TEXT_INSET, DAY_FG, light);

        poseStack.popPose();
        poseStack.popPose();
    }

    private void drawCenteredText(PoseStack poseStack, MultiBufferSource buffers,
                                  String text, float worldY, float baseScale, float maxWidth,
                                  int color, int light) {
        int textWidth = font.width(text);
        float scale = baseScale;
        if (textWidth > 0 && textWidth * scale > maxWidth) {
            scale = maxWidth / textWidth;
        }
        poseStack.pushPose();
        poseStack.translate(0, -worldY, 0);
        poseStack.scale(scale, scale, 1f);
        Matrix4f matrix = poseStack.last().pose();
        font.drawInBatch(text, -textWidth * 0.5f, -font.lineHeight * 0.5f,
                color, false, matrix, buffers, Font.DisplayMode.NORMAL, 0, light);
        poseStack.popPose();
    }

    private static void orientToFace(PoseStack poseStack, AttachFace face, Direction facing) {
        // Negated yaw matches blockstate clockwise y-rotation so east/west text stays on the front face.
        poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        if (face == AttachFace.WALL) {
            poseStack.translate(0.0, 0.0, WALL_FACE_DEPTH);
        } else if (face == AttachFace.CEILING) {
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0f));
            poseStack.translate(0.0, 0.0, FLOOR_FACE_DEPTH);
        } else {
            poseStack.mulPose(Axis.XP.rotationDegrees(-90.0f));
            poseStack.translate(0.0, 0.0, FLOOR_FACE_DEPTH);
        }
    }
}
