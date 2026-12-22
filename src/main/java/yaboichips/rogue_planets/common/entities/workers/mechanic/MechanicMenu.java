package yaboichips.rogue_planets.common.entities.workers.mechanic;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import yaboichips.rogue_planets.capabilties.player.PlayerDataUtils;
import yaboichips.rogue_planets.common.entities.goober.GooberData;
import yaboichips.rogue_planets.common.entities.goober.GooberUpgrade;
import yaboichips.rogue_planets.core.RPMenus;

/** No item slots: it only tracks the level of each upgrade path and sells the next one. */
public class MechanicMenu extends AbstractContainerMenu {

    private final DataSlot[] levels = new DataSlot[GooberUpgrade.values().length];
    @Nullable
    private final GooberData data;
    @Nullable
    private final Mechanic mechanic;

    public MechanicMenu(int id, Inventory playerInventory, @Nullable GooberData data, @Nullable Mechanic mechanic) {
        super(RPMenus.MECHANIC_MENU.get(), id);
        this.data = data;
        this.mechanic = mechanic;
        for (GooberUpgrade upgrade : GooberUpgrade.values()) {
            levels[upgrade.ordinal()] = addDataSlot(data == null ? DataSlot.standalone() : new DataSlot() {
                @Override
                public int get() {
                    return data.getLevel(upgrade);
                }

                @Override
                public void set(int value) {
                    data.setLevel(upgrade, value);
                }
            });
        }
    }

    public MechanicMenu(int id, Inventory playerInventory, FriendlyByteBuf buf) {
        this(id, playerInventory, (GooberData) null, null);
    }

    public int getLevel(GooberUpgrade upgrade) {
        return levels[upgrade.ordinal()].get();
    }

    /** Buys the next level of the path whose ordinal is {@code id}. Runs on the server. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (data == null || !(player instanceof ServerPlayer serverPlayer)) return false;
        if (id < 0 || id >= GooberUpgrade.values().length) return false;

        GooberUpgrade upgrade = GooberUpgrade.values()[id];
        int level = data.getLevel(upgrade);
        if (level >= upgrade.getMaxLevel()) return false;

        int cost = upgrade.getCost(level);
        int credits = PlayerDataUtils.getCredits(serverPlayer);
        if (credits < cost) {
            serverPlayer.sendSystemMessage(Component.literal("You need " + (cost - credits) + " more Credits"));
            return false;
        }
        PlayerDataUtils.subCredits(serverPlayer, cost);
        data.setLevel(upgrade, level + 1);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return mechanic == null || (mechanic.isAlive() && mechanic.distanceToSqr(player) <= 64.0D);
    }
}
