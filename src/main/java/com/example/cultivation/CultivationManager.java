package com.example.cultivation;

import com.example.WuxiaCultivation;
import com.example.config.WuxiaConfig;
import com.example.network.CultivationActionPayload;
import com.example.network.CultivationSyncPayload;
import com.example.network.DivineSenseResultPayload;
import com.example.technique.TechniqueManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.WorldChunk;

public final class CultivationManager {
    private static final Identifier H_ID = Identifier.of(WuxiaCultivation.MOD_ID, "realm_health");
    private static final Identifier A_ID = Identifier.of(WuxiaCultivation.MOD_ID, "realm_attack");
    private static final Identifier S_ID = Identifier.of(WuxiaCultivation.MOD_ID, "realm_speed");
    private static final Identifier ARMOR_ID = Identifier.of(WuxiaCultivation.MOD_ID, "realm_armor");
    private static final Identifier TOUGH_ID = Identifier.of(WuxiaCultivation.MOD_ID, "realm_toughness");
    private static final Identifier KB_ID = Identifier.of(WuxiaCultivation.MOD_ID, "realm_knockback");

    private CultivationManager() {}

    private static CultivationSavedData data(ServerPlayerEntity p) {
        return CultivationSavedData.getServerState(p.getServer());
    }

    public static PlayerCultivationState get(ServerPlayerEntity p) {
        return data(p).players.computeIfAbsent(p.getUuid(), k -> new PlayerCultivationState());
    }

    public static void markDirty(ServerPlayerEntity p) {
        data(p).markDirty();
    }

    public static void sync(ServerPlayerEntity p) {
        PlayerCultivationState s = get(p);
        ServerPlayNetworking.send(p, new CultivationSyncPayload(
                s.realm.ordinal(), s.qi, s.realm.maxQi, s.progress, s.realm.requiredProgress));
    }

    public static void sendRealmInfo(ServerPlayerEntity p, boolean headerBreakthrough) {
        PlayerCultivationState s = get(p);
        CultivationRealm r = s.realm;
        String stageLabel = r.title + " (Stage " + s.minorStage + "/" + MinorStageHelper.MAX_STAGE + ")";

        if (headerBreakthrough) {
            p.sendMessage(Text.literal("=== Breakthrough! Entered " + stageLabel + " ===")
                    .formatted(Formatting.GOLD, Formatting.BOLD), false);
        } else {
            p.sendMessage(Text.literal("=== Cultivation Status: " + stageLabel + " ===")
                    .formatted(Formatting.AQUA, Formatting.BOLD), false);
        }

        String blessingTag = s.activeBiomeBlessing ? " [Biome Blessing Active]" : "";
        p.sendMessage(Text.literal("• Constitution: ").formatted(Formatting.GRAY)
                .append(Text.literal(s.spiritualRoot + " Root (" + s.rootPurity + "%)" + blessingTag + " | Body: " + s.innateBody)
                        .formatted(Formatting.LIGHT_PURPLE)), false);

        p.sendMessage(Text.literal("• Perks: ").formatted(Formatting.GRAY)
                .append(Text.literal(r.abilitySummary).formatted(Formatting.WHITE)), false);

        float effectivePalmDmg = r.palmDamage() * s.innateBody.combatPowerMultiplier;
        p.sendMessage(Text.literal("• Qi Palm Strike [R]: ").formatted(Formatting.GRAY)
                .append(Text.literal(String.format("%.1f Dmg | %.0f Qi Cost", effectivePalmDmg, r.palmCost()))
                        .formatted(Formatting.YELLOW)), false);

        p.sendMessage(Text.literal("• Controls: ").formatted(Formatting.GRAY)
                .append(Text.literal("[Sneak] Meditate | [V] Breakthrough | [G] or /wuxia View Abilities")
                        .formatted(Formatting.GREEN)), false);
    }

