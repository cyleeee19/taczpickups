package com.cylee.taczpickups.client;

import com.cylee.taczpickups.TaczPickups;
import com.cylee.taczpickups.config.AmmoBoxDefinition;
import com.cylee.taczpickups.config.AmmoBoxRegistry;
import com.cylee.taczpickups.item.AmmoBoxItem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class AmmoBoxBakedModel extends BakedModelWrapper<BakedModel> {
    private static final int VERTEX_STRIDE = DefaultVertexFormat.BLOCK.getIntegerSize();
    private static volatile AmmoBoxBakedModel activeInstance;

    private final BakedModel closedBase;
    private final BakedModel openBase;
    private final Map<CacheKey, BakedModel> variantCache = new ConcurrentHashMap<>();
    private final ItemOverrides overrides;

    private record CacheKey(String boxId, boolean recharging) {}

    public AmmoBoxBakedModel(BakedModel closedBase, BakedModel openBase) {
        super(closedBase);
        this.closedBase = closedBase;
        this.openBase = openBase;
        this.overrides = new ItemOverrides() {
            @Nullable
            @Override
            public BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level,
                                      @Nullable LivingEntity entity, int seed) {
                String boxId = AmmoBoxItem.getBoxId(stack);
                boolean recharging = AmmoBoxItem.isRecharging(stack);
                return resolveVariant(boxId, recharging);
            }
        };
        activeInstance = this;
    }

    public static void clearCache() {
        AmmoBoxBakedModel instance = activeInstance;
        if (instance != null) {
            instance.variantCache.clear();
        }
    }

    @Override
    public ItemOverrides getOverrides() {
        return overrides;
    }

    @Override
    public BakedModel applyTransform(ItemDisplayContext cameraTransformType, PoseStack poseStack, boolean applyLeftHandTransform) {
        originalModel.applyTransform(cameraTransformType, poseStack, applyLeftHandTransform);
        return this;
    }

    @Override
    public List<BakedModel> getRenderPasses(ItemStack itemStack, boolean fabulous) {
        return List.of(this);
    }

    private BakedModel resolveVariant(String boxId, boolean recharging) {
        return variantCache.computeIfAbsent(new CacheKey(boxId, recharging), key -> {
            BakedModel base = key.recharging() ? openBase : closedBase;
            AmmoBoxDefinition def = AmmoBoxRegistry.getOrFallback(key.boxId());
            ResourceLocation targetTex = def.ringTexture();
            if (targetTex.equals(AmmoBoxDefinition.DEFAULT_RING_TEXTURE)) {
                return base;
            }
            TextureAtlasSprite sprite = Minecraft.getInstance()
                    .getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                    .apply(targetTex);
            if (sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation())) {
                TaczPickups.LOGGER.warn(
                        "Missing ring_texture '{}' for ammo box '{}', falling back to default ring texture",
                        targetTex,
                        key.boxId()
                );
                return base;
            }
            return new RetexturedRingBakedModel(base, sprite);
        });
    }

    private static final class RetexturedRingBakedModel extends BakedModelWrapper<BakedModel> {
        private final TextureAtlasSprite targetSprite;
        private final Map<Direction, List<BakedQuad>> sidedQuads = new EnumMap<>(Direction.class);
        private final List<BakedQuad> generalQuads;

        private RetexturedRingBakedModel(BakedModel base, TextureAtlasSprite targetSprite) {
            super(base);
            this.targetSprite = targetSprite;
            RandomSource rand = RandomSource.create(42L);
            for (Direction dir : Direction.values()) {
                sidedQuads.put(dir, remapRingQuads(base.getQuads(null, dir, rand, ModelData.EMPTY, null), targetSprite));
            }
            this.generalQuads = remapRingQuads(base.getQuads(null, null, rand, ModelData.EMPTY, null), targetSprite);
        }

        @Override
        public BakedModel applyTransform(ItemDisplayContext cameraTransformType, PoseStack poseStack, boolean applyLeftHandTransform) {
            originalModel.applyTransform(cameraTransformType, poseStack, applyLeftHandTransform);
            return this;
        }

        @Override
        public List<BakedModel> getRenderPasses(ItemStack itemStack, boolean fabulous) {
            return List.of(this);
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand) {
            return side == null ? generalQuads : sidedQuads.get(side);
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand,
                                        ModelData extraData, @Nullable RenderType renderType) {
            return side == null ? generalQuads : sidedQuads.get(side);
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return targetSprite;
        }

        @Override
        public TextureAtlasSprite getParticleIcon(ModelData data) {
            return targetSprite;
        }

        private static List<BakedQuad> remapRingQuads(List<BakedQuad> quads, TextureAtlasSprite targetSprite) {
            if (quads.isEmpty()) {
                return quads;
            }
            List<BakedQuad> remapped = new ArrayList<>(quads.size());
            for (BakedQuad quad : quads) {
                if (quad.getTintIndex() != 1) {
                    remapped.add(quad);
                    continue;
                }
                remapped.add(remapQuadSprite(quad, targetSprite));
            }
            return List.copyOf(remapped);
        }

        private static BakedQuad remapQuadSprite(BakedQuad quad, TextureAtlasSprite targetSprite) {
            TextureAtlasSprite oldSprite = quad.getSprite();
            float oldU0 = oldSprite.getU0();
            float oldU1 = oldSprite.getU1();
            float oldV0 = oldSprite.getV0();
            float oldV1 = oldSprite.getV1();
            float uSpan = oldU1 - oldU0;
            float vSpan = oldV1 - oldV0;

            int[] vertices = quad.getVertices().clone();
            int vertexCount = vertices.length / VERTEX_STRIDE;
            for (int i = 0; i < vertexCount; i++) {
                int offset = i * VERTEX_STRIDE;
                float oldU = Float.intBitsToFloat(vertices[offset + 4]);
                float oldV = Float.intBitsToFloat(vertices[offset + 5]);
                float normU = uSpan != 0.0F ? (oldU - oldU0) / uSpan : 0.0F;
                float normV = vSpan != 0.0F ? (oldV - oldV0) / vSpan : 0.0F;
                float newU = targetSprite.getU(normU * 16.0D);
                float newV = targetSprite.getV(normV * 16.0D);
                vertices[offset + 4] = Float.floatToRawIntBits(newU);
                vertices[offset + 5] = Float.floatToRawIntBits(newV);
            }
            return new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), targetSprite, quad.isShade());
        }
    }
}
