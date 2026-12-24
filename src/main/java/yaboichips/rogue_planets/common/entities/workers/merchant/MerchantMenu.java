package yaboichips.rogue_planets.common.entities.workers.merchant;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import yaboichips.rogue_planets.capabilties.player.PlayerDataUtils;
import yaboichips.rogue_planets.common.items.PlanetGear;
import yaboichips.rogue_planets.core.RPItems;
import yaboichips.rogue_planets.core.RPMenus;

import java.util.HashSet;
import java.util.Set;

public class MerchantMenu extends AbstractContainerMenu {

    private static final int INVENTORY_SLOTS = 36;

    // Where purchases go. It isn't shown.
    private final SimpleContainer container;
    // Item ids. On the server this is the player's saved set, so changes to it persist.
    private final Set<String> favorites;
    // How many of each sale's item are waiting for the next trip.
    private final DataSlot[] packed = new DataSlot[MerchantSales.SALES.size()];

    public Player player;


    public MerchantMenu(int id, Inventory playerInventory, SimpleContainer container, Set<String> favorites) {
        super(RPMenus.MERCHANT_MENU.get(), id);
        this.container = container;
        this.favorites = favorites;
        this.player = playerInventory.player;
        for (int i = 0; i < packed.length; i++) {
            Item item = MerchantSales.SALES.get(i).item().getItem();
            packed[i] = addDataSlot(!(this.player instanceof ServerPlayer) ? DataSlot.standalone() : new DataSlot() {
                @Override
                public int get() {
                    return container.countItem(item);
                }

                @Override
                public void set(int value) {
                }
            });
        }
    }

    public int getPacked(int sale) {
        return packed[sale].get();
    }

    public MerchantMenu(int i, Inventory inventory, FriendlyByteBuf buf) {
        this(i, inventory, new SimpleContainer(INVENTORY_SLOTS), buf.readCollection(HashSet::new, FriendlyByteBuf::readUtf));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    // Button ids travel as a single byte, two per sale: buy and favorite.
    public static int buyButton(int sale) {
        return sale * 2;
    }

    public static int favoriteButton(int sale) {
        return sale * 2 + 1;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        int index = id / 2;
        if (id < 0 || index >= MerchantSales.SALES.size()) return false;
        MerchantSales sale = MerchantSales.SALES.get(index);
        if (id == favoriteButton(index)) {
            toggleFavorite(sale);
        } else if (player instanceof ServerPlayer serverPlayer) {
            purchase(serverPlayer, sale);
        }
        return true;
    }

    public boolean isFavorite(MerchantSales sale) {
        return favorites.contains(sale.id());
    }

    private void toggleFavorite(MerchantSales sale) {
        if (!favorites.remove(sale.id())) {
            favorites.add(sale.id());
        }
    }

    private void purchase(ServerPlayer player, MerchantSales sale) {
        ItemStack stack = sale.item().copy();
        boolean gear = PlanetGear.isGear(stack);
        if (gear && container.hasAnyOf(Set.of(stack.getItem()))) {
            String name = stack.is(RPItems.PLANETEER_SWORD.get()) ? "sword" : "pickaxe";
            player.sendSystemMessage(Component.literal("You already have a " + name));
            return;
        }
        int missing = sale.price() - PlayerDataUtils.getCredits(player);
        if (missing > 0) {
            player.sendSystemMessage(Component.literal("You need " + missing + " more Credits"));
            return;
        }
        if (!container.canAddItem(stack)) {
            player.sendSystemMessage(Component.literal("Your planet inventory is full"));
            return;
        }
        this.container.addItem(stack);
        PlayerDataUtils.subCredits(player, sale.price());
        if (gear) {
            player.sendSystemMessage(Component.literal("Don't Lose this one u BOZO"));
        }
    }
}
