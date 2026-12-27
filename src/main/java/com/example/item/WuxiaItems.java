package com.example.item;

import com.example.WuxiaCultivation;
import com.example.advancement.WuxiaAdvancements;
import com.example.cultivation.CultivationManager;
import com.example.cultivation.CultivationRealm;
import com.example.cultivation.PlayerCultivationState;
import java.util.List;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

public final class WuxiaItems {
    public static final Item MORTAL_BEAST_CORE = register("mortal_beast_core",
            new MonsterCoreItem(new Item.Settings(), 1, 60f, 80, CultivationRealm.QI_CONDENSATION));
    public static final Item SPIRIT_BEAST_CORE = register("spirit_beast_core",
            new MonsterCoreItem(new Item.Settings(), 2, 180f, 220, CultivationRealm.FOUNDATION_ESTABLISHMENT));
    public static final Item EARTH_BEAST_CORE = register("earth_beast_core",
            new MonsterCoreItem(new Item.Settings(), 3, 450f, 550, CultivationRealm.CORE_FORMATION));
    public static final Item HEAVENLY_BEAST_CORE = register("heavenly_beast_core",
            new MonsterCoreItem(new Item.Settings(), 4, 1200f, 1500, CultivationRealm.SOUL_TRANSFORMATION));

    public static final Item RESTORATION_PILL = register("restoration_pill",
            new RestorationPillItem(new Item.Settings().maxCount(16)));

    private WuxiaItems() {}

    private static Item register(String name, Item item) {
        return Registry.register(Registries.ITEM, Identifier.of(WuxiaCultivation.MOD_ID, name), item);
    }

    public static void registerAll() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(entries -> {
            entries.add(MORTAL_BEAST_CORE);
            entries.add(SPIRIT_BEAST_CORE);
            entries.add(EARTH_BEAST_CORE);
            entries.add(HEAVENLY_BEAST_CORE);
            entries.add(RESTORATION_PILL);
        });
    }

    public static Item coreForRealm(CultivationRealm realm) {
        return switch (realm) {
            case MORTAL, QI_CONDENSATION -> MORTAL_BEAST_CORE;
            case FOUNDATION_ESTABLISHMENT -> SPIRIT_BEAST_CORE;
            case CORE_FORMATION -> EARTH_BEAST_CORE;
            default -> HEAVENLY_BEAST_CORE;
        };
    }

    public static class MonsterCoreItem extends Item {
        private final int tier;
        private final float qiGain;
        private final int progressGain;
        private final CultivationRealm idealMaxRealm;

        public MonsterCoreItem(Settings settings, int tier, float qiGain, int progressGain, CultivationRealm idealMaxRealm) {
            super(settings);
            this.tier = tier;
            this.qiGain = qiGain;
            this.progressGain = progressGain;
            this.idealMaxRealm = idealMaxRealm;
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (!world.isClient && user instanceof ServerPlayerEntity player) {
                PlayerCultivationState s = CultivationManager.get(player);

                if (s.crippledMeridians) {
                    player.sendMessage(Text.literal("Your meridians are crippled! Consume a Restoration Pill first.")
                            .formatted(Formatting.RED), true);
                    return TypedActionResult.fail(stack);
                }

                // Diminishing returns if farming cores far below your current realm
                int realmGap = Math.max(0, s.realm.ordinal() - idealMaxRealm.ordinal());
                float efficiency = realmGap == 0 ? 1.0f : (realmGap == 1 ? 0.35f : 0.10f);

                int actualProgress = Math.max(5, Math.round(progressGain * efficiency));
                float actualQi = qiGain * efficiency;

                s.qi = Math.min(s.realm.maxQi, s.qi + actualQi);
                s.progress = Math.min(s.realm.requiredProgress, s.progress + actualProgress);

                if (!player.isCreative()) {
                    stack.decrement(1);
                }

                CultivationManager.markDirty(player);
                CultivationManager.sync(player);
                world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.8f, 1.35f);
                player.sendMessage(Text.literal("Absorbed Tier " + tier + " Core: +" + actualProgress + " Progress, +" + (int) actualQi + " Qi")
                        .formatted(Formatting.AQUA), true);
            }
            return TypedActionResult.success(stack, world.isClient);
        }

        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
            tooltip.add(Text.literal("Tier " + tier + " Monster Core (Best up to " + idealMaxRealm.title + ")")
                    .formatted(Formatting.GRAY));
            tooltip.add(Text.literal("Right-click to refine +" + progressGain + " Progress & +" + (int) qiGain + " Qi")
                    .formatted(Formatting.AQUA));
        }
    }

    public static class RestorationPillItem extends Item {
        public RestorationPillItem(Settings settings) {
            super(settings);
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (!world.isClient && user instanceof ServerPlayerEntity player) {
                PlayerCultivationState s = CultivationManager.get(player);
                if (!s.crippledMeridians) {
                    player.sendMessage(Text.literal("Your meridians are already intact.").formatted(Formatting.YELLOW), true);
                    return TypedActionResult.fail(stack);
                }

                s.crippledMeridians = false;
                WuxiaAdvancements.grant(player, "qi_deviation_recovery", "restored");
                s.qi = Math.max(s.qi, s.realm.maxQi * 0.25f);
                if (!player.isCreative()) {
                    stack.decrement(1);
                }

                CultivationManager.markDirty(player);
                CultivationManager.sync(player);
                world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.9f, 1.2f);
                player.sendMessage(Text.literal("Your crippled meridians have been restored!")
                        .formatted(Formatting.GREEN, Formatting.BOLD), false);
            }
            return TypedActionResult.success(stack, world.isClient);
        }

        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
            tooltip.add(Text.literal("Repairs meridians shattered by Qi Deviation.")
                    .formatted(Formatting.LIGHT_PURPLE));
        }
    }
}
