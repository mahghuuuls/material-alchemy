package com.mahghuuuls.materialalchemy.client;

import com.mahghuuuls.materialalchemy.container.ItemsContainer;
import com.mahghuuuls.materialalchemy.container.ItemsContainer.View;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import com.mahghuuuls.materialalchemy.potion.BottleDescription;
import java.util.Locale;
import java.util.Arrays;
import java.io.IOException;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionUtils;
import com.mahghuuuls.materialalchemy.network.BrewChannel;
import org.lwjgl.input.Mouse;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;

public final class ItemsScreen extends GuiContainer {
    private static final ResourceLocation PANEL = new ResourceLocation("textures/gui/container/generic_54.png");

    private static final ResourceLocation BREW_POTION = new ResourceLocation("materialalchemy", "textures/gui/brew_tab.png");
    private static final ResourceLocation RECIPE_BOOK = new ResourceLocation("materialalchemy", "textures/gui/recipe_book.png");

    private final ItemsContainer stand;
    private GuiButton brew, back, previous, next, more;
    private final GuiButton[] lower=new GuiButton[ItemsContainer.PAGE_SIZE], higher=new GuiButton[ItemsContainer.PAGE_SIZE];
    private final GuiButton[] forms = new GuiButton[3];
    private final GuiButton[] rows = new GuiButton[ItemsContainer.PAGE_SIZE];
    private static final String[] FORM_NAMES={"drinkable","splash","lingering"};
    private static final Item[] FORM_ITEMS={Items.POTIONITEM,Items.SPLASH_POTION,Items.LINGERING_POTION};
    private boolean current() { return data().hasKey("view") && data().getInteger("view")==stand.view().ordinal(); }
    private boolean details() { return current() && data().hasKey("id"); }
    private static String tr(String key,Object... args) { return I18n.format("materialalchemy."+key,args); }
    private NBTTagList costs() { return data().getTagList("costs",10); }
    private NBTTagList choices() { return data().getTagList("rows",10); }
    private int costPage;
    private net.minecraft.client.gui.GuiTextField search;
    private net.minecraft.client.gui.FontRenderer searchFont;
    private static final class SearchFont extends net.minecraft.client.gui.FontRenderer {
        private final net.minecraft.client.gui.FontRenderer labels;

        SearchFont(Minecraft client) {
            super(client.gameSettings, new ResourceLocation("textures/font/ascii.png"), client.getTextureManager(), false);
            labels = client.fontRenderer;
            FONT_HEIGHT = labels.FONT_HEIGHT;
        }

        @Override public int drawStringWithShadow(String text, float x, float y, int color) {
            return labels.drawString(text, x, y, color, false);
        }

        @Override public int getStringWidth(String text) { return labels.getStringWidth(text); }
        @Override public String trimStringToWidth(String text, int width, boolean reverse) {
            return labels.trimStringToWidth(text, width, reverse);
        }
    }

    private final EffectDirectory directory = new EffectDirectory();

    private boolean recipesList() { return current() && stand.view()==View.RECIPES && !details(); }
    private boolean directoryOpen() { return recipesList() && data().getString("effect").isEmpty(); }
    private EffectDirectory.Entry entry(int row) { return directory.matches.get(directory.page*rows.length+row); }
    private int pages() {
        return directoryOpen() ? Math.max(1,(directory.matches.size()+rows.length-1)/rows.length) : data().getInteger("pages");
    }
    private int page() { return directoryOpen() ? directory.page : data().getInteger("page"); }
    private String rowName(int i) {
        if (directoryOpen()) return entry(i).name;
        NBTTagCompound row=choices().getCompoundTagAt(i);
        if (!recipesList()) return row.getString("name");
        String form=tr(FORM_NAMES[row.getInteger("form")]);
        String name=row.getString("name");
        return name.equals(effectTitle()) ? form : form+" / "+name;
    }
    private String effectTitle() {
        net.minecraft.potion.Potion effect=net.minecraft.potion.Potion.getPotionFromResourceLocation(data().getString("effect"));
        return effect==null ? "" : I18n.format(effect.getName());
    }
    private String fit(String value,int width) {
        return fontRenderer.getStringWidth(value)<=width ? value
            : fontRenderer.trimStringToWidth(value,width-fontRenderer.getStringWidth("..."))+"...";
    }
    private final BrewCostTooltip brewCosts = new BrewCostTooltip();
    private net.minecraft.nbt.NBTTagCompound data() { return stand.preview; }
    private static final int BODY_WIDTH = 176;
    private static final int SELECTOR_MARGIN = 4;
    private static final int SELECTOR_RIGHT = BODY_WIDTH - 3 - SELECTOR_MARGIN; // Inside the panel bevel.

