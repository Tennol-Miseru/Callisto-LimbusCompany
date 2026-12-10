package com.miseru.callisto.entity;

import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.entity.SpawnReason;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

import java.util.Map;

/** Summons a non-hostile Callisto master when a visitor submits an art grade in chat. */
public final class CallistoCritiqueSummon {
    private static final Map<String, String> FEEDBACK = Map.ofEntries(
            Map.entry("F-", "F-……如此彻底的否定，简直像一柄手术刀。请指出第一处失败的骨节；我会亲手拆开重做。"),
            Map.entry("F", "F？太好了——至少你没有因我的名声而宽容我。请指出哪一处肉体结构最令你不适。"),
            Map.entry("F+", "F+……比我预想的多了一点。请告诉我那一点是什么，我会把它保存下来。"),
            Map.entry("D-", "D-。这说明我的构图尚未找到正确的骨架。请告诉我该从哪根骨头开始重排。"),
            Map.entry("D", "D。轮廓能站起来，却还不会呼吸。你认为问题在肌理，还是比例？"),
            Map.entry("D+", "D+……有一点点生命迹象。别担心，我不会因为这点进步而停止审视它。"),
            Map.entry("C-", "C-。看来作品只完成了外形，尚未触及人体派的核心。请指出最不诚实的部分。"),
            Map.entry("C", "C。中规中矩……令人不安。请告诉我怎样让它不再像一具普通的陈列品？"),
            Map.entry("C+", "C+。骨架终于有了秩序。你能指出哪一处仍在撒谎吗？"),
            Map.entry("B-", "B-。结构已经成立，却还没有令人屏息的张力。请指认那条松弛的线。"),
            Map.entry("B", "B。值得庆祝，但绝不值得停笔。你认为我应该先重塑哪一处？"),
            Map.entry("B+", "B+……真想立刻把这份评价刻在工作台上。可请继续挑剔，骨刺不该因为赞美而弯曲。"),
            Map.entry("A-", "A-。接近理想，却仍有裂缝。请指出它，我会把这道裂缝当作下一次创作的起点。"),
            Map.entry("A", "A。很高的评价。请允许我继续追问：哪一处最接近你心中的完美，哪一处还不够？"),
            Map.entry("A+", "A+！……太美妙了。请不要停止批评；如果我因赞美而自满，那才是对人体派最严重的背叛。")
    );

    private CallistoCritiqueSummon() {}

    public static void register() {
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, boundChatType) -> {
            String grade = message.getContent().getString().trim().toUpperCase(java.util.Locale.ROOT);
            String response = FEEDBACK.get(grade);
            if (response == null || !(sender.getWorld() instanceof ServerWorld world)) return;

            CallistoEntity master = world.getEntitiesByClass(CallistoEntity.class,
                            sender.getBoundingBox().expand(64.0D),
                            entity -> entity.isAlive() && entity.isCritiqueSummonedBy(sender.getUuid()))
                    .stream().findFirst().orElse(null);

            if (master == null) {
                master = spawnMaster(world, sender);
                if (master == null) {
                    sender.sendMessage(Text.literal("[卡利斯托大师] 这里的空间不适合陈列作品。请稍微换个位置，再给我评分。")
                            .formatted(Formatting.DARK_RED), false);
                    return;
                }
            }

            Text reply = Text.literal("[卡利斯托大师] ")
                    .formatted(Formatting.DARK_RED, Formatting.BOLD)
                    .append(Text.literal(grade + "  ").formatted(Formatting.GOLD))
                    .append(Text.literal(response).formatted(Formatting.WHITE));
            sender.sendMessage(reply, false);
        });
    }

    private static CallistoEntity spawnMaster(ServerWorld world, ServerPlayerEntity visitor) {
        CallistoEntity master = com.miseru.callisto.entity.MiseruEntities.CALLISTO.create(world);
        if (master == null) return null;

        double yawRadians = Math.toRadians(visitor.getYaw());
        Vec3d forward = new Vec3d(-Math.sin(yawRadians), 0.0D, Math.cos(yawRadians));
        boolean placed = false;
        BlockPos spawnPos = visitor.getBlockPos();

        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4.0D;
            double dx = forward.x * Math.cos(angle) - forward.z * Math.sin(angle);
            double dz = forward.x * Math.sin(angle) + forward.z * Math.cos(angle);
            double x = visitor.getX() + dx * 3.2D;
            double z = visitor.getZ() + dz * 3.2D;
            BlockPos column = BlockPos.ofFloored(x, visitor.getY(), z);
            BlockPos surface = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, column);

            if (!world.getBlockState(surface).isAir()
                    || !world.getBlockState(surface.up()).isAir()
                    || !world.getBlockState(surface.up(2)).isAir()) {
                continue;
            }

            master.refreshPositionAndAngles(surface.getX() + 0.5D, surface.getY(),
                    surface.getZ() + 0.5D, visitor.getYaw() + 180.0F, 0.0F);
            if (!world.isSpaceEmpty(master)) continue;

            spawnPos = surface;
            placed = true;
            break;
        }

        if (!placed) return null;

        master.initialize(world, world.getLocalDifficulty(spawnPos), SpawnReason.COMMAND, null);
        master.refreshPositionAndAngles(master.getX(), master.getY(), master.getZ(),
                visitor.getYaw() + 180.0F, 0.0F);
        master.setCritiqueSummoned(visitor);
        return world.spawnEntity(master) ? master : null;
    }
}
