package com.scriptedsmp;

import net.minecraft.block.Blocks;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.decoration.MannequinEntity;
import net.minecraft.entity.vehicle.TntMinecartEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.potion.Potions;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayDeque;
import java.util.Random;

/**
 * The duel bot. It plays like a person: it sees where you were a moment ago, misses some swings and
 * webs, decides for itself whether to run and heal or keep fighting, and reacts late to being webbed.
 */
final class Brain {
    /** what a difficulty is made of */
    record Skill(int react, double accuracy, int swing, double reach, double speed, double web, double healAt,
                 double healChance, double block) {}

    static final Skill[] SKILLS = {
        new Skill(12, 0.60, 20, 2.6, 0.15, 0.35, 7, 0.50, 0.15),
        new Skill(8, 0.78, 16, 2.8, 0.21, 0.55, 8, 0.65, 0.35),
        new Skill(5, 0.90, 13, 3.0, 0.27, 0.75, 9, 0.75, 0.55),
    };

    enum State { FIGHT, RETREAT, EAT, WATER }

    private static final Random RNG = new Random();

    State state = State.FIGHT;
    float hp = 20, absorb;
    int lastHit = -100;
    private int time, swing, shield, shieldCool, web, webCool, webbed, heals, waters, strafe = 1, thinkCool, cartCool, cartStep, stun;
    private boolean ready;
    private BlockPos water, rail;
    private TntMinecartEntity cart;
    private final ArrayDeque<Vec3d> seen = new ArrayDeque<>();

    void reset(Practice.Session s) {
        state = State.FIGHT;
        hp = 20;
        absorb = 0;
        lastHit = -100;
        time = 0;
        swing = 25;
        shield = 0;
        shieldCool = 40;
        webCool = 80;
        webbed = 0;
        thinkCool = 0;
        cartCool = 120;
        cartStep = 0;
        stun = 0;
        heals = s.mode == Practice.Mode.NETHPOT ? 8 : s.mode == Practice.Mode.SWORDPVP ? 0 : 3 + s.diff;
        waters = s.mode == Practice.Mode.SMP || s.mode == Practice.Mode.UHC ? 2 + s.diff : 0;
        water = null;
        rail = null;
        cart = null;
        seen.clear();
    }

    private static boolean webs(Practice.Mode m) { return m == Practice.Mode.SMP || m == Practice.Mode.UHC; }
    static boolean shields(Practice.Mode m) {
        return m == Practice.Mode.SMP || m == Practice.Mode.AXE || m == Practice.Mode.UHC || m == Practice.Mode.CARTPVP;
    }

    private static boolean diamond(Practice.Session s) {
        return s.mode == Practice.Mode.SWORDPVP || s.mode == Practice.Mode.UHC || s.variant.equals("diamond");
    }

    private void hold(Practice.Session s, ServerWorld w, String item) {
        ItemStack now = s.bot.getMainHandStack();
        if (!Practice.itemId(now).equals("minecraft:" + item)) s.bot.equipStack(EquipmentSlot.MAINHAND, Practice.gear(w, item, 1));
    }

    static String weapon(Practice.Session s) {
        return (diamond(s) ? "diamond_" : "netherite_") + (s.mode == Practice.Mode.AXE ? "axe" : "sword");
    }

    /** false = the hit is stopped (shield, too fast) */
    boolean hit(ServerPlayerEntity p, ServerWorld w, Practice.Session s, DamageSource source, float amount) {
        if (s.resetIn > 0) return false;
        if (time - lastHit < 10) return false; // same as vanilla: it can't be hit again yet
        boolean direct = source.getSource() == p;
        boolean axe = direct && p.getMainHandStack().isIn(ItemTags.AXES);
        if (s.shieldOn) {
            lastHit = time;
            if (axe) {
                Practice.raiseShield(s, false);
                shield = 0;
                shieldCool = 100;
                stun = 4;
                Practice.sound(p, SoundEvents.ITEM_SHIELD_BREAK.value(), 1.0f);
                Practice.bar(p, "Shield broken - go!", Formatting.YELLOW);
            } else {
                Practice.sound(p, SoundEvents.ITEM_SHIELD_BLOCK.value(), 1.0f);
                Practice.bar(p, "Blocked - axe it", Formatting.RED);
            }
            return false;
        }
        lastHit = time;
        float taken = amount * (diamond(s) ? 0.27f : 0.2f); // about what the armour would let through
        float soaked = Math.min(absorb, taken);
        absorb -= soaked;
        hp -= taken - soaked;
        Practice.sparks(w, s, ParticleTypes.CRIT, 8);
        if (hp <= 0) {
            s.wins++;
            s.streak++;
            Practice.record(p, s, s.streak);
            Practice.sound(p, SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0f);
            Practice.sparks(w, s, ParticleTypes.TOTEM_OF_UNDYING, 60);
            Practice.bar(p, "Round won!   You " + s.wins + " - " + s.losses + " Bot", Formatting.GREEN);
            s.resetIn = 40;
        } else {
            status(p, s);
        }
        return true;
    }

