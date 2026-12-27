package nur;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public class Extra {
    static boolean sound, particles, targetHud, aura, ores;
    static volatile String oreText = "Алмазы: поиск...";
    static int ticks;

    // Визуалы и звуки: только на твоей стороне, работают везде
    static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient()) {
                if (sound) player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.6f);
                if (particles) MinecraftClient.getInstance().particleManager.addEmitter(entity, ParticleTypes.CRIT);
            }
            return ActionResult.PASS;
        });
    }

    // Вызывается только для своего одиночного мира
    static void server(ServerPlayerEntity p) {
        ticks++;
        ServerWorld world = (ServerWorld) p.getEntityWorld();
        if (aura && ticks % 12 == 0 && !p.isSpectator()) {
            var mobs = world.getEntitiesByClass(HostileEntity.class, p.getBoundingBox().expand(3.5), LivingEntity::isAlive);
            if (!mobs.isEmpty()) {
                p.attack(mobs.get(0));
                p.swingHand(Hand.MAIN_HAND, true);
            }
        }
        if (ores && ticks % 40 == 0) {
            oreText = BlockPos.findClosest(p.getBlockPos(), 16, 32, pos -> {
                var s = world.getBlockState(pos);
                return s.isOf(Blocks.DIAMOND_ORE) || s.isOf(Blocks.DEEPSLATE_DIAMOND_ORE);
            }).map(b -> "Алмазы: " + b.getX() + " " + b.getY() + " " + b.getZ()).orElse("Алмазов рядом нет");
        }
    }

    static void hud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (targetHud && mc.targetedEntity instanceof LivingEntity e) {
            String text = e.getName().getString() + String.format("  HP %.1f", e.getHealth());
            ctx.drawCenteredTextWithShadow(mc.textRenderer, text, ctx.getScaledWindowWidth() / 2,
                ctx.getScaledWindowHeight() / 2 + 14, 0xFFFF5555);
        }
        if (ores && mc.getServer() != null && !mc.getServer().isRemote())
            ctx.drawTextWithShadow(mc.textRenderer, oreText, 5, 90, 0xFF55FFFF);
    }
}
