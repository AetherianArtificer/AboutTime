package com.aetherianartificer.abouttime.client.render.block;

import com.aetherianartificer.abouttime.block.CalendarFrames;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
//? if neoforge {
import net.neoforged.neoforge.client.model.data.ModelData;
//?} else if forge {
/*import net.minecraftforge.client.model.data.ModelData;
*///?}

public final class CalendarFrameTextures {
    public record ResolvedTexture(TextureAtlasSprite sprite, int tintRgb) {}

    private static final Map<ResourceLocation, ResolvedTexture> CACHE = new ConcurrentHashMap<>();

    private CalendarFrameTextures() {}

    public static void clearCache() {
        CACHE.clear();
        CalendarBlockEntityRenderer.clearSpriteCache();
        HourglassBlockEntityRenderer.clearSpriteCache();
    }

    public static ResolvedTexture resolve(@Nullable ResourceLocation frameBlockId) {
        ResourceLocation key = frameBlockId != null ? frameBlockId : CalendarFrames.DEFAULT_FRAME;
        return CACHE.computeIfAbsent(key, CalendarFrameTextures::lookup);
    }

    private static ResolvedTexture lookup(ResourceLocation frameBlockId) {
        Minecraft mc = Minecraft.getInstance();
        Block block = CalendarFrames.resolveBlock(frameBlockId);
        BlockState state = block.defaultBlockState();
        BakedModel model = mc.getBlockRenderer().getBlockModel(state);

        RandomSource rand = RandomSource.create(42L);
        BakedQuad sample = firstQuad(model, state, Direction.NORTH, rand);
        if (sample == null) sample = firstQuad(model, state, Direction.UP, rand);
        if (sample == null) sample = firstQuad(model, state, null, rand);

        if (sample != null) {
            int tint = -1;
            if (sample.isTinted()) {
                tint = mc.getBlockColors().getColor(state, null, null, sample.getTintIndex());
            }
            return new ResolvedTexture(sample.getSprite(), tint);
        }
        return new ResolvedTexture(model.getParticleIcon(ModelData.EMPTY), -1);
    }

    @Nullable
    private static BakedQuad firstQuad(BakedModel model, BlockState state, @Nullable Direction side, RandomSource rand) {
        List<BakedQuad> quads = model.getQuads(state, side, rand, ModelData.EMPTY, null);
        return quads.isEmpty() ? null : quads.get(0);
    }
}