    private void status(ServerPlayerEntity p, Practice.Session s) {
        Practice.bar(p, "Bot " + (int) Math.ceil(hp + absorb) + " HP" + (state == State.FIGHT ? "" : " (" + state.name().toLowerCase() + ")")
            + "   You " + s.wins + " - " + s.losses + " Bot", Formatting.GOLD);
    }

    void tick(ServerWorld w, Practice.Session s) {
        MannequinEntity bot = s.bot;
        ServerPlayerEntity p = w.getServer().getPlayerManager().getPlayer(s.player);
        if (p == null) return;
        double fx = bot.getX() - s.center.getX() - 0.5, fz = bot.getZ() - s.center.getZ() - 0.5;
        int limit = s.arena - 1;
        if (bot.getY() < Practice.FLOOR - 2 || Math.max(Math.abs(fx), Math.abs(fz)) > limit + 1) Practice.placeBot(s);
        if (s.npc() || s.layout > 0 || s.resetIn > 0) return;
        time++;
        Skill skill = SKILLS[Math.min(2, s.diff)];

        // it sees you a reaction time late
        seen.add(new Vec3d(p.getX(), p.getY(), p.getZ()));
        while (seen.size() > skill.react) seen.poll();
        Vec3d at = seen.peek();
        double x = at.x - bot.getX(), z = at.z - bot.getZ();
        double flat = Math.max(0.01, Math.sqrt(x * x + z * z));

        if (swing > 0) swing--;
        if (shieldCool > 0) shieldCool--;
        if (webCool > 0) webCool--;
        if (thinkCool > 0) thinkCool--;
        if (cartCool > 0) cartCool--;
        if (stun > 0) { stun--; return; }
        if (water != null && --webbed <= 0) {
            if (w.getBlockState(water).isOf(Blocks.WATER)) Practice.set(w, water, Blocks.AIR.getDefaultState());
            water = null;
            state = State.FIGHT;
        }

        // stuck in a web: notice it, then use water (if it has any)
        BlockPos feet = bot.getBlockPos();
        boolean inWeb = w.getBlockState(feet).isOf(Blocks.COBWEB) || w.getBlockState(feet.up()).isOf(Blocks.COBWEB);
        if (inWeb && water == null && waters > 0) {
            if (state != State.WATER) { state = State.WATER; webbed = skill.react + 4 + RNG.nextInt(8); }
            hold(s, w, "water_bucket");
            if (--webbed <= 0) {
                waters--;
                Practice.set(w, feet.up(), Blocks.AIR.getDefaultState());
                water = feet.toImmutable();
                Practice.set(w, water, Blocks.WATER.getDefaultState());
                bot.swingHand(Hand.MAIN_HAND, true);
                w.playSound(null, feet, SoundEvents.ITEM_BUCKET_EMPTY, net.minecraft.sound.SoundCategory.PLAYERS, 1, 1);
                webbed = 14;
            }
            return;
        }

        // low: decide whether to run and heal or keep swinging
        if (state == State.FIGHT && heals > 0 && hp <= skill.healAt && thinkCool == 0) {
            thinkCool = 100;
            if (RNG.nextDouble() < skill.healChance) {
                state = State.RETREAT;
                ready = false;
                webbed = 30 + RNG.nextInt(30); // longest it will run before eating
                if (s.shieldOn) Practice.raiseShield(s, false);
                shield = 0;
            }
        }
        if (state == State.RETREAT && (flat > 7 || --webbed <= 0)) {
            state = State.EAT;
            webbed = 32; // eating takes as long as it takes you
        }
        if (state == State.EAT) {
            boolean pot = s.mode == Practice.Mode.NETHPOT;
            if (!ready) {
                ready = true;
                if (pot) {
                    webbed = skill.react + 3;
                    bot.equipStack(EquipmentSlot.MAINHAND, PotionContentsComponent.createStack(Items.SPLASH_POTION, Potions.STRONG_HEALING));
                } else {
                    hold(s, w, "golden_apple");
                    bot.setCurrentHand(Hand.MAIN_HAND);
                }
            }
            if (webbed % 4 == 0 && !pot) w.playSound(null, feet, SoundEvents.ENTITY_GENERIC_EAT.value(), net.minecraft.sound.SoundCategory.PLAYERS, 0.8f, 1);
            if (--webbed <= 0) {
                heals--;
                hp = Math.min(20, hp + (pot ? 8 : 6));
                if (!pot) absorb = 4;
                else {
                    bot.swingHand(Hand.MAIN_HAND, true);
                    w.spawnParticles(ParticleTypes.HEART, bot.getX(), bot.getY() + 1, bot.getZ(), 8, 0.4, 0.6, 0.4, 0);
                    w.playSound(null, feet, SoundEvents.ENTITY_SPLASH_POTION_BREAK, net.minecraft.sound.SoundCategory.PLAYERS, 1, 1);
                }
                bot.clearActiveItem();
                state = State.FIGHT;
                status(p, s);
            }
        }

        // cart duels: rail, cart, then light it - slow enough to walk out of
        if (s.mode == Practice.Mode.CARTPVP && state == State.FIGHT && carts(w, s, p, skill, at, flat)) return;

        // shield: only when you close in, and not every time
        if (shields(s.mode) && state == State.FIGHT) {
            if (shield > 0 && --shield == 0) Practice.raiseShield(s, false);
            else if (shield == 0 && shieldCool == 0 && flat < 4 && time - lastHit > 15 && RNG.nextInt(20) == 0) {
                shieldCool = 40 + RNG.nextInt(40);
                if (RNG.nextDouble() < skill.block) {
                    shield = 10 + RNG.nextInt(18);
                    Practice.raiseShield(s, true);
                }
            }
        }

        // web where it thinks you are: stand still and it lands, keep moving and it often won't
        if (webs(s.mode) && state != State.EAT && webCool == 0 && flat < 4.2 && !s.shieldOn) {
            webCool = 90 + RNG.nextInt(90) - s.diff * 15;
            if (RNG.nextDouble() < skill.web) {
                double off = (1 - skill.accuracy) * 3;
                BlockPos spot = BlockPos.ofFloored(at.x + (RNG.nextDouble() - 0.5) * off, at.y, at.z + (RNG.nextDouble() - 0.5) * off);
                if (w.getBlockState(spot).isAir() && !w.getBlockState(spot.down()).isAir()) {
                    hold(s, w, "cobweb");
                    Practice.set(w, spot, Blocks.COBWEB.getDefaultState());
                    s.placed.add(spot.toImmutable());
                    bot.swingHand(Hand.MAIN_HAND, true);
                    swing = Math.max(swing, 6);
                    return;
                }
            }
        }

        move(s, skill, x, z, flat);

        // swing
        if (state == State.FIGHT) {
            if (swing < 4) hold(s, w, weapon(s).replace("minecraft:", ""));
            if (swing == 0 && !s.shieldOn) {
                double real = bot.getEyePos().distanceTo(p.getBoundingBox().getCenter());
                if (real <= skill.reach + 0.35) attack(w, s, p, skill);
            }
        }
    }

