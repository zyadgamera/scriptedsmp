package com.scriptedsmp;

import net.minecraft.block.Blocks;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.decoration.MannequinEntity;
import net.minecraft.entity.vehicle.TntMinecartEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.potion.Potions;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Random;

/**
 * The duel bot. It plays like a person: it sees where you were a moment ago, has a normal reach and
 * can't act through walls, crits, resets knockback, eats to keep its saturation up, runs to heal,
 * builds up after you, gets out of webs, lava and fire, and crouches when it feels good about itself.
 */
final class Brain {
    /** what a difficulty is made of; eatAt = food + saturation below which it wants to eat */
    record Skill(int react, double accuracy, int swing, double reach, double speed, double web, double healAt,
                 double healChance, double block, double crit, double jumpReset, double eatAt) {}

    static final Skill[] SKILLS = {
        new Skill(13, 0.45, 25, 2.4, 0.17, 0.20, 7, 0.35, 0.12, 0.00, 0.00, 10),
        new Skill(9, 0.65, 18, 2.65, 0.22, 0.45, 8, 0.60, 0.35, 0.12, 0.12, 18),
        new Skill(6, 0.78, 14, 2.85, 0.265, 0.65, 9, 0.80, 0.55, 0.30, 0.35, 23),
    };

    enum State { FIGHT, RETREAT, EAT }

    private static final Random RNG = new Random();

    State state = State.FIGHT;
    float hp = 20, absorb;
    int lastHit = -100;
    private int time, swing, shield, shieldCool, web, webCool, stuck, heals, waters, strafe = 1, thinkCool, cartCool, cartStep, stun;
    private int food, meals, regen, timer, blocks, pearls, pearlWait, lavas, lavaCool, lavaTime, pathAge;
    private float saturation, exhaustion;
    private boolean uhc, ready, snack, critPlan, jumpNext, buffed;
    private int critCool, high, combo, comboAt, backOff;
    private BlockPos water, lava, rail, base, goal;
    private TntMinecartEntity cart;
    private List<BlockPos> path = List.of();
    private final ArrayDeque<Vec3d> seen = new ArrayDeque<>();

    void reset(Practice.Session s) {
        state = State.FIGHT;
        hp = 20;
        absorb = 0;
        lastHit = -100;
        time = 0;
        swing = 20;
        shield = 0;
        shieldCool = 40;
        webCool = 70;
        stuck = 0;
        thinkCool = 0;
        cartCool = 120;
        cartStep = 0;
        stun = 0;
        food = 20;
        saturation = 6 + s.diff * 4;
        exhaustion = 0;
        meals = 4 + s.diff * 4;
        regen = 0;
        timer = 0;
        blocks = 32;
        critCool = high = combo = backOff = 0;
        buffed = false;
        uhc = s.mode == Practice.Mode.UHC;
        pearls = s.mode == Practice.Mode.SMP || s.mode == Practice.Mode.CARTPVP || s.mode == Practice.Mode.SPEARPVP ? s.diff + 1 : 0;
        pearlWait = 0;
        lavas = s.mode == Practice.Mode.UHC ? s.diff + 1 : 0;
        lavaCool = 200;
        lavaTime = 0;
        heals = s.mode == Practice.Mode.NETHPOT || s.mode == Practice.Mode.POTPVP ? 6 + s.diff * 3 : s.mode == Practice.Mode.SWORDPVP ? 0 : 3 + s.diff;
        waters = s.mode == Practice.Mode.SMP || s.mode == Practice.Mode.UHC ? 2 + s.diff : 0;
        water = null;
        lava = null;
        rail = null;
        base = null;
        cart = null;
        critPlan = jumpNext = false;
        path = List.of();
        goal = null;
        seen.clear();
        if (s.bot != null) {
            s.bot.setPose(EntityPose.STANDING);
            s.bot.clearActiveItem();
            s.bot.extinguish();
        }
    }

