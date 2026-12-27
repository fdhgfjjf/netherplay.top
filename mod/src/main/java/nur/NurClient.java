package nur;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import java.util.UUID;

public class NurClient implements ClientModInitializer {
    static boolean fly, speed, bright, flyApplied;

    public void onInitializeClient() {
        Menu3D.register();
        Extra.register();
        KeyBinding menu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "netherplay.top menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KeyBinding.Category.create(Identifier.of("netherplay", "main"))));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.wasPressed()) mc.setScreen(new Menu());
            apply(mc);
        });
        HudElementRegistry.addLast(Identifier.of("netherplay", "hud"), (ctx, tick) -> hud(ctx));
    }

    // Читы работают только в своём одиночном мире (не по сети)
    static void apply(MinecraftClient mc) {
        IntegratedServer server = mc.getServer();
        if (mc.player == null || server == null || server.isRemote()) return;
        UUID id = mc.player.getUuid();
        server.execute(() -> {
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
            if (p == null) return;
            Extra.server(p);
            if (fly && !p.getAbilities().allowFlying) {
                p.getAbilities().allowFlying = true;
                flyApplied = true;
                p.sendAbilitiesUpdate();
            } else if (!fly && flyApplied) {
                flyApplied = false;
                if (!p.isCreative() && !p.isSpectator()) {
                    p.getAbilities().allowFlying = false;
                    p.getAbilities().flying = false;
                    p.sendAbilitiesUpdate();
                }
            }
            if (speed) p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 40, 2, false, false));
            if (bright) p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false));
        });
    }

    static void hud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        String pos = String.format("XYZ: %.1f / %.1f / %.1f", mc.player.getX(), mc.player.getY(), mc.player.getZ());
        ctx.drawTextWithShadow(mc.textRenderer, pos, 5, 5, 0xFFFFFFFF);
        var o = mc.options;
        key(ctx, "W", o.forwardKey, 27, 20, 20);
        key(ctx, "A", o.leftKey, 5, 42, 20);
        key(ctx, "S", o.backKey, 27, 42, 20);
        key(ctx, "D", o.rightKey, 49, 42, 20);
        key(ctx, "LKM", o.attackKey, 5, 64, 31);
        key(ctx, "PKM", o.useKey, 38, 64, 31);
        Extra.hud(ctx);
    }

    static void key(DrawContext ctx, String label, KeyBinding k, int x, int y, int w) {
        var font = MinecraftClient.getInstance().textRenderer;
        boolean down = k.isPressed();
        ctx.fill(x, y, x + w, y + 20, down ? 0xCCFFFFFF : 0x88000000);
        ctx.drawText(font, label, x + (w - font.getWidth(label)) / 2, y + 6, down ? 0xFF000000 : 0xFFFFFFFF, false);
    }

    static class Menu extends Screen {
        Menu() { super(Text.literal("netherplay.top")); }

        protected void init() {
            var server = client.getServer();
            boolean own = server != null && !server.isRemote();
            toggle(0, "Звук удара", () -> Extra.sound, () -> Extra.sound = !Extra.sound, true);
            toggle(1, "Частицы удара", () -> Extra.particles, () -> Extra.particles = !Extra.particles, true);
            toggle(2, "Target HUD", () -> Extra.targetHud, () -> Extra.targetHud = !Extra.targetHud, true);
            toggle(3, "Fly", () -> fly, () -> fly = !fly, own);
            toggle(4, "Speed", () -> speed, () -> speed = !speed, own);
            toggle(5, "FullBright", () -> bright, () -> bright = !bright, own);
            toggle(6, "Аура по мобам", () -> Extra.aura, () -> Extra.aura = !Extra.aura, own);
            toggle(7, "Поиск алмазов", () -> Extra.ores, () -> Extra.ores = !Extra.ores, own);
        }

        void toggle(int i, String name, java.util.function.BooleanSupplier on, Runnable flip, boolean allowed) {
            ButtonWidget button = ButtonWidget.builder(label(name, on.getAsBoolean()), b -> {
                flip.run();
                b.setMessage(label(name, on.getAsBoolean()));
            }).dimensions(width / 2 - 154 + (i % 2) * 158, height / 2 - 48 + (i / 2) * 24, 150, 20).build();
            button.active = allowed;
            addDrawableChild(button);
        }

        static Text label(String name, boolean on) {
            return Text.literal(name + (on ? ": ВКЛ" : ": ВЫКЛ"));
        }

        public boolean shouldPause() { return false; }
    }
}
