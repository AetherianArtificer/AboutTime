package com.aetherianartificer.abouttime.client.render.block;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.block.CalendarBlockEntity;
import com.aetherianartificer.abouttime.block.CalendarDisplayLayout;
import com.aetherianartificer.abouttime.block.CalendarFrames;
import com.aetherianartificer.abouttime.block.CalendarPaper;
import com.aetherianartificer.abouttime.block.CalendarStyle;
import com.aetherianartificer.abouttime.data.DataPackLang;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
//? if neoforge {
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
//?} else if forge {
/*import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;
*///?}

public class CalendarDynamicBakedModel extends BakedModelWrapper<BakedModel> {
    private static final int VERTEX_STRIDE = 8;
    private static final ResourceLocation BANNER_TINT_SPRITE =
            DataPackLang.rl(AboutTime.MOD_ID, "block/calendar_banner_tint");

    private final boolean inventoryModel;
    private final Map<QuadKey, List<BakedQuad>> quadCache = new ConcurrentHashMap<>();
    private final Map<VisualKey, BakedModel> itemViewCache = new ConcurrentHashMap<>();

    private record VisualKey(ResourceLocation frame, CalendarPaper paper, DyeColor bannerColor, boolean minimal) {
        static VisualKey of(CalendarStyle style) {
            return new VisualKey(style.frame(), style.paper(), style.bannerColor(),
                    style.layout() == CalendarDisplayLayout.MINIMAL);
        }

        boolean isDefaultVisual() {
            return CalendarFrames.isDefault(frame)
                    && paper == CalendarPaper.PARCHMENT
                    && bannerColor == DyeColor.RED
                    && !minimal;
        }
    }

    private record QuadKey(VisualKey visual, @Nullable Direction side) {}

    public CalendarDynamicBakedModel(BakedModel originalModel, boolean inventoryModel) {
        super(originalModel);
        this.inventoryModel = inventoryModel;
    }

    @Override
    public boolean isCustomRenderer() {
        return inventoryModel || super.isCustomRenderer();
    }

    @Override
    public BakedModel applyTransform(ItemDisplayContext cameraTransformType, PoseStack poseStack, boolean applyLeftHandTransform) {
        super.applyTransform(cameraTransformType, poseStack, applyLeftHandTransform);
        return this;
    }

    public BakedModel forStyle(@Nullable CalendarStyle style) {
        if (style == null) return originalModel;
        VisualKey vk = VisualKey.of(style);
        if (vk.isDefaultVisual()) return originalModel;
        return itemViewCache.computeIfAbsent(vk, key -> new ItemStyleView(originalModel, this, key));
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand,
                                    ModelData extraData, @Nullable RenderType renderType) {
        CalendarStyle style = extraData != null ? extraData.get(CalendarBlockEntity.STYLE_PROPERTY) : null;
        if (style == null) {
            return super.getQuads(state, side, rand, extraData, renderType);
        }
        VisualKey vk = VisualKey.of(style);
        if (vk.isDefaultVisual()) {
            return super.getQuads(state, side, rand, extraData, renderType);
        }
        return getRemappedQuads(state, side, rand, vk, renderType);
    }

    @Override
    public TextureAtlasSprite getParticleIcon(ModelData data) {
        CalendarStyle style = data != null ? data.get(CalendarBlockEntity.STYLE_PROPERTY) : null;
        if (style == null || CalendarFrames.isDefault(style.frame())) {
            return super.getParticleIcon(data);
        }
        return CalendarFrameTextures.resolve(style.frame()).sprite();
    }