    ItemsScreen(ItemsContainer container) {
        super(container);
        stand = container;
        xSize = 202;
        ySize = 222;
    }

    @Override public void initGui() {
        String savedSearch=search==null ? "" : search.getText();
        super.initGui();
        if (searchFont==null) searchFont=new SearchFont(mc);
        search=new net.minecraft.client.gui.GuiTextField(40,searchFont,guiLeft+92,guiTop+5,73,10);
        search.setEnableBackgroundDrawing(false);
        search.setTextColor(0x706876);
        search.setMaxStringLength(80);
        search.setText(savedSearch);
        addButton(new Tab(View.BREW, ItemStack.EMPTY));
        addButton(new Tab(View.ITEMS, new ItemStack(Blocks.CHEST)));
        addButton(new Tab(View.OUTPUT, new ItemStack(Blocks.HOPPER)));
        addButton(new Tab(View.RECIPES, ItemStack.EMPTY));
        brew = addButton(new BrewButton(guiLeft+DETAIL_LEFT, guiTop+82));
        back = addButton(new PageArrow(ItemsContainer.BACK,guiLeft+8,guiTop+3,-1));
        previous = addButton(new PageArrow(ItemsContainer.PREVIOUS,guiLeft+BODY_WIDTH/2-67,guiTop+105,-1));
        next = addButton(new PageArrow(ItemsContainer.NEXT,guiLeft+BODY_WIDTH/2+53,guiTop+105,1));
        more = addButton(new PageArrow(21,guiLeft+151,guiTop+62,1));
        for (int n=0;n<3;n++) forms[n]=addButton(new Entry(ItemsContainer.FORM_FIRST+n,SELECTOR_RIGHT-16-20*(forms.length-1-n),5,16,16));
        for (int n=0;n<rows.length;n++) {
            rows[n]=addButton(new Entry(30+n,8,25+19*n,160,18));
            lower[n]=addButton(new PageArrow(50+2*n,0,0,-1));
            higher[n]=addButton(new PageArrow(51+2*n,0,0,1));
        }
    }

    private final class BrewButton extends GuiButton {
        BrewButton(int x, int y) { super(20,x,y,126,20,""); }

        @Override public void drawButton(Minecraft client,int mx,int my,float ticks) {
            if (!visible) return;
            super.drawButton(client,mx,my,ticks);
            if (fontRenderer.getStringWidth(displayString)>width-48) return;
            ItemStack bottle = new ItemStack(data().getCompoundTag("bottle"));
            RenderHelper.enableGUIStandardItemLighting();
            itemRender.renderItemAndEffectIntoGUI(bottle,x+4,y+2);
            RenderHelper.disableStandardItemLighting();
        }
    }

    private static final class PageArrow extends GuiButton {
        private final int direction;

        PageArrow(int id, int x, int y, int direction) {
            super(id, x, y, 14, 12, "");
            this.direction = direction;
        }

        @Override public void drawButton(Minecraft client, int mouseX, int mouseY, float ticks) {
            if (!visible) return;
            hovered = mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
            int face = enabled && hovered ? 0xffdfdfdf : 0xffc6c6c6;
            drawRect(x, y, x + width, y + height, enabled ? 0xff797979 : 0xffaaaaaa);
            drawRect(x, y, x + width - 1, y + height - 1, enabled ? 0xfff1f1f1 : 0xffd5d5d5);
            drawRect(x + 1, y + 1, x + width - 1, y + height - 1, face);
            int color = !enabled ? 0xffa5a5a5 : hovered ? 0xff59436e : 0xff484848;
            for (int row = 0; row < 6; row++) {
                int inset = Math.min(row, 5 - row);
                int left = x + (direction > 0 ? 5 + inset : 7 - inset);
                drawRect(left, y + 3 + row, left + 2, y + 4 + row, color);
            }
        }
    }

