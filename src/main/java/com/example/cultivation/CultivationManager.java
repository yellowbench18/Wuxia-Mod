package com.example.cultivation;
import com.example.WuxiaCultivation; import com.example.network.CultivationSyncPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.attribute.*; import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity; import net.minecraft.sound.*;
import net.minecraft.text.Text; import net.minecraft.util.Identifier;
import java.util.*; import java.util.concurrent.ConcurrentHashMap;
public final class CultivationManager {
    private static final Map<UUID, PlayerCultivationState> STATES = new ConcurrentHashMap<>();
    private static final Identifier H_ID = Identifier.of(WuxiaCultivation.MOD_ID, "realm_health");
    private static final Identifier A_ID = Identifier.of(WuxiaCultivation.MOD_ID, "realm_attack");
    private static final Identifier S_ID = Identifier.of(WuxiaCultivation.MOD_ID, "realm_speed");
    private CultivationManager() {}
    public static PlayerCultivationState get(ServerPlayerEntity p) { return STATES.computeIfAbsent(p.getUuid(), k -> new PlayerCultivationState()); }
    public static void sync(ServerPlayerEntity p) {
        PlayerCultivationState s = get(p);
        ServerPlayNetworking.send(p, new CultivationSyncPayload(s.realm.ordinal(), s.qi, s.realm.maxQi, s.progress, s.realm.requiredProgress));
    }
    public static void tickMeditation(ServerPlayerEntity p) {
        PlayerCultivationState s = get(p);
        if (s.palmCooldownTicks > 0) s.palmCooldownTicks--;
        if (p.isSneaking() && p.isAlive()) {
            float prevQi = s.qi; int prevProg = s.progress;
            s.qi = Math.min(s.realm.maxQi, s.qi + 1.25f + s.realm.ordinal() * 0.6f);
            if (s.progress < s.realm.requiredProgress) s.progress = Math.min(s.realm.requiredProgress, s.progress + 2);
            if (p.age % 5 == 0 && (s.qi != prevQi || s.progress != prevProg)) sync(p);
        }
    }
    public static void attemptBreakthrough(ServerPlayerEntity p) {
        PlayerCultivationState s = get(p);
        if (s.realm.next() == s.realm) { p.sendMessage(Text.literal("Already at peak realm."), true); return; }
        if (s.progress < s.realm.requiredProgress) { p.sendMessage(Text.literal("Incomplete: " + s.progress + "/" + s.realm.requiredProgress), true); return; }
        s.realm = s.realm.next(); s.progress = 0; s.qi = s.realm.maxQi;
        applyRealmAttributes(p, s.realm); sync(p);
        p.sendMessage(Text.literal("Breakthrough! Entered " + s.realm.title + "."), false);
    }
    public static void performQiPalmStrike(ServerPlayerEntity p) {
        PlayerCultivationState s = get(p);
        float cost = 25f + s.realm.ordinal() * 15f;
        if (s.palmCooldownTicks > 0) { p.sendMessage(Text.literal("Cooling down."), true); return; }
        if (s.qi < cost) { p.sendMessage(Text.literal("Not enough Qi."), true); return; }
        s.qi -= cost; s.palmCooldownTicks = 20; sync(p);
        var look = p.getRotationVec(1.0f);
        var box = p.getBoundingBox().stretch(look.multiply(5.0)).expand(1.2);
        float dmg = 6.0f + s.realm.ordinal() * 4.5f;
        var src = p.getDamageSources().playerAttack(p);
        for (var t : p.getWorld().getOtherEntities(p, box, e -> e.isAlive() && e.isAttackable())) {
            t.damage(src, dmg); t.addVelocity(look.x * 1.4, 0.35, look.z * 1.4); t.velocityModified = true;
        }
        p.getWorld().playSound(null, p.getBlockPos(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.0f, 0.8f);
        p.sendMessage(Text.literal("Qi Palm Strike!"), true);
    }
    public static void applyRealmAttributes(ServerPlayerEntity p, CultivationRealm r) {
        setMod(p, EntityAttributes.GENERIC_MAX_HEALTH, H_ID, r.bonusHealth);
        setMod(p, EntityAttributes.GENERIC_ATTACK_DAMAGE, A_ID, r.bonusAttack);
        setMod(p, EntityAttributes.GENERIC_MOVEMENT_SPEED, S_ID, r.bonusSpeed);
        p.setHealth(Math.min(p.getMaxHealth(), p.getHealth() + (float) r.bonusHealth));
    }
    private static void setMod(ServerPlayerEntity p, RegistryEntry<EntityAttribute> a, Identifier id, double v) {
        EntityAttributeInstance inst = p.getAttributeInstance(a); if (inst == null) return;
        inst.removeModifier(id);
        if (v != 0.0) inst.addPersistentModifier(new EntityAttributeModifier(id, v, EntityAttributeModifier.Operation.ADD_VALUE));
    }
}
