package com.aetherianartificer.abouttime.client.render.block;

import com.aetherianartificer.abouttime.block.CalendarBlock;
import com.aetherianartificer.abouttime.block.CalendarBlockEntity;
import com.aetherianartificer.abouttime.block.CalendarDisplayLayout;
import com.aetherianartificer.abouttime.block.CalendarStyle;
import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import com.aetherianartificer.abouttime.data.DataPackLang;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import org.joml.Matrix4f;

public class CalendarBlockEntityRenderer implements BlockEntityRenderer<CalendarBlockEntity> {

    private static final float BANNER_X1 = -5.5f, BANNER_X2 = 5.5f;
    private static final float BANNER_Y1 =  2.5f, BANNER_Y2 = 5.5f;
    private static final float TILE_X1 = -5.5f,  TILE_X2 = 5.5f;
    private static final float TILE_Y1 = -5.5f,  TILE_Y2 = 2.5f;

    private static final int MONTH_FG_LIGHT = 0xFFF8E8C6;
    private static final int MONTH_FG_DARK  = 0xFF1F160E;
    private static final int GOLD_INK_FG    = 0xFFF6D365;
    private static final int GLOW_OUTLINE_DARK  = 0xFF1B1209;
    private static final int GLOW_OUTLINE_LIGHT = 0xFF0E131A;

    private static final float TEXT_Z_OFFSET = 0.05f;
    private static final float DUST_Z_OFFSET = 0.08f;
    private static final ResourceLocation WHITE_SPRITE = DataPackLang.rl("minecraft", "block/white_concrete");
    private static final float MONTH_TEXT_SCALE = 3.0f / 9.0f;
    private static final float DAY_TEXT_SCALE   = 4.6f / 9.0f;
    private static final float WEEKDAY_DAY_SCALE = 3.8f / 9.0f;
    private static final float WEEKDAY_SUB_SCALE = 1.65f / 9.0f;
    private static final float MINIMAL_MONTH_SCALE = 2.6f / 9.0f;
    private static final float MINIMAL_DAY_SCALE = 5.2f / 9.0f;
    private static final float TEXT_INSET = 0.5f;
    private static final float GLYPH_CAP_HEIGHT = 7.0f;
    private static final float FACE_SCALE = 1.0f / 16.0f;
    private static final float WALL_FACE_DEPTH  = -0.40625f;
    private static final float FLOOR_FACE_DEPTH = -0.46875f;

    private final Font font;
    private CalendarClientStore.Snapshot cachedSnap;
    private String cachedMonthName = "";
    private String cachedDayStr = "";
    private String cachedWeekdayStr = "";
    private static volatile TextureAtlasSprite cachedWhiteSprite;

