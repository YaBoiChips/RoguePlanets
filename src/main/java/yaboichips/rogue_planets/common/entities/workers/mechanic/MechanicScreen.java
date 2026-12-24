package yaboichips.rogue_planets.common.entities.workers.mechanic;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import yaboichips.rogue_planets.capabilties.player.ClientPlayerData;
import yaboichips.rogue_planets.client.gui.RPButton;
import yaboichips.rogue_planets.client.gui.RPScreenUtil;
import yaboichips.rogue_planets.common.entities.goober.GooberData;
import yaboichips.rogue_planets.common.entities.goober.GooberUpgrade;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** One column per upgrade path. */
public class MechanicScreen extends AbstractContainerScreen<MechanicMenu> {

    private static final int COLUMN_WIDTH = 60;
    private static final int COLUMN_GAP = 2;
    private static final int COLUMNS_X = 5;
    private static final int COLUMN_TOP = 24;
    private static final int BUTTON_Y = 116;

    private final RPButton[] buttons = new RPButton[GooberUpgrade.values().length];
    // The combat level the tooltip was written for.
    private int tooltipLevel;

    public MechanicScreen(MechanicMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 256;
        this.imageHeight = 144;
    }

    @Override
    protected void init() {
        super.init();
        for (GooberUpgrade upgrade : GooberUpgrade.values()) {
            RPButton button = RPButton.text(leftPos + columnX(upgrade) + 2, topPos + BUTTON_Y, COLUMN_WIDTH - 4, 20,
                    Component.literal(""),
                    btn -> this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, upgrade.ordinal()));
            buttons[upgrade.ordinal()] = this.addRenderableWidget(button);
        }
        tooltipLevel = -1;
        updateButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private void updateButtons() {
        for (GooberUpgrade upgrade : GooberUpgrade.values()) {
            RPButton button = buttons[upgrade.ordinal()];
            int level = menu.getLevel(upgrade);
            boolean soon = upgrade.getMaxLevel() == 0;
            boolean maxed = !soon && level >= upgrade.getMaxLevel();
            button.setMessage(Component.literal(soon ? "Soon" : maxed ? "Maxed" : "Upgrade"));
            button.active = !soon && !maxed && ClientPlayerData.getCredits() >= upgrade.getCost(level);
        }

        int combat = menu.getLevel(GooberUpgrade.COMBAT);
        if (combat != tooltipLevel) {
            tooltipLevel = combat;
            buttons[GooberUpgrade.COMBAT.ordinal()].setTooltip(Tooltip.create(Component.literal(combatSummary(combat))));
        }
    }

    // What the Goober's bite does now and what the next level would make it.
    private static String combatSummary(int level) {
        String now = level > 0 ? "Now: " + bite(level) : "Your Goober can't fight yet";
        return level < GooberUpgrade.COMBAT.getMaxLevel() ? now + "\nNext: " + bite(level + 1) : now;
    }

    private static String bite(int level) {
        DecimalFormat number = new DecimalFormat("0.#", DecimalFormatSymbols.getInstance(Locale.ROOT));
        return number.format(GooberData.attackDamage(level)) + " damage every "
                + number.format(GooberData.attackTicks(level) / 20.0) + "s";
    }

    private static int columnX(GooberUpgrade upgrade) {
        return COLUMNS_X + upgrade.ordinal() * (COLUMN_WIDTH + COLUMN_GAP);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTicks, int mouseX, int mouseY) {
        RPScreenUtil.renderPanel(guiGraphics, this.leftPos, this.topPos, this.imageWidth, this.imageHeight);
        for (GooberUpgrade upgrade : GooberUpgrade.values()) {
            int x = leftPos + columnX(upgrade);
            guiGraphics.fill(x, topPos + COLUMN_TOP, x + COLUMN_WIDTH, topPos + this.imageHeight - 6, 0x80000000);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, this.titleLabelX, 9, 0xFFFFFF, true);
        String credits = ClientPlayerData.getCredits() + "₡";
        guiGraphics.drawString(this.font, credits, this.imageWidth - 8 - this.font.width(credits), 9, 0xFFFFFF, true);

        for (GooberUpgrade upgrade : GooberUpgrade.values()) {
            int center = columnX(upgrade) + COLUMN_WIDTH / 2;
            int level = menu.getLevel(upgrade);

            guiGraphics.drawCenteredString(this.font, upgrade.getLabel(), center, COLUMN_TOP + 6, 0xFFFFFF);
            if (upgrade.getMaxLevel() == 0) {
                guiGraphics.drawCenteredString(this.font, "Coming", center, 70, 0x808080);
                guiGraphics.drawCenteredString(this.font, "soon", center, 80, 0x808080);
                continue;
            }
            guiGraphics.renderItem(new ItemStack(upgrade.getIcon()), center - 8, 44);
            guiGraphics.drawCenteredString(this.font, upgrade.getDescription(), center, 66, 0xC0C0C0);
            guiGraphics.drawCenteredString(this.font, progress(upgrade, level), center, 82, 0xC0C0C0);
            if (level < upgrade.getMaxLevel()) {
                guiGraphics.drawCenteredString(this.font, upgrade.getCost(level) + "₡", center, 100, 0xFFD75E);
            }
        }
    }

    private static String progress(GooberUpgrade upgrade, int level) {
        if (upgrade == GooberUpgrade.STORAGE) {
            return GooberData.BASE_SLOTS + level * GooberData.SLOTS_PER_UPGRADE + "/" + GooberData.MAX_SLOTS;
        }
        if (upgrade.getMaxLevel() == 1) {
            return level > 0 ? "Owned" : "Locked";
        }
        return level + "/" + upgrade.getMaxLevel();
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTicks);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }
}
