package dev.venom;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Local-only sandbox entities: spawn, clone, control, disguise. */
public final class Dummies {
    public static final String[] MOVE = {"Stay", "Follow me", "Go here"};
    public static final String[] ROTATION = {"Free", "Face me", "Spin", "Turned"};
    public static final String[] ANIMATION = {"None", "Swing", "Hurt", "Jump", "Sneak"};

    private static final class Dummy {
        LivingEntity entity;
        Vec3d pos;
        float yaw, hp = 20;
        int frozenAge;
    }

    private static final List<Dummy> LIST = new ArrayList<>();
    private static ClientWorld world;
    private static int nextId = -1000, ticks;

    public static int move, rotation, animation;
    public static boolean frozen;
    public static float size = 1, turn;
    public static LivingEntity disguise;
    private static Vec3d goal;

    public static int count() {
        return LIST.size();
    }

    private static LivingEntity create(String name) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Identifier id = Identifier.tryParse(name.trim().toLowerCase());
        if (id == null || !Registries.ENTITY_TYPE.containsId(id)) return null;
        Entity e = Registries.ENTITY_TYPE.get(id).create(mc.world, SpawnReason.COMMAND);
        return e instanceof LivingEntity l ? l : null;
    }

    /** type = a mob id such as "zombie", or "player". Returns false if the name is unknown. */
    public static boolean spawn(String type, boolean mySkin) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return false;
        LivingEntity e;
        if (mySkin || type.trim().equalsIgnoreCase("player")) {
            String name = mySkin ? mc.player.getGameProfile().name() : "FakePlayer";
            e = new CloneEntity(mc.world, new GameProfile(UUID.randomUUID(), name), mySkin);
        } else {
            e = create(type);
        }
        if (e == null) return false;

        Dummy d = new Dummy();
        d.entity = e;
        Vec3d look = Vec3d.fromPolar(0, mc.player.getYaw());
        d.pos = mc.player.getEntityPos().add(look.multiply(3));
        d.yaw = mc.player.getYaw() + 180;
        int id = nextId--;
        e.setId(id);
        e.refreshPositionAndAngles(d.pos.x, d.pos.y, d.pos.z, d.yaw, 0);
        e.bodyYaw = e.headYaw = d.yaw;
        mc.world.addEntity(e);
        world = mc.world;
        LIST.add(d);
        return true;
    }

    public static boolean setDisguise(String type) {
        LivingEntity e = type == null ? null : create(type);
        disguise = e;
        return e != null || type == null;
    }

    public static void goHere() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) goal = mc.player.getEntityPos();
    }

    private static Dummy find(Entity e) {
        for (Dummy d : LIST) if (d.entity == e) return d;
        return null;
    }

    public static boolean isDummy(Entity e) {
        return find(e) != null;
    }

    public static boolean attack(Entity e) {
        Dummy d = find(e);
        if (d == null) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        d.hp -= 4;
        d.entity.animateDamage(0);
        d.entity.setHealth(Math.max(1, d.hp));
        mc.world.playSoundClient(e.getX(), e.getY(), e.getZ(), SoundEvents.ENTITY_PLAYER_HURT,
                SoundCategory.PLAYERS, 1f, 1f, false);
        if (d.hp <= 0) remove(d);
        return true;
    }

    private static void remove(Dummy d) {
        if (world != null) world.removeEntity(d.entity.getId(), Entity.RemovalReason.DISCARDED);
        LIST.remove(d);
    }

    public static void killNearest() {
        MinecraftClient mc = MinecraftClient.getInstance();
        Dummy best = null;
        for (Dummy d : LIST) {
            if (best == null || mc.player.distanceTo(d.entity) < mc.player.distanceTo(best.entity)) best = d;
        }
        if (best != null) remove(best);
    }

    public static void removeAll() {
        for (Dummy d : new ArrayList<>(LIST)) remove(d);
    }

    public static float scaleOf(Entity e) {
        return e == disguise || find(e) != null ? size : 1f;
    }

    public static void tick(MinecraftClient mc) {
        if (mc.world == null || mc.player == null) {
            LIST.clear();
            disguise = null;
            world = null;
            return;
        }
        if (world != null && mc.world != world) { // changed world or dimension
            LIST.clear();
            disguise = null;
            world = null;
        }
        ticks++;

        if (disguise != null) {
            disguise.age = mc.player.age;
            double speed = Math.hypot(mc.player.getX() - mc.player.lastX, mc.player.getZ() - mc.player.lastZ);
            disguise.limbAnimator.updateLimbs((float) Math.min(1, speed * 4), 0.4f, 1f);
        }

        for (Dummy d : LIST) {
            LivingEntity e = d.entity;
            if (frozen) {
                e.age = d.frozenAge;
                continue;
            }
            d.frozenAge = e.age;
            double oldX = e.getX(), oldY = e.getY(), oldZ = e.getZ();

            Vec3d target = move == 1 ? mc.player.getEntityPos() : move == 2 ? goal : null;
            if (target != null) {
                Vec3d delta = target.subtract(d.pos);
                double stop = move == 1 ? 2.5 : 0.25;
                if (delta.length() > stop) {
                    Vec3d step = delta.normalize().multiply(Math.min(0.22, delta.length() - stop));
                    d.pos = d.pos.add(step);
                    d.yaw = (float) Math.toDegrees(Math.atan2(step.z, step.x)) - 90;
                    e.limbAnimator.updateLimbs(0.8f, 0.4f, 1f);
                }
            }
            if (rotation == 1) {
                Vec3d to = mc.player.getEntityPos().subtract(d.pos);
                d.yaw = (float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90;
            } else if (rotation == 2) {
                d.yaw += 12;
            } else if (rotation == 3) {
                d.yaw = turn;
            }

            if (animation == 1 && ticks % 10 == 0) e.swingHand(Hand.MAIN_HAND);
            if (animation == 2 && ticks % 20 == 0) e.animateDamage(0);
            e.setSneaking(animation == 4);
            double jump = animation == 3 ? Math.max(0, Math.sin(ticks * 0.35)) * 0.9 : 0;

            e.lastYaw = e.getYaw();
            e.lastBodyYaw = e.bodyYaw;
            e.lastHeadYaw = e.headYaw;
            e.setPosition(d.pos.x, d.pos.y + jump, d.pos.z);
            e.setYaw(d.yaw);
            e.bodyYaw = e.headYaw = d.yaw;
            // lets the game draw a smooth step between the old and new spot
            e.lastX = e.lastRenderX = oldX;
            e.lastY = e.lastRenderY = oldY;
            e.lastZ = e.lastRenderZ = oldZ;
        }
    }
}