    public static void tickMeditation(ServerPlayerEntity p) {
        PlayerCultivationState s = get(p);
        WuxiaConfig cfg = WuxiaConfig.get();

        if (s.palmCooldownTicks > 0) s.palmCooldownTicks--;
        if (s.senseCooldownTicks > 0) s.senseCooldownTicks--;
        TechniqueManager.tick(p);
        tickRealmEffectResistance(p, s.realm);

        if (p.isOnGround() || p.getAbilities().flying) {
            s.airJumpUsed = false;
        }

        float prevQi = s.qi;
        int prevProg = s.progress;
        boolean stateChanged = false;

        float regenMult = s.getEffectiveQiRegenMultiplier();

        // Automatic Qi regeneration scaled by realm, minor stage, root, body, and biome blessing
        if (p.isAlive() && s.qi < s.realm.maxQi) {
            float stageScale = 1.0f + (s.realm.ordinal() * 0.35f) + ((s.minorStage - 1) * 0.04f);
            float passiveRegen = (cfg.baseQiRegenPerSecond / 20f) * stageScale * regenMult;
            s.qi = Math.min(s.realm.maxQi, s.qi + passiveRegen);
        }

        // Creative-style flight: Qi-drained below Soul Transformation; unlimited at Soul Transformation+
        if (!p.isCreative() && !p.isSpectator()) {
            boolean unlimitedFlight = s.realm.hasUnlimitedFlight();
            boolean canFlyNow = unlimitedFlight || (s.realm.canFly() && s.qi > 0.5f);

            if (p.getAbilities().allowFlying != canFlyNow) {
                p.getAbilities().allowFlying = canFlyNow;
                if (!canFlyNow) {
                    p.getAbilities().flying = false;
                }
                p.sendAbilitiesUpdate();
            }

            if (!unlimitedFlight && p.getAbilities().flying) {
                s.qi = Math.max(0f, s.qi - cfg.flightQiCostPerTick);
                if (s.qi <= 0f) {
                    p.getAbilities().allowFlying = false;
                    p.getAbilities().flying = false;
                    p.sendAbilitiesUpdate();
                    p.sendMessage(Text.literal("Qi exhausted! Flight ended.").formatted(Formatting.RED), true);
                    stateChanged = true;
                }
            }
        }

        if (p.isSneaking() && p.isAlive()) {
            float meditateQiGain = (1.25f + s.realm.ordinal() * 0.6f) * regenMult;
            s.qi = Math.min(s.realm.maxQi, s.qi + meditateQiGain);

            if (s.crippledMeridians) {
                if (p.age % 40 == 0) {
                    p.sendMessage(Text.literal("Your meridians are crippled! Consume a Restoration Pill to cultivate again.")
                            .formatted(Formatting.RED), true);
                }
            } else {
                int progressCap = cfg.requireMonsterCoresForProgress
                        ? (s.realm.requiredProgress / 2)
                        : s.realm.requiredProgress;

                int progressGain = Math.max(2, Math.round(2 * regenMult));
                if (s.progress < progressCap) {
                    s.progress = Math.min(progressCap, s.progress + progressGain);
                } else if (cfg.requireMonsterCoresForProgress && s.progress < s.realm.requiredProgress && p.age % 60 == 0) {
                    p.sendMessage(Text.literal("Ambient Qi bottleneck reached (" + s.progress + "/" + s.realm.requiredProgress + "). Absorb Monster Cores!")
                            .formatted(Formatting.YELLOW), true);
                }
            }

            boolean justReachedPeak = (prevProg < s.realm.requiredProgress && s.progress >= s.realm.requiredProgress);
            if (justReachedPeak) {
                stateChanged = true;
                if (s.minorStage < MinorStageHelper.MAX_STAGE) {
                    p.sendMessage(Text.literal(
                            "Stage " + s.minorStage + " peak reached! Fill Qi and press [V] to advance to Stage " + (s.minorStage + 1) + ".")
                            .formatted(Formatting.AQUA), true);
                } else if (s.realm.next() != s.realm) {
                    s.breakthroughReady = true;
                    p.sendMessage(Text.literal(
                            "Stage 9 peak reached! Fill Qi and press [V] for Orthodox Breakthrough (with catalyst) or Reckless Gamble.")
                            .formatted(Formatting.GOLD), true);
                }
            }
        }

        if (stateChanged || (p.age % 5 == 0 && (s.qi != prevQi || s.progress != prevProg))) {
            markDirty(p);
            sync(p);
        }
    }

