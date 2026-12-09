package com.aetherianartificer.abouttime.client.render.block;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.block.HourglassBlock;
import com.aetherianartificer.abouttime.block.HourglassBlockEntity;
import com.aetherianartificer.abouttime.block.HourglassStyle;
import com.aetherianartificer.abouttime.data.DataPackLang;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Renders the Hourglass's dynamic sand at 60fps:
 * - Tapered draining top sand funnel with subtle center dimple
 * - Vertically scrolling falling sand stream + animated discrete falling grains
 * - Smoothly rising 3-tier bottom sand mound (glowing sunset-amber on finish pulse)
 * - Subtle redstone pip bar on the base collar when in Counter mode
 */
public class HourglassBlockEntityRenderer implements BlockEntityRenderer<HourglassBlockEntity> {
    private static final float PX = 1.0f / 16.0f;
    private static final ResourceLocation DEFAULT_SAND_SPRITE =
            DataPackLang.rl(AboutTime.MOD_ID, "block/hourglass_sand");
    private static final ResourceLocation DONE_SAND_SPRITE =
            DataPackLang.rl(AboutTime.MOD_ID, "block/hourglass_sand_done");
    private static final ResourceLocation REDSTONE_SPRITE =
            DataPackLang.rl("minecraft", "block/redstone_block");

    private static volatile TextureAtlasSprite cachedDefaultSandSprite;
    private static volatile TextureAtlasSprite cachedDoneSandSprite;
    private static volatile TextureAtlasSprite cachedRedstoneSprite;

    public HourglassBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {}

    public static void clearSpriteCache() {
        cachedDefaultSandSprite = null;
        cachedDoneSandSprite = null;
        cachedRedstoneSprite = null;
    }

    private static TextureAtlasSprite defaultSandSprite(boolean powered) {
        if (powered) {
            TextureAtlasSprite s = cachedDoneSandSprite;
            if (s == null) {
                s = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(DONE_SAND_SPRITE);
                cachedDoneSandSprite = s;
            }
            return s;
        }
        TextureAtlasSprite s = cachedDefaultSandSprite;
        if (s == null) {
            s = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(DEFAULT_SAND_SPRITE);
            cachedDefaultSandSprite = s;
        }
        return s;
    }

    private static TextureAtlasSprite redstoneSprite() {
        TextureAtlasSprite s = cachedRedstoneSprite;
        if (s == null) {
            s = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(REDSTONE_SPRITE);
            cachedRedstoneSprite = s;
        }
        return s;
    }

    @Override
    public void render(HourglassBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        BlockState state = be.getBlockState();
        boolean running = state.hasProperty(HourglassBlock.RUNNING) && state.getValue(HourglassBlock.RUNNING);
        boolean powered = state.hasProperty(HourglassBlock.POWERED) && state.getValue(HourglassBlock.POWERED);

        float progress = be.smoothProgress(partialTick);
        Level level = be.getLevel();
        float time = level != null ? (level.getGameTime() + partialTick) : 0f;

        // Subtle vertical settle right after a flip
        float flipSettle = 0f;
        if (running && level != null) {
            float sinceFlip = (level.getGameTime() - be.lastFlipGameTime()) + partialTick;
            if (sinceFlip >= 0f && sinceFlip < HourglassBlockEntity.FLIP_ANIM_TICKS) {
                float t = 1f - (sinceFlip / HourglassBlockEntity.FLIP_ANIM_TICKS);
                flipSettle = t * t * 0.45f;
            }
        }

        renderSand(poseStack, buffers, be.style(), progress, running, powered, time, flipSettle, packedLight, packedOverlay);

        if (be.redstoneMode() == HourglassBlockEntity.RedstoneMode.COUNTER) {
            renderCounterIndicator(poseStack, buffers, be.flipCount(), packedLight, packedOverlay);
        }
    }

