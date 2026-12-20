package com.snolred.cobblecasino;

import com.mojang.logging.LogUtils;
import com.snolred.cobblecasino.event.CasinoCommands;
import com.snolred.cobblecasino.event.CasinoEvents;
import com.snolred.cobblecasino.net.CasinoNet;
import com.snolred.cobblecasino.registry.ModBlockEntities;
import com.snolred.cobblecasino.registry.ModBlocks;
import com.snolred.cobblecasino.registry.ModItems;
import com.snolred.cobblecasino.registry.ModMenus;
import com.snolred.cobblecasino.registry.ModTabs;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/** 코블 카지노: 라스베가스풍 대형 도박 모드. 0단계 = 칩 · 수표 · 은행 계좌와 카드 · 환전소 · ATM · 금고 · 세탁소 · 카지노 인장, 1단계 = 슬롯머신 · 룰렛 · 경품 상점,
 * 2단계 = 블랙잭 · 홀덤 · 대소 주사위 · 동전 결투 · 금고 털기 · 대출 · 사채와 수금꾼 · 뒷골목 무기 · 플레이어 하우스 · VIP 혜택,
 * 0.6.0 = 엘리트라 크래시 · 동물 레이스 · 몹 투기장 · 주간/즉석 복권 · 경품 뽑기 · 미확인 광석 */
@Mod(CobbleCasino.MODID)
public class CobbleCasino {
    public static final String MODID = "cobblecasino";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CobbleCasino(IEventBus modBus, ModContainer container) {
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModTabs.TABS.register(modBus);
        com.snolred.cobblecasino.registry.ModEntities.ENTITIES.register(modBus);
        modBus.addListener(com.snolred.cobblecasino.registry.ModEntities::onAttributes);
        modBus.addListener(CasinoNet::register);
        NeoForge.EVENT_BUS.register(CasinoEvents.class);
        NeoForge.EVENT_BUS.register(CasinoCommands.class);
        NeoForge.EVENT_BUS.register(com.snolred.cobblecasino.event.PrizeEffects.class);
        NeoForge.EVENT_BUS.register(com.snolred.cobblecasino.event.Phase2Events.class);
        NeoForge.EVENT_BUS.register(com.snolred.cobblecasino.event.Phase4Events.class);
        NeoForge.EVENT_BUS.register(com.snolred.cobblecasino.event.HudSync.class);
        modBus.addListener(com.snolred.cobblecasino.event.Phase4Events::onCreativeTabs);
        NeoForge.EVENT_BUS.register(com.snolred.cobblecasino.event.Phase8Events.class);
        modBus.addListener(com.snolred.cobblecasino.event.Phase8Events::onCreativeTabs);
        container.registerConfig(ModConfig.Type.SYNCED, CasinoConfig.SPEC);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
