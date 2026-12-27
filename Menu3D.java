package nur;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.util.Identifier;
import java.util.Arrays;
import java.util.Comparator;

public class Menu3D {
    // x центра, y верха, ширина, высота, глубина, u, v, u слоя, v слоя
    static final int[][] PARTS = {
        {0, 0, 8, 8, 8, 0, 0, 32, 0}, {0, 8, 8, 12, 4, 16, 16, 16, 32},
        {-6, 8, 4, 12, 4, 40, 16, 40, 32}, {6, 8, 4, 12, 4, 32, 48, 48, 48},
        {-2, 20, 4, 12, 4, 0, 16, 0, 32}, {2, 20, 4, 12, 4, 16, 48, 0, 48}};

    static void register() {
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
            if (screen instanceof TitleScreen)
                ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> skin(ctx, s.width, s.height));
        });
    }

    static boolean exists(Identifier id) {
        return MinecraftClient.getInstance().getResourceManager().getResource(id).isPresent();
    }

    static void skin(DrawContext ctx, int w, int h) {
        Identifier tex = Identifier.of("netherplay", "textures/skin.png");
        if (!exists(tex)) tex = Identifier.of("minecraft", "textures/entity/player/wide/steve.png");
        float scale = Math.min(h / 60f, (w / 2 - 110) / 18f);
        if (scale <= 0) return;
        double a = (System.currentTimeMillis() % 6000) / 6000.0 * Math.PI * 2;
        float cos = (float) Math.cos(a), sin = (float) Math.sin(a);
        float cx = w / 2f + 100 + (w / 2f - 100) / 2, top = h / 2f - 16 * scale;

        int[][] order = PARTS.clone();
        Arrays.sort(order, Comparator.comparingDouble((int[] p) -> -p[0] * sin)); // дальние первыми
        for (int[] p : order) {
            int x = p[0], y = p[1], pw = p[2], ph = p[3], d = p[4];
            for (int layer = 0; layer < 2; layer++) {
                int u = p[5 + layer * 2], v = p[6 + layer * 2] + d;
                // передняя или задняя грань
                float sx = x * cos + (cos >= 0 ? d / 2f : -d / 2f) * sin;
                face(ctx, tex, cx + sx * scale, top + y * scale, pw * Math.abs(cos) * scale, scale,
                     cos >= 0 ? u + d : u + 2 * d + pw, v, pw, ph);
                // боковая грань
                float side = (x + (sin >= 0 ? -pw / 2f : pw / 2f)) * cos;
                face(ctx, tex, cx + side * scale, top + y * scale, d * Math.abs(sin) * scale, scale,
                     sin >= 0 ? u : u + d + pw, v, d, ph);
            }
        }
    }

    static void face(DrawContext ctx, Identifier tex, float center, float y, float width, float scale,
                     int u, int v, int rw, int rh) {
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(center - width / 2, y);
        m.scale(width / rw, scale);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, tex, 0, 0, u, v, rw, rh, rw, rh, 64, 64);
        m.popMatrix();
    }
}
