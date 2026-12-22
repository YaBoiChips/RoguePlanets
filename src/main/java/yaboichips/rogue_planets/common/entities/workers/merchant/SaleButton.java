package yaboichips.rogue_planets.common.entities.workers.merchant;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import yaboichips.rogue_planets.client.gui.RPButton;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

import static yaboichips.rogue_planets.RoguePlanets.MODID;

/** A purchase button with a favorite star in its top right corner and the packed count on its icon. */
public class SaleButton extends RPButton {
    public static final int WIDTH = 60;
    public static final int HEIGHT = 24;

    public static final ResourceLocation STAR_EMPTY = ResourceLocation.fromNamespaceAndPath(MODID, "textures/gui/star_empty.png");
    public static final ResourceLocation STAR_FULL = ResourceLocation.fromNamespaceAndPath(MODID, "textures/gui/star_full.png");
    public static final int STAR_SIZE = 8;

    // The clickable corner is a little bigger than the star itself.
    private static final int STAR_HITBOX = STAR_SIZE + 4;

    private final BooleanSupplier favorite;
    private final Runnable onToggleFavorite;
    private final Component name;
    private final IntSupplier packed;
    // Rebuilt only when the count changes.
    private Tooltip itemTooltip;
    private int tooltipCount = -1;
    private final Tooltip addTooltip = Tooltip.create(Component.literal("Add to favorites"));
    private final Tooltip removeTooltip = Tooltip.create(Component.literal("Remove from favorites"));

    public SaleButton(MerchantSales sale, IntSupplier packed, BooleanSupplier favorite, OnPress onBuy, Runnable onToggleFavorite) {
        super(0, 0, WIDTH, HEIGHT, Component.literal(sale.price() + "\u20a1"), sale.item()::copy, onBuy);
        this.favorite = favorite;
        this.onToggleFavorite = onToggleFavorite;
        this.name = sale.item().getHoverName();
        this.packed = packed;
    }

    private boolean isOverStar(double mouseX, double mouseY) {
        return mouseX >= getX() + width - STAR_HITBOX && mouseX < getX() + width
                && mouseY >= getY() && mouseY < getY() + STAR_HITBOX;
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        if (isOverStar(mouseX, mouseY)) {
            onToggleFavorite.run();
        } else {
            super.onClick(mouseX, mouseY);
        }
    }

    @Override
    public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.renderWidget(guiGraphics, mouseX, mouseY, partialTicks);
        int count = packed.getAsInt();
        if (count > 0) {
            drawCount(guiGraphics, count);
        }
        if (count != tooltipCount) {
            tooltipCount = count;
            itemTooltip = Tooltip.create(name.copy().append("\n")
                    .append(Component.literal("Packed: " + count).withStyle(ChatFormatting.GRAY)));
        }

        boolean starred = favorite.getAsBoolean();
        RenderSystem.enableBlend();
        guiGraphics.blit(starred ? STAR_FULL : STAR_EMPTY, getX() + width - STAR_SIZE - 2, getY() + 2,
                0, 0, STAR_SIZE, STAR_SIZE, STAR_SIZE, STAR_SIZE);
        RenderSystem.disableBlend();
        if (isHovered() && isOverStar(mouseX, mouseY)) {
            setTooltip(starred ? removeTooltip : addTooltip);
        } else {
            setTooltip(itemTooltip);
        }
    }

    // Where a stack size sits on an item, but shown for a single one too.
    private void drawCount(GuiGraphics guiGraphics, int count) {
        Font font = Minecraft.getInstance().font;
        String text = String.valueOf(count);
        int iconX = getX() + 3;
        int iconY = getY() + (height - 16) / 2;
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(0.0F, 0.0F, 200.0F);
        guiGraphics.drawString(font, text, iconX + 17 - font.width(text), iconY + 9, 0xFFFFFF, true);
        guiGraphics.pose().popPose();
    }
}