    private static boolean webs(Practice.Mode m) { return m == Practice.Mode.SMP || m == Practice.Mode.UHC; }
    static boolean shields(Practice.Mode m) {
        return m == Practice.Mode.SMP || m == Practice.Mode.AXE || m == Practice.Mode.UHC || m == Practice.Mode.CARTPVP || m == Practice.Mode.SPEARPVP;
    }

    static boolean diamond(Practice.Session s) {
        return s.mode == Practice.Mode.SWORDPVP || s.mode == Practice.Mode.UHC || s.mode == Practice.Mode.AXE
            || s.mode == Practice.Mode.POTPVP || s.variant.equals("diamond");
    }

    private void hold(Practice.Session s, ServerWorld w, String item) {
        ItemStack now = s.bot.getMainHandStack();
        if (!Practice.itemId(now).equals("minecraft:" + item)) s.bot.equipStack(EquipmentSlot.MAINHAND, Practice.gear(w, item, 1));
    }

    static String weapon(Practice.Session s) {
        return (diamond(s) ? "diamond_" : "netherite_") + (s.mode == Practice.Mode.AXE ? "axe" : "sword");
    }

    private static void noise(ServerWorld w, MannequinEntity bot, SoundEvent sound, float pitch) {
        w.playSound(null, bot.getX(), bot.getY(), bot.getZ(), sound, SoundCategory.PLAYERS, 1, pitch);
    }

    private boolean allowed(Practice.Session s, String what) { return Practice.setting(s.player, what); }

