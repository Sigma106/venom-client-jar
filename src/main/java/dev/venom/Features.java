package dev.venom;

import dev.venom.mixin.LivingEntityAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Player helpers. Cfg.on() returns false for all of these outside singleplayer. */
public final class Features {
    private static boolean eating, jumping;
    private static int slotBeforeEating, afkTicks;

    public static void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || mc.interactionManager == null) {
            eating = false;
            return;
        }
        if (jumping) {
            mc.options.jumpKey.setPressed(false);
            jumping = false;
        }
        if (Cfg.on("auto_respawn") && mc.currentScreen instanceof DeathScreen) {
            p.requestRespawn();
            mc.setScreen(null);
            return;
        }
        if (Cfg.on("auto_run") && p.input.hasForwardMovement() && !p.isSneaking()
                && p.getHungerManager().getFoodLevel() > 6 && !p.horizontalCollision) {
            p.setSprinting(true);
        }
        if (Cfg.on("no_jump_delay")) ((LivingEntityAccessor) p).venom$setJumpingCooldown(0);

        if (Cfg.on("auto_jump")) edgeJump(mc, p);

        if (Cfg.on("anti_afk") && ++afkTicks >= 600) {
            afkTicks = 0;
            p.swingHand(Hand.MAIN_HAND);
            p.setYaw(p.getYaw() + 20);
        }

        if (mc.currentScreen == null) {
            if (Cfg.on("auto_totem")) totem(mc, p);
            if (Cfg.on("auto_armor")) armor(mc, p);
        }
        eat(mc, p);

        if (Cfg.on("lock_target") && mc.currentScreen == null && VenomClient.keyDown(Cfg.data.lockKey)) lock(mc, p);
    }

    private static void edgeJump(MinecraftClient mc, ClientPlayerEntity p) {
        if (!p.isOnGround() || p.isSneaking() || mc.currentScreen != null) return;
        Vec3d v = new Vec3d(p.getVelocity().x, 0, p.getVelocity().z);
        if (v.length() < 0.05) return;
        Vec3d d = v.normalize().multiply(0.3);
        if (mc.world.isSpaceEmpty(p, p.getBoundingBox().offset(d.x, -0.6, d.z))) {
            mc.options.jumpKey.setPressed(true);
            jumping = true;
        }
    }

    private static boolean goodFood(ItemStack s) {
        return s.contains(DataComponentTypes.FOOD) && !s.isOf(Items.ROTTEN_FLESH) && !s.isOf(Items.SPIDER_EYE)
                && !s.isOf(Items.PUFFERFISH) && !s.isOf(Items.POISONOUS_POTATO) && !s.isOf(Items.CHORUS_FRUIT);
    }

    private static void eat(MinecraftClient mc, ClientPlayerEntity p) {
        int food = p.getHungerManager().getFoodLevel();
        boolean want = Cfg.on("auto_eat") && mc.currentScreen == null && !p.getAbilities().creativeMode
                && food <= (eating ? 18 : 14);
        int slot = -1;
        if (want) {
            for (int i = 0; i < 9; i++) {
                if (goodFood(p.getInventory().getStack(i))) {
                    slot = i;
                    break;
                }
            }
        }
        if (slot >= 0) {
            if (!eating) slotBeforeEating = p.getInventory().getSelectedSlot();
            eating = true;
            p.getInventory().setSelectedSlot(slot);
            mc.options.useKey.setPressed(true);
        } else if (eating) {
            eating = false;
            mc.options.useKey.setPressed(false);
            p.getInventory().setSelectedSlot(slotBeforeEating);
        }
    }

    // player screen handler slots: 9-35 inventory, 36-44 hotbar, button 40 = offhand
    private static void totem(MinecraftClient mc, ClientPlayerEntity p) {
        if (p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
        for (int s = 9; s <= 44; s++) {
            if (p.playerScreenHandler.getSlot(s).getStack().isOf(Items.TOTEM_OF_UNDYING)) {
                mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, s, 40, SlotActionType.SWAP, p);
                return;
            }
        }
    }

    private static void armor(MinecraftClient mc, ClientPlayerEntity p) {
        for (int s = 9; s <= 44; s++) {
            ItemStack stack = p.playerScreenHandler.getSlot(s).getStack();
            EquippableComponent equip = stack.get(DataComponentTypes.EQUIPPABLE);
            if (equip != null && stack.isDamageable() && !stack.isOf(Items.ELYTRA)
                    && equip.slot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                EquipmentSlot slot = equip.slot();
                if (p.getEquippedStack(slot).isEmpty()) {
                    mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, s, 0, SlotActionType.QUICK_MOVE, p);
                    return;
                }
            }
        }
    }

    private static void lock(MinecraftClient mc, ClientPlayerEntity p) {
        LivingEntity best = null;
        for (Entity e : mc.world.getEntities()) {
            if (e != p && e instanceof LivingEntity l && l.isAlive() && p.distanceTo(l) < 16 && p.canSee(l)
                    && (best == null || p.distanceTo(l) < p.distanceTo(best))) {
                best = l;
            }
        }
        if (best == null) return;
        Vec3d d = best.getEyePos().subtract(p.getEyePos());
        float yaw = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90;
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        p.setYaw(p.getYaw() + MathHelper.wrapDegrees(yaw - p.getYaw()) * 0.5f);
        p.setPitch(p.getPitch() + (pitch - p.getPitch()) * 0.5f);
    }
}
