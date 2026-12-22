package yaboichips.rogue_planets.common.entities.workers.augmentor;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import yaboichips.rogue_planets.client.gui.RPButton;
import yaboichips.rogue_planets.client.gui.RPScreenUtil;
import yaboichips.rogue_planets.client.gui.RPTabButton;
import yaboichips.rogue_planets.common.items.augments.AugmentTarget;
import yaboichips.rogue_planets.common.items.augments.AugmentType;
import yaboichips.rogue_planets.common.items.augments.AugmentUtil;
import yaboichips.rogue_planets.core.RPItems;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/**
 * A tab per piece of gear, with its augment slots in the middle. Pressing an augment puts it in the
 * next free slot; Install makes it permanent.
 */
public class AugmentorScreen extends AbstractContainerScreen<AugmentorMenu> {

    private static final int MARGIN = 5;
    private static final int GAP = 2;
    private static final int TABS_Y = 18;
    private static final int TAB_HEIGHT = 16;
    private static final int SLOT_Y = 70;
    private static final int SLOT_SPACING = 24;
    private static final int CHOICES_X = 38;
    private static final int CHOICES_Y = 128;
    private static final int CHOICE_WIDTH = 180;
    private static final int CHOICE_HEIGHT = 20;

    private AugmentTarget tab = AugmentTarget.HELMET;
    // Chosen for the slot but not installed yet.
    @Nullable
    private AugmentType chosen;

    private final Choice[] choices = new Choice[AugmentType.values().length];
    private RPButton install;

    public AugmentorScreen(AugmentorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 256;
        this.imageHeight = 198;
    }

