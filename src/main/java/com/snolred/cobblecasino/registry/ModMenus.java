package com.snolred.cobblecasino.registry;

import com.snolred.cobblecasino.CobbleCasino;
import com.snolred.cobblecasino.menu.AtmMenu;
import com.snolred.cobblecasino.menu.BankMenu;
import com.snolred.cobblecasino.menu.ExchangeMenu;
import com.snolred.cobblecasino.menu.LaundryMenu;
import com.snolred.cobblecasino.menu.VaultMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, CobbleCasino.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<ExchangeMenu>> EXCHANGE = MENUS.register("exchange", () -> IMenuTypeExtension.create(ExchangeMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<BankMenu>> BANK = MENUS.register("bank", () -> IMenuTypeExtension.create(BankMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<AtmMenu>> ATM = MENUS.register("atm", () -> IMenuTypeExtension.create(AtmMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<VaultMenu>> VAULT = MENUS.register("vault", () -> IMenuTypeExtension.create(VaultMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<LaundryMenu>> LAUNDRY = MENUS.register("laundry", () -> IMenuTypeExtension.create(LaundryMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<com.snolred.cobblecasino.menu.SlotMenu>> SLOT =
            MENUS.register("slot", () -> IMenuTypeExtension.create(com.snolred.cobblecasino.menu.SlotMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.snolred.cobblecasino.menu.RouletteMenu>> ROULETTE =
            MENUS.register("roulette", () -> IMenuTypeExtension.create(com.snolred.cobblecasino.menu.RouletteMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.snolred.cobblecasino.menu.PrizeMenu>> PRIZE =
            MENUS.register("prize", () -> IMenuTypeExtension.create(com.snolred.cobblecasino.menu.PrizeMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<com.snolred.cobblecasino.menu.HouseMenu>> HOUSE =
            MENUS.register("house", () -> IMenuTypeExtension.create(com.snolred.cobblecasino.menu.HouseMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.snolred.cobblecasino.menu.DiceMenu>> DICE =
            MENUS.register("dice", () -> IMenuTypeExtension.create(com.snolred.cobblecasino.menu.DiceMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.snolred.cobblecasino.menu.BlackjackMenu>> BLACKJACK =
            MENUS.register("blackjack", () -> IMenuTypeExtension.create(com.snolred.cobblecasino.menu.BlackjackMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.snolred.cobblecasino.menu.PokerMenu>> POKER =
            MENUS.register("poker", () -> IMenuTypeExtension.create(com.snolred.cobblecasino.menu.PokerMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.snolred.cobblecasino.menu.CoinDuelMenu>> COIN_DUEL =
            MENUS.register("coin_duel", () -> IMenuTypeExtension.create(com.snolred.cobblecasino.menu.CoinDuelMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.snolred.cobblecasino.menu.VaultDoorMenu>> VAULT_DOOR =
            MENUS.register("vault_door", () -> IMenuTypeExtension.create(com.snolred.cobblecasino.menu.VaultDoorMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.snolred.cobblecasino.menu.LoanSharkMenu>> LOAN_SHARK =
            MENUS.register("loan_shark", () -> IMenuTypeExtension.create(com.snolred.cobblecasino.menu.LoanSharkMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.snolred.cobblecasino.menu.ArmsMenu>> ARMS =
            MENUS.register("arms", () -> IMenuTypeExtension.create(com.snolred.cobblecasino.menu.ArmsMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<com.snolred.cobblecasino.menu.CrashMenu>> CRASH =
            MENUS.register("crash", () -> IMenuTypeExtension.create(com.snolred.cobblecasino.menu.CrashMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.snolred.cobblecasino.menu.RaceMenu>> RACE =
            MENUS.register("race", () -> IMenuTypeExtension.create(com.snolred.cobblecasino.menu.RaceMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.snolred.cobblecasino.menu.ArenaMenu>> ARENA =
            MENUS.register("arena", () -> IMenuTypeExtension.create(com.snolred.cobblecasino.menu.ArenaMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.snolred.cobblecasino.menu.LottoMenu>> LOTTO =
            MENUS.register("lotto", () -> IMenuTypeExtension.create(com.snolred.cobblecasino.menu.LottoMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.snolred.cobblecasino.menu.GachaMenu>> GACHA =
            MENUS.register("gacha", () -> IMenuTypeExtension.create(com.snolred.cobblecasino.menu.GachaMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.snolred.cobblecasino.menu.OreShopMenu>> ORE_SHOP =
            MENUS.register("ore_shop", () -> IMenuTypeExtension.create(com.snolred.cobblecasino.menu.OreShopMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<com.snolred.cobblecasino.menu.TableGameMenu>> TABLE_GAME =
            MENUS.register("table_game", () -> IMenuTypeExtension.create(com.snolred.cobblecasino.menu.TableGameMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.snolred.cobblecasino.menu.DrinkMenu>> DRINK =
            MENUS.register("drink", () -> IMenuTypeExtension.create(com.snolred.cobblecasino.menu.DrinkMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.snolred.cobblecasino.menu.PassportMenu>> PASSPORT =
            MENUS.register("passport", () -> IMenuTypeExtension.create(com.snolred.cobblecasino.menu.PassportMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.snolred.cobblecasino.menu.OfficeMenu>> OFFICE =
            MENUS.register("office", () -> IMenuTypeExtension.create(com.snolred.cobblecasino.menu.OfficeMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<com.snolred.cobblecasino.menu.CrackMenu>> CRACK =
            MENUS.register("crack", () -> IMenuTypeExtension.create(com.snolred.cobblecasino.menu.CrackMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<com.snolred.cobblecasino.menu.StreakMenu>> STREAK =
            MENUS.register("streak", () -> IMenuTypeExtension.create(com.snolred.cobblecasino.menu.StreakMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.snolred.cobblecasino.menu.EndlessMenu>> ENDLESS =
            MENUS.register("endless", () -> IMenuTypeExtension.create(com.snolred.cobblecasino.menu.EndlessMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.snolred.cobblecasino.menu.ChallengeMenu>> CHALLENGE =
            MENUS.register("challenge", () -> IMenuTypeExtension.create(com.snolred.cobblecasino.menu.ChallengeMenu::new));

    private ModMenus() {}
}
