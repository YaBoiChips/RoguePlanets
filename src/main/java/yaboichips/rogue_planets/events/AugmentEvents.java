package yaboichips.rogue_planets.events;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.MissingMappingsEvent;
import yaboichips.rogue_planets.RoguePlanets;
import yaboichips.rogue_planets.common.items.augments.AugmentType;
import yaboichips.rogue_planets.common.items.augments.AugmentUtil;
import yaboichips.rogue_planets.common.items.tools.PlaneteerSword;
import yaboichips.rogue_planets.core.RPItems;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Central home for every augment's gameplay effect, bar the sword's right click abilities. Effects are
 * driven off whatever is actually worn/held (vanilla equipment slots), not off the Augmentor's storage
 * containers - the Augmentor is just where you install them.
 */
@Mod.EventBusSubscriber(modid = RoguePlanets.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class AugmentEvents {
    private static final int MAX_VEIN_BLOCKS = 32;
    private static final int AUTO_FEED_CHECK_INTERVAL = 20;
    private static final int AUTO_FEED_HUNGER_THRESHOLD = 16; // 20 max, "down 2 bars" = 4 points
    private static final float VAMPIRE_DAMAGE_PER_HEART = 8; // 4 hearts dealt heal 1

    private static final UUID STEP_UP_MODIFIER = UUID.fromString("6a1f0c3e-5a1b-4a55-9d1e-0b9d4f7c2a11");
    private static final UUID GRAVITY_MODIFIER = UUID.fromString("9c4e7b12-3f68-4d0a-8a3b-61d2c5e9b704");

    private static final Map<UUID, Integer> autoFeedTimers = new HashMap<>();
    // Who has spent their second jump and not come down yet.
    private static final Set<UUID> doubleJumped = new HashSet<>();
    // What each player's vampire sword has dealt towards the next heart.
    private static final Map<UUID, Float> vampireDamage = new HashMap<>();

    /** Each ability used to be its own item; those left in old worlds become blank augments. */
    @SubscribeEvent
    public static void onMissingMappings(MissingMappingsEvent event) {
        for (MissingMappingsEvent.Mapping<Item> mapping : event.getMappings(Registries.ITEM, RoguePlanets.MODID)) {
            if (mapping.getKey().getPath().startsWith("augment_")) {
                mapping.remap(RPItems.AUGMENT.get());
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (event.side.isClient()) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        if (!player.isAlive()) return;
        if (player.onGround()) doubleJumped.remove(player.getUUID());

        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        ItemStack legs = player.getItemBySlot(EquipmentSlot.LEGS);
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);

        // Players move themselves on the client, so these have to be attributes, which the client is told about.
        setModifier(player, ForgeMod.STEP_HEIGHT_ADDITION.get(), STEP_UP_MODIFIER, "Step Up augment",
                0.4, AttributeModifier.Operation.ADDITION, AugmentUtil.hasAugment(boots, AugmentType.STEP_UP));
        setModifier(player, ForgeMod.ENTITY_GRAVITY.get(), GRAVITY_MODIFIER, "Lower Gravity augment",
                -0.4, AttributeModifier.Operation.MULTIPLY_TOTAL, AugmentUtil.hasAugment(boots, AugmentType.LOWER_GRAVITY));

        if (AugmentUtil.hasAugment(helmet, AugmentType.NIGHT_VISION)) {
            // The screen flashes when night vision has under 200 ticks left, so never let it get that low.
            giveHiddenEffect(player, MobEffects.NIGHT_VISION, 400);
        }

        if (AugmentUtil.hasAugment(legs, AugmentType.SPEED)) {
            giveHiddenEffect(player, MobEffects.MOVEMENT_SPEED, 220);
        }

        if (AugmentUtil.hasAugment(legs, AugmentType.AUTO_FEED)) {
            handleAutoFeed(player);
        }
    }

    private static void setModifier(ServerPlayer player, Attribute attribute, UUID id, String name,
                                    double amount, AttributeModifier.Operation operation, boolean wanted) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        boolean present = instance.getModifier(id) != null;
        if (wanted && !present) {
            instance.addTransientModifier(new AttributeModifier(id, name, amount, operation));
        } else if (!wanted && present) {
            instance.removeModifier(id);
        }
    }

    /** Spends this airtime's second jump, if there is one left to spend. */
    public static boolean useDoubleJump(ServerPlayer player) {
        return doubleJumped.add(player.getUUID());
    }

    private static void giveHiddenEffect(ServerPlayer player, MobEffect effect, int minDuration) {
        MobEffectInstance current = player.getEffect(effect);
        if (current == null || current.getDuration() < minDuration - 20) {
            player.addEffect(new MobEffectInstance(effect, minDuration, 0, true, false, false));
        }
    }

    private static void handleAutoFeed(ServerPlayer player) {
        int ticks = autoFeedTimers.merge(player.getUUID(), 1, Integer::sum);
        if (ticks < AUTO_FEED_CHECK_INTERVAL) return;
        autoFeedTimers.put(player.getUUID(), 0);

        if (player.getFoodData().getFoodLevel() > AUTO_FEED_HUNGER_THRESHOLD) return;
        if (player.getRandom().nextInt(3) != 0) return;

        for (ItemStack stack : player.getInventory().items) {
            if (!stack.getItem().isEdible()) continue;
            FoodProperties food = stack.getFoodProperties(player);
            if (food == null) continue;
            player.getFoodData().eat(food.getNutrition(), food.getSaturationModifier());
            stack.shrink(1);
            break;
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        autoFeedTimers.remove(event.getEntity().getUUID());
        doubleJumped.remove(event.getEntity().getUUID());
        vampireDamage.remove(event.getEntity().getUUID());
    }

    // Last, so it goes by the damage that really lands, after armor and anything else.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamageDealt(LivingDamageEvent event) {
        // Only the sword's own blows: thorns and the like name the player too.
        if (!event.getSource().is(DamageTypes.PLAYER_ATTACK)) return;
        if (!(event.getSource().getDirectEntity() instanceof ServerPlayer player)) return;
        ItemStack sword = player.getMainHandItem();
        if (!AugmentUtil.hasAugment(sword, AugmentType.VAMPIRE) || PlaneteerSword.isWornOut(sword)) return;

        float dealt = Math.min(event.getAmount(), event.getEntity().getHealth());
        float total = vampireDamage.getOrDefault(player.getUUID(), 0F) + dealt;
        int hearts = (int) (total / VAMPIRE_DAMAGE_PER_HEART);
        if (hearts > 0) player.heal(hearts * 2);
        vampireDamage.put(player.getUUID(), total - hearts * VAMPIRE_DAMAGE_PER_HEART);
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        doubleJumped.remove(player.getUUID());
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        if (AugmentUtil.hasAugment(boots, AugmentType.LOWER_GRAVITY)) {
            event.setDamageMultiplier(event.getDamageMultiplier() * 0.3F);
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!AugmentUtil.hasAugment(chest, AugmentType.THORNS)) return;
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != player) {
            attacker.hurt(player.damageSources().thorns(player), 2.0F);
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        Player player = event.getPlayer();
        if (player == null) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;

        ItemStack tool = player.getMainHandItem();
        if (!AugmentUtil.hasAugment(tool, AugmentType.VEIN_MINING)) return;

        BlockState originalState = event.getState();
        if (!isVeinable(originalState)) return;

        Block block = originalState.getBlock();
        BlockPos origin = event.getPos();
        Set<BlockPos> vein = floodFill(level, origin, block, MAX_VEIN_BLOCKS);
        vein.remove(origin);

        for (BlockPos pos : vein) {
            if (level.getBlockState(pos).getBlock() != block) continue;
            // Leave room to wear it once more for the block being mined by hand, so it never breaks.
            if (tool.isDamageableItem() && tool.getDamageValue() >= tool.getMaxDamage() - 2) break;
            level.destroyBlock(pos, true, player);
            if (tool.isDamageableItem()) {
                tool.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(EquipmentSlot.MAINHAND));
            }
        }
    }

    private static boolean isVeinable(BlockState state) {
        if (state.is(Tags.Blocks.ORES)) return true;
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        return id != null && id.getPath().contains("ore");
    }

    private static Set<BlockPos> floodFill(ServerLevel level, BlockPos origin, Block block, int max) {
        Set<BlockPos> visited = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        visited.add(origin);
        queue.add(origin);

        while (!queue.isEmpty() && visited.size() < max) {
            BlockPos current = queue.poll();
            for (Direction direction : Direction.values()) {
                BlockPos next = current.relative(direction);
                if (visited.contains(next)) continue;
                if (level.getBlockState(next).getBlock() == block) {
                    visited.add(next);
                    queue.add(next);
                    if (visited.size() >= max) break;
                }
            }
        }
        return visited;
    }
}
