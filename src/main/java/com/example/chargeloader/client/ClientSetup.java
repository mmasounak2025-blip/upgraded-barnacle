package com.example.chargeloader.client;

import com.example.chargeloader.ChargeLoaderMod;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = ChargeLoaderMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ChargeLoaderMod.CHARGE_LOADER_MENU.get(), ChargeLoaderScreen::new);
        event.register(ChargeLoaderMod.CHARGE_RACK_MENU.get(), ChargeRackScreen::new);
    }
}
