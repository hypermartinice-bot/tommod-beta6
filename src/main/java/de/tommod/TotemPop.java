package de.tommod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Random;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Beim Totem-Pop bleibt eine durchsichtige Figur des Spielers stehen. */
public final class TotemPop {
    static boolean enabled = true;
    static boolean ownPops = true;
    static boolean fadeOut = true;
    static int lifeTime = 50;
    static boolean disperse = false;
    static double disperseSpeed = 1.5;
    static double disperseDistance = 1;
    static boolean fill = true;
    static boolean skin = false;
    static int[] fillColor = {137, 0, 255, 150};
    static boolean wireframe = true;
    static int[] lineColor = {100, 0, 255, 150};
    static double thickness = 2;

    private static final float PIXEL = 0.9375f / 16f;
    private static final int LIGHT = 15728880;

    /** Momentaufnahme im Augenblick des Pops. */
    private record Ghost(long start, Object level, double x, double y, double z, float bodyYaw, float headYaw,
                         float pitch, float walk, float walkSpeed, boolean sneaking, boolean lying,
                         Identifier texture, boolean slim, long seed) {
    }

    private static final List<Ghost> ghosts = new ArrayList<>();

    private TotemPop() {
    }

    public static void onPop(AbstractClientPlayer player) {
        Minecraft client = Minecraft.getInstance();
        if (!enabled || (player == client.player && !ownPops)) {
            return;
        }
        add(player, player.getX(), player.getY(), player.getZ(), player.yBodyRot);
    }

    /** Zum Ausprobieren: eigene Figur ein paar Blöcke vor sich, mit Blick zu sich. */
    static void test(AbstractClientPlayer player) {
        double yaw = Math.toRadians(player.getYRot());
        add(player, player.getX() - Math.sin(yaw) * 3, player.getY(), player.getZ() + Math.cos(yaw) * 3,
                player.getYRot() + 180);
    }

    private static void add(AbstractClientPlayer player, double x, double y, double z, float bodyYaw) {
        var look = player.getSkin();
        Pose pose = player.getPose();
        ghosts.add(new Ghost(System.currentTimeMillis(), player.level(), x, y, z, bodyYaw,
                player.getYHeadRot() - player.yBodyRot, player.getXRot(),
                player.walkAnimation.position(), Math.min(1, player.walkAnimation.speed()),
                player.isCrouching(), pose == Pose.SWIMMING || pose == Pose.FALL_FLYING,
                look.body().texturePath(), look.model() == PlayerModelType.SLIM,
                new Random().nextLong()));
        if (ghosts.size() > 30) {
            ghosts.remove(0);
        }
    }

