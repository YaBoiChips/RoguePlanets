package yaboichips.rogue_planets.common.items.crystals;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class Electryte extends Item {

    public Electryte() {
        super(new Properties());
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // Only the server moves the ring, so that everyone nearby sees the same one.
        if (level instanceof ServerLevel serverLevel) {
            CrystalRing.spread(serverLevel, player, ParticleTypes.ELECTRIC_SPARK, target -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 40, false, false)));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30 * 20, 2));
        }
        player.getCooldowns().addCooldown(stack.getItem(), 30 * 20);
        stack.shrink(1);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
