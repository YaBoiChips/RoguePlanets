package yaboichips.rogue_planets.common.entities.workers.merchant;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import yaboichips.rogue_planets.core.RPItems;

import java.util.ArrayList;
import java.util.List;

public record MerchantSales(ItemStack item, int price, Category category) {

    /** The shop tabs. A sale shows up on the tab it is registered with. */
    public enum Category {
        FOOD("Food"),
        COMBAT("Combat"),
        MOBILITY("Mobility"),
        UTILITY("Utility");

        private final String title;

        Category(String title) {
            this.title = title;
        }

        public String getTitle() {
            return title;
        }
    }

    public static final List<MerchantSales> SALES = new ArrayList<>();

    //FOOD
    public static final MerchantSales POWDERED_NUTRIENT = register(new MerchantSales(RPItems.POWDERED_NUTRIENT.get().getDefaultInstance(), 2, Category.FOOD));
    public static final MerchantSales DRIED_FRUIT = register(new MerchantSales(RPItems.DRIED_FRUIT.get().getDefaultInstance(), 4, Category.FOOD));
    public static final MerchantSales GRANOLA = register(new MerchantSales(RPItems.GRANOLA.get().getDefaultInstance(), 6, Category.FOOD));
    public static final MerchantSales JERKY = register(new MerchantSales(RPItems.JERKY.get().getDefaultInstance(), 8, Category.FOOD));
    public static final MerchantSales GOOBERS_DELIGHT = register(new MerchantSales(RPItems.GOOBERS_DELIGHT.get().getDefaultInstance(), 15, Category.FOOD));

    public static final MerchantSales STONE_SWORD = register(new MerchantSales(Items.STONE_SWORD.getDefaultInstance(), 10, Category.COMBAT));
    public static final MerchantSales SWORD = register(new MerchantSales(RPItems.PLANETEER_SWORD.get().getDefaultInstance(), 0, Category.COMBAT));

    public static final MerchantSales PICKAXE = register(new MerchantSales(RPItems.PLANETEER_PICKAXE.get().getDefaultInstance(), 0, Category.UTILITY));
    public static final MerchantSales SPACE_TORCH = register(new MerchantSales(RPItems.SPACE_TORCH.get().getDefaultInstance(), 2, Category.UTILITY));

    public static final MerchantSales ROPE = register(new MerchantSales(RPItems.ROPE.get().getDefaultInstance(), 2, Category.MOBILITY));
    public static final MerchantSales PORTAPLATFORM = register(new MerchantSales(RPItems.PORTAPLATFORM.get().getDefaultInstance(), 20, Category.MOBILITY));
    public static final MerchantSales ENDERPEARL = register(new MerchantSales(Items.ENDER_PEARL.getDefaultInstance(), 100, Category.MOBILITY));


    public static MerchantSales register(MerchantSales sale) {
        SALES.add(sale);
        return sale;
    }

    /** Whether the shop stocks this item. */
    public static boolean sells(ItemStack stack) {
        return SALES.stream().anyMatch(sale -> stack.is(sale.item().getItem()));
    }

    /** What favorites are saved as, so reordering the list above doesn't shuffle them. */
    public String id() {
        return String.valueOf(ForgeRegistries.ITEMS.getKey(item.getItem()));
    }
}
