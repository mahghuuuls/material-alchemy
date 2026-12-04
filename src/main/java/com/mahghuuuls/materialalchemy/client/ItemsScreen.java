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
    private GuiButton brew, next, more;
    private int costPage;
    private net.minecraft.nbt.NBTTagCompound data() { return stand.preview; }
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
        brew = addButton(new GuiButton(3, guiLeft+103,guiTop+89,65,16,"Brew"));
        next = addButton(new GuiButton(4,guiLeft+148,guiTop+15,20,16,">"));
        more = addButton(new GuiButton(5,guiLeft+82,guiTop+41,18,12,">"));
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
        if (button == more) { costPage++; return; }
        if (button == brew || button == next) {
            com.mahghuuuls.materialalchemy.network.BrewChannel.CHANNEL.sendToServer(new com.mahghuuuls.materialalchemy.network.BrewChannel.Request(
                    stand.windowId,data().getLong("ticket"),data().getString("id"),button == brew ? 0 : 1));
            costPage=0;
            return;
        }
        if (button instanceof Tab && stand.enchantItem(mc.player, button.id)) {
            mc.playerController.sendEnchantPacket(stand.windowId, button.id);
        }
    }

    @Override public void drawScreen(int x, int y, float partialTicks) {
        boolean details = stand.view() != View.ITEMS && data().getInteger("count") > 0;
        brew.visible = stand.view() == View.BREW && details;
        brew.enabled = data().getBoolean("ready");
        brew.displayString = I18n.format("materialalchemy.brew_action",data().getInteger("yield"));
        next.visible = details && data().getInteger("count") > 1;
        more.visible = details && data().getTagList("costs",10).tagCount() > 3;
        drawDefaultBackground();
        super.drawScreen(x, y, partialTicks);
        renderHoveredToolTip(x, y);
        for (GuiButton tab : buttonList) {
            if (tab instanceof Tab && tab.isMouseOver()) drawHoveringText(tab.displayString, x, y);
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
        if (stand.view() == View.BREW) {
            drawTexturedModalRect(guiLeft+7,guiTop+107,7,17,162,18);
        }
        drawTexturedModalRect(guiLeft, guiTop + 125, 0, 126, BODY_WIDTH, 96);
    }

    @Override protected void drawGuiContainerForegroundLayer(int x, int y) {
        fontRenderer.drawString(title(stand.view()), 8, 5, 0x404040);
        if (stand.view() != View.ITEMS && data().getInteger("count") > 0) drawQuote();
        else if (stand.view() == View.RECIPES && data().hasKey("count")) fontRenderer.drawString(I18n.format("materialalchemy.empty"),8,17,0x404040);
        fontRenderer.drawString(I18n.format("container.inventory"), 8, 128, 0x404040);
    }

    private void right(String label,int y,int color) { fontRenderer.drawString(label,168-fontRenderer.getStringWidth(label),y,color); }

    private void drawQuote() {
        net.minecraft.nbt.NBTTagCompound quote = data();
        ItemStack bottle = new ItemStack(quote.getCompoundTag("bottle"));
        net.minecraft.potion.PotionEffect effect = net.minecraft.potion.PotionUtils.getEffectsFromStack(bottle).get(0);
        right(I18n.format("materialalchemy.drinkable"),5,0x404040);
        itemRender.renderItemAndEffectIntoGUI(bottle,7,17);
        String effectName = I18n.format(effect.getEffectName());
        String level = Integer.toString(effect.getAmplifier()+1);
        fontRenderer.drawString(fontRenderer.trimStringToWidth(effectName,next.visible?118:140),27,17,0x302720);
        String duration = effect.getPotion().isInstant() ? I18n.format("materialalchemy.instant") : net.minecraft.potion.Potion.getPotionDurationString(effect,1f);
        String summary = I18n.format("materialalchemy.batch_summary",level,duration,quote.getInteger("yield"));
        fontRenderer.drawString(summary,27,29,0x49443d);
        if (!effectName.equals(quote.getString("name"))) {
            int left = 12 + fontRenderer.getStringWidth(title(stand.view()));
            fontRenderer.drawString(fontRenderer.trimStringToWidth(quote.getString("name"),116-left),left,5,0x59524a);
        }
        fontRenderer.drawString(I18n.format("materialalchemy.batch_cost"),8,43,0x404040);
        right(I18n.format("materialalchemy.counts"),43,0x404040);
        net.minecraft.nbt.NBTTagList costs = quote.getTagList("costs",10);
        int page = Math.floorMod(costPage,(costs.tagCount()+2)/3);
        for (int i=0; i<3 && page*3+i<costs.tagCount(); ++i) {
            net.minecraft.nbt.NBTTagCompound cost = costs.getCompoundTagAt(page*3+i);
            ItemStack item = new ItemStack(net.minecraft.item.Item.getByNameOrId(cost.getString("item")));
            int y = 55 + 11*i;
            boolean enough = cost.getInteger("have")>=cost.getInteger("need");
            int color = enough ? 0x35352e : 0x8b221e;
            fontRenderer.drawString(fontRenderer.trimStringToWidth(item.getDisplayName(),100),12,y,color);
            right(cost.getInteger("have")+" / "+cost.getInteger("need"),y,color);
        }
        if (stand.view() == View.BREW) {
            int room=quote.getInteger("room");
            boolean fits = room >= quote.getInteger("yield");
            String output = fits ? I18n.format("materialalchemy.output") : I18n.format("materialalchemy.output_room",room,quote.getInteger("yield"));
            fontRenderer.drawString(output,8,95,fits?0x404040:0x8b221e);
        }
    }
}
