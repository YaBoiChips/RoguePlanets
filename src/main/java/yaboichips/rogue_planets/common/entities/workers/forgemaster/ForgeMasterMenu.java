package yaboichips.rogue_planets.common.entities.workers.forgemaster;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import yaboichips.rogue_planets.capabilties.player.PlayerDataUtils;
import yaboichips.rogue_planets.common.entities.workers.GearMenu;
import yaboichips.rogue_planets.common.items.LevelableItem;
import yaboichips.rogue_planets.common.items.augments.AugmentTarget;
import yaboichips.rogue_planets.core.RPMenus;

/** One button per piece of gear; pressing it buys that piece's next level. */
public class ForgeMasterMenu extends GearMenu {
    public static final int MAX_LEVEL = 20;
    public static final int ROWS_X = 5;
    public static final int ROWS_Y = 20;
    public static final int ROW_HEIGHT = 22;
    public static final int ROW_SPACING = 24;

    public ForgeMasterMenu(int id, Inventory playerInventory, Container inventory, Container armor) {
        this(id, playerInventory, gearIn(inventory, armor));
    }

    private ForgeMasterMenu(int id, Inventory playerInventory, Container gear) {
        super(RPMenus.FORGE_MASTER_MENU.get(), id, playerInventory);
        for (AugmentTarget target : AugmentTarget.values()) {
            addGearSlot(gear, target, ROWS_X + 3, ROWS_Y + target.ordinal() * ROW_SPACING + 3, () -> true);
        }
    }

    public ForgeMasterMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id, inventory, emptyGear());
    }

    /** Levels up the piece whose {@link AugmentTarget} ordinal is {@code id}. */
    @Override
    public boolean clickMenuButton(Player clicker, int id) {
        if (!(clicker instanceof ServerPlayer serverPlayer) || id < 0 || id >= AugmentTarget.values().length) return false;
        ItemStack stack = getGear(AugmentTarget.values()[id]);
        if (!(stack.getItem() instanceof LevelableItem levelable)) return false;

        if (levelable.getLevel(stack) >= MAX_LEVEL) {
            serverPlayer.sendSystemMessage(Component.literal("Item is Max Level"));
            return false;
        }
        int cost = levelable.getLevelUpCost(stack);
        int missing = cost - PlayerDataUtils.getCredits(serverPlayer);
        if (missing > 0) {
            serverPlayer.sendSystemMessage(Component.literal("You need " + missing + " more Credits"));
            return false;
        }
        levelable.levelUp(stack);
        stack.setDamageValue(0);
        PlayerDataUtils.subCredits(serverPlayer, cost);
        levelable.setLevelUpCost(stack, 50 * levelable.getLevel(stack));
        return true;
    }
}