    /**
     * Renders a crisp mid-flow snapshot for the 3D inventory/hand item icon so every metal + sand
     * combination is immediately recognizable in the inventory and Creative tab.
     */
    public static void renderItemSand(PoseStack poseStack, MultiBufferSource buffers, HourglassStyle style,
                                      int packedLight, int packedOverlay) {
        renderSand(poseStack, buffers, style, 0.42f, true, false, 0f, 0f, packedLight, packedOverlay);
    }

    private static void renderSand(PoseStack poseStack, MultiBufferSource buffers, HourglassStyle style,
                                   float progress, boolean running, boolean powered, float time, float flipSettle,
                                   int packedLight, int packedOverlay) {
        TextureAtlasSprite sandSprite;
        int tint;
        if (style.isDefaultSand()) {
            sandSprite = defaultSandSprite(powered);
            tint = -1;
        } else {
            CalendarFrameTextures.ResolvedTexture tex = CalendarFrameTextures.resolve(style.sand());
            sandSprite = tex.sprite();
            tint = tex.tintRgb();
        }
        int light = powered ? LightTexture.FULL_BRIGHT : packedLight;

        float r = tint != -1 ? ((tint >>> 16) & 0xFF) / 255f : 1f;
        float g = tint != -1 ? ((tint >>> 8) & 0xFF) / 255f : 1f;
        float b = tint != -1 ? (tint & 0xFF) / 255f : 1f;

        // Warm amber pulse highlight when finished on non-default sands
        if (powered && !style.isDefaultSand()) {
            float pulse = 0.5f + 0.5f * Mth.sin(time * 0.45f);
            r = Mth.clamp(r * 1.15f + 0.22f * pulse, 0f, 1f);
            g = Mth.clamp(g * 1.08f + 0.14f * pulse, 0f, 1f);
            b = Mth.clamp(b * 0.90f, 0f, 1f);
        }

        VertexConsumer vc = buffers.getBuffer(RenderType.entitySolid(InventoryMenu.BLOCK_ATLAS));
        PoseStack.Pose pose = poseStack.last();

        float topFrac = running ? Mth.clamp(1.0f - progress, 0f, 1f) : 0f;
        float botFrac = running ? Mth.clamp(progress, 0f, 1f) : 1.0f;

        // 1. Draining top sand funnel (y = 7.56 .. 11.76)
        if (topFrac > 0.005f) {
            float totalH = topFrac * 4.15f;
            float baseY = 7.56f + flipSettle;
            float funnelH = Math.min(totalH, 0.95f);
            float funnelHalfW = Mth.lerp(Mth.clamp(topFrac * 3.0f, 0f, 1f), 0.55f, 1.55f);
            drawBox(vc, pose, sandSprite,
                    8f - funnelHalfW, baseY, 8f - funnelHalfW,
                    8f + funnelHalfW, baseY + funnelH, 8f + funnelHalfW,
                    r, g, b, 0f, light, packedOverlay);

            if (totalH > 0.72f) {
                float upperH = totalH - 0.65f;
                float upperHalfW = Mth.lerp(Mth.clamp((topFrac - 0.14f) * 2.2f, 0f, 1f), 1.45f, 2.02f);
                drawBox(vc, pose, sandSprite,
                        8f - upperHalfW, baseY + 0.65f, 8f - upperHalfW,
                        8f + upperHalfW, baseY + 0.65f + upperH, 8f + upperHalfW,
                        r, g, b, 0f, light, packedOverlay);

                // Subtle darkened funnel dimple on top center while draining
                if (running && upperHalfW > 1.3f) {
                    float dimpleY = baseY + 0.65f + upperH + 0.015f;
                    drawTopQuad(vc, pose, sandSprite,
                            7.25f, dimpleY, 7.25f, 8.75f, 8.75f,
                            r * 0.78f, g * 0.78f, b * 0.78f, light, packedOverlay);
                }
            }
        }

        // 2. Growing 3-tier bottom sand mound (y = 1.58 .. 5.65)
        float moundTopY = 1.62f;
        if (botFrac > 0.005f) {
            float yBase = 1.58f;
            float tier1H = Math.min(2.25f, botFrac * 2.55f);
            float tier1HalfW = Mth.lerp(Mth.clamp(botFrac * 1.45f, 0f, 1f), 0.85f, 2.02f);
            drawBox(vc, pose, sandSprite,
                    8f - tier1HalfW, yBase, 8f - tier1HalfW,
                    8f + tier1HalfW, yBase + tier1H, 8f + tier1HalfW,
                    r, g, b, 0f, light, packedOverlay);
            moundTopY = yBase + tier1H;

            if (botFrac > 0.08f) {
                float t2 = Mth.clamp((botFrac - 0.08f) / 0.92f, 0f, 1f);
                float tier2Top = yBase + 0.45f + t2 * 2.85f;
                float tier2HalfW = Mth.lerp(t2, 0.70f, 1.52f);
                if (tier2Top > moundTopY) {
                    drawBox(vc, pose, sandSprite,
                            8f - tier2HalfW, moundTopY - 0.15f, 8f - tier2HalfW,
                            8f + tier2HalfW, tier2Top, 8f + tier2HalfW,
                            r, g, b, 0f, light, packedOverlay);
                    moundTopY = tier2Top;
                }
            }

            if (botFrac > 0.03f) {
                float t3 = Mth.clamp((botFrac - 0.03f) / 0.97f, 0f, 1f);
                float tier3Top = yBase + 0.70f + t3 * 3.30f;
                float tier3HalfW = Mth.lerp(t3, 0.48f, 0.92f);
                if (tier3Top > moundTopY) {
                    drawBox(vc, pose, sandSprite,
                            8f - tier3HalfW, moundTopY - 0.12f, 8f - tier3HalfW,
                            8f + tier3HalfW, tier3Top, 8f + tier3HalfW,
                            r, g, b, 0f, light, packedOverlay);
                    moundTopY = tier3Top;
                }
            }
        }

        // 3. Animated scrolling falling sand stream + discrete falling grains while running
        if (running && topFrac > 0.005f) {
            float streamTop = 7.62f;
            float streamBot = Math.min(streamTop - 0.2f, moundTopY - 0.08f);
            if (streamTop > streamBot) {
                float scrollV = (time * 0.16f) % 1.0f;
                float streamHalfW = 0.27f;
                drawBox(vc, pose, sandSprite,
                        8f - streamHalfW, streamBot, 8f - streamHalfW,
                        8f + streamHalfW, streamTop, 8f + streamHalfW,
                        r, g, b, scrollV, light, packedOverlay);

                // 4 animated discrete falling grains for dynamic texture
                float fallSpan = streamTop - streamBot;
                if (fallSpan > 0.45f) {
                    for (int i = 0; i < 4; i++) {
                        float phase = ((time * 0.21f) + i * 0.25f) % 1.0f;
                        float gy = streamTop - phase * fallSpan;
                        float angle = i * 1.57f + time * 0.18f;
                        float spread = 0.24f + 0.26f * phase * phase;
                        float gx = 8f + Mth.cos(angle) * spread;
                        float gz = 8f + Mth.sin(angle) * spread;
                        float s = 0.20f;
                        drawBox(vc, pose, sandSprite,
                                gx - s, gy - s, gz - s,
                                gx + s, gy + s, gz + s,
                                r * 1.05f, g * 1.05f, b * 1.05f, 0f, light, packedOverlay);
                    }
                }
            }
        }
    }

