package yaboichips.rogue_planets.common.items.augments;

import net.minecraft.world.item.ItemStack;
import yaboichips.rogue_planets.common.containers.SaveableSimpleContainer;

/**
 * Backing storage for the Pockets augment: contents live directly inside the owning item's own
 * NBT, so they travel with it (equip/unequip, inventory moves, even drops) just like a bundle.
 */
public class PocketsContainer extends SaveableSimpleContainer {
    private static final String TAG = "Pockets";
    private final ItemStack owner;
    // Filling the slots counts as a change, which mustn't write a half-read list back over the item.
    private boolean loading;

    public PocketsContainer(ItemStack owner, int size) {
        super(size);
        this.owner = owner;
        if (owner.hasTag() && owner.getTag().contains(TAG)) {
            loading = true;
            fromTag(owner.getTag().getList(TAG, 10));
            loading = false;
        }
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (!loading) {
            owner.getOrCreateTag().put(TAG, createTag());
        }
    }
}
