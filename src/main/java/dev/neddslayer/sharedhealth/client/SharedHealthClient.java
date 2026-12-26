package dev.neddslayer.sharedhealth.client;

import dev.neddslayer.sharedhealth.networking.DamageNoticePayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class SharedHealthClient implements ClientModInitializer {
    private static final int ACTIONBAR_TEXT_GAP = 16;

    private static Text damageNotice;
    private static int damageNoticeTicks;
    private static float actionbarTextY = Float.NaN;
    private static int actionbarScreenHeight;

    public static void recordActionbarPosition(float textY, int screenHeight) {
        actionbarTextY = textY;
        actionbarScreenHeight = screenHeight;
    }

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(DamageNoticePayload.ID, (payload, context) ->
                context.client().execute(() -> {
                    damageNotice = Text.translatable(
                            "sharedhealth.damage.actionbar",
                            Text.literal(payload.playerName()).formatted(Formatting.RED),
                            payload.heartsLost(),
                            Text.literal("\u2764").formatted(Formatting.RED),
                            payload.cause()
                    );
                    damageNoticeTicks = 60;
                })
        );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (damageNoticeTicks > 0 && --damageNoticeTicks == 0) {
                damageNotice = null;
            }
        });

        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (damageNotice == null || client.player == null) {
                return;
            }

            int x = (drawContext.getScaledWindowWidth() - client.textRenderer.getWidth(damageNotice)) / 2;
            int screenHeight = drawContext.getScaledWindowHeight();
            int currentActionbarTextY = Float.isNaN(actionbarTextY)
                    ? screenHeight - 72
                    : Math.round(actionbarTextY + screenHeight - actionbarScreenHeight);
            int y = currentActionbarTextY - ACTIONBAR_TEXT_GAP;
            drawContext.drawTextWithShadow(client.textRenderer, damageNotice, x, y, 0xFFFFFF);
        });
    }
}