    /**
     * Draws a crisp redstone pip strip around the Hourglass's base collar in Counter mode
     * so players can tell Counter mode at a glance and watch the 0..15 tally fill up.
     */
    private static void renderCounterIndicator(PoseStack poseStack, MultiBufferSource buffers,
                                               int flipCount, int packedLight, int packedOverlay) {
        TextureAtlasSprite sprite = redstoneSprite();
        VertexConsumer vc = buffers.getBuffer(RenderType.entitySolid(InventoryMenu.BLOCK_ATLAS));
        PoseStack.Pose pose = poseStack.last();

        float fillFrac = Math.max(0f, Math.min(1f, flipCount / 15.0f));
        int light = flipCount > 0 ? LightTexture.FULL_BRIGHT : packedLight;
        float r = flipCount > 0 ? 1.0f : 0.42f;
        float g = flipCount > 0 ? 0.25f : 0.12f;
        float b = flipCount > 0 ? 0.20f : 0.12f;

        float barW = 1.2f + fillFrac * 5.2f;
        float x0 = 8f - barW * 0.5f;
        float x1 = 8f + barW * 0.5f;
        float y0 = 0.45f, y1 = 1.05f;

        // North & South base collar strips (slightly proud of 4..12 base to prevent z-fighting)
        drawBox(vc, pose, sprite, x0, y0, 3.94f, x1, y1, 4.02f, r, g, b, 0f, light, packedOverlay);
        drawBox(vc, pose, sprite, x0, y0, 11.98f, x1, y1, 12.06f, r, g, b, 0f, light, packedOverlay);
        // East & West base collar strips
        drawBox(vc, pose, sprite, 3.94f, y0, x0, 4.02f, y1, x1, r, g, b, 0f, light, packedOverlay);
        drawBox(vc, pose, sprite, 11.98f, y0, x0, 12.06f, y1, x1, r, g, b, 0f, light, packedOverlay);
    }