    private void move(Practice.Session s, Skill skill, double x, double z, double flat) {
        MannequinEntity bot = s.bot;
        // while knocked back it has no control
        if (!bot.isOnGround() || time - lastHit <= 7) return;
        double dx = x / flat, dz = z / flat;
        double speed = skill.speed;
        double forward, side;
        if (state == State.RETREAT) {
            speed *= 1.1;
            forward = -1;
            side = s.strafe * 0.35;
            // at the wall: slide along it instead of running into it
            double cx = bot.getX() - s.center.getX() - 0.5, cz = bot.getZ() - s.center.getZ() - 0.5;
            if (Math.max(Math.abs(cx), Math.abs(cz)) > s.arena - 4) {
                forward = -0.2;
                side = s.strafe;
            }
        } else if (state == State.EAT) {
            speed *= 0.35;
            forward = -1;
            side = 0;
        } else {
            if (s.shieldOn) speed *= 0.35;
            forward = flat > skill.reach - 0.5 ? 1 : flat < 1.6 ? -0.5 : 0.15;
            // w-tap: a tiny stop right after a swing
            if (swing > skill.swing - 3 && skill.react < 10) forward = 0;
            side = flat < 5 && s.diff > 0 ? s.strafe * (s.diff == 2 ? 0.8 : 0.45) : 0;
        }
        if (RNG.nextInt(28) == 0) s.strafe = -s.strafe;
        double vy = bot.getVelocity().y;
        if (bot.horizontalCollision) vy = 0.42; // hop over whatever is in the way
        else if (state == State.FIGHT && s.diff == 2 && flat < 3.5 && swing == 5 && RNG.nextInt(3) == 0) vy = 0.42; // crit
        bot.setVelocity((dx * forward - dz * side) * speed, vy, (dz * forward + dx * side) * speed);
    }

