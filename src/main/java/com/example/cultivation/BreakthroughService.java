package com.example.cultivation;

import com.example.advancement.WuxiaAdvancements;
import com.example.config.WuxiaConfig;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class BreakthroughService {
    private BreakthroughService() {}

    public static void attempt(ServerPlayerEntity p) {
        PlayerCultivationState s = CultivationManager.get(p);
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
            CultivationManager.markDirty(p);
            CultivationManager.applyRealmAttributes(p, s.realm);
            CultivationManager.sync(p);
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
                    CultivationManager.markDirty(p);
                    CultivationManager.applyRealmAttributes(p, s.realm);
                    CultivationManager.sync(p);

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
        WuxiaAdvancements.grantRealm(p, s.realm);
        s.setMinorStage(MinorStageHelper.MIN_STAGE);
        s.breakthroughReady = false;
        s.progress = 0;
        s.qi = s.realm.maxQi;
        CultivationManager.markDirty(p);
        CultivationManager.applyRealmAttributes(p, s.realm);
        CultivationManager.sync(p);
        CultivationManager.sendRealmInfo(p, true);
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
}