    private static void drawBox(VertexConsumer vc, PoseStack.Pose pose, TextureAtlasSprite sprite,
                                float x0, float y0, float z0, float x1, float y1, float z1,
                                float r, float g, float b, float vScroll, int light, int overlay) {
        float minX = x0 * PX, minY = y0 * PX, minZ = z0 * PX;
        float maxX = x1 * PX, maxY = y1 * PX, maxZ = z1 * PX;

        float u0 = sprite.getU0(), u1 = sprite.getU1();
        float v0 = sprite.getV0(), v1 = sprite.getV1();
        float du = u1 - u0, dv = v1 - v0;

        float su0 = u0 + du * 0.12f, su1 = u0 + du * 0.88f;
        float svShift = vScroll * dv * 0.5f;
        float sv0 = v0 + svShift;
        float sv1 = Math.min(v1, sv0 + dv * 0.5f);

        float cr = Mth.clamp(r, 0f, 1f), cg = Mth.clamp(g, 0f, 1f), cb = Mth.clamp(b, 0f, 1f);
        float sr = cr * 0.88f, sg = cg * 0.88f, sb = cb * 0.88f;
        float wr = cr * 0.78f, wg = cg * 0.78f, wb = cb * 0.78f;

        // Top (+Y)
        emitVertex(vc, pose, minX, maxY, minZ, cr, cg, cb, 1f, su0, v0, overlay, light, 0, 1, 0);
        emitVertex(vc, pose, minX, maxY, maxZ, cr, cg, cb, 1f, su0, v1, overlay, light, 0, 1, 0);
        emitVertex(vc, pose, maxX, maxY, maxZ, cr, cg, cb, 1f, su1, v1, overlay, light, 0, 1, 0);
        emitVertex(vc, pose, maxX, maxY, minZ, cr, cg, cb, 1f, su1, v0, overlay, light, 0, 1, 0);

        // Bottom (-Y)
        emitVertex(vc, pose, minX, minY, maxZ, wr, wg, wb, 1f, su0, v1, overlay, light, 0, -1, 0);
        emitVertex(vc, pose, minX, minY, minZ, wr, wg, wb, 1f, su0, v0, overlay, light, 0, -1, 0);
        emitVertex(vc, pose, maxX, minY, minZ, wr, wg, wb, 1f, su1, v0, overlay, light, 0, -1, 0);
        emitVertex(vc, pose, maxX, minY, maxZ, wr, wg, wb, 1f, su1, v1, overlay, light, 0, -1, 0);

        // North (-Z)
        emitVertex(vc, pose, maxX, maxY, minZ, sr, sg, sb, 1f, su0, sv0, overlay, light, 0, 0, -1);
        emitVertex(vc, pose, maxX, minY, minZ, sr, sg, sb, 1f, su0, sv1, overlay, light, 0, 0, -1);
        emitVertex(vc, pose, minX, minY, minZ, sr, sg, sb, 1f, su1, sv1, overlay, light, 0, 0, -1);
        emitVertex(vc, pose, minX, maxY, minZ, sr, sg, sb, 1f, su1, sv0, overlay, light, 0, 0, -1);

        // South (+Z)
        emitVertex(vc, pose, minX, maxY, maxZ, sr, sg, sb, 1f, su0, sv0, overlay, light, 0, 0, 1);
        emitVertex(vc, pose, minX, minY, maxZ, sr, sg, sb, 1f, su0, sv1, overlay, light, 0, 0, 1);
        emitVertex(vc, pose, maxX, minY, maxZ, sr, sg, sb, 1f, su1, sv1, overlay, light, 0, 0, 1);
        emitVertex(vc, pose, maxX, maxY, maxZ, sr, sg, sb, 1f, su1, sv0, overlay, light, 0, 0, 1);

        // West (-X)
        emitVertex(vc, pose, minX, maxY, minZ, wr, wg, wb, 1f, su0, sv0, overlay, light, -1, 0, 0);
        emitVertex(vc, pose, minX, minY, minZ, wr, wg, wb, 1f, su0, sv1, overlay, light, -1, 0, 0);
        emitVertex(vc, pose, minX, minY, maxZ, wr, wg, wb, 1f, su1, sv1, overlay, light, -1, 0, 0);
        emitVertex(vc, pose, minX, maxY, maxZ, wr, wg, wb, 1f, su1, sv0, overlay, light, -1, 0, 0);

        // East (+X)
        emitVertex(vc, pose, maxX, maxY, maxZ, wr, wg, wb, 1f, su0, sv0, overlay, light, 1, 0, 0);
        emitVertex(vc, pose, maxX, minY, maxZ, wr, wg, wb, 1f, su0, sv1, overlay, light, 1, 0, 0);
        emitVertex(vc, pose, maxX, minY, minZ, wr, wg, wb, 1f, su1, sv1, overlay, light, 1, 0, 0);
        emitVertex(vc, pose, maxX, maxY, minZ, wr, wg, wb, 1f, su1, sv0, overlay, light, 1, 0, 0);
    }

