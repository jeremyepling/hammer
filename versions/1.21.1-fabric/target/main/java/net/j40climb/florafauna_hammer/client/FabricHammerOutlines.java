package net.j40climb.florafauna_hammer.client;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.j40climb.florafauna_hammer.common.item.abilities.multiblock.MultiBlockOutlineRenderer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class FabricHammerOutlines {
    public static void register() {
        WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register((context, hit) -> {
            if (!(hit instanceof BlockHitResult block)) return true;
            var camera = context.camera();
            var preview = MultiBlockOutlineRenderer.extract(context.world(), block, CollisionContext.of(camera.getEntity()));
            if (preview == null) return true;
            MultiBlockOutlineRenderer.draw(preview, context.consumers(), context.matrixStack(), camera.getPosition());
            return !preview.replacesVanillaOutline();
        });
    }

    private FabricHammerOutlines() {}
}
