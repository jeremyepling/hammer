package net.j40climb.florafauna_hammer.common.item.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

public final class ThrownItemRenderer extends EntityRenderer<ThrownItemEntity> {
    private final ItemRenderer items;

    public ThrownItemRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
        shadowRadius = 0.15F;
        shadowStrength = 0.75F;
    }

    @Override
    public void render(ThrownItemEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        var stack = entity.getThrownItem();
        if (stack.isEmpty()) return;
        var owner = entity.getOwner();
        Vec3 direction = owner == null ? entity.getDeltaMovement().scale(entity.isNoPhysics() ? -1 : 1)
                : entity.getPosition(partialTick).subtract(owner.getEyePosition(partialTick));
        if (direction.lengthSqr() < 1.0e-8 && owner != null) direction = owner.getViewVector(partialTick);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(Math.atan2(direction.x, direction.z))));
        pose.mulPose(Axis.XP.rotationDegrees((float) Math.toDegrees(Math.atan2(direction.horizontalDistance(), direction.y))));
        pose.scale(1.5F, 1.5F, 1.5F);
        items.renderStatic(stack, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, pose, buffers,
                entity.level(), entity.getId());
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ThrownItemEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
