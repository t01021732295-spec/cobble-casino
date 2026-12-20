package com.snolred.cobblecasino.entity;

import com.snolred.cobblecasino.registry.ModItems;
import com.snolred.cobblecasino.world.CasinoState;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.illager.Vindicator;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 수금꾼: 사채 기한이 지난 사람에게만 나타나 끝까지 쫓아온다. 검은 양복에 선글라스.
 * 단계가 오를수록 세지고 수가 늘어난다: 1단계 빠따, 2단계 무기용 도끼, 3단계부터 권총(멀리서도 쏨).
 * 빚진 사람 말고는 아무도 노리지 않고, 블록을 부수지 않으며, 쓸 만한 것을 떨어뜨리지 않는다.
 * 빚을 다 갚으면 바로 사라진다.
 */
public class CollectorEntity extends Vindicator {
    public static final String DEBTOR = "cc_debtor", STAGE = "cc_stage";
    private int shotCooldown = 40;

    public CollectorEntity(EntityType<? extends Vindicator> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Vindicator.createAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.MOVEMENT_SPEED, 0.38)
                .add(Attributes.FOLLOW_RANGE, 64.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    /** 바닐라 변명자의 "주변 아무나 공격" 습성을 모두 지우고, 대상은 aiStep 에서 빚진 사람으로만 정한다 */
    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.targetSelector.removeAllGoals(g -> true);
    }

    public @Nullable UUID debtor() {
        String s = this.getPersistentData().getStringOr(DEBTOR, "");
        try {
            return s.isEmpty() ? null : UUID.fromString(s);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public int stage() {
        return Math.max(1, this.getPersistentData().getIntOr(STAGE, 1));
    }

    /** 빚진 사람과 단계에 맞춰 무장시킨다 */
    public void setup(ServerPlayer target, int stage) {
        this.getPersistentData().putString(DEBTOR, target.getUUID().toString());
        this.getPersistentData().putInt(STAGE, stage);
        // 단계 제한 없음: 체력 · 공격력 · 방어 강도가 계속 오른다 (게임 속성 최댓값에서 멈춤)
        set(Attributes.MAX_HEALTH, Math.min(1024.0, 30 + stage * 15.0));
        set(Attributes.ATTACK_DAMAGE, Math.min(2048.0, 5 + stage * 1.5));
        set(Attributes.MOVEMENT_SPEED, Math.min(0.5, 0.36 + stage * 0.02));
        set(Attributes.ARMOR, Math.min(30.0, stage * 3.0));
        set(Attributes.ARMOR_TOUGHNESS, Math.min(20.0, Math.max(0, stage - 8) * 1.0));
        set(Attributes.KNOCKBACK_RESISTANCE, Math.min(1.0, 0.4 + Math.max(0, stage - 8) * 0.05));
        this.setHealth(this.getMaxHealth());
        ItemStack weapon = new ItemStack(stage >= 3 ? ModItems.PISTOL.get() : stage == 2 ? ModItems.WAR_AXE.get() : ModItems.BAT.get());
        this.setItemSlot(EquipmentSlot.MAINHAND, weapon);
        for (EquipmentSlot s : EquipmentSlot.values()) this.setDropChance(s, 0.0F);
        this.setCustomName(Component.literal("수금꾼 " + stage + "단계").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
        this.setCustomNameVisible(true);
        this.setTarget(target);
    }

    private void set(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> a, double v) {
        var inst = this.getAttribute(a);
        if (inst != null) inst.setBaseValue(v);
    }

    /** 빚진 사람만 노린다 */
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        UUID d = debtor();
        if (target != null && (d == null || !d.equals(target.getUUID()))) return;
        super.setTarget(target);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(this.level() instanceof ServerLevel level)) return;
        UUID d = debtor();
        if (this.tickCount % 20 == 3) {
            CasinoState.Shark debt = d == null ? null : CasinoState.get(level.getServer()).sharks.get(d);
            ServerPlayer p = d == null ? null : level.getServer().getPlayerList().getPlayer(d);
            if (debt == null || debt.owed <= 0 || p == null || p.level() != level || p.isSpectator()) {
                vanish(level);
                return;
            }
            double dist = this.distanceToSqr(p);
            if (dist > 64 * 64) {
                vanish(level);
                return;
            }
            // 너무 멀어지면 가까이 따라붙는다 (끝까지 쫓아옴)
            if (dist > 40 * 40 && this.random.nextInt(3) == 0) {
                Vec3 to = p.position().add((this.random.nextDouble() - 0.5) * 16, 0, (this.random.nextDouble() - 0.5) * 16);
                this.teleportTo(to.x, p.getY(), to.z);
                this.getNavigation().stop();
            }
            if (!p.isCreative()) super.setTarget(p);
        }
        LivingEntity t = this.getTarget();
        if (t != null && stage() >= 3 && this.getMainHandItem().is(ModItems.PISTOL.get())) {
            if (--shotCooldown <= 0 && this.distanceToSqr(t) < 26 * 26 && this.hasLineOfSight(t)) {
                shotCooldown = Math.max(20, 50 - stage() * 4);
                Vec3 from = this.getEyePosition(), to = t.getEyePosition();
                level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.HOSTILE, 2.5F, 0.6F);
                Vec3 step = to.subtract(from).scale(1.0 / 16);
                for (int i = 1; i < 16; i++) {
                    Vec3 q = from.add(step.scale(i));
                    level.sendParticles(ParticleTypes.SMOKE, q.x, q.y, q.z, 1, 0, 0, 0, 0);
                }
                if (this.random.nextFloat() < 0.7F) t.hurtServer(level, level.damageSources().mobAttack(this), 4.0F + Math.min(1000, stage()));
            }
        }
    }

    private void vanish(ServerLevel level) {
        level.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 1, this.getZ(), 12, 0.3, 0.6, 0.3, 0.02);
        this.discard();
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, net.minecraft.world.damagesource.DamageSource source, boolean recentlyHit) {
        // 쓸 만한 전리품은 떨어뜨리지 않는다
    }
}
