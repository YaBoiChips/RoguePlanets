package yaboichips.rogue_planets.common.entities.workers.ceo;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import yaboichips.rogue_planets.client.gui.RPButton;
import yaboichips.rogue_planets.client.gui.RPScreenUtil;
import yaboichips.rogue_planets.common.items.augments.AugmentTarget;
import yaboichips.rogue_planets.core.RPItems;

import javax.annotation.Nullable;

/** A button per piece of gear, showing its level and prestige count. Pick one, then Lay Off. */
public class CEOScreen extends AbstractContainerScreen<CEOMenu> {

    private static final int MARGIN = 6;
    private static final int PIECE_WIDTH = 120;
    private static final int PIECE_HEIGHT = 28;
    private static final int COLUMN_GAP = 4;
    private static final int ROW_GAP = 2;
    private static final int PIECES_Y = 44;
    private static final int CHOSEN_BORDER = 0xFFFFD75E;

    private final PieceButton[] pieces = new PieceButton[AugmentTarget.values().length];
    private RPButton layOff;
    @Nullable
    private AugmentTarget chosen;
    // Laying off can't be undone, so it takes a second press.
    private boolean confirming;

    public CEOScreen(CEOMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 256;
        this.imageHeight = 176;
    }

    @Override
    protected void init() {
        super.init();
        for (AugmentTarget target : AugmentTarget.values()) {
            int x = leftPos + MARGIN + target.ordinal() % 2 * (PIECE_WIDTH + COLUMN_GAP);
            int y = topPos + PIECES_Y + target.ordinal() / 2 * (PIECE_HEIGHT + ROW_GAP);
            pieces[target.ordinal()] = this.addRenderableWidget(new PieceButton(x, y, target));
        }
        layOff = this.addRenderableWidget(RPButton.text(leftPos + 78, topPos + 150, 100, 20, Component.literal("Lay Off"), button -> {
            if (chosen == null) return;
            if (!confirming) {
                confirming = true;
                button.setMessage(Component.literal("Are you sure?"));
                return;
            }
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, chosen.ordinal());
            this.onClose();
        }).withTooltip(Component.literal("Quit to prestige the chosen piece, for a new Augment plus any installed on your gear")));
        choose(chosen);
    }

    private void choose(@Nullable AugmentTarget target) {
        this.chosen = target;
        this.confirming = false;
        layOff.setMessage(Component.literal("Lay Off"));
        updateButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private void updateButtons() {
        for (AugmentTarget target : AugmentTarget.values()) {
            pieces[target.ordinal()].active = this.menu.canPrestige(target);
        }
        layOff.active = chosen != null && this.menu.canPrestige(chosen);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTicks, int mouseX, int mouseY) {
        RPScreenUtil.renderPanel(guiGraphics, this.leftPos, this.topPos, this.imageWidth, this.imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFFFFFF, true);
        guiGraphics.drawCenteredString(this.font, "Pick a Level " + CEOMenu.LAY_OFF_LEVEL + " piece to prestige,", this.imageWidth / 2, 20, 0xC0C0C0);
        guiGraphics.drawCenteredString(this.font, "then retire to earn an Augment.", this.imageWidth / 2, 31, 0xC0C0C0);
        guiGraphics.drawCenteredString(this.font, "All your gear and storage are wiped.", this.imageWidth / 2, 137, 0x909090);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTicks);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    private static ItemStack iconFor(AugmentTarget target) {
        return switch (target) {
            case HELMET -> RPScreenUtil.icon(RPItems.PLANETEER_HELMET.get(), Items.GOLDEN_HELMET);
            case CHESTPLATE -> RPScreenUtil.icon(RPItems.PLANETEER_CHESTPLATE.get(), Items.GOLDEN_CHESTPLATE);
            case LEGGINGS -> RPScreenUtil.icon(RPItems.PLANETEER_LEGGINGS.get(), Items.GOLDEN_LEGGINGS);
            case BOOTS -> RPScreenUtil.icon(RPItems.PLANETEER_BOOTS.get(), Items.GOLDEN_BOOTS);
            case PICKAXE -> RPScreenUtil.icon(RPItems.PLANETEER_PICKAXE.get(), Items.IRON_PICKAXE);
            case SWORD -> RPScreenUtil.icon(RPItems.PLANETEER_SWORD.get(), Items.IRON_SWORD);
        };
    }

    /** One piece of gear: its icon, name, level and how often it has been prestiged. */
    private class PieceButton extends RPButton {
        private final AugmentTarget target;
        private final ItemStack icon;

        private PieceButton(int x, int y, AugmentTarget target) {
            super(x, y, PIECE_WIDTH, PIECE_HEIGHT, Component.literal(target.getLabel()), null,
                    button -> CEOScreen.this.choose(target));
            this.target = target;
            this.icon = iconFor(target);
        }

        @Override
        public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
            renderFace(guiGraphics);
            if (target == chosen) {
                guiGraphics.renderOutline(getX(), getY(), width, height, CHOSEN_BORDER);
            }
            guiGraphics.renderItem(icon, getX() + 4, getY() + (height - 16) / 2);
            guiGraphics.drawString(font, getMessage(), getX() + 24, getY() + 5, active ? 0xFFFFFF : 0xA0A0A0, false);
            String progress = "Lv " + menu.getGearLevel(target) + "  Prestige " + menu.getPrestiges(target);
            guiGraphics.drawString(font, progress, getX() + 24, getY() + 16, active ? 0xC0C0C0 : 0x808080, false);
        }
    }
}