    List<BakedQuad> getRemappedQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand,
                                     VisualKey vk, @Nullable RenderType renderType) {
        return quadCache.computeIfAbsent(new QuadKey(vk, side), key -> {
            List<BakedQuad> base = originalModel.getQuads(state, side, rand, ModelData.EMPTY, renderType);
            if (base.isEmpty()) return List.of();

            CalendarFrameTextures.ResolvedTexture frameTex = CalendarFrames.isDefault(vk.frame)
                    ? null : CalendarFrameTextures.resolve(vk.frame);
            TextureAtlasSprite paperSprite = (vk.paper != CalendarPaper.PARCHMENT || vk.minimal)
                    ? blockAtlasSprite(vk.paper.blockSprite()) : null;
            TextureAtlasSprite bannerTintSprite = (!vk.minimal && vk.bannerColor != DyeColor.RED)
                    ? blockAtlasSprite(BANNER_TINT_SPRITE) : null;
            int bannerRgb = (!vk.minimal && vk.bannerColor != DyeColor.RED)
                    ? CalendarStyle.bannerRgb(vk.bannerColor) : -1;

            List<BakedQuad> out = new ArrayList<>(base.size());
            for (BakedQuad quad : base) {
                String path = quad.getSprite().contents().name().getPath();
                if (frameTex != null && path.endsWith("dark_oak_planks")) {
                    out.add(remapQuad(quad, frameTex.sprite(), frameTex.tintRgb()));
                } else if (path.endsWith("calendar_page") && vk.paper != CalendarPaper.PARCHMENT && paperSprite != null) {
                    out.add(remapQuad(quad, paperSprite, -1));
                } else if (path.endsWith("calendar_banner")) {
                    if (vk.minimal && paperSprite != null) {
                        out.add(remapQuad(quad, paperSprite, -1));
                    } else if (bannerTintSprite != null) {
                        out.add(remapQuad(quad, bannerTintSprite, bannerRgb));
                    } else {
                        out.add(quad);
                    }
                } else {
                    out.add(quad);
                }
            }
            return List.copyOf(out);
        });
    }

    private static TextureAtlasSprite blockAtlasSprite(ResourceLocation spriteId) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(spriteId);
    }

    private static BakedQuad remapQuad(BakedQuad quad, TextureAtlasSprite target, int tintRgb) {
        TextureAtlasSprite src = quad.getSprite();
        float srcU0 = src.getU0();
        float srcV0 = src.getV0();
        float srcURange = src.getU1() - srcU0;
        float srcVRange = src.getV1() - srcV0;
        float dstU0 = target.getU0();
        float dstV0 = target.getV0();
        float dstURange = target.getU1() - dstU0;
        float dstVRange = target.getV1() - dstV0;

        int[] verts = Arrays.copyOf(quad.getVertices(), quad.getVertices().length);
        for (int v = 0; v < 4; v++) {
            int off = v * VERTEX_STRIDE;
            float u = Float.intBitsToFloat(verts[off + 4]);
            float vv = Float.intBitsToFloat(verts[off + 5]);
            float nu = srcURange != 0f ? (u - srcU0) / srcURange : 0f;
            float nv = srcVRange != 0f ? (vv - srcV0) / srcVRange : 0f;
            verts[off + 4] = Float.floatToRawIntBits(dstU0 + nu * dstURange);
            verts[off + 5] = Float.floatToRawIntBits(dstV0 + nv * dstVRange);
            if (tintRgb != -1) {
                verts[off + 3] = multiplyAbgr(verts[off + 3], tintRgb);
            }
        }
        return new BakedQuad(verts, quad.getTintIndex(), quad.getDirection(), target, quad.isShade());
    }

    private static int multiplyAbgr(int abgr, int rgb) {
        int a = (abgr >>> 24) & 0xFF;
        int b = ((abgr >>> 16) & 0xFF) * (rgb & 0xFF) / 255;
        int g = ((abgr >>> 8) & 0xFF) * ((rgb >>> 8) & 0xFF) / 255;
        int r = (abgr & 0xFF) * ((rgb >>> 16) & 0xFF) / 255;
        return (a << 24) | (b << 16) | (g << 8) | r;
    }

    private static final class ItemStyleView extends BakedModelWrapper<BakedModel> {
        private final CalendarDynamicBakedModel parent;
        private final VisualKey visual;

        ItemStyleView(BakedModel original, CalendarDynamicBakedModel parent, VisualKey visual) {
            super(original);
            this.parent = parent;
            this.visual = visual;
        }

        @Override
        public boolean isCustomRenderer() {
            return false;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand) {
            return parent.getRemappedQuads(state, side, rand, visual, null);
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand,
                                        ModelData extraData, @Nullable RenderType renderType) {
            return parent.getRemappedQuads(state, side, rand, visual, renderType);
        }
    }
}
