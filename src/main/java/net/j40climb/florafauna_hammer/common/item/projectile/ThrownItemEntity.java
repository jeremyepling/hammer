package net.j40climb.florafauna_hammer.common.item.projectile;

import static net.j40climb.florafauna_hammer.common.item.hammer.HammerItem.isHammer;

import net.j40climb.florafauna_hammer.common.item.abilities.data.ThrowableAbilityData;
import net.j40climb.florafauna_hammer.setup.HammerRegistry;
import net.j40climb.florafauna_hammer.common.item.abilities.multiblock.RemoteOreStrike;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
//? if >=26.1 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?} else {
/*import net.minecraft.nbt.CompoundTag;
*///?}
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A throwable item entity that can be configured to either return like a trident with loyalty
 * or stay in place like an arrow for manual pickup.
 */
public class ThrownItemEntity extends AbstractArrow {

    // Synced entity data
    private static final EntityDataAccessor<ItemStack> DATA_ITEM =
            SynchedEntityData.defineId(ThrownItemEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Float> DATA_MAX_RANGE =
            SynchedEntityData.defineId(ThrownItemEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_DAMAGE =
            SynchedEntityData.defineId(ThrownItemEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_BREAK_BLOCKS =
            SynchedEntityData.defineId(ThrownItemEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_AUTO_RETURN =
            SynchedEntityData.defineId(ThrownItemEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_RETURN_SPEED =
            SynchedEntityData.defineId(ThrownItemEntity.class, EntityDataSerializers.FLOAT);

    private final ThrownItemRecovery recovery = new ThrownItemRecovery();

    // State tracking
    private boolean oreStrike;
    private boolean returning = false;
    private boolean dealtDamage = false;
    private Vec3 startPos;
    public int clientSideReturnTickCount = 0;

    public ThrownItemEntity(EntityType<? extends ThrownItemEntity> entityType, Level level) {
        super(entityType, level);
        this.startPos = this.position();
    }

    public ThrownItemEntity(Level level, LivingEntity shooter, ItemStack thrownItem, ThrowableAbilityData abilityData) {
        super(HammerRegistry.THROWN_ITEM.get(), shooter, level, thrownItem.copyWithCount(1), null);
        this.setPos(shooter.getEyePosition());
        this.startPos = position();

        // Set entity data from ability config
        this.entityData.set(DATA_ITEM, getPickupItem());
        this.entityData.set(DATA_DAMAGE, abilityData.damage());
        this.entityData.set(DATA_MAX_RANGE, abilityData.maxRange());
        this.entityData.set(DATA_BREAK_BLOCKS, abilityData.breakBlocks());
        this.entityData.set(DATA_AUTO_RETURN, abilityData.autoReturn());
        this.entityData.set(DATA_RETURN_SPEED, abilityData.returnSpeed());

        // The Hammer leaves the player's hand even in Creative. Other tools can use the vanilla copy policy.
        this.pickup = !isHammer(thrownItem)
                && shooter instanceof Player player && player.hasInfiniteMaterials()
                ? Pickup.CREATIVE_ONLY : Pickup.ALLOWED;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ITEM, ItemStack.EMPTY);
        builder.define(DATA_MAX_RANGE, 32.0f);
        builder.define(DATA_DAMAGE, 8.0f);
        builder.define(DATA_BREAK_BLOCKS, false);
        builder.define(DATA_AUTO_RETURN, true);
        builder.define(DATA_RETURN_SPEED, 1.0f);
    }

    /** Charged throws transfer the actual Hammer, even in Creative, so only one stack carries its charge. */
    public void armOreStrike() {
        oreStrike = true;
        pickup = Pickup.ALLOWED;
        entityData.set(DATA_AUTO_RETURN, true);
    }

    @Override
    public void tick() {
        // Track ground time for dealt damage state
        if (this.inGroundTime > 4) {
            this.dealtDamage = true;
        }

        recovery.tick();
        Entity owner = this.getOwner();
        boolean autoReturn = getAutoReturn();
        float maxRange = getMaxRange();
        float returnSpeed = getReturnSpeed();

        // Check if we should start returning (exceeded max range)
        if (level() instanceof ServerLevel && autoReturn && !returning && startPos != null && startPos.distanceTo(position()) >= maxRange) {
            returning = true;
        }

        if (autoReturn && (returning || dealtDamage || isNoPhysics())) {
            if (!isAcceptableReturnOwner(owner)) {
                if (level() instanceof ServerLevel serverLevel) {
                    recoverItem(serverLevel, null);
                }
                return;
            }

            setNoPhysics(true);
            Vec3 toOwner = owner.getEyePosition().subtract(position());
            setDeltaMovement(toOwner.normalize().scale(Math.min(returnSpeed, toOwner.length())));
            if (clientSideReturnTickCount++ == 0) {
                playSound(SoundEvents.TRIDENT_RETURN, 10.0F, 1.0F);
            }
            // A standing player catches at eye height as well as near their feet.
            if (owner.getBoundingBox().distanceToSqr(position()) < 1.5 * 1.5 && level() instanceof ServerLevel serverLevel) {
                recoverItem(serverLevel, owner instanceof Player player ? player : null);
                return;
            }
        }

        super.tick();
    }

    private void recoverItem(ServerLevel level, @Nullable Player player) {
        if (pickup == Pickup.CREATIVE_ONLY) {
            discard();
            return;
        }

        setDeltaMovement(Vec3.ZERO);
        if (recovery.deliver(level, this, player)) discard();
    }

    // AbstractArrow saves its own pickup stack. ToolDelivered keeps that copy out of subsequent returns.
    void clearThrownItem() {
        entityData.set(DATA_ITEM, ItemStack.EMPTY);
    }

    @Override
    protected double getDefaultGravity() {
        return 0.0;
    }

    @Override
    protected float getWaterInertia() {
        return 1.0f;
    }

    private boolean isAcceptableReturnOwner(@Nullable Entity owner) {
        if (owner == null || owner.level() != level() || !owner.isAlive()) return false;
        if (owner instanceof ServerPlayer serverPlayer) {
            return !serverPlayer.isSpectator();
        }
        return true;
    }


    @Override
    protected @Nullable EntityHitResult findHitEntity(Vec3 startVec, Vec3 endVec) {
        // Don't hit entities if we've already dealt damage (like trident)
        return this.dealtDamage ? null : super.findHitEntity(startVec, endVec);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity target = result.getEntity();
        float damage = getDamage();
        Entity owner = this.getOwner();
        DamageSource damageSource = this.damageSources().thrown(this, owner != null ? owner : this);

        this.dealtDamage = true;

        //? if >=26.1 {
        if (damage > 0 && target.hurtOrSimulate(damageSource, damage)) {
        //?} else {
        /*if (damage > 0 && target.hurt(damageSource, damage)) {
        *///?}
            if (target instanceof LivingEntity livingTarget) {
                this.doKnockback(livingTarget, damageSource);
                this.doPostHurtEffects(livingTarget);
            }
        }

        // Bounce back slightly like trident
        this.setDeltaMovement(this.getDeltaMovement().multiply(0.02, 0.2, 0.02));
        this.playSound(SoundEvents.TRIDENT_HIT, 1.0f, 1.0f);

        if (getAutoReturn()) {
            returning = true;
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        boolean breakBlocks = getBreakBlocks();
        boolean autoReturn = getAutoReturn();

        if (oreStrike && level() instanceof ServerLevel) {
            oreStrike = false;
            if (!returning && !dealtDamage && getOwner() instanceof ServerPlayer owner && owner.level() == level()) {
                ItemStack tool = getPickupItem();
                RemoteOreStrike.hit(owner, tool, result.getBlockPos(), recovery.minedDrops());
                setPickupItemStack(tool);
            }
            returning = true;
            dealtDamage = true;
            setNoPhysics(true);
            //? if <26.1 {
            /*setPos(result.getLocation());
            setDeltaMovement(Vec3.ZERO);
            *///?}
            return;
        }
        if (breakBlocks && level() instanceof ServerLevel level && getOwner() instanceof ServerPlayer owner) {
            ItemStack tool = getPickupItem();
            // Older Creative saves may carry a copy of a configured Hammer instead of the owner's actual item.
            boolean copiedHammer = pickup == Pickup.CREATIVE_ONLY && isHammer(tool);
            boolean brokeBlock = !copiedHammer && RemoteOreStrike.breakThrownBlock(level, owner, tool,
                    result.getBlockPos(), autoReturn ? recovery.minedDrops() : null);
            if (tool.isEmpty()) {
                discard();
                return;
            }
            setPickupItemStack(tool);
            if (brokeBlock) return;
        }

        if (autoReturn) {
            // Start returning
            this.dealtDamage = true;
            returning = true;
        }

        super.onHitBlock(result);
        // Vanilla backs embedded arrows off each axis independently. Start the
        // return at the actual hit point, including for diagonal throws.
        if (autoReturn) {
            setPos(result.getLocation());
            //? if <26.1 {
            /*// 1.21.1 AbstractArrow integrates velocity again after its impact callback.
            setDeltaMovement(Vec3.ZERO);
            *///?}
        }
        this.playSound(getDefaultHitGroundSoundEvent(), 1.0f, 1.2f / (this.random.nextFloat() * 0.2f + 0.9f));
    }

    @Override
    public void playerTouch(Player player) {
        if (!getAutoReturn() && (ownedBy(player) || getOwner() == null)) {
            super.playerTouch(player);
        }
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return ItemStack.EMPTY;
    }

    @Override
    protected void setPickupItemStack(ItemStack stack) {
        super.setPickupItemStack(stack.copyWithCount(1));
        entityData.set(DATA_ITEM, getPickupItem());
    }

    @Override
    protected SoundEvent getDefaultHitGroundSoundEvent() {
        return SoundEvents.TRIDENT_HIT_GROUND;
    }

    @Override
    public void tickDespawn() {
        // Don't despawn if auto-return is enabled
        if (!getAutoReturn()) {
            super.tickDespawn();
        }
    }

    @Override
    //? if >=26.1 {
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        recovery.read(input);
        if (recovery.toolDelivered()) clearThrownItem();
        oreStrike = input.getBooleanOr("OreStrike", false);
        this.dealtDamage = input.getBooleanOr("DealtDamage", false);
        this.returning = input.getBooleanOr("Returning", false);

        // Read start position
        double startX = input.getDoubleOr("StartX", this.getX());
        double startY = input.getDoubleOr("StartY", this.getY());
        double startZ = input.getDoubleOr("StartZ", this.getZ());
        this.startPos = new Vec3(startX, startY, startZ);

        // Read ability data
        this.entityData.set(DATA_DAMAGE, input.getFloatOr("AbilityDamage", 8.0f));
        this.entityData.set(DATA_MAX_RANGE, input.getFloatOr("MaxRange", 32.0f));
        this.entityData.set(DATA_BREAK_BLOCKS, input.getBooleanOr("BreakBlocks", false));
        this.entityData.set(DATA_AUTO_RETURN, input.getBooleanOr("AutoReturn", true));
        this.entityData.set(DATA_RETURN_SPEED, ThrowableAbilityData.safeReturnSpeed(input.getFloatOr("ReturnSpeed", 1.0f)));
    }
    //?} else {
    /*public void readAdditionalSaveData(CompoundTag input) {
        super.readAdditionalSaveData(input);
        recovery.read(input, registryAccess());
        if (recovery.toolDelivered()) clearThrownItem();
        oreStrike = input.getBoolean("OreStrike");
        this.dealtDamage = input.getBoolean("DealtDamage");
        this.returning = input.getBoolean("Returning");

        // Read start position
        double startX = input.contains("StartX") ? input.getDouble("StartX") : this.getX();
        double startY = input.contains("StartY") ? input.getDouble("StartY") : this.getY();
        double startZ = input.contains("StartZ") ? input.getDouble("StartZ") : this.getZ();
        this.startPos = new Vec3(startX, startY, startZ);

        // Read ability data
        this.entityData.set(DATA_DAMAGE, input.contains("AbilityDamage") ? input.getFloat("AbilityDamage") : 8.0f);
        this.entityData.set(DATA_MAX_RANGE, input.contains("MaxRange") ? input.getFloat("MaxRange") : 32.0f);
        this.entityData.set(DATA_BREAK_BLOCKS, input.getBoolean("BreakBlocks"));
        this.entityData.set(DATA_AUTO_RETURN, input.contains("AutoReturn") ? input.getBoolean("AutoReturn") : true);
        this.entityData.set(DATA_RETURN_SPEED, ThrowableAbilityData.safeReturnSpeed(input.contains("ReturnSpeed") ? input.getFloat("ReturnSpeed") : 1.0f));
    }
    *///?}

    @Override
    //? if >=26.1 {
    protected void addAdditionalSaveData(ValueOutput output) {
    //?} else {
    /*public void addAdditionalSaveData(CompoundTag output) {
    *///?}
        super.addAdditionalSaveData(output);
        //? if >=26.1 {
        recovery.write(output);
        //?} else {
        /*recovery.write(output, registryAccess());
        *///?}
        output.putBoolean("OreStrike", oreStrike);
        output.putBoolean("DealtDamage", this.dealtDamage);
        output.putBoolean("Returning", this.returning);

        // Save start position
        if (this.startPos != null) {
            output.putDouble("StartX", this.startPos.x);
            output.putDouble("StartY", this.startPos.y);
            output.putDouble("StartZ", this.startPos.z);
        }

        // Save ability data
        output.putFloat("AbilityDamage", getDamage());
        output.putFloat("MaxRange", getMaxRange());
        output.putBoolean("BreakBlocks", getBreakBlocks());
        output.putBoolean("AutoReturn", getAutoReturn());
        output.putFloat("ReturnSpeed", getReturnSpeed());
    }

    // Getters for synced data
    public ItemStack getThrownItem() {
        return this.entityData.get(DATA_ITEM);
    }

    public float getDamage() {
        return this.entityData.get(DATA_DAMAGE);
    }

    public float getMaxRange() {
        return this.entityData.get(DATA_MAX_RANGE);
    }

    public boolean getBreakBlocks() {
        return this.entityData.get(DATA_BREAK_BLOCKS);
    }

    public boolean getAutoReturn() {
        return this.entityData.get(DATA_AUTO_RETURN);
    }

    public float getReturnSpeed() {
        return this.entityData.get(DATA_RETURN_SPEED);
    }

    public boolean isReturning() {
        return this.returning;
    }

    @Override
    public boolean shouldRender(double x, double y, double z) {
        return true;
    }
}