    /** turns toward a point at a human speed */
    private static float face(MannequinEntity bot, Vec3d to, float speed) {
        double x = to.x - bot.getX(), z = to.z - bot.getZ(), y = to.y + 1.62 - bot.getEyeY();
        float want = (float) Math.toDegrees(Math.atan2(z, x)) - 90;
        float off = net.minecraft.util.math.MathHelper.wrapDegrees(want - bot.getYaw());
        float yaw = bot.getYaw() + Math.max(-speed, Math.min(speed, off));
        bot.setYaw(yaw);
        bot.setHeadYaw(yaw);
        bot.setBodyYaw(yaw);
        bot.setPitch((float) -Math.toDegrees(Math.atan2(y, Math.sqrt(x * x + z * z))));
        return Math.abs(off) - speed;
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
                noise(w, s.bot, SoundEvents.ITEM_SHIELD_BREAK.value(), 1.0f);
            } else {
                noise(w, s.bot, SoundEvents.ITEM_SHIELD_BLOCK.value(), 1.0f);
            }
            return false;
        }
        lastHit = time;
        Skill skill = SKILLS[Math.min(2, s.diff)];
        if (!s.npc()) jumpNext = RNG.nextDouble() < skill.jumpReset;
        combo = time - comboAt < 24 ? combo + 1 : 1;
        comboAt = time;
        if (combo >= 3 && s.diff > 0) { // getting comboed: reset it
            backOff = 14;
            combo = 0;
        }
        exhaustion += 0.4f;
        hurt(p, w, s, amount * (diamond(s) ? 0.27f : 0.2f)); // about what the armour would let through
        Practice.sparks(w, s, ParticleTypes.CRIT, 8);
        return true;
    }

    private void hurt(ServerPlayerEntity p, ServerWorld w, Practice.Session s, float taken) {
        float soaked = Math.min(absorb, taken);
        absorb -= soaked;
        hp -= taken - soaked;
        if (hp > 0) {
            Practice.bar(p, "Bot " + (int) Math.ceil(hp + absorb) + " HP", Formatting.GOLD);
            return;
        }
        s.wins++;
        s.streak++;
        Practice.record(p, s, s.streak);
        Practice.sound(p, SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0f);
        Practice.sparks(w, s, ParticleTypes.TOTEM_OF_UNDYING, 60);
        Practice.bar(p, "Round won!   You " + s.wins + " - " + s.losses + " Bot", Formatting.GREEN);
        s.resetIn = 40;
    }

    private boolean canSee(ServerWorld w, MannequinEntity bot, Vec3d to) {
        return w.raycast(new RaycastContext(bot.getEyePos(), to, RaycastContext.ShapeType.COLLIDER,
            RaycastContext.FluidHandling.NONE, bot)).getType() == HitResult.Type.MISS;
    }

    /** eye to the nearest point of your hitbox, the way the game measures reach */
    private static double distance(MannequinEntity bot, ServerPlayerEntity p) {
        Box box = p.getBoundingBox();
        Vec3d eye = bot.getEyePos();
        double x = Math.max(box.minX, Math.min(box.maxX, eye.x)) - eye.x;
        double y = Math.max(box.minY, Math.min(box.maxY, eye.y)) - eye.y;
        double z = Math.max(box.minZ, Math.min(box.maxZ, eye.z)) - eye.z;
        return Math.sqrt(x * x + y * y + z * z);
    }

    /** a spot it could really click: in reach, in sight, empty, with ground under it */
    private BlockPos target(ServerWorld w, MannequinEntity bot, Vec3d at, double off) {
        BlockPos spot = BlockPos.ofFloored(at.x + (RNG.nextDouble() - 0.5) * off, at.y + 0.1, at.z + (RNG.nextDouble() - 0.5) * off);
        if (bot.getEyePos().distanceTo(Vec3d.ofCenter(spot)) > 4.5) return null;
        if (!w.getBlockState(spot).isAir() || w.getBlockState(spot.down()).isAir()) return null;
        return canSee(w, bot, Vec3d.ofCenter(spot)) ? spot.toImmutable() : null;
    }

    private void place(ServerWorld w, Practice.Session s, BlockPos pos, net.minecraft.block.Block block, String held, SoundEvent sound) {
        hold(s, w, held);
        Practice.set(w, pos, block.getDefaultState());
        s.placed.add(pos);
        s.bot.swingHand(Hand.MAIN_HAND, true);
        noise(w, s.bot, sound, 1);
    }

    private void stopEating(Practice.Session s) {
        s.bot.clearActiveItem();
        state = State.FIGHT;
        ready = false;
    }

    void tick(ServerWorld w, Practice.Session s) {
        MannequinEntity bot = s.bot;
        ServerPlayerEntity p = w.getServer().getPlayerManager().getPlayer(s.player);
        if (p == null) return;
        double fx = bot.getX() - s.center.getX() - 0.5, fz = bot.getZ() - s.center.getZ() - 0.5;
        if (bot.getY() < Practice.FLOOR - 2 || Math.max(Math.abs(fx), Math.abs(fz)) > s.arena + 1) Practice.placeBot(s);
        if (s.npc() || s.layout > 0 || s.resetIn > 0) {
            return;
        }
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
        if (lavaCool > 0) lavaCool--;
        if (critCool > 0) critCool--;
        if (backOff > 0) backOff--;
        high = p.isOnGround() && p.getY() - bot.getY() >= 2.8 ? high + 1 : 0;
        float aim = face(bot, at, 12 + s.diff * 11);
        // opens a fight by potting up, like you would
        if (!buffed && time > 4 && s.diff > 0 && (s.mode == Practice.Mode.SMP || s.mode == Practice.Mode.NETHPOT
            || s.mode == Practice.Mode.POTPVP || s.mode == Practice.Mode.CARTPVP || s.mode == Practice.Mode.SPEARPVP)) {
            buffed = true;
            noise(w, bot, SoundEvents.ENTITY_SPLASH_POTION_BREAK, 1);
            w.spawnParticles(ParticleTypes.HAPPY_VILLAGER, bot.getX(), bot.getY() + 1, bot.getZ(), 14, 0.4, 0.7, 0.4, 0);
        }
        if (thinkCool > 0) thinkCool--;
        if (cartCool > 0) cartCool--;
        hunger(s);

        if (lava != null && --lavaTime <= 0) { // scoop the lava back up
            if (w.getBlockState(lava).isOf(Blocks.LAVA)) Practice.set(w, lava, Blocks.AIR.getDefaultState());
            lava = null;
            hold(s, w, "lava_bucket");
            noise(w, bot, SoundEvents.ITEM_BUCKET_FILL_LAVA, 1);
        }
        if (water != null && --timer <= 0) {
            if (w.getBlockState(water).isOf(Blocks.WATER)) Practice.set(w, water, Blocks.AIR.getDefaultState());
            water = null;
        }

        // lava and fire hurt it like they hurt you
        boolean inLava = bot.isInLava(), burning = bot.isOnFire();
        if (inLava && time % 10 == 0) hurt(p, w, s, 1.6f);
        else if (burning && time % 20 == 0) hurt(p, w, s, 0.6f);
        if (s.resetIn > 0) return;
        if (stun > 0) { stun--; return; }

        // webbed or on fire: notice it, then water; without water it cuts the web
        BlockPos feet = bot.getBlockPos();
        boolean inWeb = w.getBlockState(feet).isOf(Blocks.COBWEB) || w.getBlockState(feet.up()).isOf(Blocks.COBWEB);
        if ((inWeb || (burning && waters > 0)) && water == null) {
            if (state == State.EAT) stopEating(s);
            stuck++;
            if (waters > 0 && stuck > skill.react + 3) {
                waters--;
                if (w.getBlockState(feet.up()).isOf(Blocks.COBWEB)) Practice.set(w, feet.up(), Blocks.AIR.getDefaultState());
                water = feet.toImmutable();
                place(w, s, water, Blocks.WATER, "water_bucket", SoundEvents.ITEM_BUCKET_EMPTY);
                bot.extinguish();
                timer = 14;
                stuck = 0;
                return;
            }
            if (waters == 0 && inWeb && stuck > 16 + skill.react * 2) {
                for (BlockPos pos : new BlockPos[]{feet, feet.up()}) {
                    if (w.getBlockState(pos).isOf(Blocks.COBWEB)) Practice.set(w, pos, Blocks.AIR.getDefaultState());
                }
                bot.swingHand(Hand.MAIN_HAND, true);
                stuck = 0;
            }
            if (waters == 0 && stuck % 5 == 0) bot.swingHand(Hand.MAIN_HAND, true);
        } else {
            stuck = 0;
        }

        // low: decide whether to run and heal or keep swinging
        if (state == State.FIGHT && heals > 0 && hp <= skill.healAt && thinkCool == 0 && allowed(s, "botheal")) {
            thinkCool = 100;
            if (RNG.nextDouble() < skill.healChance) retreat(s, false);
        }
        // hungry: eat when there is room, or make room
        if (state == State.FIGHT && meals > 0 && food + saturation < skill.eatAt && thinkCool == 0 && (flat > 6 || s.diff == 2)) {
            thinkCool = 80;
            retreat(s, true);
        }
        if (state == State.RETREAT && (flat > 7 || --timer <= 0) && water == null) {
            state = State.EAT;
            ready = false;
            timer = 32; // eating takes as long as it takes you
        }
        if (state == State.EAT) {
            boolean pot = s.mode == Practice.Mode.NETHPOT && !snack;
            if (!ready) {
                ready = true;
                if (pot) {
                    timer = skill.react + 3;
                    bot.equipStack(EquipmentSlot.MAINHAND, PotionContentsComponent.createStack(Items.SPLASH_POTION, Potions.STRONG_HEALING));
                } else {
                    hold(s, w, snack ? "golden_carrot" : "golden_apple");
                    bot.setCurrentHand(Hand.MAIN_HAND);
                }
            }
            if (timer % 4 == 0 && !pot) noise(w, bot, SoundEvents.ENTITY_GENERIC_EAT.value(), 1);
            if (--timer <= 0) {
                if (snack) {
                    meals--;
                    food = Math.min(20, food + 6);
                    saturation = Math.min(food, saturation + 14);
                } else {
                    heals--;
                    hp = Math.min(20, hp + (pot ? 8 : 4));
                    if (pot) {
                        bot.swingHand(Hand.MAIN_HAND, true);
                        w.spawnParticles(ParticleTypes.HEART, bot.getX(), bot.getY() + 1, bot.getZ(), 8, 0.4, 0.6, 0.4, 0);
                        noise(w, bot, SoundEvents.ENTITY_SPLASH_POTION_BREAK, 1);
                    } else {
                        absorb = 4;
                        regen = 100;
                        food = Math.min(20, food + 4);
                        saturation = Math.min(food, saturation + 9);
                    }
                }
                stopEating(s);
            }
        }

        // cart duels: rail, cart, then light it - slow enough to walk out of
        if (s.mode == Practice.Mode.CARTPVP && state == State.FIGHT && carts(w, s, skill, at, flat)) return;

        // throw a pearl to close a long gap
        if (pearls > 0 && s.diff > 0 && allowed(s, "botpearl") && state == State.FIGHT && flat > 13 && pearlWait == 0) pearlWait = 12 + skill.react;
        if (pearlWait > 0) {
            hold(s, w, "ender_pearl");
            if (pearlWait == 12) {
                bot.swingHand(Hand.MAIN_HAND, true);
                noise(w, bot, SoundEvents.ENTITY_ENDER_PEARL_THROW, 1);
            }
            if (--pearlWait == 0) {
                Vec3d to = at.add(-x / flat * 3, 0, -z / flat * 3);
                if (Paths.standable(w, BlockPos.ofFloored(to.x, to.y + 0.1, to.z))) {
                    pearls--;
                    bot.refreshPositionAndAngles(to.x, to.y, to.z, bot.getYaw(), bot.getPitch());
                    noise(w, bot, SoundEvents.ENTITY_PLAYER_TELEPORT, 1);
                    hurt(p, w, s, 1);
                }
                return;
            }
        }

        // spear mace: lunge across the gap
        if (s.mode == Practice.Mode.SPEARPVP && state == State.FIGHT && s.diff > 0 && critCool == 0 && bot.isOnGround()
            && flat > 4.5 && flat < 11 && canSee(w, bot, p.getEyePos()) && time - lastHit > 10) {
            critCool = 90 - s.diff * 20;
            hold(s, w, "netherite_spear");
            bot.swingHand(Hand.MAIN_HAND, true);
            noise(w, bot, SoundEvents.ITEM_TRIDENT_THROW.value(), 1.3f);
            bot.setVelocity(x / flat * 0.95, 0.35, z / flat * 0.95);
            swing = 7;
            return;
        }

        // shield: when you close in, crouched behind it
        if (shields(s.mode) && state == State.FIGHT) {
            if (shield > 0 && --shield == 0) Practice.raiseShield(s, false);
            else if (shield == 0 && shieldCool == 0 && flat < 4.5 && time - lastHit > 12 && RNG.nextInt(14) == 0) {
                shieldCool = 45 + RNG.nextInt(40);
                if (RNG.nextDouble() < skill.block) {
                    shield = 22 + RNG.nextInt(20);
                    Practice.raiseShield(s, true);
                    noise(w, bot, SoundEvents.ITEM_ARMOR_EQUIP_IRON.value(), 0.8f);
                }
            }
        }

        // web or lava, only where its hand could really reach
        if (webs(s.mode) && allowed(s, "botweb") && state == State.FIGHT && !s.shieldOn && p.isOnGround()) {
            if (webCool == 0) {
                webCool = 100 + RNG.nextInt(90) - s.diff * 15;
                if (RNG.nextDouble() < skill.web) {
                    BlockPos spot = target(w, bot, at, (1 - skill.accuracy) * 3);
                    if (spot != null) {
                        place(w, s, spot, Blocks.COBWEB, "cobweb", SoundEvents.BLOCK_COBWEB_PLACE);
                        swing = Math.max(swing, 6);
                        return;
                    }
                }
            }
            if (lavas > 0 && s.diff > 0 && lavaCool == 0 && lava == null && flat > 1.5) {
                lavaCool = 160 - s.diff * 30;
                BlockPos spot = target(w, bot, at, (1 - skill.accuracy) * 2);
                if (spot != null) {
                    lavas--;
                    lava = spot;
                    lavaTime = 20 + skill.react * 2;
                    place(w, s, spot, Blocks.LAVA, "lava_bucket", SoundEvents.ITEM_BUCKET_EMPTY_LAVA);
                    swing = Math.max(swing, 6);
                    return;
                }
            }
        }

        boolean climbing = build(w, s, p, at, flat);
        if (!climbing) move(w, s, skill, p, at, flat, inLava);
        bot.setPose(EntityPose.STANDING);

        // swing
        if (state == State.FIGHT && !climbing && pearlWait == 0) {
            boolean breaker = p.isBlocking() && s.diff > 0 && shields(s.mode) && s.mode != Practice.Mode.CARTPVP;
            if (swing < 5) hold(s, w, breaker ? (diamond(s) ? "diamond_axe" : "netherite_axe") : weapon(s));
            // jump first so that the hit lands on the way down
            if (swing == 6 && critCool == 0 && allowed(s, "botcrit") && bot.isOnGround() && flat < skill.reach + 1 && !s.shieldOn
                && RNG.nextDouble() < skill.crit) {
                critCool = 50;
                critPlan = true;
                jump(bot, s);
            }
            if (swing == 0 && !s.shieldOn) {
                boolean falling = !bot.isOnGround() && bot.getVelocity().y < 0;
                if (critPlan && !falling && !bot.isOnGround()) return; // still going up
                if (aim < 20 && backOff == 0 && distance(bot, p) <= skill.reach && canSee(w, bot, p.getEyePos())) attack(w, s, p, skill, falling);
            }
        }
    }

    private void retreat(Practice.Session s, boolean forFood) {
        state = State.RETREAT;
        snack = forFood;
        ready = false;
        timer = 30 + RNG.nextInt(30); // longest it will run before eating
        if (s.shieldOn) Practice.raiseShield(s, false);
        shield = 0;
        pathAge = 100;
    }

    private void hunger(Practice.Session s) {
        if (exhaustion >= 4) {
            exhaustion -= 4;
            if (saturation > 0) saturation = Math.max(0, saturation - 1);
            else if (food > 0) food--;
        }
        if (regen > 0 && --regen % 25 == 0) hp = Math.min(20, hp + 1);
        if (hp >= 20 || hp <= 0) return;
        boolean full = food >= 20 && saturation > 0;
        if (uhc) return; // no natural regeneration
        if (food >= 18 && time % (full ? 20 : 80) == 0) {
            hp = Math.min(20, hp + 1);
            exhaustion += 5;
        }
    }

    private void jump(MannequinEntity bot, Practice.Session s) {
        Vec3d v = bot.getVelocity();
        bot.setVelocity(v.x, 0.42, v.z);
        exhaustion += 0.2f;
    }

    /** pillars up after you when you're standing somewhere high */
    private boolean build(ServerWorld w, Practice.Session s, ServerPlayerEntity p, Vec3d at, double flat) {
        MannequinEntity bot = s.bot;
        double up = at.y - bot.getY();
        if (base == null) {
            // only after you have clearly been up there for a while
            if (state != State.FIGHT || blocks == 0 || !allowed(s, "botbuild") || !bot.isOnGround() || high < 50 - s.diff * 10
                || up < 2.8 || flat > 4.5 || time - lastHit < 8) return false;
            base = bot.getBlockPos();
            jump(bot, s);
        }
        Vec3d v = bot.getVelocity();
        // hold still over the middle of the block
        bot.setVelocity((base.getX() + 0.5 - bot.getX()) * 0.3, v.y, (base.getZ() + 0.5 - bot.getZ()) * 0.3);
        hold(s, w, "oak_planks");
        if (bot.getY() >= base.getY() + 1.02 && w.getBlockState(base).isAir()) {
            blocks--;
            place(w, s, base, Blocks.OAK_PLANKS, "oak_planks", SoundEvents.BLOCK_WOOD_PLACE);
            base = null;
        } else if (bot.isOnGround() && v.y <= 0 && bot.getY() < base.getY() + 0.5) {
            base = null; // knocked off it, or no room to jump
        }
        return true;
    }

    private void move(ServerWorld w, Practice.Session s, Skill skill, ServerPlayerEntity p, Vec3d at, double flat, boolean inLava) {
        MannequinEntity bot = s.bot;
        if (jumpNext && time - lastHit >= 1) { // jump reset: cuts the knockback short
            jumpNext = false;
            if (bot.isOnGround()) jump(bot, s);
            return;
        }
        // while knocked back it has no control
        if (time - lastHit <= (s.diff == 2 ? 5 : 8)) return;
        if (inLava) {
            double cx = s.center.getX() + 0.5 - bot.getX(), cz = s.center.getZ() + 0.5 - bot.getZ(), d = Math.max(1, Math.hypot(cx, cz));
            bot.setVelocity(cx / d * 0.15, 0.25, cz / d * 0.15);
            return;
        }
        if (!bot.isOnGround()) {
            // a little air control, like a player holding W
            Vec3d v = bot.getVelocity();
            bot.setVelocity(v.x + (at.x - bot.getX()) / flat * 0.02, v.y, v.z + (at.z - bot.getZ()) / flat * 0.02);
            return;
        }

        boolean fleeing = state == State.RETREAT;
        Vec3d here = new Vec3d(bot.getX(), bot.getY(), bot.getZ());
        Vec3d to = at;
        if (fleeing || state == State.EAT) to = escape(w, s, here, at);
        double dx = to.x - here.x, dz = to.z - here.z;
        double far = Math.max(0.01, Math.hypot(dx, dz));

        // something in the way: walk the path around it
        if (far > 1.5 && (!Paths.straight(w, here, to) || Math.abs(to.y - here.y) > 0.9)) {
            BlockPos end = BlockPos.ofFloored(to.x, to.y + 0.1, to.z);
            if (++pathAge >= 10 || goal == null || goal.getSquaredDistance(end) > 9) {
                pathAge = 0;
                goal = end;
                path = Paths.find(w, bot.getBlockPos(), end);
            }
            int next = 0;
            for (int i = 0; i < path.size(); i++) {
                if (Math.hypot(path.get(i).getX() + 0.5 - here.x, path.get(i).getZ() + 0.5 - here.z) < 0.7) next = i + 1;
            }
            if (next < path.size()) {
                BlockPos step = path.get(next);
                dx = step.getX() + 0.5 - here.x;
                dz = step.getZ() + 0.5 - here.z;
                if (step.getY() > bot.getBlockY() && Math.hypot(dx, dz) < 1.4) jump(bot, s);
                far = Math.max(0.01, Math.hypot(dx, dz));
            }
        }
        dx /= far;
        dz /= far;

        double speed = food > 6 ? skill.speed : skill.speed * 0.75;
        if (buffed) speed *= 1.1;
        double forward = 1, side = 0;
        if (state == State.EAT) speed *= 0.35;
        else if (!fleeing) {
            if (s.shieldOn) speed *= 0.35;
            forward = backOff > 0 ? -0.8 : flat > skill.reach - 0.3 ? 1 : flat < 1.8 ? -0.6 : 0.1;
            // w-tap: a tiny stop right after a swing
            if (swing > skill.swing - 3 && skill.react < 10) forward = -0.2;
            side = flat < 5.5 && s.diff > 0 ? s.strafe * (s.diff == 2 ? 0.9 : 0.5) : 0;
        }
        if (RNG.nextInt(s.diff == 2 ? 16 : 30) == 0) s.strafe = -s.strafe;
        double vx = (dx * forward - dz * side) * speed, vz = (dz * forward + dx * side) * speed;
        // don't strafe off the edge
        if (w.getBlockState(BlockPos.ofFloored(here.x + vx * 4, here.y - 1, here.z + vz * 4)).isAir()
            && w.getBlockState(BlockPos.ofFloored(here.x + vx * 4, here.y - 3, here.z + vz * 4)).isAir()) {
            s.strafe = -s.strafe;
            vx = vz = 0;
        }
        double vy = bot.getVelocity().y;
        if (bot.horizontalCollision) vy = 0.42;
        bot.setVelocity(vx, vy, vz);
        exhaustion += fleeing ? 0.02f : 0.008f;
    }

    /** the spot furthest from you that it can stand on */
    private Vec3d escape(ServerWorld w, Practice.Session s, Vec3d here, Vec3d you) {
        Vec3d best = here;
        double score = here.squaredDistanceTo(you);
        for (int i = 0; i < 12; i++) {
            double a = Math.PI / 6 * i;
            Vec3d spot = here.add(Math.cos(a) * 6, 0, Math.sin(a) * 6);
            if (Math.max(Math.abs(spot.x - s.center.getX() - 0.5), Math.abs(spot.z - s.center.getZ() - 0.5)) > s.arena - 2) continue;
            if (!Paths.standable(w, BlockPos.ofFloored(spot.x, spot.y + 0.1, spot.z))) continue;
            double d = spot.squaredDistanceTo(you);
            if (d > score) { score = d; best = spot; }
        }
        return best;
    }

    private void attack(ServerWorld w, Practice.Session s, ServerPlayerEntity p, Skill skill, boolean falling) {
        MannequinEntity bot = s.bot;
        boolean axeHeld = bot.getMainHandStack().isIn(ItemTags.AXES);
        swing = skill.swing + RNG.nextInt(4) + (axeHeld ? 7 : 0);
        boolean crit = critPlan && falling;
        critPlan = false;
        bot.swingHand(Hand.MAIN_HAND, true);
        exhaustion += 0.1f;
        if (RNG.nextDouble() > skill.accuracy) { // a whiff
            noise(w, bot, SoundEvents.ENTITY_PLAYER_ATTACK_NODAMAGE, 1);
            return;
        }
        float damage = 9 + s.diff * 1.5f;
        if (buffed) damage *= 1.15f;
        if (s.mode == Practice.Mode.AXE) damage *= 1.3f;
        if (crit) damage *= 1.5f;
        boolean blocking = p.isBlocking();
        ItemStack shieldUsed = p.getActiveItem();
        boolean landed = p.damage(w, source(w, new Vec3d(bot.getX(), bot.getY(), bot.getZ())), damage);
        if (blocking && axeHeld) {
            p.getItemCooldownManager().set(shieldUsed, 100);
            p.clearActiveItem();
            Practice.sound(p, SoundEvents.ITEM_SHIELD_BREAK.value(), 1.0f);
            swing = 6;
            return;
        }
        if (!landed || blocking) return;
        if (crit) {
            noise(w, bot, SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 1);
            w.spawnParticles(ParticleTypes.CRIT, p.getX(), p.getY() + 1.2, p.getZ(), 16, 0.3, 0.4, 0.3, 0.2);
        } else {
            noise(w, bot, SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 1);
            if (s.diff > 0 && RNG.nextDouble() < skill.accuracy - 0.4) { // sprint hit: extra knockback
                p.takeKnockback(0.45, bot.getX() - p.getX(), bot.getZ() - p.getZ());
                p.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(p));
            }
        }
    }

    /** a hit with a position but no mob, so world difficulty (even peaceful) doesn't change it */
    private static DamageSource source(ServerWorld w, Vec3d from) {
        return new DamageSource(w.getRegistryManager().getOrThrow(RegistryKeys.DAMAGE_TYPE).getOrThrow(DamageTypes.MOB_ATTACK), from);
    }

    private boolean carts(ServerWorld w, Practice.Session s, Skill skill, Vec3d at, double flat) {
        MannequinEntity bot = s.bot;
        if (cartStep == 0) {
            if (cartCool > 0 || flat > 5 || flat < 2 || s.shieldOn) return false;
            BlockPos spot = target(w, bot, at, 0);
            if (spot == null || !w.getBlockState(spot.down()).isSolidBlock(w, spot.down())) {
                cartCool = 20;
                return false;
            }
            rail = spot;
            place(w, s, rail, Blocks.RAIL, "rail", SoundEvents.BLOCK_METAL_PLACE);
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
            noise(w, bot, SoundEvents.ENTITY_ARROW_SHOOT, 1);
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
