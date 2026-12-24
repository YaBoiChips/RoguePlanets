package yaboichips.rogue_planets.common.items.tools;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolAction;
import org.jetbrains.annotations.Nullable;
import yaboichips.rogue_planets.common.items.LevelableItem;
import yaboichips.rogue_planets.common.items.augments.AugmentType;
import yaboichips.rogue_planets.common.items.augments.AugmentUtil;

import java.util.List;

/**
 * Starts out as a stone sword that wears out quickly, and levels into a much harder hitting, longer lasting one.
 * Like the pickaxe it never breaks: worn out, it hits no harder than a fist until it's repaired.
 */
public class PlaneteerSword extends SwordItem implements LevelableItem {
    private static final double BASE_DAMAGE = 5;
    private static final double DAMAGE_PER_LEVEL = 0.25; // 10 at level 20
    private static final int BASE_DURABILITY = 40;
    private static final double DURABILITY_GROWTH = 25; // over 20 levels, so 1000 at the top
    private static final double ATTACK_SPEED_MODIFIER = -2.4;

    public PlaneteerSword() {
        super(Tiers.STONE, 3, (float) ATTACK_SPEED_MODIFIER, new Properties());
    }

    public static boolean isWornOut(ItemStack stack) {
        return stack.getDamageValue() >= stack.getMaxDamage() - 1;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        if (slot != EquipmentSlot.MAINHAND) return ImmutableMultimap.of();
        ImmutableMultimap.Builder<Attribute, AttributeModifier> modifiers = ImmutableMultimap.builder();
        if (!isWornOut(stack)) {
            // The player's own 1 damage makes up the rest.
            double damage = BASE_DAMAGE + DAMAGE_PER_LEVEL * getLevel(stack) - 1;
            modifiers.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier",
                    damage, AttributeModifier.Operation.ADDITION));
        }
        modifiers.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier",
                ATTACK_SPEED_MODIFIER, AttributeModifier.Operation.ADDITION));
        return modifiers.build();
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        return (int) Math.round(BASE_DURABILITY * Math.pow(DURABILITY_GROWTH, getLevel(stack) / 20.0));
    }

    /** Right click abilities come from augments; see {@link SwordAbilities}. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || isWornOut(stack)) return InteractionResultHolder.pass(stack);
        if (SwordAbilities.use(player, stack)) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        return super.use(level, player, hand);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (isWornOut(stack)) return false;
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, net.minecraft.core.BlockPos pos, LivingEntity miner) {
        // Breaking a block wears it by 2, so stop before that can break it.
        if (stack.getDamageValue() >= stack.getMaxDamage() - 2) return false;
        return super.mineBlock(stack, level, state, pos, miner);
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ToolAction toolAction) {
        return !isWornOut(stack) && super.canPerformAction(stack, toolAction);
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> components, TooltipFlag flag) {
        components.add(Component.literal("Level " + getLevel(stack)));
        List<AugmentType> augments = AugmentUtil.getAugments(stack);
        if (augments.isEmpty()) {
            components.add(Component.literal("No augment installed"));
        }
        augments.forEach(augment -> components.add(Component.literal("Augment: " + augment.getDisplayName())));
        super.appendHoverText(stack, level, components, flag);
    }

    @Override
    public void levelUp(ItemStack stack) {
        setLevel(stack, getLevel(stack) + 1);
    }
}