    private final class Entry extends GuiButton {
        Entry(int id,int x,int y,int width,int height) {
            super(id,guiLeft+x,guiTop+y,width,height,"");
        }
        @Override public boolean mousePressed(Minecraft client,int mx,int my) {
            return !(recipesList() && !directoryOpen() && id>=30) && super.mousePressed(client,mx,my);
        }
        @Override public void drawButton(Minecraft client,int mx,int my,float ticks) {
            if (!visible) return;
            hovered=mx>=x && mx<x+width && my>=y && my<y+height;
            boolean filter=id<30;
            boolean chosen=filter ? data().getInteger("form")==id-ItemsContainer.FORM_FIRST
                    : !directoryOpen() && choices().getCompoundTagAt(id-30).getBoolean("focused");
            drawRect(x,y,x+width,y+height,chosen ? 0xff645838 : 0xff8b8b8b);
            drawRect(x+1,y+1,x+width-1,y+height-1,chosen ? 0xffead599 : hovered ? 0xffebe5d7 : 0xffdcdcdc);
            ItemStack icon=directoryOpen() && !filter ? entry(id-30).icon : filter ? new ItemStack(FORM_ITEMS[id-ItemsContainer.FORM_FIRST])
                    : new ItemStack(choices().getCompoundTagAt(id-30).getCompoundTag("bottle"));
            RenderHelper.enableGUIStandardItemLighting();
            if (filter) {
                GlStateManager.pushMatrix();
                // Center the visible bottle artwork inside the frame. Lingering bottles have more transparent space above them.
                float topInset = icon.getItem()==Items.LINGERING_POTION ? 0.75F : 1.75F;
                GlStateManager.translate(x+1.5F,y+topInset,0);
                GlStateManager.scale(0.75F,0.75F,1);
                itemRender.renderItemAndEffectIntoGUI(icon,0,0);
                GlStateManager.popMatrix();
            } else {
                itemRender.renderItemAndEffectIntoGUI(icon,x+2,y+(height-16)/2);
            }
            RenderHelper.disableStandardItemLighting();
            if (!filter) {
                String name=rowName(id-30);
                NBTTagCompound row=choices().getCompoundTagAt(id-30);
                if (recipesList() && !directoryOpen() && !row.getString("name").equals(effectTitle())) {
                    fontRenderer.drawString(fit(row.getString("name"),width-32),x+22,y+1,0x383838);
                    fontRenderer.drawString(tr(FORM_NAMES[row.getInteger("form")]),x+22,y+9,0x55504a);
                } else fontRenderer.drawString(fit(name,width-32),x+22,y+5,0x383838);
                if (!recipesList() || directoryOpen()) fontRenderer.drawString(">",x+width-8,y+5,0x635e53);
                if (!directoryOpen()) {
                    String rank=rankText(icon);
                    int center=(lower[id-30].x+14+higher[id-30].x)/2;
                    fontRenderer.drawString(rank,center-fontRenderer.getStringWidth(rank)/2,y+5,0x55445f);
                }
            }
        }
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
            if (view == View.OUTPUT && data().getInteger("output") > 0) {
                String label=String.valueOf(data().getInteger("output"));
                fontRenderer.drawStringWithShadow(label,x+23-fontRenderer.getStringWidth(label),y+14,0xffffff);
            }
        }
    }

    private void navigate(int action) {
        if (directoryOpen() && (action==ItemsContainer.PREVIOUS || action==ItemsContainer.NEXT)) {
            directory.page=Math.max(0,Math.min(pages()-1,directory.page+(action==ItemsContainer.NEXT ? 1 : -1)));
            return;
        }
        search.setFocused(false);
        if (stand.enchantItem(mc.player,action))
            BrewChannel.CHANNEL.sendToServer(new BrewChannel.Request(stand.windowId,0,"",16+action));
    }
    @Override protected void actionPerformed(GuiButton b) {
        brewCosts.reset();
        lastBill="";
        if (b==more) { costPage++; return; }
        costPage=0;
        if (b.id>=50) {
            NBTTagCompound row=choices().getCompoundTagAt((b.id-50)/2);
            BrewChannel.CHANNEL.sendToServer(new BrewChannel.Request(stand.windowId,data().getLong("ticket"),
                    row.getString("id"),b.id%2==1 ? 2 : 5));
            return;
        }
        if (b.id>=30 && directoryOpen()) {
            directory.update(stand.clientEffects,stand.directoryRevision,search.getText());
            if (directory.page*rows.length+b.id-30 >= directory.matches.size()) return;
            search.setFocused(false);
            BrewChannel.CHANNEL.sendToServer(new BrewChannel.Request(stand.windowId,data().getLong("ticket"),entry(b.id-30).id,4));
            return;
        }
        if (b==brew || b.id>=30) {
            String id=b==brew ? data().getString("id") : choices().getCompoundTagAt(b.id-30).getString("id");
            BrewChannel.CHANNEL.sendToServer(new BrewChannel.Request(stand.windowId,data().getLong("ticket"),id,b==brew ? 0 : 1));
        } else navigate(b.id);
    }

    @Override public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int delta=Mouse.getEventDWheel();
        if (delta!=0 && isShiftKeyDown() && ((brew.visible && brew.isMouseOver()) ||
                (!directoryOpen() && Arrays.stream(rows).anyMatch(b -> b.visible && b.isMouseOver())))) {
            brewCosts.scroll(delta>0 ? -1 : 1);
            return;
        }
        if (delta!=0 && current() && !details() && pages()>1)
            navigate(delta>0 ? ItemsContainer.PREVIOUS : ItemsContainer.NEXT);
    }

    @Override protected void mouseClicked(int x,int y,int button) throws IOException {
        if (directoryOpen()) search.mouseClicked(x,y,button);
        super.mouseClicked(x,y,button);
    }
    @Override protected void keyTyped(char ch,int key) throws IOException {
        if (directoryOpen() && search.isFocused() && search.textboxKeyTyped(ch,key)) return;
        super.keyTyped(ch,key);
    }
    @Override public void updateScreen() {
        super.updateScreen();
        search.updateCursorCounter();
    }

    @Override public void drawScreen(int mx,int my,float ticks) {
        boolean list=current() && !details() && (stand.view()==View.BREW || stand.view()==View.RECIPES);
        for (GuiButton b:forms) b.visible=list && stand.view()==View.BREW;
        if (directoryOpen()) directory.update(stand.clientEffects,stand.directoryRevision,search.getText());
        boolean recipes=recipesList();
        int visible=directoryOpen() ? directory.matches.size()-directory.page*rows.length : choices().tagCount();
        for (int i=0;i<rows.length;i++) {
            rows[i].visible=list && i<visible;
            rows[i].x=guiLeft+8;
            rows[i].width=160;
            rows[i].y=guiTop+(directoryOpen() ? 20+17*i : 25+19*i);
            rows[i].height=directoryOpen() ? 16 : 18;
            NBTTagCompound row=choices().getCompoundTagAt(i);
            boolean formula=rows[i].visible && !directoryOpen();
            boolean multiple=row.getBoolean("lower") || row.getBoolean("higher");
            lower[i].visible=higher[i].visible=formula && multiple;
            lower[i].enabled=row.getBoolean("lower");
            higher[i].enabled=row.getBoolean("higher");
            if (formula) {
                String rank=rankText(new ItemStack(row.getCompoundTag("bottle")));
                higher[i].x=guiLeft+SELECTOR_RIGHT-higher[i].width;
                lower[i].x=higher[i].x-14-Math.max(16,fontRenderer.getStringWidth(rank)+4);
                lower[i].y=higher[i].y=rows[i].y+3;
                rows[i].width=lower[i].x-rows[i].x-SELECTOR_MARGIN;
            }
        }
        brew.visible=details() && stand.view()==View.BREW;
        brew.enabled=data().getBoolean("ready") && !mc.player.isSpectator();
        int yield=data().getInteger("yield");
        brew.displayString=tr(yield==1 ? "brew_one" : "brew_many",yield);
        back.visible=details() || (recipesList() && !directoryOpen());
        more.visible=details() && costs().tagCount()>6;
        previous.visible=next.visible=list && pages()>1;
        previous.enabled=page()>0;
        next.enabled=page()+1<pages();
        drawDefaultBackground();
        super.drawScreen(mx,my,ticks);
        if (directoryOpen() && data().getInteger("count")>0) {
            GlStateManager.disableLighting();
            int left=guiLeft+88, top=guiTop+3;
            drawRect(left,top,left+81,top+12,0xffeeeeee);
            drawRect(left,top,left+80,top+11,0xff888888);
            drawRect(left+1,top+1,left+80,top+11,search.isFocused() ? 0xffe4e4e4 : 0xffd6d6d6);
            search.drawTextBox();
            if (mx>=left && mx<left+81 && my>=top && my<top+12)
                drawHoveringText(tr("search"),mx,my);
        }
        renderHoveredToolTip(mx,my);
        for (GuiButton b:buttonList) if (b.visible && b.isMouseOver()) {
            if (b instanceof Tab || b==back) drawHoveringText(b==back ? tr("back") : b.displayString,mx,my);
            else if (b.id>=50) {
                drawHoveringText(tr(b.id%2==1 ? "next_level" : "previous_level"),mx,my);
                return;
            }
            else if (b==previous || b==next || b==more) drawHoveringText(tr(b==previous ? "previous_page" : b==next ? "next_page" : "more_costs"),mx,my);
            else if (b==brew) drawBrewTooltip(mx,my);
            else if (b.id>=10 && b.id<=12) drawHoveringText(tr(FORM_NAMES[b.id-10]),mx,my);
            else if (b.id>=30) {
                int row=b.id-30;
                if (!directoryOpen()) drawRowBill(row,mx,my);
                else drawHoveringText(rowName(row),mx,my);
            }
        }
        if (details() && my>=guiTop+3 && my<guiTop+14) {
            int start=32+fontRenderer.getStringWidth(title(stand.view()));
            String formula=data().getString("name");
            if (mx>=guiLeft+start && mx<guiLeft+168 && fontRenderer.getStringWidth(formula)>168-start)
                drawHoveringText(formula,mx,my);
        }
        if (details() && mx>=guiLeft+8 && mx<guiLeft+148 && my>=guiTop+17 && my<guiTop+45) {
            ItemStack bottle=new ItemStack(data().getCompoundTag("bottle"));
            PotionEffect effect=BottleDescription.markedEffect(bottle);
            if (effect!=null) {
                String hint=BottleDescription.hint(bottle,effect);
                String name=I18n.format(effect.getEffectName())+" "+BottleDescription.potency(effect);
                if (my<guiTop+29 && headingTrimmed) drawHoveringText(name,mx,my);
                else if (!hint.isEmpty()) drawHoveringText(hint,mx,my);
            }
        }
        if (details() && my>=guiTop+COST_TOP && my<guiTop+COST_TOP+18) {
            int offset=mx-guiLeft-DETAIL_LEFT;
            if (offset>=0 && offset/COST_SPACING<visibleCosts() && offset%COST_SPACING<18) {
                NBTTagCompound c=costs().getCompoundTagAt(firstCost()+offset/COST_SPACING);
                drawHoveringText(Arrays.asList(ingredient(c).getDisplayName(),tr("cost_hint",c.getInteger("need"),c.getInteger("have"))),mx,my);
            }
        }
    }
    private static int deficit(NBTTagCompound cost) {
        return Math.max(0,cost.getInteger("need")-cost.getInteger("have"));
    }

    private String lastBill="";

    private void drawRowBill(int i,int mx,int my) {
        NBTTagCompound row=choices().getCompoundTagAt(i);
        ItemStack bottle=new ItemStack(row.getCompoundTag("bottle"));
        String rank=rankText(bottle);
        String key=row.getString("id")+":"+rank;
        if (!key.equals(lastBill)) brewCosts.reset();
        lastBill=key;
        brewCosts.begin(width);
        if (recipesList()) {
            brewCosts.text(row.getString("name")+" "+rank,0xffffff);
            PotionEffect effect=BottleDescription.markedEffect(bottle);
            if (effect!=null) {
                brewCosts.text(tr("form_duration",tr(FORM_NAMES[row.getInteger("form")]),BottleDescription.duration(bottle,effect)),0xdddddd);
                String hint=BottleDescription.hint(bottle,effect);
                if (!hint.isEmpty()) brewCosts.text(hint,0xdddddd);
            }
            brewCosts.text(tr("yield",row.getInteger("yield")),0xffffff);
        } else brewCosts.text(rowName(i)+" "+rank,0xffffff);
        NBTTagList bill=row.getTagList("costs",10);
        for (int n=0;n<bill.tagCount();n++) {
            NBTTagCompound cost=bill.getCompoundTagAt(n);
            brewCosts.cost(ingredient(cost),cost.getInteger("have"),cost.getInteger("need"));
        }
        brewCosts.draw(mx,my,width,height,"");
    }

    private String rankText(ItemStack bottle) {
        PotionEffect effect=BottleDescription.markedEffect(bottle);
        if (effect==null) return "";
        String rank=BottleDescription.potency(effect);
        return fontRenderer.getStringWidth(rank)>32 ? Integer.toString(effect.getAmplifier()+1) : rank;
    }

    private void drawBrewTooltip(int mouseX,int mouseY) {
        brewCosts.begin(width);
        NBTTagList ingredients=costs();
        boolean paged=ingredients.tagCount()>6 && ingredients.tagCount()*18+44>height;
        int first=paged ? firstCost() : 0;
        int end=paged ? first+visibleCosts() : ingredients.tagCount();
        for (int i=first;i<end;i++) {
            NBTTagCompound cost=ingredients.getCompoundTagAt(i);
            brewCosts.cost(ingredient(cost),cost.getInteger("have"),cost.getInteger("need"));
        }
        int room=data().getInteger("room"), yield=data().getInteger("yield");
        if (room<yield) brewCosts.text(tr("output_room",room,yield),0xff5555);
        String hint=paged ? tr("cost_page",first/6+1,(ingredients.tagCount()+5)/6) : "";
        brewCosts.draw(mouseX,mouseY,width,height,hint);
    }

    @Override protected void drawGuiContainerBackgroundLayer(float ticks,int mx,int my) {
        GlStateManager.color(1,1,1,1);
        mc.getTextureManager().bindTexture(PANEL);
        drawTexturedModalRect(guiLeft,guiTop,0,0,BODY_WIDTH,125);
        if (stand.view()!=View.ITEMS && stand.view()!=View.OUTPUT) {
            drawRect(guiLeft+6,guiTop+16,guiLeft+170,guiTop+125,0xffc6c6c6);
            GlStateManager.color(1,1,1,1);
        }
        if (details()) {
            for (int i=0;i<visibleCosts();i++) {
                int left=guiLeft+DETAIL_LEFT+i*COST_SPACING;
                int top=guiTop+COST_TOP;
                if (deficit(costs().getCompoundTagAt(firstCost()+i))>0) {
                    // One pixel outside the bevel keeps both the item and its count unobscured.
                    drawRect(left-1,top-1,left+19,top+19,0xff9b3529);
                    GlStateManager.color(1,1,1,1);
                }
                drawTexturedModalRect(left,top,7,17,18,18);
            }
        }
        drawTexturedModalRect(guiLeft,guiTop+125,0,126,BODY_WIDTH,96);
    }
    @Override protected void drawGuiContainerForegroundLayer(int x,int y) {
        boolean headerIcon=!back.visible && (stand.view()==View.BREW || stand.view()==View.RECIPES);
        if (headerIcon) {
            GlStateManager.color(1,1,1,1);
            mc.getTextureManager().bindTexture(stand.view()==View.BREW ? BREW_POTION : RECIPE_BOOK);
            drawModalRectWithCustomSizedTexture(5,stand.view()==View.BREW ? 3 : 1,0,0,16,16,16,16);
        }
        fontRenderer.drawString(title(stand.view()),back.visible ? 26 : headerIcon ? 22 : 8,5,0x404040);
        fontRenderer.drawString(I18n.format("container.inventory"),8,128,0x404040);
        if (!current()) return;
        if (details()) { drawDetail(); return; }
        if (stand.view()!=View.BREW && stand.view()!=View.RECIPES) return;
        if (pages()>1) {
            String label=tr("page",page()+1,pages());
            fontRenderer.drawString(label,(BODY_WIDTH-fontRenderer.getStringWidth(label))/2,108,0x49443d);
        }
        if (directoryOpen() && data().getInteger("count")>0) {
            if (directory.matches.isEmpty()) fontRenderer.drawString(tr("no_matches"),9,22,0x49443d);
            return;
        }
        if (recipesList() && !directoryOpen()) fontRenderer.drawString(fit(effectTitle(),160),8,16,0x404040);
        if (choices().tagCount()==0) {
            if (stand.view()==View.RECIPES) fontRenderer.drawSplitString(tr("empty"),8,24,158,0x555555);
            else if(data().getInteger("count")>0) fontRenderer.drawSplitString(tr("no_affordable"),34,33,130,0x555555);
        }
    }
    private static final int DETAIL_TEXT_COLOR = 0x404040;
    private static final int DETAIL_LEFT = 8;
    private static final int COST_TOP = 59;
    private static final int COST_SPACING = 20;
    private int visibleCosts() { return Math.min(6,costs().tagCount()-firstCost()); }
    private int firstCost() { return 6*Math.floorMod(costPage,Math.max(1,(costs().tagCount()+5)/6)); }
    private ItemStack ingredient(NBTTagCompound c) { return new ItemStack(Item.getByNameOrId(c.getString("item"))); }

    private boolean headingTrimmed;

    private void drawDetail() {
        ItemStack bottle=new ItemStack(data().getCompoundTag("bottle"));
        PotionEffect effect=PotionUtils.getEffectsFromStack(bottle).get(0);
        String effectName=I18n.format(effect.getEffectName());
        String formula=data().getString("name");
        if (!formula.equals(effectName)) {
            int left = 32 + fontRenderer.getStringWidth(title(stand.view()));
            String label=fontRenderer.getStringWidth(formula)<=168-left ? formula
                    : fontRenderer.trimStringToWidth(formula,168-left-fontRenderer.getStringWidth("..."))+"...";
            fontRenderer.drawString(label,left,5,0x554d44);
        }
        itemRender.renderItemAndEffectIntoGUI(bottle,8,21);
        String suffix=" "+rankText(bottle);
        float headingScale=Math.max(0.85F,Math.min(1.0F,138F/fontRenderer.getStringWidth(effectName+suffix)));
        String shortName=fit(effectName,(int)(138/headingScale)-fontRenderer.getStringWidth(suffix));
        headingTrimmed=!shortName.equals(effectName);
        String headingLabel=shortName+suffix;
        GlStateManager.pushMatrix();
        GlStateManager.translate(30,19,0);
        GlStateManager.scale(headingScale,headingScale,1.0F);
        fontRenderer.drawString(headingLabel,0,0,0x302720);
        GlStateManager.popMatrix();
        int form=bottle.getItem()==Items.SPLASH_POTION ? 1 : bottle.getItem()==Items.LINGERING_POTION ? 2 : 0;
        String duration=BottleDescription.duration(bottle,effect);
        if (form==0 || effect.getPotion().isInstant()) {
            String line=tr("form_duration",tr(FORM_NAMES[form]),duration);
            fontRenderer.drawString(line,30,32,0x49443d);
        } else {
            fontRenderer.drawString(tr(FORM_NAMES[form]),30,29,0x49443d);
            int left=8;
            float durationScale=Math.min(1.0F,(168-left)/(float)Math.max(1,fontRenderer.getStringWidth(duration)));
            GlStateManager.pushMatrix();
            GlStateManager.translate(left,39,0);
            GlStateManager.scale(durationScale,durationScale,1);
            fontRenderer.drawString(duration,0,0,0x49443d);
            GlStateManager.popMatrix();
        }
        GlStateManager.disableLighting();
        fontRenderer.drawString(tr("ingredients"),DETAIL_LEFT,47,DETAIL_TEXT_COLOR);
        GlStateManager.enableLighting();

        for (int i=0;i<costs().tagCount();i++) {
            NBTTagCompound c=costs().getCompoundTagAt(i);
            ItemStack item=ingredient(c);

            int pos=i-firstCost();
            if (pos<0 || pos>=6) continue;
            int x=DETAIL_LEFT+1+COST_SPACING*pos;
            itemRender.renderItemAndEffectIntoGUI(item,x,COST_TOP+1);
            String count=String.valueOf(c.getInteger("need"));
            GlStateManager.disableLighting();
            GlStateManager.disableDepth();
            fontRenderer.drawStringWithShadow(count,x+15-fontRenderer.getStringWidth(count),COST_TOP+8,0xffffff);
            GlStateManager.enableDepth();
            GlStateManager.enableLighting();
        }
    }
}