    private static void drawTopQuad(VertexConsumer vc, PoseStack.Pose pose, TextureAtlasSprite sprite,
                                    float x0, float y, float z0, float x1, float z1,
                                    float r, float g, float b, int light, int overlay) {
        float minX = x0 * PX, yy = y * PX, minZ = z0 * PX;
        float maxX = x1 * PX, maxZ = z1 * PX;
        float u0 = sprite.getU0(), u1 = sprite.getU1();
        float v0 = sprite.getV0(), v1 = sprite.getV1();
        emitVertex(vc, pose, minX, yy, minZ, r, g, b, 1f, u0, v0, overlay, light, 0, 1, 0);
        emitVertex(vc, pose, minX, yy, maxZ, r, g, b, 1f, u0, v1, overlay, light, 0, 1, 0);
        emitVertex(vc, pose, maxX, yy, maxZ, r, g, b, 1f, u1, v1, overlay, light, 0, 1, 0);
        emitVertex(vc, pose, maxX, yy, minZ, r, g, b, 1f, u1, v0, overlay, light, 0, 1, 0);
    }

    private static void emitVertex(VertexConsumer vc, PoseStack.Pose pose,
                                   float x, float y, float z,
                                   float r, float g, float b, float a,
                                   float u, float v, int overlay, int light,
                                   float nx, float ny, float nz) {
        //? if >=1.21 {
        vc.addVertex(pose.pose(), x, y, z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(overlay)
                .setLight(light)
                .setNormal(pose, nx, ny, nz);
        //?} else {
        /*vc.vertex(pose.pose(), x, y, z)
                .color(r, g, b, a)
                .uv(u, v)
                .overlayCoords(overlay)
                .uv2(light)
                .normal(pose.normal(), nx, ny, nz)
                .endVertex();
        *///?}
    }
}
