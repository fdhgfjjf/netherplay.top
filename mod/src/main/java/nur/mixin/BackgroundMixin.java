package nur.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public class BackgroundMixin {
    @Inject(method = "renderPanoramaBackground", at = @At("TAIL"))
    private void netherplay$background(DrawContext ctx, float delta, CallbackInfo ci) {
        Screen self = (Screen) (Object) this;
        Identifier bg = Identifier.of("netherplay", "textures/bg.png");
        if (!(self instanceof TitleScreen)
                || MinecraftClient.getInstance().getResourceManager().getResource(bg).isEmpty()) return;
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, bg, 0, 0, 0, 0, self.width, self.height, 1, 1, 1, 1);
    }
}
