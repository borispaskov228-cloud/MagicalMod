package com.magicalmod.client;

import com.magicalmod.net.ModPayloads.CastFxPayload;
import com.magicalmod.guide.GuideScreen;
import com.magicalmod.net.ModPayloads.ManaUpdatePayload;
import com.magicalmod.net.ModPayloads.OpenGuidePayload;
import com.magicalmod.net.ModPayloads.RitualActionPayload;
import com.magicalmod.net.ModPayloads.RitualStatusPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudStatusBarHeightRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

public class MagicalModClient implements ClientModInitializer {
    private static boolean vanillaQuickActionsUnbound = false;

    @Override
    public void onInitializeClient() {
        // Регистрация биндов должна произойти до инициализации GameOptions
        ModKeys.init();
        ModParticlesClient.register();
        VoiceInput.init(net.minecraft.client.Minecraft.getInstance());
        com.magicalmod.boss.BossClient.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // G закреплён за групповой магией: если ванильный Quick Actions ещё на G,
            // развязываем его один раз, чтобы клавиша не срабатывала дважды.
            if (!vanillaQuickActionsUnbound && client.options != null) {
                vanillaQuickActionsUnbound = true;
                if (client.options.keyQuickActions.isDefault()
                        && client.options.keyQuickActions.getDefaultKey().getValue() == InputConstants.KEY_G) {
                    client.options.keyQuickActions.setKey(InputConstants.UNKNOWN);
                }
            }
            if (client.player == null) ManaHud.reset();
            if (client.player != null && client.screen == null) {
                if (ModKeys.RITUAL.consumeClick()) {
                    ClientPlayNetworking.send(new RitualActionPayload("open"));
                }
            }
            SpellWheel.tick(client);
            SpellAnimations.tick(client);
            VoiceInput.tick(client);
        });

        ClientPlayNetworking.registerGlobalReceiver(RitualStatusPayload.TYPE, (payload, context) -> {
            // Не вытесняем открытый инвентарь/гид; обновляем только само меню круга.
            if (context.client().screen == null || context.client().screen instanceof RitualScreen) {
                context.client().setScreen(new RitualScreen(payload.text()));
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(CastFxPayload.TYPE, (payload, context) ->
                SpellAnimations.add(payload, context.client())
        );
        ClientPlayNetworking.registerGlobalReceiver(ManaUpdatePayload.TYPE, (payload, context) ->
                ManaHud.setMana(payload.mana(), payload.maxMana(), payload.level(), payload.xp())
        );
        ClientPlayNetworking.registerGlobalReceiver(OpenGuidePayload.TYPE, (payload, context) -> {
            if (context.client().screen == null || context.client().screen instanceof GuideScreen) {
                context.client().setScreen(new GuideScreen());
            }
        });

        HudElementRegistry.addLast(com.magicalmod.MagicalMod.id("spell_wheel"), SpellWheel::render);
        HudElementRegistry.attachElementAfter(VanillaHudElements.FOOD_BAR, ManaHud.ID, ManaHud::render);
        HudStatusBarHeightRegistry.addRight(ManaHud.ID, player -> ManaHud.isVisible() ? 10 : 0);
    }
}
