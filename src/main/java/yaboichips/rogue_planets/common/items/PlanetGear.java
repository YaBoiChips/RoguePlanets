package yaboichips.rogue_planets.common.items;

import net.minecraft.world.item.ItemStack;
import yaboichips.rogue_planets.core.RPItems;

/**
 * The pickaxe, sword and suit pieces. Unlike everything else taken to a planet, they are never used up:
 * the originals stay in storage and a copy goes on each trip.
 */
public final class PlanetGear {

    private PlanetGear() {
    }

    public static boolean isGear(ItemStack stack) {
        return stack.is(RPItems.PLANETEER_PICKAXE.get()) || stack.is(RPItems.PLANETEER_SWORD.get())
                || stack.getItem() instanceof ExplorerSuit;
    }
}
