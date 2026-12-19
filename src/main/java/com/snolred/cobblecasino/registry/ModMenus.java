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

    private ModMenus() {}
}
