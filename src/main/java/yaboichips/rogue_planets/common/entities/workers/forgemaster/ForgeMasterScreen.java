package yaboichips.rogue_planets.common.entities.workers.forgemaster;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import yaboichips.rogue_planets.capabilties.player.ClientPlayerData;
import yaboichips.rogue_planets.client.gui.RPButton;
import yaboichips.rogue_planets.client.gui.RPScreenUtil;
import yaboichips.rogue_planets.common.items.LevelableItem;
import yaboichips.rogue_planets.common.items.augments.AugmentTarget;

public class ForgeMasterScreen extends AbstractContainerScreen<ForgeMasterMenu> {

    private static final int MARGIN = 5;
    private static final int ROW_WIDTH = 246;
    private static final int COST_COLOR = 0xFFD75E;

    private final GearRow[] rows = new GearRow[AugmentTarget.values().length];

    public ForgeMasterScreen(ForgeMasterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 256;
        this.imageHeight = ForgeMasterMenu.ROWS_Y + AugmentTarget.values().length * ForgeMasterMenu.ROW_SPACING + 4;
    }

    @Override
    protected void init() {
        super.init();
        for (AugmentTarget target : AugmentTarget.values()) {
            rows[target.ordinal()] = this.addRenderableWidget(new GearRow(target));
        }
        updateRows();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateRows();
    }

    private void updateRows() {
        for (AugmentTarget target : AugmentTarget.values()) {
            ItemStack stack = this.menu.getGear(target);
            rows[target.ordinal()].active = stack.getItem() instanceof LevelableItem levelable
                    && levelable.getLevel(stack) < ForgeMasterMenu.MAX_LEVEL;
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTicks, int mouseX, int mouseY) {
        RPScreenUtil.renderPanel(guiGraphics, this.leftPos, this.topPos, this.imageWidth, this.imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFFFFFF, true);
        String credits = ClientPlayerData.getCredits() + "\u20a1";
        guiGraphics.drawString(this.font, credits, this.imageWidth - MARGIN - 2 - this.font.width(credits), this.titleLabelY, 0xFFFFFF, true);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTicks);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    /** Name, level and price of one piece of gear. Its icon is the menu's slot, drawn on top. */
    private class GearRow extends RPButton {
        private final AugmentTarget target;

        private GearRow(AugmentTarget target) {
            super(ForgeMasterScreen.this.leftPos + ForgeMasterMenu.ROWS_X,
                    ForgeMasterScreen.this.topPos + ForgeMasterMenu.ROWS_Y + target.ordinal() * ForgeMasterMenu.ROW_SPACING,
                    ROW_WIDTH, ForgeMasterMenu.ROW_HEIGHT, Component.empty(), null,
                    btn -> ForgeMasterScreen.this.minecraft.gameMode.handleInventoryButtonClick(
                            ForgeMasterScreen.this.menu.containerId, target.ordinal()));
            this.target = target;
        }

        @Override
        public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
            super.renderWidget(guiGraphics, mouseX, mouseY, partialTicks);
            int textY = getY() + (height - 8) / 2;
            guiGraphics.drawString(font, target.getLabel(), getX() + 26, textY, 0xFFFFFF, false);

            ItemStack stack = menu.getGear(target);
            if (!(stack.getItem() instanceof LevelableItem levelable)) {
                drawRight(guiGraphics, "Not owned", textY, 0x808080);
                return;
            }
            int level = levelable.getLevel(stack);
            guiGraphics.drawString(font, "Level " + level + "/" + ForgeMasterMenu.MAX_LEVEL, getX() + 110, textY, 0xC0C0C0, false);
            if (level >= ForgeMasterMenu.MAX_LEVEL) {
                drawRight(guiGraphics, "Max", textY, 0x808080);
            } else {
                int cost = levelable.getLevelUpCost(stack);
                drawRight(guiGraphics, cost == 0 ? "Free" : cost + "\u20a1", textY, COST_COLOR);
            }
        }

        private void drawRight(GuiGraphics guiGraphics, String text, int y, int color) {
            guiGraphics.drawString(font, text, getX() + width - 8 - font.width(text), y, color, false);
        }
    }
}