    static void render(WorldRenderContext context) {
        if (ghosts.isEmpty()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        int ticks = Math.max(1, lifeTime);
        long now = System.currentTimeMillis();
        ghosts.removeIf(ghost -> ghost.level() != client.level || (now - ghost.start()) / 50.0 >= ticks);
        if (!enabled) {
            return;
        }
        Vec3 camera = context.worldState().cameraRenderState.pos;
        PoseStack pose = context.matrices();
        for (Ghost ghost : ghosts) {
            double age = (now - ghost.start()) / 50.0;
            float spread = disperse ? PopGeometry.displacement(age, disperseSpeed, disperseDistance) : 0;
            float alpha = PopGeometry.alpha(age, ticks, fadeOut, spread, disperseDistance, disperse);
            pose.pushPose();
            pose.translate(ghost.x() - camera.x, ghost.y() - camera.y, ghost.z() - camera.z);
            pose.mulPose(Axis.YP.rotationDegrees(-ghost.bodyYaw()));
            if (ghost.lying()) {
                pose.translate(0, 0.3, -0.9);
                pose.mulPose(Axis.XP.rotationDegrees(90 + ghost.pitch()));
            }
            if (fill) {
                for (PopGeometry.Part part : PopGeometry.Part.values()) {
                    drawFill(context, pose, ghost, part, spread, alpha);
                }
            }
            if (wireframe && thickness > 0) {
                VertexConsumer buffer = context.consumers().getBuffer(RenderTypes.debugFilledBox());
                int color = color(lineColor, alpha);
                for (PopGeometry.Part part : PopGeometry.Part.values()) {
                    pose.pushPose();
                    transform(pose, ghost, part, spread);
                    drawEdges(buffer, pose.last().pose(), PopGeometry.box(part, ghost.slim()), color);
                    pose.popPose();
                }
            }
            pose.popPose();
        }
    }

    private static int color(int[] rgba, float alpha) {
        int a = Math.max(0, Math.min(255, (int) (rgba[3] * alpha)));
        return a << 24 | rgba[0] << 16 | rgba[1] << 8 | rgba[2];
    }

    /** Verschiebt zum Drehpunkt des Körperteils und dreht wie in der Lauf- oder Schleich-Haltung. */
    private static void transform(PoseStack pose, Ghost ghost, PopGeometry.Part part, float spread) {
        PopGeometry.Box box = PopGeometry.box(part, ghost.slim());
        float x = box.px();
        float y = box.py();
        float z = box.pz();
        float rotX = 0;
        float rotY = 0;
        float swing = ghost.walk() * 0.6662f;
        float speed = ghost.walkSpeed();
        switch (part) {
            case HEAD -> {
                rotX = (float) Math.toRadians(ghost.pitch());
                rotY = (float) Math.toRadians(-ghost.headYaw());
            }
            case BODY -> rotX = ghost.sneaking() ? 0.5f : 0;
            case RIGHT_ARM -> rotX = (float) Math.cos(swing + Math.PI) * speed + (ghost.sneaking() ? 0.4f : 0);
            case LEFT_ARM -> rotX = (float) Math.cos(swing) * speed + (ghost.sneaking() ? 0.4f : 0);
            case RIGHT_LEG -> rotX = (float) Math.cos(swing) * 1.4f * speed;
            case LEFT_LEG -> rotX = (float) Math.cos(swing + Math.PI) * 1.4f * speed;
        }
        if (ghost.sneaking()) {
            boolean leg = part == PopGeometry.Part.RIGHT_LEG || part == PopGeometry.Part.LEFT_LEG;
            y -= leg ? 0.2f : part == PopGeometry.Part.HEAD ? 4.2f : 3.2f;
            z -= leg ? 4 : 0;
        }

        if (spread > 0) {
            Random random = new Random(ghost.seed() + part.ordinal());
            Vec3 direction = switch (part) {
                case HEAD -> new Vec3(0, 1, 0);
                case BODY -> Vec3.ZERO;
                case RIGHT_ARM -> new Vec3(-1, 0, 0);
                case LEFT_ARM -> new Vec3(1, 0, 0);
                case RIGHT_LEG -> new Vec3(-0.3, -1, 0);
                case LEFT_LEG -> new Vec3(0.3, -1, 0);
            };
            Vec3 move = direction.add((random.nextDouble() - 0.5) * 0.5, (random.nextDouble() - 0.5) * 0.5,
                    (random.nextDouble() - 0.5) * 0.5).normalize().scale(spread);
            pose.translate(move.x, move.y, move.z);
        }
        pose.translate(x * PIXEL, y * PIXEL, z * PIXEL);
        pose.mulPose(Axis.YP.rotation(rotY));
        pose.mulPose(Axis.XP.rotation(rotX));
    }

    private static void drawFill(WorldRenderContext context, PoseStack pose, Ghost ghost, PopGeometry.Part part,
                                 float spread, float alpha) {
        pose.pushPose();
        transform(pose, ghost, part, spread);
        PopGeometry.Box box = PopGeometry.box(part, ghost.slim());
        Matrix4f matrix = pose.last().pose();
        if (skin) {
            VertexConsumer buffer = context.consumers().getBuffer(RenderTypes.entityTranslucent(ghost.texture()));
            int color = color(new int[] {255, 255, 255, fillColor[3]}, alpha);
            float inflate = part == PopGeometry.Part.HEAD ? 0.5f : 0.25f;
            skinBox(buffer, pose, PopGeometry.faces(box, 0, box.u(), box.v()), color);
            skinBox(buffer, pose, PopGeometry.faces(box, inflate, box.outerU(), box.outerV()), color);
        } else {
            VertexConsumer buffer = context.consumers().getBuffer(RenderTypes.debugFilledBox());
            int color = color(fillColor, alpha);
            for (PopGeometry.Face face : PopGeometry.faces(box, 0, 0, 0)) {
                for (float[] c : face.corners()) {
                    buffer.addVertex(matrix, c[0] * PIXEL, c[1] * PIXEL, c[2] * PIXEL).setColor(color);
                }
            }
        }
        pose.popPose();
    }

    private static void skinBox(VertexConsumer buffer, PoseStack pose, PopGeometry.Face[] faces, int color) {
        for (PopGeometry.Face face : faces) {
            float[] n = face.normal();
            for (int i = 0; i < 4; i++) {
                float[] c = face.corners()[i];
                buffer.addVertex(pose.last().pose(), c[0] * PIXEL, c[1] * PIXEL, c[2] * PIXEL)
                        .setColor(color)
                        .setUv(face.uv()[i][0] / 64f, face.uv()[i][1] / 64f)
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(LIGHT)
                        .setNormal(pose.last(), n[0], n[1], n[2]);
            }
        }
    }

    /** Die 12 Kanten als dünne Balken, damit die Dicke überall gleich aussieht. */
    private static void drawEdges(VertexConsumer buffer, Matrix4f matrix, PopGeometry.Box box, int color) {
        float half = (float) thickness * 0.09f;
        float[] xs = {box.x0(), box.x0() + box.w()};
        float[] ys = {box.y0(), box.y0() + box.h()};
        float[] zs = {box.z0(), box.z0() + box.d()};
        for (float y : ys) {
            for (float z : zs) {
                bar(buffer, matrix, xs[0], y, z, box.w(), 0, 0, half, color);
            }
        }
        for (float x : xs) {
            for (float z : zs) {
                bar(buffer, matrix, x, ys[0], z, 0, box.h(), 0, half, color);
            }
        }
        for (float x : xs) {
            for (float y : ys) {
                bar(buffer, matrix, x, y, zs[0], 0, 0, box.d(), half, color);
            }
        }
    }

    private static void bar(VertexConsumer buffer, Matrix4f matrix, float x, float y, float z,
                            float w, float h, float d, float half, int color) {
        PopGeometry.Box bar = new PopGeometry.Box(0, 0, 0, x - half, y - half, z - half,
                w + 2 * half, h + 2 * half, d + 2 * half, 0, 0, 0, 0);
        for (PopGeometry.Face face : PopGeometry.faces(bar, 0, 0, 0)) {
            for (float[] c : face.corners()) {
                buffer.addVertex(matrix, c[0] * PIXEL, c[1] * PIXEL, c[2] * PIXEL).setColor(color);
            }
        }
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("tommod-totempop.properties");
    }

    static void load() {
        Properties p = new Properties();
        try (Reader reader = Files.newBufferedReader(file(), StandardCharsets.UTF_8)) {
            p.load(reader);
        } catch (IOException ignored) {
            return; // noch nichts gespeichert
        }
        try {
            enabled = Boolean.parseBoolean(p.getProperty("enabled", "true"));
            ownPops = Boolean.parseBoolean(p.getProperty("ownPops", "true"));
            fadeOut = Boolean.parseBoolean(p.getProperty("fadeOut", "true"));
            lifeTime = Integer.parseInt(p.getProperty("lifeTime", "50"));
            disperse = Boolean.parseBoolean(p.getProperty("disperse", "false"));
            disperseSpeed = Double.parseDouble(p.getProperty("disperseSpeed", "1.5"));
            disperseDistance = Double.parseDouble(p.getProperty("disperseDistance", "1"));
            fill = Boolean.parseBoolean(p.getProperty("fill", "true"));
            skin = Boolean.parseBoolean(p.getProperty("skin", "false"));
            wireframe = Boolean.parseBoolean(p.getProperty("wireframe", "true"));
            thickness = Double.parseDouble(p.getProperty("thickness", "2"));
            for (int i = 0; i < 4; i++) {
                fillColor[i] = Integer.parseInt(p.getProperty("fillColor" + i, "" + fillColor[i])) & 255;
                lineColor[i] = Integer.parseInt(p.getProperty("lineColor" + i, "" + lineColor[i])) & 255;
            }
        } catch (NumberFormatException ignored) {
            // kaputter Wert: Rest bleibt Standard
        }
    }

    static void save() {
        Properties p = new Properties();
        p.setProperty("enabled", "" + enabled);
        p.setProperty("ownPops", "" + ownPops);
        p.setProperty("fadeOut", "" + fadeOut);
        p.setProperty("lifeTime", "" + lifeTime);
        p.setProperty("disperse", "" + disperse);
        p.setProperty("disperseSpeed", "" + disperseSpeed);
        p.setProperty("disperseDistance", "" + disperseDistance);
        p.setProperty("fill", "" + fill);
        p.setProperty("skin", "" + skin);
        p.setProperty("wireframe", "" + wireframe);
        p.setProperty("thickness", "" + thickness);
        for (int i = 0; i < 4; i++) {
            p.setProperty("fillColor" + i, "" + fillColor[i]);
            p.setProperty("lineColor" + i, "" + lineColor[i]);
        }
        try (Writer writer = Files.newBufferedWriter(file(), StandardCharsets.UTF_8)) {
            p.store(writer, "TomMod Totem Pop");
        } catch (IOException ignored) {
            // gilt dann nur bis zum Neustart
        }
    }
}
