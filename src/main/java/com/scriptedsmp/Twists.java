package com.scriptedsmp;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.util.Random;
import java.util.UUID;

/** Silly rules for fights against the bot or a friend. Modifiers are temporary, so nothing is ever saved on you. */
final class Twists {
    static final String[][] ALL = {
        {"none", "No twist", "barrier"}, {"moon", "Moon gravity", "end_stone"}, {"giant", "Giants", "beacon"},
        {"tiny", "Tiny fighters", "brown_mushroom"}, {"speed", "Turbo speed", "sugar"}, {"hearts", "40 hearts... 20 each", "golden_apple"},
        {"glass", "Glass cannon (5 hearts)", "glass"}, {"knockback", "Mega knockback", "piston"}, {"longarm", "Long arms (6 reach)", "stick"},
        {"tnt", "TNT rain", "tnt"}, {"swap", "Position swap every 15s", "ender_eye"}, {"loot", "Loot drops every 10s", "chest"},
        {"wind", "Wind chaos", "wind_charge"}, {"nofallx", "Bouncy (no fall damage + jump boost)", "slime_block"},
    };
    private static final Identifier ID = Identifier.of("scriptedsmp", "twist");
    private static final Random RNG = new Random();

    static String of(UUID id) { return Practice.readData("twist", id).getString("twist", "none"); }

    static void choose(UUID id, String twist) {
        NbtCompound data = new NbtCompound();
        data.putString("twist", twist);
        Practice.writeData("twist", id, data);
    }

    static void menu(ServerPlayerEntity p) {
        ChestMenu.Page page = new ChestMenu.Page();
        String now = of(p.getUuid());
        for (int i = 0; i < ALL.length; i++) {
            String[] t = ALL[i];
            page.add(10 + i + i / 7 * 2, t[2], t[1], "Used by your bot fights and duels you start", t[0].equals(now), () -> {
                choose(p.getUuid(), t[0]);
                Practice.twistNow(p, t[0]);
                p.sendMessage(net.minecraft.text.Text.literal("Twist: " + t[1]).formatted(Formatting.LIGHT_PURPLE), true);
                menu(p);
            });
        }
        page.add(45, "arrow", "Back", "", false, () -> ChestMenu.practice(p));
        page.show(p, "Twists");
    }

    private static void modify(LivingEntity e, RegistryEntry<EntityAttribute> attribute, double value, EntityAttributeModifier.Operation op) {
        EntityAttributeInstance instance = e.getAttributeInstance(attribute);
        if (instance == null) return;
        instance.removeModifier(ID);
        instance.addTemporaryModifier(new EntityAttributeModifier(ID, value, op));
    }

    static void clear(LivingEntity e) {
        for (RegistryEntry<EntityAttribute> a : java.util.List.of(EntityAttributes.GRAVITY, EntityAttributes.SCALE, EntityAttributes.MOVEMENT_SPEED,
            EntityAttributes.MAX_HEALTH, EntityAttributes.ATTACK_KNOCKBACK, EntityAttributes.ENTITY_INTERACTION_RANGE,
            EntityAttributes.SAFE_FALL_DISTANCE, EntityAttributes.JUMP_STRENGTH)) {
            EntityAttributeInstance instance = e.getAttributeInstance(a);
            if (instance != null) instance.removeModifier(ID);
        }
    }

    static void apply(LivingEntity e, String twist) {
        clear(e);
        var add = EntityAttributeModifier.Operation.ADD_VALUE;
        var times = EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
        boolean player = e instanceof ServerPlayerEntity;
        switch (twist) {
            case "moon" -> { modify(e, EntityAttributes.GRAVITY, -0.65, times); modify(e, EntityAttributes.SAFE_FALL_DISTANCE, 12, add); }
            case "giant" -> modify(e, EntityAttributes.SCALE, 0.8, add);
            case "tiny" -> modify(e, EntityAttributes.SCALE, -0.5, add);
            case "speed" -> { if (player) modify(e, EntityAttributes.MOVEMENT_SPEED, 0.6, times); }
            case "hearts" -> { if (player) modify(e, EntityAttributes.MAX_HEALTH, 20, add); }
            case "glass" -> { if (player) modify(e, EntityAttributes.MAX_HEALTH, -10, add); }
            case "knockback" -> { if (player) modify(e, EntityAttributes.ATTACK_KNOCKBACK, 2.0, add); }
            case "longarm" -> { if (player) modify(e, EntityAttributes.ENTITY_INTERACTION_RANGE, 3.0, add); }
            case "nofallx" -> { modify(e, EntityAttributes.SAFE_FALL_DISTANCE, 100, add); modify(e, EntityAttributes.JUMP_STRENGTH, 0.35, add); }
            default -> { }
        }
    }

    /** the events that happen while a fight is on */
    static void tick(ServerWorld w, String twist, int age, int half, net.minecraft.util.math.BlockPos center,
                     LivingEntity a, LivingEntity b) {
        if (age < 100) return;
        if (twist.equals("tnt") && age % 40 == 0) {
            double x = center.getX() + (RNG.nextDouble() * 2 - 1) * (half - 2), z = center.getZ() + (RNG.nextDouble() * 2 - 1) * (half - 2);
            TntEntity tnt = new TntEntity(EntityType.TNT, w);
            tnt.setPosition(x, Practice.FLOOR + 14, z);
            tnt.setFuse(45);
            w.spawnEntity(tnt);
        }
        if (twist.equals("swap") && a != null && b != null) {
            if (age % 300 > 240 && age % 20 == 0 && a instanceof ServerPlayerEntity p) Practice.bar(p, "Swap in " + (300 - age % 300) / 20, Formatting.LIGHT_PURPLE);
            if (age % 300 == 0) {
                Vec3d one = new Vec3d(a.getX(), a.getY(), a.getZ()), two = new Vec3d(b.getX(), b.getY(), b.getZ());
                a.requestTeleport(two.x, two.y, two.z);
                b.requestTeleport(one.x, one.y, one.z);
                if (a instanceof ServerPlayerEntity p) Practice.sound(p, SoundEvents.ENTITY_PLAYER_TELEPORT, 1);
                if (b instanceof ServerPlayerEntity p) Practice.sound(p, SoundEvents.ENTITY_PLAYER_TELEPORT, 1);
            }
        }
        for (LivingEntity e : new LivingEntity[]{a, b}) {
            if (!(e instanceof ServerPlayerEntity p)) continue;
            if (twist.equals("loot") && age % 200 == 0) {
                net.minecraft.item.Item[] loot = {Items.GOLDEN_APPLE, Items.ENDER_PEARL, Items.WIND_CHARGE, Items.COBWEB, Items.TOTEM_OF_UNDYING,
                    Items.ENCHANTED_GOLDEN_APPLE, Items.TNT_MINECART, Items.MACE, Items.TRIDENT, Items.SNOWBALL};
                ItemStack stack = new ItemStack(loot[RNG.nextInt(loot.length)]);
                p.getInventory().insertStack(stack.copy());
                Practice.bar(p, "Loot: " + stack.getName().getString(), Formatting.GOLD);
                Practice.sound(p, SoundEvents.ENTITY_PLAYER_LEVELUP, 1.6f);
            }
            if (twist.equals("wind") && age % 70 == 0) {
                p.setVelocity((RNG.nextDouble() - 0.5) * 1.2, 0.8, (RNG.nextDouble() - 0.5) * 1.2);
                p.networkHandler.sendPacket(new net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket(p));
                Practice.sound(p, SoundEvents.ENTITY_WIND_CHARGE_WIND_BURST.value(), 1);
            }
        }
    }
}
