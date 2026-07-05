package com.mobkebab.client.render;

import com.mobkebab.component.ModComponents;
import com.mobkebab.component.SkeweredMobData;
import com.mobkebab.component.SkeweredMobsComponent;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderManager;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.item.model.special.SpecialModelRenderer;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RotationAxis;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.List;
import java.util.function.Consumer;

/**
 * SpecialModelRenderer that draws miniature 3D entity models on the held skewer.
 * Mobs stand upright on the skewer stick for a charming "kebab" look.
 */
public class SkewerModelRenderer implements SpecialModelRenderer<SkeweredMobsComponent> {

    /**
     * Scale for mob dolls. Bigger = more visible and content-friendly.
     * 0.2 means a 1-block-tall mob becomes 0.2 units (about 1/5 of the item texture).
     */
    private static final float TARGET_HEIGHT = 0.25f;
    private static final float MAX_SCALE = 0.2f;
    private static final float MIN_SCALE = 0.06f;

    public SkewerModelRenderer() {
    }

    @Override
    public SkeweredMobsComponent getData(ItemStack stack) {
        SkeweredMobsComponent comp = stack.get(ModComponents.SKEWERED_MOBS);
        return comp != null ? comp : SkeweredMobsComponent.EMPTY;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void render(SkeweredMobsComponent comp, ItemDisplayContext displayContext,
                       MatrixStack matrices, OrderedRenderCommandQueue renderQueue,
                       int light, int overlay, boolean hasGlint, int seed) {

        if (comp == null || comp.isEmpty()) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) return;

        List<SkeweredMobData> mobs = comp.mobs();
        CameraRenderState cameraState = new CameraRenderState();

        for (int i = 0; i < mobs.size(); i++) {
            SkeweredMobData mobData = mobs.get(i);

            SkeweredMobCache.CachedMob cached = SkeweredMobCache.getOrCreate(
                    mobData.entityType(), mobData.entityNbt());
            if (cached == null) continue;

            float scale = calculateDollScale(cached.entity());

            matrices.push();
            try {
                positionMob(matrices, i, mobs.size(), scale);

                EntityRenderer renderer = cached.renderer();
                EntityRenderState state = cached.renderState();
                renderer.render(state, matrices, renderQueue, cameraState);
            } catch (Exception e) {
                // Silently handle render failures
            }
            matrices.pop();
        }
    }

    @Override
    public void collectVertices(Consumer<Vector3fc> vertexConsumer) {
        vertexConsumer.accept(new Vector3f(-1, -1, -1));
        vertexConsumer.accept(new Vector3f(2, 2, 2));
    }

    private float calculateDollScale(net.minecraft.entity.Entity entity) {
        float height = entity.getHeight();
        if (height <= 0) height = 1.0f;
        float scale = TARGET_HEIGHT / height;
        return Math.max(MIN_SCALE, Math.min(scale, MAX_SCALE));
    }

    /**
     * Positions a mob doll on the skewer.
     * 
     * In item model space, the texture quad spans (0,0,0) to (1,1,0).
     * The skewer shaft runs diagonally from bottom-left to top-right.
     * 
     * We place mobs along this diagonal, standing upright (not rotated),
     * facing the camera. They "ride" on the stick like cute little dolls.
     */
    private void positionMob(MatrixStack matrices, int slotIndex, int totalMobs, float scale) {
        // Spread mobs evenly along the shaft diagonal
        float t = (slotIndex + 1.0f) / (totalMobs + 1.0f);

        // Position along the diagonal of the item texture
        // The skewer texture runs from bottom-left (~0.1,0.1) to top-right (~0.9,0.9)
        float x = 0.15f + t * 0.7f;
        float y = 0.1f + t * 0.7f;

        // Translate to position on skewer, slightly in front of the texture plane
        matrices.translate(x, y, -0.05f);

        // Scale to doll size
        matrices.scale(scale, scale, scale);

        // Face the mob toward the camera (entity models face -Z by default)
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0f));

        // Slight Y rotation spread so multiple mobs fan out nicely
        if (totalMobs > 1) {
            float spread = (slotIndex - (totalMobs - 1) / 2.0f) * 30.0f;
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(spread));
        }
    }

    // ─── Unbaked (codec registration) ─────────────────────────────────

    public static final class Unbaked implements SpecialModelRenderer.Unbaked {
        public static final Unbaked INSTANCE = new Unbaked();
        public static final MapCodec<Unbaked> CODEC = MapCodec.unit(INSTANCE);

        private Unbaked() {}

        @Override
        public SpecialModelRenderer<?> bake(SpecialModelRenderer.BakeContext ctx) {
            return new SkewerModelRenderer();
        }

        @Override
        public MapCodec<? extends SpecialModelRenderer.Unbaked> getCodec() {
            return CODEC;
        }
    }
}
