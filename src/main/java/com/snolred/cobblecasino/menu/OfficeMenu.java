package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.bank.Tiers;
import com.snolred.cobblecasino.bank.Zones;
import com.snolred.cobblecasino.game.Business;
import com.snolred.cobblecasino.game.Perks;
import com.snolred.cobblecasino.game.Progress;
import com.snolred.cobblecasino.game.Wager;
import com.snolred.cobblecasino.registry.ModMenus;
import com.snolred.cobblecasino.world.ProgressData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

/**
 * 카지노 사무실 (경영). 주인만 열 수 있다: 영업 시작(허가 수수료) · 금고 정산 · 업그레이드(광고 · 직원 · VIP 서비스) · 영업 중지 · 이름 바꾸기.
 * 손님 계산은 game.Business.
 */
public class OfficeMenu extends CasinoMenu {
    public static final int A_OPEN = 1, A_COLLECT = 2, A_ADS = 3, A_STAFF = 4, A_VIP = 5, A_CLOSE = 6, A_RENAME = 7, A_SCAN = 8;

    public OfficeMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (BlockPos) null);
    }

    private OfficeMenu(int id, Inventory inv, @Nullable BlockPos pos) {
        super(ModMenus.OFFICE.get(), id, inv, pos);
    }

    public static void open(ServerPlayer sp, BlockPos pos) {
        ProgressData.Biz b = Business.of(sp.level(), pos);
        if (b == null) {
            Business.place((ServerLevel) sp.level(), pos, sp);
            b = Business.of(sp.level(), pos);
        }
        if (b != null && b.owner != null && !b.owner.equals(sp.getUUID())) {
            sp.sendOverlayMessage(Component.literal("🏢 " + b.ownerName + " 님의 카지노 사무실이에요. 오늘 수입 " + fmt(b.today) + "칩"));
            return;
        }
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new OfficeMenu(id, inv, pos), Component.translatable("container.cobblecasino.office")), buf -> {});
        if (sp.containerMenu instanceof OfficeMenu m) {
            if (b != null) Business.scan((ServerLevel) sp.level(), pos, b);
            m.ok(b != null && b.open ? "영업 중이에요. 주변 12칸의 게임 기계와 장식이 손님을 불러요" : "영업 허가 수수료 " + fmt(Business.OPEN_FEE) + "칩을 내면 영업을 시작해요");
            m.sync();
        }
    }

    private ProgressData.@Nullable Biz biz() {
        return pos == null ? null : Business.of(player.level(), pos);
    }

    private boolean pay(ServerPlayer sp, long cost) {
        if (Wager.take(sp, cost) == null) {
            fail("칩이 " + fmt(cost - Wager.available(sp)) + "개 모자라요");
            buzz();
            return false;
        }
        bank().burn(day(), cost);
        bank().setDirty();
        return true;
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        ProgressData.Biz b = biz();
        if (b == null) return;
        ProgressData d = ProgressData.get(sp.level().getServer());
        switch (action) {
            case A_OPEN -> {
                if (b.open) return;
                if (!Zones.inside((ServerLevel) sp.level(), pos)) {
                    fail("카지노 인장 구역 안에 사무실을 놓아야 해요");
                    return;
                }
                if (!b.licensed && !pay(sp, Business.OPEN_FEE)) return;
                b.licensed = true;
                b.open = true;
                Business.scan((ServerLevel) sp.level(), pos, b);
                sound(SoundEvents.PLAYER_LEVELUP, 1.2F);
                ok("영업을 시작했어요! 손님은 1분마다 계산돼요");
                Progress.unlock(sp, "open_casino");
            }
            case A_COLLECT -> {
                if (b.till <= 0) {
                    fail("금고가 비어 있어요");
                    return;
                }
                long v = b.till;
                b.till = 0;
                Chips.give(sp, v, true);
                BankData bd = bank();
                bd.mint(day(), v);
                bd.record(day(), sp.getName().getString(), "카지노 경영", 0, v, b.name);
                bd.setDirty();
                sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F);
                ok(fmt(v) + "칩을 찾았어요 (더러운 칩, 세탁소에서 깨끗하게)");
            }
            case A_ADS -> {
                if (b.ads >= Business.ADS_COST.length) return;
                if (!pay(sp, Business.ADS_COST[b.ads])) return;
                b.ads++;
                ok("광고 " + b.ads + "단계! 손님이 더 와요");
            }
            case A_STAFF -> {
                if (b.staff >= Business.STAFF_COST.length) return;
                if (!pay(sp, Business.STAFF_COST[b.staff])) return;
                b.staff++;
                ok("직원 " + b.staff + "단계! 평판이 올라가요");
            }
            case A_VIP -> {
                if (b.vip >= Business.VIP_COST.length) return;
                if (!Perks.has(sp, Business.VIP_TIER)) {
                    fail("VIP 서비스는 " + Tiers.NAME[Business.VIP_TIER - 1] + " 등급부터 열 수 있어요");
                    return;
                }
                if (!pay(sp, Business.VIP_COST[b.vip])) return;
                b.vip++;
                ok("VIP 서비스 " + b.vip + "단계! 큰손 손님이 와요");
            }
            case A_CLOSE -> {
                b.open = false;
                ok("영업을 멈췄어요. 업그레이드는 그대로 남아요 (다시 열 때 수수료 없음)");
            }
            case A_RENAME -> {
                String n = text.trim();
                if (n.isEmpty() || n.length() > 20) {
                    fail("이름은 1~20자로 해 주세요");
                    return;
                }
                b.name = n;
                ok("이름을 '" + n + "'(으)로 바꿨어요");
            }
            case A_SCAN -> {
                Business.scan((ServerLevel) sp.level(), pos, b);
                ok("주변을 다시 세었어요");
            }
            default -> {
            }
        }
        d.setDirty();
    }

    @Override
    protected void write(CompoundTag t) {
        ProgressData.Biz b = biz();
        if (b == null) return;
        t.putString("name", b.name);
        t.putString("owner", b.ownerName);
        t.putBoolean("open", b.open);
        t.putBoolean("licensed", b.licensed);
        t.putLong("till", b.till);
        t.putLong("today", b.today);
        t.putLong("total", b.total);
        t.putLong("guests", b.guests);
        t.putInt("rep", b.rep);
        t.putInt("rep_target", Business.targetRep(b));
        t.putInt("ads", b.ads);
        t.putInt("staff", b.staff);
        t.putInt("vip", b.vip);
        t.putInt("machines", b.machines);
        t.putInt("decor", b.decor);
        t.putLong("per_min", b.perMinute);
        t.putLong("guests_min", Business.guestsPerMinute(b));
        t.putLong("upkeep", Business.upkeep(b));
        t.putLong("chips", Wager.available(player));
        t.putBoolean("vip_ok", Perks.has(player, Business.VIP_TIER));
    }
}
