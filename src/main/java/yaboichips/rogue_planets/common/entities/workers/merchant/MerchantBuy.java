package yaboichips.rogue_planets.common.entities.workers.merchant;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import yaboichips.rogue_planets.core.RPItems;

import java.util.ArrayList;
import java.util.List;

public record MerchantBuy(ItemStack item, int price){
    public static final List<MerchantBuy> BUYS = new ArrayList<>();

    // A camp or house only holds one crystal, so they beat the gems. The rarer and stronger, the more.
    public static final MerchantBuy CHLOROSYNTH = register(new MerchantBuy(RPItems.CHLOROSYNTH.get().getDefaultInstance(), 150));
    public static final MerchantBuy ELECTRYTE = register(new MerchantBuy(RPItems.ELECTRYTE.get().getDefaultInstance(), 100));
    public static final MerchantBuy AZURIUM = register(new MerchantBuy(RPItems.AZURIUM.get().getDefaultInstance(), 80));
    public static final MerchantBuy PYROLITH = register(new MerchantBuy(RPItems.PYROLITH.get().getDefaultInstance(), 60));
    public static final MerchantBuy RUBY = register(new MerchantBuy(RPItems.RUBY.get().getDefaultInstance(), 50));
    public static final MerchantBuy SAPPHIRE = register(new MerchantBuy(RPItems.SAPPHIRE.get().getDefaultInstance(), 40));
    public static final MerchantBuy OPAL = register(new MerchantBuy(RPItems.OPAL.get().getDefaultInstance(), 30));
    public static final MerchantBuy THALLIUM_DUST = register(new MerchantBuy(RPItems.THALLIUM_DUST.get().getDefaultInstance(), 30));
    public static final MerchantBuy TOPAZ = register(new MerchantBuy(RPItems.TOPAZ.get().getDefaultInstance(), 20));
    public static final MerchantBuy ONYX = register(new MerchantBuy(RPItems.ONYX.get().getDefaultInstance(), 10));
    public static final MerchantBuy PYRITE = register(new MerchantBuy(RPItems.PYRITE.get().getDefaultInstance(), 5));
    public static final MerchantBuy AMBER = register(new MerchantBuy(RPItems.AMBER.get().getDefaultInstance(), 2));
    public static final MerchantBuy QUARTZINE = register(new MerchantBuy(RPItems.QUARTZINE.get().getDefaultInstance(), 1));
    public static final MerchantBuy SPACE_TORCH = register(new MerchantBuy(RPItems.SPACE_TORCH.get().getDefaultInstance(), 1));
    public static final MerchantBuy JERKY = register(new MerchantBuy(RPItems.JERKY.get().getDefaultInstance(), 1));
    public static final MerchantBuy COBBLESTONE = register(new MerchantBuy(Items.COBBLESTONE.getDefaultInstance(), 0));
    public static final MerchantBuy DEEPSLATE = register(new MerchantBuy(Items.COBBLED_DEEPSLATE.getDefaultInstance(), 0));

    public static final MerchantBuy CYCLOPS_EYE = register(new MerchantBuy(RPItems.CYCLOPS_EYE.get().getDefaultInstance(), 10));
    public static final MerchantBuy ALIEN_HEART = register(new MerchantBuy(RPItems.ALIEN_HEART.get().getDefaultInstance(), 5));


    public static MerchantBuy register(MerchantBuy sale) {
        BUYS.add(sale);
        return sale;
    }

    /** What one of these sells for, or -1 if it can't be sold at all. */
    public static int priceOf(Item item) {
        for (MerchantBuy buy : BUYS) {
            if (buy.item().is(item)) {
                return buy.price();
            }
        }
        return -1;
    }
}
