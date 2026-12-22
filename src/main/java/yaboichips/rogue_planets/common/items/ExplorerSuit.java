package yaboichips.rogue_planets.common.items;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import yaboichips.rogue_planets.common.items.augments.AugmentType;
import yaboichips.rogue_planets.common.items.augments.AugmentUtil;

import java.util.List;

public class ExplorerSuit extends ArmorItem implements LevelableItem{

    public ExplorerSuit(ArmorMaterial p_40386_, Type p_266831_, Properties p_40388_) {
        super(p_40386_, p_266831_, p_40388_);
    }

    public void levelUp(ItemStack stack) {
        setLevel(stack, getLevel(stack) + 1);
        CompoundTag tag = stack.getTag();
        tag.putInt("Level", getLevel(stack));
        stack.setTag(tag);
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        return (int) Math.round(super.getMaxDamage(stack) * Math.pow(1 + 0.08, getLevel(stack)));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level p_41422_, List<Component> components, TooltipFlag p_41424_) {
        if (stack.getItem() instanceof LevelableItem) {
            components.add(Component.literal("Level " + stack.getTag().getInt("Level")));
        }
        List<AugmentType> augments = AugmentUtil.getAugments(stack);
        if (augments.isEmpty()) {
            components.add(Component.literal("No augment installed"));
        }
        augments.forEach(augment -> components.add(Component.literal("Augment: " + augment.getDisplayName())));
        super.appendHoverText(stack, p_41422_, components, p_41424_);
    }
}