    public CalendarBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.font = ctx.getFont();
    }

    public static void clearSpriteCache() {
        cachedWhiteSprite = null;
    }

    private static TextureAtlasSprite whiteSprite() {
        TextureAtlasSprite s = cachedWhiteSprite;
        if (s == null) {
            s = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(WHITE_SPRITE);
            cachedWhiteSprite = s;
        }
        return s;
    }

    @Override
    public void render(CalendarBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int light, int overlay) {
        CalendarClientStore.Snapshot snap = CalendarClientStore.get();
        if (snap == null) return;

        BlockState state = be.getBlockState();
        AttachFace face = state.getValue(CalendarBlock.ATTACH_FACE);
        Direction facing = state.getValue(CalendarBlock.FACING);
        CalendarStyle style = be.style();

        if (cachedSnap != snap) {
            cachedMonthName = snap.monthComponent().getString();
            cachedDayStr = Integer.toString(snap.dayOfMonth());
            cachedWeekdayStr = (snap.hasWeekdays() && snap.dayOfWeek() >= 0 && snap.dayOfWeek() < snap.weekdays().size())
                    ? snap.weekdays().get(snap.dayOfWeek()).longComponent().getString()
                    : "";
            cachedSnap = snap;
        }
        String monthName = cachedMonthName;
        String dayStr = cachedDayStr;
        String weekdayStr = cachedWeekdayStr;

        int renderLight = style.glowing() ? LightTexture.FULL_BRIGHT : light;
        int dayColor = style.goldInk() ? GOLD_INK_FG : style.paper().defaultOutsideTextColor();
        int monthColor;
        if (style.goldInk()) {
            monthColor = GOLD_INK_FG;
        } else if (style.layout() == CalendarDisplayLayout.MINIMAL) {
            monthColor = style.paper().defaultOutsideTextColor();
        } else {
            int bannerRgb = CalendarStyle.bannerRgb(style.bannerColor());
            monthColor = CalendarStyle.isLightColor(bannerRgb) ? MONTH_FG_DARK : MONTH_FG_LIGHT;
        }
        int outlineColor = style.paper().isDarkSurface() ? GLOW_OUTLINE_LIGHT : GLOW_OUTLINE_DARK;

        poseStack.pushPose();
        poseStack.translate(0.5, 0.5, 0.5);
        orientToFace(poseStack, face, facing);
        poseStack.scale(FACE_SCALE, FACE_SCALE, FACE_SCALE);

        poseStack.pushPose();
        poseStack.translate(0, 0, TEXT_Z_OFFSET);
        poseStack.scale(1f, -1f, 1f);

        float maxBannerW = (BANNER_X2 - BANNER_X1) - 2f * TEXT_INSET;
        float maxTileW = (TILE_X2 - TILE_X1) - 2f * TEXT_INSET;

        switch (style.layout()) {
            case WITH_WEEKDAY -> {
                drawCenteredText(poseStack, buffers, monthName,
                        (BANNER_Y1 + BANNER_Y2) * 0.5f, MONTH_TEXT_SCALE, maxBannerW,
                        monthColor, style.glowing(), outlineColor, renderLight);
                drawCenteredText(poseStack, buffers, dayStr,
                        weekdayStr.isEmpty() ? (TILE_Y1 + TILE_Y2) * 0.5f : -0.35f,
                        weekdayStr.isEmpty() ? DAY_TEXT_SCALE : WEEKDAY_DAY_SCALE, maxTileW,
                        dayColor, style.glowing(), outlineColor, renderLight);
                if (!weekdayStr.isEmpty()) {
                    drawCenteredText(poseStack, buffers, weekdayStr,
                            -3.45f, WEEKDAY_SUB_SCALE, maxTileW,
                            dayColor, style.glowing(), outlineColor, renderLight);
                }
            }
            case MINIMAL -> {
                drawCenteredText(poseStack, buffers, monthName,
                        3.1f, MINIMAL_MONTH_SCALE, maxTileW,
                        monthColor, style.glowing(), outlineColor, renderLight);
                drawCenteredText(poseStack, buffers, dayStr,
                        -1.4f, MINIMAL_DAY_SCALE, maxTileW,
                        dayColor, style.glowing(), outlineColor, renderLight);
            }
            default -> {
                drawCenteredText(poseStack, buffers, monthName,
                        (BANNER_Y1 + BANNER_Y2) * 0.5f, MONTH_TEXT_SCALE, maxBannerW,
                        monthColor, style.glowing(), outlineColor, renderLight);
                drawCenteredText(poseStack, buffers, dayStr,
                        (TILE_Y1 + TILE_Y2) * 0.5f, DAY_TEXT_SCALE, maxTileW,
                        dayColor, style.glowing(), outlineColor, renderLight);
            }
        }

        poseStack.popPose();

        float dust = be.dust();
        if (dust > 0.02f) {
            renderDustVeil(poseStack, buffers, dust, be.getBlockPos().asLong(), light, overlay);
        }

        if (CalendarClientStore.isFestiveHoliday()) {
            renderFestiveTrim(poseStack, buffers, light, overlay);
        }

        poseStack.popPose();
    }

    /**
     * Classic Dec 24-26 holiday Easter egg on placed wall/floor calendars:
     * a crisp snow drift with icicle bumps along the top rim, a centered festive ribbon bow,
     * and bright holly-and-berry sprigs in the upper corners.
     */
    private static void renderFestiveTrim(PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
        TextureAtlasSprite sprite = whiteSprite();
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));
        PoseStack.Pose pose = poseStack.last();
        float u0 = sprite.getU0(), u1 = sprite.getU1(), v0 = sprite.getV0(), v1 = sprite.getV1();
        float z = DUST_Z_OFFSET + 0.02f;

        // Fluffy snow drift seated cleanly on the top wooden frame (5.5..7.5) without clipping the month banner
        drawFaceQuad(vc, pose, -7.2f, 6.25f, 7.2f, 7.45f, z,
                0.96f, 0.98f, 1.00f, 0.96f, u0, v0, u1, v1, light, overlay);
        drawFaceQuad(vc, pose, -6.2f, 5.65f, -3.4f, 6.25f, z,
                0.94f, 0.97f, 1.00f, 0.92f, u0, v0, u1, v1, light, overlay);
        drawFaceQuad(vc, pose, -1.7f, 5.80f, 1.7f, 6.25f, z,
                0.94f, 0.97f, 1.00f, 0.92f, u0, v0, u1, v1, light, overlay);
        drawFaceQuad(vc, pose, 3.4f, 5.65f, 6.2f, 6.25f, z,
                0.94f, 0.97f, 1.00f, 0.92f, u0, v0, u1, v1, light, overlay);

        float zLeaf = z + 0.01f;
        float zBerry = z + 0.02f;
        // Centered crimson & gold bow perched on the top frame rim
        drawFaceQuad(vc, pose, -2.0f, 5.95f, -0.45f, 7.25f, zLeaf,
                0.82f, 0.14f, 0.18f, 0.98f, u0, v0, u1, v1, light, overlay);
        drawFaceQuad(vc, pose, 0.45f, 5.95f, 2.0f, 7.25f, zLeaf,
                0.82f, 0.14f, 0.18f, 0.98f, u0, v0, u1, v1, light, overlay);
        drawFaceQuad(vc, pose, -0.55f, 6.05f, 0.55f, 7.15f, zBerry,
                0.96f, 0.78f, 0.28f, 0.98f, u0, v0, u1, v1, light, overlay);

        // Bold holly & crimson-berry sprigs tucked cleanly into both upper frame corners
        drawFaceQuad(vc, pose, -7.2f, 5.40f, -4.7f, 7.20f, zLeaf,
                0.15f, 0.48f, 0.22f, 0.98f, u0, v0, u1, v1, light, overlay);
        drawFaceQuad(vc, pose, -6.6f, 5.85f, -5.3f, 6.95f, zBerry,
                0.88f, 0.16f, 0.18f, 1.00f, u0, v0, u1, v1, light, overlay);

        drawFaceQuad(vc, pose, 4.7f, 5.40f, 7.2f, 7.20f, zLeaf,
                0.15f, 0.48f, 0.22f, 0.98f, u0, v0, u1, v1, light, overlay);
        drawFaceQuad(vc, pose, 5.3f, 5.85f, 6.6f, 6.95f, zBerry,
                0.88f, 0.16f, 0.18f, 1.00f, u0, v0, u1, v1, light, overlay);
    }

    private static void renderDustVeil(PoseStack poseStack, MultiBufferSource buffers,
                                       float dust, long seed, int light, int overlay) {
        TextureAtlasSprite sprite = whiteSprite();
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));
        PoseStack.Pose pose = poseStack.last();
        float u0 = sprite.getU0(), u1 = sprite.getU1(), v0 = sprite.getV0(), v1 = sprite.getV1();

        // Warm pale household dust tint
        float r = 0.80f, g = 0.77f, b = 0.71f;

        // 1. Subtle translucent film over the recessed paper & banner face (keeps the frame crisp and date legible)
        float filmAlpha = Math.min(0.30f, dust * 0.28f);
        drawFaceQuad(vc, pose, -5.5f, -5.5f, 5.5f, 5.5f, DUST_Z_OFFSET,
                r, g, b, filmAlpha, u0, v0, u1, v1, light, overlay);

        // 2. Settled dust band along the upper recess lip and bottom corners
        float lipAlpha = Math.min(0.55f, dust * 0.52f);
        drawFaceQuad(vc, pose, -5.5f, 4.4f, 5.5f, 5.5f, DUST_Z_OFFSET + 0.01f,
                r * 0.96f, g * 0.95f, b * 0.93f, lipAlpha, u0, v0, u1, v1, light, overlay);
        drawFaceQuad(vc, pose, -5.5f, -5.5f, -3.8f, -4.1f, DUST_Z_OFFSET + 0.01f,
                r, g, b, lipAlpha * 0.60f, u0, v0, u1, v1, light, overlay);
        drawFaceQuad(vc, pose, 3.8f, -5.5f, 5.5f, -4.1f, DUST_Z_OFFSET + 0.01f,
                r, g, b, lipAlpha * 0.60f, u0, v0, u1, v1, light, overlay);

        // 3. Deterministic pixel dust specks scattered across the recessed face
        int specks = Math.max(4, Math.min(18, Math.round(dust * 18f)));
        long h = seed ^ 0x9E3779B97F4A7C15L;
        for (int i = 0; i < specks; i++) {
            h = h * 6364136223846793005L + 1442695040888963407L;
            float sx = -5.1f + ((int) ((h >>> 16) & 0xFF) / 255f) * 9.4f;
            float sy = -5.1f + ((int) ((h >>> 24) & 0xFF) / 255f) * 9.4f;
            float sz = ((h & 1L) == 0L) ? 0.60f : 0.85f;
            float sa = Math.min(0.66f, (0.26f + dust * 0.40f));
            drawFaceQuad(vc, pose, sx, sy, sx + sz, sy + sz, DUST_Z_OFFSET + 0.015f,
                    r, g, b, sa, u0, v0, u1, v1, light, overlay);
        }
    }

    private static void drawFaceQuad(VertexConsumer vc, PoseStack.Pose pose,
                                     float x0, float y0, float x1, float y1, float z,
                                     float r, float g, float b, float a,
                                     float u0, float v0, float u1, float v1,
                                     int light, int overlay) {
        emitDustVertex(vc, pose, x0, y1, z, r, g, b, a, u0, v0, overlay, light);
        emitDustVertex(vc, pose, x0, y0, z, r, g, b, a, u0, v1, overlay, light);
        emitDustVertex(vc, pose, x1, y0, z, r, g, b, a, u1, v1, overlay, light);
        emitDustVertex(vc, pose, x1, y1, z, r, g, b, a, u1, v0, overlay, light);
    }

    private static void emitDustVertex(VertexConsumer vc, PoseStack.Pose pose,
                                       float x, float y, float z,
                                       float r, float g, float b, float a,
                                       float u, float v, int overlay, int light) {
        //? if >=1.21 {
        vc.addVertex(pose.pose(), x, y, z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(overlay)
                .setLight(light)
                .setNormal(pose, 0f, 0f, 1f);
        //?} else {
        /*vc.vertex(pose.pose(), x, y, z)
                .color(r, g, b, a)
                .uv(u, v)
                .overlayCoords(overlay)
                .uv2(light)
                .normal(pose.normal(), 0f, 0f, 1f)
                .endVertex();
        *///?}
    }

    private void drawCenteredText(PoseStack poseStack, MultiBufferSource buffers,
                                  String text, float worldY, float baseScale, float maxWidth,
                                  int color, boolean glowing, int outlineColor, int light) {
        int textWidth = font.width(text);
        float inkedWidth = Math.max(0, textWidth - 1);
        float scale = baseScale;
        if (inkedWidth > 0 && inkedWidth * scale > maxWidth) {
            scale = maxWidth / inkedWidth;
        }
        poseStack.pushPose();
        poseStack.translate(0, -worldY, 0);
        poseStack.scale(scale, scale, 1f);
        // Center on actual inked glyph pixels (excluding the 1px trailing advance and 2px descender line)
        float x = -inkedWidth * 0.5f;
        float y = -GLYPH_CAP_HEIGHT * 0.5f;
        if (glowing) {
            poseStack.pushPose();
            poseStack.translate(0, 0, -0.01f);
            Matrix4f om = poseStack.last().pose();
            font.drawInBatch(text, x - 0.65f, y, outlineColor, false, om, buffers, Font.DisplayMode.NORMAL, 0, light);
            font.drawInBatch(text, x + 0.65f, y, outlineColor, false, om, buffers, Font.DisplayMode.NORMAL, 0, light);
            font.drawInBatch(text, x, y - 0.65f, outlineColor, false, om, buffers, Font.DisplayMode.NORMAL, 0, light);
            font.drawInBatch(text, x, y + 0.65f, outlineColor, false, om, buffers, Font.DisplayMode.NORMAL, 0, light);
            poseStack.popPose();
        }
        Matrix4f matrix = poseStack.last().pose();
        font.drawInBatch(text, x, y, color, false, matrix, buffers, Font.DisplayMode.NORMAL, 0, light);
        poseStack.popPose();
    }

    private static void orientToFace(PoseStack poseStack, AttachFace face, Direction facing) {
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