    public static void attemptQinggongJump(ServerPlayerEntity player) {
        PlayerCultivationState s = get(player);
        if (player.isOnGround() || player.getAbilities().flying) {
            s.airJumpUsed = false;
            return;
        }
        if (s.realm.ordinal() < CultivationRealm.QI_CONDENSATION.ordinal()) {
            return;
        }
        if (s.airJumpUsed) {
            return;
        }
        float cost = 15f;
        if (s.qi < cost) {
            player.sendMessage(Text.literal("Not enough Qi for Qinggong jump.").formatted(Formatting.RED), true);
            return;
        }

        s.qi -= cost;
        s.airJumpUsed = true;
        player.fallDistance = 0f;

        Vec3d vel = player.getVelocity();
        player.setVelocity(vel.x, 0.72, vel.z);
        player.velocityModified = true;

        player.getWorld().playSound(
                null, player.getBlockPos(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 0.7f, 1.4f);
        markDirty(player);
        sync(player);
    }

    public static void attemptBreakthrough(ServerPlayerEntity p) {
        PlayerCultivationState s = get(p);
        CultivationRealm next = s.realm.next();
        boolean atMaxRealmAndStage = (next == s.realm && s.minorStage >= MinorStageHelper.MAX_STAGE);

        if (atMaxRealmAndStage) {
            p.sendMessage(Text.literal("Already at peak realm and stage.").formatted(Formatting.YELLOW), true);
            return;
        }
        if (!MinorStageHelper.canBreakthrough(s.progress, s.qi, s.realm.maxQi)) {
            if (s.progress < s.realm.requiredProgress) {
                p.sendMessage(Text.literal("Incomplete Stage " + s.minorStage + ": " + s.progress + "/" + s.realm.requiredProgress)
                        .formatted(Formatting.RED), true);
            } else {
                p.sendMessage(Text.literal(String.format("Qi must be full for breakthrough: %.0f/%.0f", s.qi, s.realm.maxQi))
                        .formatted(Formatting.RED), true);
            }
            return;
        }

        // Advance minor stage 1 -> 9 before major realm breakthrough
        if (s.minorStage < MinorStageHelper.MAX_STAGE) {
            s.setMinorStage(s.minorStage + 1);
            s.progress = 0;
            s.qi = s.realm.maxQi;
            if (s.minorStage == MinorStageHelper.MAX_STAGE && next != s.realm) {
                s.breakthroughReady = false;
            }
            markDirty(p);
            applyRealmAttributes(p, s.realm);
            sync(p);
            p.getWorld().playSound(null, p.getBlockPos(), SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.9f, 1.2f);
            p.sendMessage(Text.literal("Advanced to " + s.realm.title + " Stage " + s.minorStage + "/" + MinorStageHelper.MAX_STAGE + "!")
                    .formatted(Formatting.AQUA), true);
            return;
        }

        // Major Realm Breakthrough (from Stage 9)
        if (s.crippledMeridians) {
            p.sendMessage(Text.literal("Cannot break through while meridians are crippled!").formatted(Formatting.RED), true);
            return;
        }

        WuxiaConfig cfg = WuxiaConfig.get();
        if (next.isAscension() && !cfg.bypassAscensionQuests && cfg.ascensionQuestsRequired > 0) {
            if (s.ascensionQuestsCompleted < cfg.ascensionQuestsRequired) {
                p.sendMessage(Text.literal(
                        "Ascension side quests: " + s.ascensionQuestsCompleted + "/" + cfg.ascensionQuestsRequired)
                        .formatted(Formatting.LIGHT_PURPLE), true);
                return;
            }
        }

        if (!next.isAscension()) {
            boolean hasCatalyst = tryConsumeBreakthroughCatalyst(p, s, next);
            if (!hasCatalyst) {
                double bonus = (s.rootPurity / 100.0) * 0.10 + (s.innateBody == InnateBody.JADE_VESSEL ? 0.10 : 0.0);
                double chance = Math.min(0.85, cfg.forcedBreakthroughBaseChance + bonus);

                if (p.getRandom().nextDouble() >= chance) {
                    // Qi Deviation!
                    s.crippledMeridians = true;
                    s.breakthroughReady = false;
                    s.progress = 0;
                    s.setMinorStage(MinorStageHelper.MIN_STAGE);
                    s.qi = 0f;
                    markDirty(p);
                    applyRealmAttributes(p, s.realm);
                    sync(p);

                    p.setHealth(Math.max(2.0f, p.getHealth() * 0.25f));
                    p.getWorld().playSound(null, p.getBlockPos(), SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.PLAYERS, 1.0f, 0.7f);
                    p.sendMessage(Text.literal("QI DEVIATION! Reckless breakthrough failed without a catalyst—your meridians are crippled!")
                            .formatted(Formatting.DARK_RED, Formatting.BOLD), false);
                    return;
                }

                p.sendMessage(Text.literal("Miracle! You survived a reckless breakthrough against the heavens!")
                        .formatted(Formatting.GOLD, Formatting.BOLD), false);
            }
        }

        s.realm = next;
        s.setMinorStage(MinorStageHelper.MIN_STAGE);
        s.breakthroughReady = false;
        s.progress = 0;
        s.qi = s.realm.maxQi;
        markDirty(p);
        applyRealmAttributes(p, s.realm);
        sync(p);
        sendRealmInfo(p, true);
    }

    private static boolean tryConsumeBreakthroughCatalyst(ServerPlayerEntity p, PlayerCultivationState s, CultivationRealm target) {
        return switch (target) {
            case QI_CONDENSATION -> s.combatTrialKills >= 10
                    && consumeItem(p, Items.LAPIS_BLOCK, 1);
            case FOUNDATION_ESTABLISHMENT -> s.combatTrialKills >= 25
                    && consumeItem(p, Items.GOLDEN_APPLE, 1);
            case CORE_FORMATION -> s.combatTrialKills >= 50
                    && consumeItem(p, Items.HEART_OF_THE_SEA, 1);
            case NASCENT_SOUL -> s.combatTrialKills >= 80
                    && consumeItem(p, Items.NETHER_STAR, 1);
            case SOUL_TRANSFORMATION -> s.combatTrialKills >= 120
                    && hasItem(p, Items.DRAGON_BREATH, 1)
                    && hasItem(p, Items.END_CRYSTAL, 1)
                    && consumeItem(p, Items.DRAGON_BREATH, 1)
                    && consumeItem(p, Items.END_CRYSTAL, 1);
            default -> true;
        };
    }

    private static boolean hasItem(ServerPlayerEntity p, Item item, int count) {
        return p.getInventory().count(item) >= count;
    }

    private static boolean consumeItem(ServerPlayerEntity p, Item item, int count) {
        if (!hasItem(p, item, count)) return false;
        int remaining = count;
        for (int i = 0; i < p.getInventory().size() && remaining > 0; i++) {
            ItemStack stack = p.getInventory().getStack(i);
            if (stack.isOf(item)) {
                int take = Math.min(remaining, stack.getCount());
                stack.decrement(take);
                remaining -= take;
            }
        }
        return remaining == 0;
    }

    public static void performQiPalmStrike(ServerPlayerEntity p) {
        PlayerCultivationState s = get(p);
        float cost = s.realm.palmCost();
        if (s.palmCooldownTicks > 0) {
            p.sendMessage(Text.literal("Qi Palm Strike cooling down.").formatted(Formatting.GRAY), true);
            return;
        }
        if (s.qi < cost) {
            p.sendMessage(Text.literal("Not enough Qi (" + (int) cost + " needed).").formatted(Formatting.RED), true);
            return;
        }
        s.qi -= cost;
        s.palmCooldownTicks = WuxiaConfig.get().palmCooldownTicks;
        markDirty(p);
        sync(p);

        var look = p.getRotationVec(1.0f);
        var box = p.getBoundingBox().stretch(look.multiply(5.0)).expand(1.2);
        float dmg = s.realm.palmDamage() * s.innateBody.combatPowerMultiplier * (1.0f + (s.minorStage - 1) * 0.03f);
        var src = p.getDamageSources().playerAttack(p);
        for (var t : p.getWorld().getOtherEntities(p, box, e -> e.isAlive() && e.isAttackable())) {
            t.damage(src, dmg);
            t.addVelocity(look.x * 1.4, 0.35, look.z * 1.4);
            t.velocityModified = true;
        }
        p.getWorld().playSound(null, p.getBlockPos(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.0f, 0.8f);
        p.sendMessage(Text.literal("Qi Palm Strike! (" + (int) dmg + " dmg)").formatted(Formatting.AQUA), true);
    }

    public static void divineSense(ServerPlayerEntity player, int filterMode, String rawQuery) {
        PlayerCultivationState s = get(player);
        if (!s.realm.hasDivineSense()) {
            player.sendMessage(Text.literal("Divine Sense requires Foundation Establishment."), true);
            return;
        }
        if (s.senseCooldownTicks > 0) {
            player.sendMessage(Text.literal("Divine Sense is on cooldown."), true);
            return;
        }

        double radius;
        float cost;
        float cooldownMult;
        if (s.realm.ordinal() >= CultivationRealm.NASCENT_SOUL.ordinal()) {
            radius = 36.0;
            cost = 35f;
            cooldownMult = 0.85f;
        } else if (s.realm.ordinal() >= CultivationRealm.CORE_FORMATION.ordinal()) {
            radius = 24.0;
            cost = 40f;
            cooldownMult = 1.0f;
        } else {
            radius = 12.0;
            cost = 50f;
            cooldownMult = 1.5f;
        }

        if (s.qi < cost) {
            player.sendMessage(Text.literal("Not enough Qi for Divine Sense (" + (int) cost + " needed)."), true);
            return;
        }

        int duration = WuxiaConfig.get().senseDurationTicks;
        s.qi -= cost;
        s.senseCooldownTicks = Math.max(20, Math.round(WuxiaConfig.get().senseCooldownTicks * cooldownMult));
        int r = (int) Math.ceil(radius);
        double radiusSq = radius * radius;
        String query = rawQuery == null ? "" : rawQuery.trim().toLowerCase(Locale.ROOT);

        ServerWorld world = player.getServerWorld();

        Box box = player.getBoundingBox().expand(radius);
        List<LivingEntity> entities = world.getEntitiesByClass(
                LivingEntity.class, box, e -> e != player && e.isAlive());
        for (LivingEntity e : entities) {
            e.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, duration, 0, true, false));
        }

        List<DivineSenseResultPayload.Entry> matches = new ArrayList<>();
        BlockPos origin = player.getBlockPos();
        BlockPos.Mutable pos = new BlockPos.Mutable();

        int minChunkX = (origin.getX() - r) >> 4;
        int maxChunkX = (origin.getX() + r) >> 4;
        int minChunkZ = (origin.getZ() - r) >> 4;
        int maxChunkZ = (origin.getZ() + r) >> 4;
        int minY = Math.max(world.getBottomY(), origin.getY() - r);
        int maxY = Math.min(world.getTopY() - 1, origin.getY() + r);

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                WorldChunk chunk = world.getChunkManager().getWorldChunk(cx, cz, false);
                if (chunk == null) {
                    continue;
                }

                if (filterMode == CultivationActionPayload.FILTER_CONTAINERS) {
                    for (BlockEntity be : chunk.getBlockEntities().values()) {
                        if (be instanceof Inventory inv && be.getPos().getSquaredDistance(origin) <= radiusSq) {
                            int nonEmpty = 0;
                            for (int i = 0; i < inv.size(); i++) {
                                if (!inv.getStack(i).isEmpty()) nonEmpty++;
                            }
                            String name = be.getCachedState().getBlock().getName().getString() + " (" + nonEmpty + " stacks)";
                            matches.add(new DivineSenseResultPayload.Entry(be.getPos().toImmutable(), 0xFFA500, name));
                        }
                    }
                    continue;
                }

                int startX = Math.max(origin.getX() - r, cx << 4);
                int endX = Math.min(origin.getX() + r, (cx << 4) + 15);
                int startZ = Math.max(origin.getZ() - r, cz << 4);
                int endZ = Math.min(origin.getZ() + r, (cz << 4) + 15);

                for (int x = startX; x <= endX; x++) {
                    double dx = x - origin.getX();
                    double dxSq = dx * dx;
                    for (int z = startZ; z <= endZ; z++) {
                        double dz = z - origin.getZ();
                        double horizontalSq = dxSq + dz * dz;
                        if (horizontalSq > radiusSq) {
                            continue;
                        }

                        for (int y = minY; y <= maxY; y++) {
                            double dy = y - origin.getY();
                            if (horizontalSq + dy * dy > radiusSq) {
                                continue;
                            }
                            pos.set(x, y, z);
                            BlockState state = chunk.getBlockState(pos);
                            if (state.isAir()) {
                                continue;
                            }
                            DivineSenseResultPayload.Entry hit = evaluateBlock(world, pos, state, filterMode, query);
                            if (hit != null) {
                                matches.add(hit);
                            }
                        }
                    }
                }
            }
        }

        matches.sort(Comparator.comparingDouble(e -> e.pos().getSquaredDistance(origin)));
        if (matches.size() > 256) {
            matches = new ArrayList<>(matches.subList(0, 256));
        }

        ServerPlayNetworking.send(player, new DivineSenseResultPayload(duration, true, matches));

        player.sendMessage(Text.literal(
                "Divine Sense (" + (int) radius + "m): " + entities.size() + " entities, " + matches.size() + " targets detected."), true);
        markDirty(player);
        sync(player);
    }

    private static DivineSenseResultPayload.Entry evaluateBlock(
            ServerWorld world, BlockPos pos, BlockState state, int filterMode, String query) {

        if (filterMode == CultivationActionPayload.FILTER_CONTAINERS) {
            BlockEntity be = world.getBlockEntity(pos);
            if (be instanceof Inventory inv) {
                int nonEmpty = 0;
                for (int i = 0; i < inv.size(); i++) {
                    if (!inv.getStack(i).isEmpty()) nonEmpty++;
                }
                String name = state.getBlock().getName().getString() + " (" + nonEmpty + " stacks)";
                return new DivineSenseResultPayload.Entry(pos.toImmutable(), 0xFFA500, name);
            }
            return null;
        }

        if (filterMode == CultivationActionPayload.FILTER_QUERY) {
            if (query.isEmpty()) return null;

            Identifier blockId = Registries.BLOCK.getId(state.getBlock());
            if (blockId.toString().contains(query)) {
                return new DivineSenseResultPayload.Entry(
                        pos.toImmutable(), 0x00FFAA, state.getBlock().getName().getString());
            }

            BlockEntity be = world.getBlockEntity(pos);
            if (be instanceof Inventory inv) {
                for (int i = 0; i < inv.size(); i++) {
                    ItemStack stack = inv.getStack(i);
                    if (!stack.isEmpty()) {
                        Identifier itemId = Registries.ITEM.getId(stack.getItem());
                        if (itemId.toString().contains(query)) {
                            return new DivineSenseResultPayload.Entry(
                                    pos.toImmutable(), 0xFF55FF, "Container: " + stack.getName().getString());
                        }
                    }
                }
            }
            return null;
        }

        int color = getOreColor(state, filterMode == CultivationActionPayload.FILTER_VALUABLES);
        if (color != 0) {
            return new DivineSenseResultPayload.Entry(
                    pos.toImmutable(), color, state.getBlock().getName().getString());
        }
        return null;
    }

    private static int getOreColor(BlockState state, boolean valuablesOnly) {
        if (state.isIn(BlockTags.DIAMOND_ORES)) return 0x33EBFF;
        if (state.isIn(BlockTags.EMERALD_ORES)) return 0x17DD62;
        if (state.isIn(BlockTags.GOLD_ORES)) return 0xFFD700;
        if (valuablesOnly) return 0;

        if (state.isIn(BlockTags.IRON_ORES)) return 0xD8AF93;
        if (state.isIn(BlockTags.REDSTONE_ORES)) return 0xFF3333;
        if (state.isIn(BlockTags.LAPIS_ORES)) return 0x26619C;
        if (state.isIn(BlockTags.COPPER_ORES)) return 0xE77C56;
        if (state.isIn(BlockTags.COAL_ORES)) return 0x555555;
        return 0;
    }

    public static void applyRealmAttributes(ServerPlayerEntity p, CultivationRealm r) {
        PlayerCultivationState s = get(p);
        double stageHealthBonus = (s.minorStage - 1) * 1.0; // +0.5 heart per stage above 1
        setMod(p, EntityAttributes.GENERIC_MAX_HEALTH, H_ID, r.bonusHealth + stageHealthBonus);
        setMod(p, EntityAttributes.GENERIC_ATTACK_DAMAGE, A_ID, r.bonusAttack);
        setMod(p, EntityAttributes.GENERIC_MOVEMENT_SPEED, S_ID, r.bonusSpeed);

        int tier = r.ordinal();
        setMod(p, EntityAttributes.GENERIC_ARMOR, ARMOR_ID, tier * 3.0);
        setMod(p, EntityAttributes.GENERIC_ARMOR_TOUGHNESS, TOUGH_ID, tier * 1.5);
        setMod(p, EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, KB_ID, Math.min(0.9, tier * 0.1));
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    private static void setMod(ServerPlayerEntity p, RegistryEntry<EntityAttribute> a, Identifier id, double v) {
        EntityAttributeInstance inst = p.getAttributeInstance(a);
        if (inst == null) return;
        inst.removeModifier(id);
        if (v != 0.0) {
            inst.addPersistentModifier(new EntityAttributeModifier(id, v, EntityAttributeModifier.Operation.ADD_VALUE));
        }
    }

    private static void tickRealmEffectResistance(ServerPlayerEntity p, CultivationRealm r) {
        if (p.age % 10 != 0) return;
        int tier = r.ordinal();

        if (tier >= 4) {
            p.removeStatusEffect(StatusEffects.POISON);
        }
        if (tier >= 6) {
            p.removeStatusEffect(StatusEffects.WITHER);
        }

        if (tier >= 2) {
            shortenEffect(p, StatusEffects.SLOWNESS, 20);
            shortenEffect(p, StatusEffects.MINING_FATIGUE, 20);
            shortenEffect(p, StatusEffects.NAUSEA, 30);
        }
        if (tier >= 3) {
            shortenEffect(p, StatusEffects.BLINDNESS, 20);
            shortenEffect(p, StatusEffects.HUNGER, 20);
            shortenEffect(p, StatusEffects.WEAKNESS, 20);
        }
    }

    private static void shortenEffect(ServerPlayerEntity p, RegistryEntry<net.minecraft.entity.effect.StatusEffect> effect, int amount) {
        StatusEffectInstance inst = p.getStatusEffect(effect);
        if (inst == null) return;
        int remaining = inst.getDuration() - amount;
        p.removeStatusEffect(effect);
        if (remaining > 5) {
            p.addStatusEffect(new StatusEffectInstance(
                    effect, remaining, inst.getAmplifier(), inst.isAmbient(), inst.shouldShowParticles(), inst.shouldShowIcon()));
        }
    }
}
