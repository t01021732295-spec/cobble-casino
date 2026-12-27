package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.game.Progress;
import com.snolred.cobblecasino.menu.PassportMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** 카지노 수첩 화면: 랭킹 · 업적 · 등급 보상 탭 */
public class PassportScreen extends CasinoScreen<PassportMenu> {
    private static final UiButton.Style TAB = new UiButton.Style(0xFF2A2330, 0xFF2A2330, 0xFF5A4D62, 0xFFF4EFE6, false, UiButton.Shape.FLAT);
    private static final UiButton.Style TAB_SEL = new UiButton.Style(0xFFE9B949, 0xFFE9B949, 0xFFFFF1A8, 0xFF2A1D03, false, UiButton.Shape.FLAT);
    private static final String[] TABS = {"랭킹", "업적", "등급 보상"};
    private static final String[] RANKS = {"주간 이익", "최고 한 판", "누적 베팅", "무한의 탑", "챌린지"};
    private static final int PER_PAGE = 8;

    public PassportScreen(PassportMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 300, 214);
    }

    @Override
    protected String layoutKey() {
        CompoundTag t = st();
        return t.getIntOr("tab", 0) + "|" + t.getIntOr("rank", 0) + "|" + t.getIntOr("page", 0) + "|" + t.getIntOr("claimed", 1) + "|" + t.getIntOr("tier", 1);
    }

    @Override
    protected void build() {
        CompoundTag t = st();
        int tab = t.getIntOr("tab", 0);
        for (int i = 0; i < TABS.length; i++) {
            int k = i;
            button(TABS[i], 10 + i * 64, 22, 60, 16, i == tab ? TAB_SEL : TAB, () -> send(PassportMenu.A_TAB, k, ""));
        }
        if (tab == 0) {
            int rank = t.getIntOr("rank", 0);
            for (int i = 0; i < RANKS.length; i++) {
                int k = i;
                button(RANKS[i], 10 + i * 56, 42, 54, 14, i == rank ? TAB_SEL : TAB, () -> send(PassportMenu.A_RANK, k, ""));
            }
        } else if (tab == 1) {
            int page = t.getIntOr("page", 0);
            int pages = (Progress.ACH.size() + PER_PAGE - 1) / PER_PAGE;
            UiButton prev = button("◀", 214, 190, 20, 16, UiButton.DARK, () -> send(PassportMenu.A_PAGE, page - 1, ""));
            prev.active = page > 0;
            UiButton next = button("▶", 270, 190, 20, 16, UiButton.DARK, () -> send(PassportMenu.A_PAGE, page + 1, ""));
            next.active = page < pages - 1;
        } else {
            UiButton claim = button("보상 받기", 200, 190, 90, 18, UiButton.GOLD, () -> send(PassportMenu.A_CLAIM));
            claim.active = t.getIntOr("claimed", 1) < t.getIntOr("tier", 1);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        vegasPanel(g, x, y, w, h);
        header(g, x + 6, y + 5, w - 12, "★ 카지노 수첩 · HALL OF FAME ★");
        UiKit.round(g, x + 8, y + 60, w - 16, 126, 3, FELT);
        UiKit.outline(g, x + 9, y + 61, w - 18, 124, 0x66E9B949);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        int tab = t.getIntOr("tab", 0);
        if (tab == 0) {
            ListTag rows = t.getListOrEmpty("rows");
            int rank = t.getIntOr("rank", 0);
            if (rows.isEmpty()) UiKit.center(g, "아직 기록이 없어요. 한 판 해 보세요!", w / 2, 110, 0xFFC9C0B3);
            for (int i = 0; i < rows.size(); i++) {
                if (!(rows.get(i) instanceof CompoundTag c)) continue;
                int yy = 66 + i * 11;
                boolean me = c.getBooleanOr("me", false);
                int col = i == 0 ? 0xFFFFD75E : i == 1 ? 0xFFDCE6F2 : i == 2 ? 0xFFE0A060 : 0xFFF4EFE6;
                if (me) g.fill(12, yy - 1, w - 12, yy + 9, 0x44E9B949);
                UiKit.text(g, (i + 1) + "위", 16, yy, col);
                UiKit.text(g, c.getStringOr("n", "?"), 44, yy, me ? 0xFFFFE9A8 : 0xFFF4EFE6);
                long v = c.getLongOr("v", 0L);
                UiKit.right(g, rank == 3 ? fmt(v) + "층" : rank == 4 ? fmt(v) + "단계" : (rank == 0 && v > 0 ? "+" : "") + fmt(v) + "칩", w - 16, yy, v < 0 ? 0xFFFF8A9B : col);
            }
            int my = t.getIntOr("my_rank", -1);
            UiKit.text(g, my > 0 ? "내 순위 " + my + "위" : "내 순위 없음", 12, 192, 0xFFFFC34D);
            UiKit.right(g, "최고 한 판 " + fmt(t.getLongOr("best", 0L)) + "칩 (" + t.getStringOr("best_game", "-") + ")", w - 12, 192, 0xFFC9C0B3);
        } else if (tab == 1) {
            ListTag ach = t.getListOrEmpty("ach");
            int page = t.getIntOr("page", 0);
            for (int i = 0; i < PER_PAGE; i++) {
                int idx = page * PER_PAGE + i;
                if (idx >= ach.size() || !(ach.get(idx) instanceof CompoundTag c)) break;
                int yy = 64 + i * 15;
                boolean ok = c.getBooleanOr("ok", false);
                UiKit.text(g, ok ? "★" : "☆", 14, yy, ok ? 0xFFFFD75E : 0xFF6A5F70);
                UiKit.text(g, c.getStringOr("n", ""), 26, yy, ok ? 0xFFFFE9A8 : 0xFFC9C0B3);
                UiKit.right(g, fmt(c.getLongOr("r", 0L)) + "칩", w - 14, yy, ok ? 0xFF8CF0B0 : 0xFF9A8F84);
                String d = c.getStringOr("d", "");
                if (font.width(d) > 160) d = font.plainSubstrByWidth(d, 156) + "…";
                UiKit.text(g, d, 120, yy, 0xFF9A8F84);
            }
            UiKit.text(g, "달성 " + t.getIntOr("ach_done", 0) + " / " + ach.size() + " · 게임 " + t.getIntOr("games", 0) + "가지 해 봄", 12, 194, 0xFFFFC34D);
            UiKit.center(g, (page + 1) + "쪽", 252, 194, 0xFFC9C0B3);
        } else {
            ListTag rew = t.getListOrEmpty("rewards");
            int tier = t.getIntOr("tier", 1), claimed = t.getIntOr("claimed", 1);
            for (int i = 0; i < rew.size(); i++) {
                if (!(rew.get(i) instanceof CompoundTag c)) continue;
                int tr = i + 2, yy = 64 + i * 13;
                boolean got = tr <= claimed, can = !got && tr <= tier;
                int col = got ? 0xFF8CF0B0 : can ? 0xFFFFE9A8 : 0xFF8A7F90;
                UiKit.text(g, (got ? "✔ " : can ? "▶ " : "  ") + c.getStringOr("n", ""), 14, yy, col);
                String ex = fmt(c.getLongOr("chips", 0L)) + "칩 · " + c.getStringOr("extra", "");
                if (font.width(ex) > 196) ex = font.plainSubstrByWidth(ex, 192) + "…";
                UiKit.text(g, ex, 92, yy, col);
            }
            UiKit.text(g, "누적 베팅 " + fmt(t.getLongOr("total_bet", 0L)) + "칩", 12, 194, 0xFFFFC34D);
        }
        message(g, 12, 204, w - 24);
    }
}
