package com.mahghuuuls.materialalchemy.client;

import net.minecraft.client.resources.I18n;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import java.util.ArrayList;
import java.util.List;

/** Item-lined recipe panel based on the released Material Enchanting screen. */
final class BrewCostTooltip extends Gui {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final List<TipLine> lines = new ArrayList<>();
    private int panel, tipOffset, maxScroll;
    void begin(int width) { lines.clear(); panel = Math.min(178, width - 12); }
    boolean scroll(int direction) {
        int next = Math.max(0, Math.min(maxScroll, tipOffset + direction));
        if (next == tipOffset) return false;
        tipOffset = next;
        return true;
    }
    void reset() { tipOffset = 0; }
    void text(String text, int color) {
        if (text.isEmpty()) lines.add(new TipLine("", "", null, color));
        else addText(lines, text, panel - 10, color);
    }
    void cost(ItemStack stack, int have, int need) {
        boolean missing = have < need;
        int ink = missing ? 0xff5555 : 0x55ff55;
        String label = stack.getDisplayName();
        if (missing) label = I18n.format("materialalchemy.short_cost",label,need-have);
        String ratio = have + "/" + need;
        List<String> parts = mc.fontRenderer.listFormattedStringToWidth(label,
                Math.max(24,panel-33-mc.fontRenderer.getStringWidth(ratio)));
        lines.add(new TipLine(parts.get(0),ratio,stack,ink));
        for (int i=1;i<parts.size();i++) lines.add(new TipLine(parts.get(i),"",null,missing ? ink : 0xffffff));
    }

    private void drawItem(ItemStack item, int x, int y) {
        GlStateManager.color(1,1,1,1);
        RenderHelper.enableGUIStandardItemLighting();
        mc.getRenderItem().renderItemAndEffectIntoGUI(item,x,y);
        RenderHelper.disableStandardItemLighting();
    }
    private static final class TipLine {
        final String text, ratio;
        final ItemStack item;
        final int color;
        TipLine(String text, String ratio, ItemStack item, int color) {
            this.text = text;
            this.ratio = ratio;
            this.item = item;
            this.color = color;
        }
        int height() { return item == null ? 11 : 18; }
    }

    private void addText(List<TipLine> lines, String text, int width, int color) {
        for (String part : mc.fontRenderer.listFormattedStringToWidth(text, width))
            lines.add(new TipLine(part, "", null, color));
    }


    void draw(int mouseX,int mouseY,int width,int height,String pageHint) {

        int content = lines.stream().mapToInt(TipLine::height).sum();
        boolean scrollable = content + 8 + (pageHint.isEmpty() ? 0 : 22) > height - 6;
        boolean footer = scrollable || !pageHint.isEmpty();
        int budget = height - (footer ? 36 : 14);
        int maxOffset = lines.size(), tail = 0;
        while (maxOffset > 0 && tail + lines.get(maxOffset - 1).height() <= budget)
            tail += lines.get(--maxOffset).height();
        maxScroll = maxOffset;
        tipOffset = Math.min(tipOffset, maxOffset);
        int end = tipOffset, used = 0;
        while (end < lines.size() && used + lines.get(end).height() <= budget) used += lines.get(end++).height();
        // Line heights include space before the next line. Leave it out below the last one.
        int trailingSpace = footer || end == tipOffset || lines.get(end - 1).item == null ? 4 : 3;
        int h = used + 8 + (footer ? 22 : 0) - trailingSpace;
        int left = mouseX + 11 + panel < width ? mouseX + 11 : Math.max(2, mouseX - panel - 8);
        int top = Math.max(2, Math.min(mouseY - 8, height - h - 2));
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        drawRect(left, top, left + panel, top + h, 0xff503667);
        drawRect(left + 1, top + 1, left + panel - 1, top + h - 1, 0xff1a1124);
        int y = top + 4;
        for (int n = tipOffset; n < end; n++) {
            TipLine line = lines.get(n);
            if (line.item == null) mc.fontRenderer.drawString(line.text,left+5,y,line.color);
            else {
                drawItem(line.item, left + 4, y);
                GlStateManager.disableDepth();
                // Center the default font's seven visible pixels in the 16-pixel item icon.
                int textY = y + 5;
                mc.fontRenderer.drawString(line.text, left + 23, textY, line.color==0xff5555 ? line.color : 0xffffff);
                mc.fontRenderer.drawString(line.ratio, left + panel - 5 - mc.fontRenderer.getStringWidth(line.ratio), textY, line.color);
            }
            y += line.height();
        }
        if (scrollable) mc.fontRenderer.drawString(I18n.format("materialalchemy.tooltip_scroll"),
                left+5,pageHint.isEmpty() ? y+11 : y,0xb7a7c3);
        if (!pageHint.isEmpty()) mc.fontRenderer.drawString(pageHint,left+5,y+11,0xb7a7c3);
        GlStateManager.enableDepth();
    }
}
