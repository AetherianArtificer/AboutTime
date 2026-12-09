package com.aetherianartificer.abouttime.client.render.block;

import com.aetherianartificer.abouttime.block.HourglassBlockEntity;
import com.aetherianartificer.abouttime.block.HourglassStyle;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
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

/**
 * Dynamically remaps the Hourglass frame (#frame) to any crafted metal block texture
 * (Gold keeps the handcrafted studio brass-gold sprite; Iron, Copper, Netherite, and modded metals
 * adopt their real metal block textures).
 */
public class HourglassDynamicBakedModel extends BakedModelWrapper<BakedModel> {
    private static final int VERTEX_STRIDE = 8;

    private final boolean inventoryModel;
    private final Map<QuadKey, List<BakedQuad>> quadCache = new ConcurrentHashMap<>();
    private final Map<ResourceLocation, BakedModel> itemViewCache = new ConcurrentHashMap<>();

    private record QuadKey(ResourceLocation metal, @Nullable Direction side) {}

    public HourglassDynamicBakedModel(BakedModel originalModel, boolean inventoryModel) {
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

    public BakedModel forStyle(@Nullable HourglassStyle style) {
        if (style == null || style.isDefaultMetal()) return originalModel;
        return itemViewCache.computeIfAbsent(style.metal(), metal -> new ItemStyleView(originalModel, this, metal));
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand,
                                    ModelData extraData, @Nullable RenderType renderType) {
        HourglassStyle style = extraData != null ? extraData.get(HourglassBlockEntity.STYLE_PROPERTY) : null;
        if (style == null || style.isDefaultMetal()) {
            return super.getQuads(state, side, rand, extraData, renderType);
        }
        return getRemappedQuads(state, side, rand, style.metal(), renderType);
    }

    @Override
    public TextureAtlasSprite getParticleIcon(ModelData data) {
        HourglassStyle style = data != null ? data.get(HourglassBlockEntity.STYLE_PROPERTY) : null;
        if (style == null || style.isDefaultMetal()) {
            return super.getParticleIcon(data);
        }
        return CalendarFrameTextures.resolve(style.metal()).sprite();
    }

    List<BakedQuad> getRemappedQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand,
                                     ResourceLocation metal, @Nullable RenderType renderType) {
        return quadCache.computeIfAbsent(new QuadKey(metal, side), key -> {
            List<BakedQuad> base = originalModel.getQuads(state, side, rand, ModelData.EMPTY, renderType);
            if (base.isEmpty()) return List.of();
            CalendarFrameTextures.ResolvedTexture frameTex = CalendarFrameTextures.resolve(metal);
            List<BakedQuad> out = new ArrayList<>(base.size());
            for (BakedQuad quad : base) {
                String path = quad.getSprite().contents().name().getPath();
                if (path.endsWith("hourglass_frame")) {
                    out.add(remapQuad(quad, frameTex.sprite(), frameTex.tintRgb()));
                } else {
                    out.add(quad);
                }
            }
            return List.copyOf(out);
        });
    }

    private static BakedQuad remapQuad(BakedQuad quad, TextureAtlasSprite target, int tintRgb) {
        TextureAtlasSprite src = quad.getSprite();
        float srcU0 = src.getU0(), srcV0 = src.getV0();
        float srcURange = src.getU1() - srcU0, srcVRange = src.getV1() - srcV0;
        float dstU0 = target.getU0(), dstV0 = target.getV0();
        float dstURange = target.getU1() - dstU0, dstVRange = target.getV1() - dstV0;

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
        private final HourglassDynamicBakedModel parent;
        private final ResourceLocation metal;

        ItemStyleView(BakedModel original, HourglassDynamicBakedModel parent, ResourceLocation metal) {
            super(original);
            this.parent = parent;
            this.metal = metal;
        }

        @Override
        public boolean isCustomRenderer() {
            return false;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand) {
            return parent.getRemappedQuads(state, side, rand, metal, null);
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand,
                                        ModelData extraData, @Nullable RenderType renderType) {
            return parent.getRemappedQuads(state, side, rand, metal, renderType);
        }
    }
}