    @Override
    protected void init() {
        super.init();

        // Tabs are as wide as their names need, sharing what's left of the row.
        AugmentTarget[] targets = AugmentTarget.values();
        int row = this.imageWidth - 2 * MARGIN - GAP * (targets.length - 1);
        int spare = row;
        for (AugmentTarget target : targets) {
            spare -= this.font.width(target.getLabel());
        }
        int x = this.leftPos + MARGIN;
        for (AugmentTarget target : targets) {
            boolean last = target.ordinal() == targets.length - 1;
            int width = last ? this.leftPos + this.imageWidth - MARGIN - x : this.font.width(target.getLabel()) + spare / targets.length;
            this.addRenderableWidget(new RPTabButton(x, this.topPos + TABS_Y, width, TAB_HEIGHT,
                    Component.literal(target.getLabel()), () -> this.tab == target, btn -> selectTab(target)));
            x += width + GAP;
        }

        install = this.addRenderableWidget(RPButton.text(leftPos + 88, topPos + 102, 80, 20, Component.literal("Install"), btn -> {
            if (chosen != null) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, AugmentorMenu.installButton(chosen, tab));
                chosen = null;
            }
        }).withTooltip(Component.literal("Permanently installs the augment on this piece")));

        for (AugmentType type : AugmentType.values()) {
            choices[type.ordinal()] = this.addRenderableWidget(new Choice(type));
        }
        selectTab(tab);
    }

    private void selectTab(AugmentTarget target) {
        this.tab = target;
        this.chosen = null;
        this.menu.showGear(target);

        int shown = 0;
        for (AugmentType type : AugmentType.values()) {
            Choice choice = choices[type.ordinal()];
            choice.visible = type.isValidFor(target);
            if (choice.visible) {
                choice.setY(this.topPos + CHOICES_Y + shown++ * (CHOICE_HEIGHT + GAP));
            }
        }
        updateButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private List<AugmentType> installed() {
        return AugmentUtil.getAugments(this.menu.getGear(tab));
    }

    /** True when the shown piece exists and has an augment slot still free. */
    private boolean canTakeAugment() {
        return !this.menu.getGear(tab).isEmpty() && installed().size() < this.menu.getSlotCount(tab);
    }

    private void updateButtons() {
        boolean free = canTakeAugment();
        List<AugmentType> installed = installed();
        if (!free || this.menu.getOwned() == 0 || installed.contains(chosen)) {
            chosen = null;
        }
        for (AugmentType type : AugmentType.values()) {
            choices[type.ordinal()].active = free && this.menu.getOwned() > 0 && !installed.contains(type);
        }
        install.active = chosen != null;
    }

    /** What the middle slots hold: the installed augments, then the one chosen for the next one. */
    private List<AugmentType> inSlots() {
        List<AugmentType> shown = installed();
        if (chosen != null) shown.add(chosen);
        return shown;
    }

    // Where a slot goes, with however many there are centered under the gear.
    private int slotX(int index) {
        return AugmentorMenu.CENTER_X + index * SLOT_SPACING - (this.menu.getSlotCount(tab) - 1) * SLOT_SPACING / 2;
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTicks, int mouseX, int mouseY) {
        RPScreenUtil.renderPanel(guiGraphics, this.leftPos, this.topPos, this.imageWidth, this.imageHeight);
        RPScreenUtil.renderSlot(guiGraphics, this.leftPos + AugmentorMenu.CENTER_X, this.topPos + AugmentorMenu.GEAR_Y);
        List<AugmentType> shown = inSlots();
        for (int i = 0; i < this.menu.getSlotCount(tab); i++) {
            int x = this.leftPos + slotX(i);
            RPScreenUtil.renderSlot(guiGraphics, x, this.topPos + SLOT_Y);
            if (i < shown.size()) {
                guiGraphics.renderItem(new ItemStack(RPItems.AUGMENT.get()), x, this.topPos + SLOT_Y);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFFFFFF, true);

        List<AugmentType> installed = installed();
        int slots = this.menu.getSlotCount(tab);
        String status;
        if (this.menu.getGear(tab).isEmpty()) {
            status = "Not owned";
        } else if (chosen != null) {
            status = chosen.getDisplayName();
        } else if (installed.isEmpty()) {
            status = slots == 1 ? "Empty augment slot" : "Empty augment slots";
        } else if (slots == 1) {
            status = installed.get(0).getDisplayName() + " installed";
        } else {
            status = installed.size() + " of " + slots + " augments installed";
        }
        guiGraphics.drawCenteredString(this.font, status, this.imageWidth / 2, SLOT_Y + 21, 0xC0C0C0);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTicks);
        this.renderTooltip(guiGraphics, mouseX, mouseY);

        List<AugmentType> shown = inSlots();
        for (int i = 0; i < Math.min(shown.size(), this.menu.getSlotCount(tab)); i++) {
            if (isHovering(slotX(i), SLOT_Y, 16, 16, mouseX, mouseY)) {
                AugmentType augment = shown.get(i);
                guiGraphics.renderTooltip(this.font, List.of(
                        Component.literal(augment.getDisplayName()),
                        Component.literal(augment.getDescription()).withStyle(ChatFormatting.GRAY)), Optional.empty(), mouseX, mouseY);
            }
        }
    }

    /** An ability that fits the shown piece, with how many blank augments the player owns. */
    private class Choice extends RPButton {
        private final AugmentType type;

        private Choice(AugmentType type) {
            super(AugmentorScreen.this.leftPos + CHOICES_X, 0, CHOICE_WIDTH, CHOICE_HEIGHT,
                    Component.literal(type.getDisplayName()), () -> new ItemStack(RPItems.AUGMENT.get()),
                    btn -> {
                        AugmentorScreen.this.chosen = type;
                        AugmentorScreen.this.updateButtons();
                    });
            this.type = type;
            withTooltip(Component.literal(type.getDescription()));
        }

        @Override
        public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
            super.renderWidget(guiGraphics, mouseX, mouseY, partialTicks);
            String count = installed().contains(type) ? "Installed" : "x" + menu.getOwned();
            guiGraphics.drawString(font, count, getX() + width - 6 - font.width(count), getY() + (height - 8) / 2,
                    active ? 0xFFFFFF : 0x808080, false);
        }
    }
}