    private void attack(ServerWorld w, Practice.Session s, ServerPlayerEntity p, Skill skill) {
        MannequinEntity bot = s.bot;
        swing = skill.swing + RNG.nextInt(5) + (s.mode == Practice.Mode.AXE ? 9 : 0);
        bot.swingHand(Hand.MAIN_HAND, true);
        if (RNG.nextDouble() > skill.accuracy) return; // a whiff
        float damage = 12 + s.diff * 3;
        if (s.mode == Practice.Mode.AXE) damage *= 1.3f;
        if (!bot.isOnGround() && bot.getVelocity().y < 0) damage *= 1.5f;
        boolean blocking = p.isBlocking();
        ItemStack shieldUsed = p.getActiveItem();
        p.damage(w, source(w, new Vec3d(bot.getX(), bot.getY(), bot.getZ())), damage);
        if (blocking && s.mode == Practice.Mode.AXE) {
            p.getItemCooldownManager().set(shieldUsed, 100);
            p.clearActiveItem();
            Practice.sound(p, SoundEvents.ITEM_SHIELD_BREAK.value(), 1.0f);
        }
    }

    /** a hit with a position but no mob, so world difficulty (even peaceful) doesn't change it */
    private static DamageSource source(ServerWorld w, Vec3d from) {
        return new DamageSource(w.getRegistryManager().getOrThrow(RegistryKeys.DAMAGE_TYPE).getOrThrow(DamageTypes.MOB_ATTACK), from);
    }

    private boolean carts(ServerWorld w, Practice.Session s, ServerPlayerEntity p, Skill skill, Vec3d at, double flat) {
        MannequinEntity bot = s.bot;
        if (cartStep == 0) {
            if (cartCool > 0 || flat > 5 || flat < 2 || s.shieldOn) return false;
            BlockPos spot = BlockPos.ofFloored(at.x, at.y, at.z);
            if (!w.getBlockState(spot).isAir() || !w.getBlockState(spot.down()).isSolidBlock(w, spot.down())) {
                cartCool = 20;
                return false;
            }
            rail = spot.toImmutable();
            hold(s, w, "rail");
            Practice.set(w, rail, Blocks.RAIL.getDefaultState());
            s.placed.add(rail);
            bot.swingHand(Hand.MAIN_HAND, true);
            cartStep = skill.react + 4;
            return true;
        }
        cartStep--;
        if (cart == null && cartStep == 0) {
            hold(s, w, "tnt_minecart");
            cart = new TntMinecartEntity(EntityType.TNT_MINECART, w);
            cart.setPosition(rail.getX() + 0.5, rail.getY() + 0.1, rail.getZ() + 0.5);
            w.spawnEntity(cart);
            bot.swingHand(Hand.MAIN_HAND, true);
            cartStep = skill.react + 8;
            return true;
        }
        if (cart != null && cartStep == skill.react) {
            hold(s, w, "bow");
            w.playSound(null, bot.getBlockPos(), SoundEvents.ENTITY_ARROW_SHOOT, net.minecraft.sound.SoundCategory.PLAYERS, 1, 1);
        }
        if (cart != null && cartStep == 0) {
            Vec3d boom = new Vec3d(cart.getX(), cart.getY(), cart.getZ());
            cart.discard();
            cart = null;
            Practice.set(w, rail, Blocks.AIR.getDefaultState());
            // no block damage
            w.createExplosion(null, boom.x, boom.y + 0.3, boom.z, 3.0f + s.diff * 0.5f, World.ExplosionSourceType.NONE);
            cartCool = 160 - s.diff * 30;
        }
        return true;
    }
}
