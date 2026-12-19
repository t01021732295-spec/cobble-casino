package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.CasinoConfig;
import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.game.House;
import com.snolred.cobblecasino.registry.ModMenus;
import com.snolred.cobblecasino.world.CasinoState;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

/**
 * 플레이어 하우스 관리 (룰렛 · 주사위 · 카드 테이블을 Shift+우클릭).
 * 주인 없는 테이블은 서버 하우스. 계좌에서 금고에 넣으면 내 하우스 테이블이 되고, 손님이 잃은 칩이 내 몫이 된다.
 * 금고에서 뺄 때는 넣은 원금까지 계좌로(깨끗한 돈), 넘는 이익은 더러운 칩으로 나온다.
 */
public class HouseMenu extends CasinoMenu {
    public static final int A_CLAIM = 1, A_DEPOSIT = 2, A_WITHDRAW = 3, A_CLOSE = 4;
    private String game = "";

    public HouseMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (BlockPos) null);
    }

    private HouseMenu(int id, Inventory inv, @Nullable BlockPos pos) {
        super(ModMenus.HOUSE.get(), id, inv, pos);
    }

    public static void open(ServerPlayer sp, BlockPos pos, String game) {
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new HouseMenu(id, inv, pos), Component.translatable("container.cobblecasino.house")),
                buf -> {});
        if (sp.containerMenu instanceof HouseMenu m) {
            m.game = game;
            CasinoState.House h = House.of((ServerLevel) sp.level(), pos);
            m.ok(h == null ? "지금은 서버 하우스 테이블이에요. 금고에 칩을 넣으면 내 테이블이 돼요"
                    : h.owner.equals(sp.getUUID()) ? "내 하우스 테이블이에요" : h.ownerName + " 님의 하우스 테이블이에요");
            m.sync();
        }
    }

    private CasinoState.@Nullable House house() {
        return House.of((ServerLevel) player.level(), pos);
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        if (pos == null) return;
        BankData d = bank();
        CasinoState cs = CasinoState.get(server());
        Optional<BankData.Account> oa = d.account(sp.getUUID());
        CasinoState.House h = house();
        if (oa.isEmpty()) {
            fail("은행 계좌가 있어야 하우스를 맡을 수 있어요");
            return;
        }
        BankData.Account a = oa.get();
        long min = CasinoConfig.HOUSE_MIN.get();
        switch (action) {
            case A_CLAIM -> {
                if (h != null) {
                    fail("이미 " + h.ownerName + " 님 테이블이에요");
                    return;
                }
                if (amount < min) {
                    fail("처음엔 금고에 " + fmt(min) + "칩 이상 넣어야 해요");
                    return;
                }
                if (a.balance < amount) {
                    fail("계좌 잔액이 모자라요 (잔액 " + fmt(a.balance) + "칩)");
                    return;
                }
                CasinoState.House nh = new CasinoState.House();
                nh.owner = sp.getUUID();
                nh.ownerName = sp.getName().getString();
                nh.bank = amount;
                nh.principal = amount;
                cs.houses.put(House.key(sp.level(), pos), nh);
                d.change(a, -amount, day(), "하우스 금고", game + " 테이블");
                cs.setDirty();
                ding();
                ok("이제 내 " + game + " 하우스 테이블이에요. 금고 " + fmt(amount) + "칩, 한 판 최대 베팅 " + fmt(House.maxBet(nh)) + "칩");
            }
            case A_DEPOSIT -> {
                if (h == null || !h.owner.equals(sp.getUUID())) {
                    fail("내 테이블이 아니에요");
                    return;
                }
                if (amount <= 0 || a.balance < amount) {
                    fail("계좌 잔액이 모자라요 (잔액 " + fmt(a.balance) + "칩)");
                    return;
                }
                d.change(a, -amount, day(), "하우스 금고", game + " 테이블");
                h.bank += amount;
                h.principal += amount;
                cs.setDirty();
                ding();
                ok("금고에 " + fmt(amount) + "칩을 넣었어요 (금고 " + fmt(h.bank) + "칩)");
            }
            case A_WITHDRAW, A_CLOSE -> {
                if (h == null || !h.owner.equals(sp.getUUID())) {
                    fail("내 테이블이 아니에요");
                    return;
                }
                if (h.reserved > 0) {
                    fail("손님이 아직 판을 하는 중이에요. 끝난 뒤에 빼 주세요");
                    return;
                }
                long take = action == A_CLOSE ? h.bank : Math.min(amount, h.bank);
                if (take <= 0) {
                    fail("뺄 금액을 정해 주세요");
                    return;
                }
                long clean = Math.min(take, h.principal);
                long dirty = take - clean;
                h.bank -= take;
                h.principal -= clean;
                if (clean > 0) d.change(a, clean, day(), "하우스 금고 회수", game + " 테이블");
                if (dirty > 0) Chips.give(sp, dirty, true);
                if (action == A_CLOSE) cs.houses.remove(House.key(sp.level(), pos));
                cs.setDirty();
                ding();
                ok((action == A_CLOSE ? "하우스를 닫았어요. " : "") + "원금 " + fmt(clean) + "칩은 계좌로"
                        + (dirty > 0 ? ", 이익 " + fmt(dirty) + "칩은 더러운 칩으로" : "") + " 돌려드렸어요");
            }
            default -> {
            }
        }
    }

    @Override
    protected void write(CompoundTag t) {
        if (pos == null) return;
        CasinoState.House h = house();
        t.putString("game", game);
        t.putBoolean("has", h != null);
        t.putLong("min", CasinoConfig.HOUSE_MIN.get());
        t.putInt("share", (int) Math.round(CasinoConfig.HOUSE_MAX_SHARE.get() * 100));
        t.putLong("balance", bank().account(player.getUUID()).map(a -> a.balance).orElse(-1L));
        if (h != null) {
            t.putString("owner", h.ownerName);
            t.putBoolean("mine", h.owner.equals(player.getUUID()));
            t.putLong("bank", h.bank);
            t.putLong("principal", h.principal);
            t.putLong("profit", h.profit);
            t.putLong("max", House.maxBet(h));
            t.putBoolean("open", House.open(h));
        }
    }
}
