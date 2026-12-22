package yaboichips.rogue_planets.common.entities.workers.merchant;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import yaboichips.rogue_planets.capabilties.player.ClientPlayerData;
import yaboichips.rogue_planets.client.gui.RPScreenUtil;
import yaboichips.rogue_planets.client.gui.RPTabButton;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class MerchantScreen extends AbstractContainerScreen<MerchantMenu> {

    private static final int MARGIN = 5;
    private static final int GAP = 2;
    private static final int TABS_Y = 18;
    private static final int TAB_HEIGHT = 16;
    private static final int FAVORITES_TAB_WIDTH = 22;
    private static final int TAB_WIDTH = 54;
    private static final int GRID_Y = 40;
    private static final int COLUMNS = 4;
    private static final int ROWS = 3;
    private static final int GRID_HEIGHT = ROWS * SaleButton.HEIGHT + (ROWS - 1) * GAP;

    // Null is the favorites tab, which is where the shop opens.
    @Nullable
    private MerchantSales.Category tab;
    private int scrollRow;
    private final List<SaleButton> saleButtons = new ArrayList<>();

    public MerchantScreen(MerchantMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 256;
        this.imageHeight = GRID_Y + GRID_HEIGHT + 6;
    }

    @Override
    protected void init() {
        super.init();
        this.clearWidgets();

        int x = this.leftPos + MARGIN;
        this.addRenderableWidget(new TabButton(x, FAVORITES_TAB_WIDTH, null));
        x += FAVORITES_TAB_WIDTH + GAP;
        for (MerchantSales.Category category : MerchantSales.Category.values()) {
            this.addRenderableWidget(new TabButton(x, TAB_WIDTH, category));
            x += TAB_WIDTH + GAP;
        }

        // One button per sale; layoutSales() decides which are on screen and where.
        saleButtons.clear();
        for (int i = 0; i < MerchantSales.SALES.size(); i++) {
            MerchantSales sale = MerchantSales.SALES.get(i);
            int index = i;
            saleButtons.add(this.addRenderableWidget(new SaleButton(sale,
                    () -> this.menu.getPacked(index),
                    () -> this.menu.isFavorite(sale),
                    btn -> clickButton(MerchantMenu.buyButton(index)),
                    () -> {
                        clickButton(MerchantMenu.favoriteButton(index));
                        layoutSales();
                    })));
        }
        layoutSales();
    }

    private void clickButton(int id) {
        if (this.menu.clickMenuButton(this.minecraft.player, id)) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        }
    }

    private void selectTab(@Nullable MerchantSales.Category category) {
        this.tab = category;
        this.scrollRow = 0;
        layoutSales();
    }

    private boolean isOnTab(MerchantSales sale) {
        return tab == null ? this.menu.isFavorite(sale) : sale.category() == tab;
    }

    private int countOnTab() {
        return (int) MerchantSales.SALES.stream().filter(this::isOnTab).count();
    }

    private int maxScrollRow() {
        return Math.max(0, (countOnTab() + COLUMNS - 1) / COLUMNS - ROWS);
    }

    private void layoutSales() {
        scrollRow = Mth.clamp(scrollRow, 0, maxScrollRow());
        int position = -scrollRow * COLUMNS;
        for (int i = 0; i < saleButtons.size(); i++) {
            SaleButton button = saleButtons.get(i);
            boolean shown = isOnTab(MerchantSales.SALES.get(i));
            button.visible = shown && position >= 0 && position < COLUMNS * ROWS;
            if (button.visible) {
                button.setX(this.leftPos + MARGIN + position % COLUMNS * (SaleButton.WIDTH + GAP));
                button.setY(this.topPos + GRID_Y + position / COLUMNS * (SaleButton.HEIGHT + GAP));
            }
            if (shown) {
                position++;
            }
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (mouseY >= this.topPos + GRID_Y && mouseY < this.topPos + GRID_Y + GRID_HEIGHT && maxScrollRow() > 0) {
            scrollRow -= (int) Math.signum(delta);
            layoutSales();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTicks, int mouseX, int mouseY) {
        RPScreenUtil.renderPanel(guiGraphics, this.leftPos, this.topPos, this.imageWidth, this.imageHeight);

        int maxRow = maxScrollRow();
        if (maxRow > 0) {
            int x = this.leftPos + this.imageWidth - 4;
            int y = this.topPos + GRID_Y;
            int thumb = GRID_HEIGHT * ROWS / (ROWS + maxRow);
            int thumbY = y + (GRID_HEIGHT - thumb) * scrollRow / maxRow;
            guiGraphics.fill(x, y, x + 2, y + GRID_HEIGHT, 0xFF1A1A1A);
            guiGraphics.fill(x, thumbY, x + 2, thumbY + thumb, 0xFF8B8B8B);
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTicks);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFFFFFF, true);
        String credits = ClientPlayerData.getCredits() + "\u20a1";
        graphics.drawString(this.font, credits, this.imageWidth - MARGIN - 2 - this.font.width(credits), this.titleLabelY, 0xFFFFFF, true);

        if (countOnTab() == 0) {
            String hint = tab == null ? "Click the star on an item to keep it here" : "Nothing for sale here yet";
            graphics.drawCenteredString(this.font, hint, this.imageWidth / 2, GRID_Y + GRID_HEIGHT / 2 - 4, 0xC0C0C0);
        }
    }

    private class TabButton extends RPTabButton {
        @Nullable
        private final MerchantSales.Category category;

        private TabButton(int x, int width, @Nullable MerchantSales.Category category) {
            super(x, MerchantScreen.this.topPos + TABS_Y, width, TAB_HEIGHT,
                    Component.literal(category == null ? "" : category.getTitle()),
                    () -> MerchantScreen.this.tab == category,
                    btn -> selectTab(category));
            this.category = category;
            if (category == null) {
                setTooltip(Tooltip.create(Component.literal("Favorites")));
            }
        }

        @Override
        public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
            super.renderWidget(guiGraphics, mouseX, mouseY, partialTicks);
            if (category == null) {
                RenderSystem.enableBlend();
                guiGraphics.blit(SaleButton.STAR_FULL, getX() + (width - SaleButton.STAR_SIZE) / 2, getY() + (height - SaleButton.STAR_SIZE) / 2,
                        0, 0, SaleButton.STAR_SIZE, SaleButton.STAR_SIZE, SaleButton.STAR_SIZE, SaleButton.STAR_SIZE);
                RenderSystem.disableBlend();
            }
        }
    }
}
