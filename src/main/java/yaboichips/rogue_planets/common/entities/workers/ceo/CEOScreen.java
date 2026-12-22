package yaboichips.rogue_planets.common.entities.workers.ceo;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import yaboichips.rogue_planets.client.gui.RPButton;
import yaboichips.rogue_planets.client.gui.RPScreenUtil;

public class CEOScreen extends AbstractContainerScreen<CEOMenu> {

    private RPButton layOff;
    // Laying off can't be undone, so it takes a second press.
    private boolean confirming;

    public CEOScreen(CEOMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 256;
        this.imageHeight = 88;
    }

    @Override
    protected void init() {
        super.init();
        confirming = false;
        layOff = this.addRenderableWidget(RPButton.text(leftPos + 78, topPos + 58, 100, 20, Component.literal("Lay Off"), button -> {
            if (!confirming) {
                confirming = true;
                button.setMessage(Component.literal("Are you sure?"));
                return;
            }
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, CEOMenu.LAY_OFF_BUTTON);
            this.onClose();
        }).withTooltip(Component.literal("Quit for a new Augment, plus any installed on your gear")));
        layOff.active = this.menu.canLayOff();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        layOff.active = this.menu.canLayOff();
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTicks, int mouseX, int mouseY) {
        RPScreenUtil.renderPanel(guiGraphics, this.leftPos, this.topPos, this.imageWidth, this.imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFFFFFF, true);
        guiGraphics.drawCenteredString(this.font, "Get any piece of gear to Level 20,", this.imageWidth / 2, 24, 0xC0C0C0);
        guiGraphics.drawCenteredString(this.font, "then retire to earn an Augment.", this.imageWidth / 2, 36, 0xC0C0C0);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTicks);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }
}
