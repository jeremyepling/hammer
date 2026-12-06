package net.j40climb.florafauna_hammer.client;

import net.j40climb.florafauna_hammer.HammerMod;
import net.j40climb.florafauna_hammer.common.item.abilities.networking.HammerCorePayload;
import net.j40climb.florafauna_hammer.common.item.abilities.networking.HammerCorePayload.Cue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class HammerAbilityFeedback {
    //? if >=26.1 {
    private static final DustParticleOptions VIOLET = new DustParticleOptions(0xBF87FA, 0.6F);
    //?} else {
    /*private static final DustParticleOptions VIOLET = new DustParticleOptions(Vec3.fromRGB24(0xBF87FA).toVector3f(), 0.6F);
    *///?}
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private HammerAbilityFeedback() {}

    public static void receive(HammerCorePayload packet) {
        var level = Minecraft.getInstance().level;
        if (level == null || !(level.getEntity(packet.playerId()) instanceof Player player)) return;
        switch (packet.cue()) {
            case CHARGE -> charge(level, player, packet.hand());
            case READY, RELEASE, MODE, SCAN, LIGHTNING -> burst(level, player, packet.hand(), packet.cue());
            default -> { } // Older servers also sent cues for the animated item model.
        }
    }

    private static Vec3 handPosition(Player p, InteractionHand hand) {
        boolean right = (p.getMainArm() == HumanoidArm.RIGHT) == (hand == InteractionHand.MAIN_HAND);
        var mc = Minecraft.getInstance();
        //? if <26.3 {
        var camera = mc.gameRenderer.getMainCamera();
        //?} else {
        /*var camera = mc.gameRenderer.mainCamera();
        *///?}
        //? if >=26.1 {
        if (camera.entity() == p && mc.options.getCameraType().isFirstPerson()) {
        //?} else {
        /*if (camera.getEntity() == p && mc.options.getCameraType().isFirstPerson()) {
        *///?}
            // Particles live in world space; project the held Hammer's screen offset onto a near plane.
            double depth = 0.85;
            //? if >=26.1 {
            double halfHeight = depth * Math.tan(Math.toRadians(camera.getFov() * 0.5));
            return camera.position().add(new Vec3(camera.forwardVector()).scale(depth))
                    .add(new Vec3(camera.leftVector()).scale((right ? -1.04 : 1.04) * halfHeight))
                    .add(new Vec3(camera.upVector()).scale(-0.28 * halfHeight));
            //?} else {
            /*double halfHeight = depth * Math.tan(Math.toRadians(mc.options.fov().get() * 0.5));
            return camera.getPosition().add(new Vec3(camera.getLookVector()).scale(depth))
                    .add(new Vec3(camera.getLeftVector()).scale((right ? -1.04 : 1.04) * halfHeight))
                    .add(new Vec3(camera.getUpVector()).scale(-0.28 * halfHeight));
            *///?}
        }
        Vec3 across = p.calculateViewVector(0, p.getYRot()).cross(UP);
        return p.getEyePosition().add(p.getViewVector(1).scale(0.54)).add(across.scale(right ? 0.36 : -0.36)).add(0, -0.36, 0);
    }

    private static void charge(ClientLevel level, Player player, InteractionHand hand) {
        Vec3 center = handPosition(player, hand);
        Vec3 forward = player.getViewVector(1);
        Vec3 sideways = player.calculateViewVector(0, player.getYRot()).cross(UP);
        Vec3 vertical = sideways.cross(forward);
        var random = level.getRandom();
        double angle = random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < 2; i++) {
            double radius = 0.14 + random.nextDouble() * 0.15;
            Vec3 offset = sideways.scale(Math.cos(angle) * radius)
                    .add(vertical.scale(Math.sin(angle) * radius))
                    .add(forward.scale(0.08 + random.nextDouble() * 0.10));
            Vec3 start = center.add(offset);
            // Electric sparks advance at a quarter of the supplied speed for two or three ticks.
            Vec3 inward = offset.scale(-1.3);
            level.addParticle(ParticleTypes.ELECTRIC_SPARK,
                    start.x, start.y, start.z, inward.x, inward.y, inward.z);
            angle += Math.PI;
        }
    }

    private static void burst(ClientLevel level, Player player, InteractionHand hand, Cue cue) {
        Vec3 pos = handPosition(player, hand);
        if (cue == Cue.MODE) {
            if (player == Minecraft.getInstance().player) {
                level.playLocalSound(pos.x, pos.y, pos.z, SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.16F, 1.5F, false);
            }
            return;
        }
        if (cue == Cue.READY) {
            level.playLocalSound(pos.x, pos.y, pos.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.48F, 1.4F, false);
        }
        Vec3 forward = player.getViewVector(1);
        int count = cue == Cue.RELEASE ? 6 : 3;
        for (int i = 0; i < count; i++) {
            Vec3 at = pos.add(forward.scale((cue == Cue.READY ? 0 : 0.15) * i));
            Vec3 drift = forward.scale(0.05 + i * 0.016);
            level.addParticle(cue == Cue.LIGHTNING || cue == Cue.READY ? ParticleTypes.ELECTRIC_SPARK : VIOLET,
                    at.x, at.y + level.getRandom().nextDouble() * 0.07, at.z, drift.x, drift.y + 0.02, drift.z);
        }
    }

}
