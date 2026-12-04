package com.mahghuuuls.materialalchemy.client;

import com.mahghuuuls.materialalchemy.container.ItemsContainer;
import com.mahghuuuls.materialalchemy.container.ItemsContainer.View;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import java.util.Locale;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;

public final class ItemsScreen extends GuiContainer {
    private static final ResourceLocation PANEL = new ResourceLocation("textures/gui/container/generic_54.png");

    private static final ResourceLocation BREW_POTION = new ResourceLocation("materialalchemy", "textures/gui/brew_tab.png");
    private static final ResourceLocation RECIPE_BOOK = new ResourceLocation("materialalchemy", "textures/gui/recipe_book.png");

    private final ItemsContainer stand;
    private static final int BODY_WIDTH = 176;

    ItemsScreen(ItemsContainer container) {
        super(container);
        stand = container;
        xSize = 202;
        ySize = 222;
    }

    @Override public void initGui() {
        super.initGui();
        addButton(new Tab(View.BREW, ItemStack.EMPTY));
        addButton(new Tab(View.ITEMS, new ItemStack(Blocks.CHEST)));
        addButton(new Tab(View.RECIPES, ItemStack.EMPTY));
    }

    private String title(View view) {
        return I18n.format("materialalchemy." + view.name().toLowerCase(Locale.ROOT));
    }

    private final class Tab extends GuiButton {
        final View view;
        final ItemStack icon;

        Tab(View view, ItemStack icon) {
            super(view.ordinal(), guiLeft + BODY_WIDTH - 1, guiTop + 4 + 26 * view.ordinal(), 26, 24, title(view));
            this.view = view;
            this.icon = icon;
        }

        @Override public void drawButton(Minecraft client, int mouseX, int mouseY, float ticks) {
            hovered = mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
            boolean selected = view == stand.view();
            int left = selected ? x - 2 : x;
            drawRect(left, y, x + 25, y + 24, 0xff373737);
            drawRect(left, y + 1, x + 24, y + 22, 0xffeeeeee);
            drawRect(left, y + 3, x + 23, y + 21, selected ? 0xffc6c6c6 : hovered ? 0xffb4b4b4 : 0xff999999);
            GlStateManager.color(1, 1, 1, 1);
            if (icon.isEmpty()) {
                RenderHelper.disableStandardItemLighting();
                GlStateManager.enableAlpha();
                GlStateManager.enableBlend();
                GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                        GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE,
                        GlStateManager.DestFactor.ZERO);
                client.getTextureManager().bindTexture(view == View.BREW ? BREW_POTION : RECIPE_BOOK);
                drawModalRectWithCustomSizedTexture(x + 4, y + 4, 0, 0, 16, 16, 16, 16);
                return;
            }
            RenderHelper.enableGUIStandardItemLighting();
            itemRender.renderItemAndEffectIntoGUI(icon, x + 4, y + 4);
            RenderHelper.disableStandardItemLighting();
        }
    }

    @Override protected void actionPerformed(GuiButton button) {
        if (button instanceof Tab && stand.enchantItem(mc.player, button.id)) {
            mc.playerController.sendEnchantPacket(stand.windowId, button.id);
        }
    }

    @Override public void drawScreen(int x, int y, float partialTicks) {
        drawDefaultBackground();
        super.drawScreen(x, y, partialTicks);
        renderHoveredToolTip(x, y);
        for (GuiButton tab : buttonList) {
            if (tab.isMouseOver()) drawHoveringText(tab.displayString, x, y);
        }
    }

    @Override protected void drawGuiContainerBackgroundLayer(float ticks, int x, int y) {
        GlStateManager.color(1, 1, 1, 1);
        mc.getTextureManager().bindTexture(PANEL);
        drawTexturedModalRect(guiLeft, guiTop, 0, 0, BODY_WIDTH, 125);
        if (stand.view() != View.ITEMS) {
            drawRect(guiLeft + 6, guiTop + 16, guiLeft + 170, guiTop + 125, 0xffc6c6c6);
            GlStateManager.color(1, 1, 1, 1);
        }
        drawTexturedModalRect(guiLeft, guiTop + 125, 0, 126, BODY_WIDTH, 96);
    }

    @Override protected void drawGuiContainerForegroundLayer(int x, int y) {
        fontRenderer.drawString(title(stand.view()), 8, 5, 0x404040);
        if (stand.view() == View.RECIPES) {
            // The first stand slice has an empty catalog. The populated recipe list owns this branch next.
            fontRenderer.drawString(I18n.format("materialalchemy.empty"), 8, 17, 0x404040);
        }
        fontRenderer.drawString(I18n.format("container.inventory"), 8, 128, 0x404040);
    }
}
