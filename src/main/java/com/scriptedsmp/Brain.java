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
    /** what a difficulty is made of; eatAt = food + saturation below which it wants to eat, tap = w/s-tapping */
    record Skill(int react, double accuracy, int swing, double reach, double speed, double web, double healAt,
                 double healChance, double block, double crit, double jumpReset, double eatAt, double tap, float turn, int recover) {}

    static final Skill[] SKILLS = {
        new Skill(13, 0.45, 25, 2.4, 0.16, 0.20, 7, 0.35, 0.12, 0.00, 0.00, 10, 0.00, 12, 9),
        new Skill(8, 0.70, 17, 2.7, 0.215, 0.45, 9, 0.65, 0.35, 0.20, 0.20, 18, 0.30, 24, 7),
        new Skill(4, 0.90, 13, 3.0, 0.25, 0.75, 11, 0.90, 0.60, 0.45, 0.70, 23, 0.80, 45, 4),
        new Skill(1, 1.00, 12, 3.0, 0.275, 1.00, 13, 1.00, 0.85, 0.60, 0.95, 26, 1.00, 90, 2),
    };

    private static Skill skill(Practice.Session s) { return SKILLS[Math.max(0, Math.min(3, s.diff))]; }

    static boolean has(java.util.Map<Integer, ItemStack> kit, net.minecraft.item.Item item) {
        for (ItemStack stack : kit.values()) if (stack.isOf(item)) return true;
        return false;
    }

    private static ItemStack first(java.util.Map<Integer, ItemStack> kit, java.util.function.Predicate<ItemStack> want) {
        for (ItemStack stack : new java.util.TreeMap<>(kit).values()) if (want.test(stack)) return stack;
        return ItemStack.EMPTY;
    }

    static ItemStack weapon(java.util.Map<Integer, ItemStack> kit, boolean axeMode) {
        ItemStack out = first(kit, i -> i.isIn(axeMode ? ItemTags.AXES : ItemTags.SWORDS));
        if (out.isEmpty()) out = first(kit, i -> i.isIn(ItemTags.SWORDS) || i.isIn(ItemTags.AXES) || i.isOf(Items.MACE) || i.isOf(Items.TRIDENT));
        return out;
    }

    private static boolean splash(java.util.Map<Integer, ItemStack> kit, String effect) {
        for (ItemStack stack : kit.values()) {
            if (!stack.isOf(Items.SPLASH_POTION)) continue;
            var c = stack.get(net.minecraft.component.DataComponentTypes.POTION_CONTENTS);
            if (c != null && c.potion().isPresent() && c.potion().get().getIdAsString().contains(effect)) return true;
        }
        return false;
    }

    enum State { FIGHT, RETREAT, EAT, MEND }

    /** mace and elytra moves; harder bots know more of them */
    private enum Tech { NONE, SMASH, PEARL, LUNGE, FLY }

    private Tech tech = Tech.NONE;
    private int techTime, lookTime;
    private double peak;
    private boolean side, bounced;
    private Vec3d look, pearlTo;
    private net.minecraft.entity.projectile.thrown.EnderPearlEntity thrown;

    private static final Random RNG = new Random();

    State state = State.FIGHT;
    float hp = 20, absorb;
    int lastHit = -100;
    private int time, swing, shield, shieldCool, web, webCool, stuck, heals, waters, strafe = 1, thinkCool, cartCool, cartStep, stun;
    private int food, meals, regen, timer, blocks, pearls, pearlWait, lavas, lavaCool, lavaTime, pathAge;
    private float saturation, exhaustion;
    private boolean uhc, ready, snack, critPlan, jumpNext, buffed, noRegen, sprintReady, sTap, smashing;
    private int tapTicks, rangedCool, draw, boomCool, boomStep, doubleTap, maceCool, totems, lastBlast, strikes, digCool;
    private Vec3d stuckAt;
    private boolean potted;
    private ItemStack ranged = ItemStack.EMPTY;
    private BlockPos pillar;
    private int critCool, high, combo, comboAt, backOff;
    private BlockPos water, lava, rail, base, goal;
    private BlockPos selfWeb, mining;
    private int recobAt, turtleCool, jabCool, mendCool, styleCart;
    private boolean doubled, mending, totemUp;
    private final ItemStack[] stashed = new ItemStack[4];
    private static final EquipmentSlot[] ARMOUR = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
    private int lastBuilt = -100, counterWait, mineTime, defuseWait, throwCool;
    private boolean countered, wantCounter, anchor;
    private TntMinecartEntity spotted;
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
        blocks = 64;
        critCool = high = combo = backOff = 0;
        buffed = false;
        uhc = s.mode == Practice.Mode.UHC;
        var kit = s.kit;
        // it only gets what your kit has
        boolean sword = s.mode == Practice.Mode.SWORDPVP;
        potted = splash(kit, "healing");
        pearls = has(kit, Items.ENDER_PEARL) ? s.diff + 1 : 0;
        pearlWait = 0;
        lavas = has(kit, Items.LAVA_BUCKET) ? s.diff * 2 : 0;
        lavaCool = 60;
        lavaTime = 0;
        boolean apples = has(kit, Items.GOLDEN_APPLE) || has(kit, Items.ENCHANTED_GOLDEN_APPLE);
        heals = sword ? 0 : potted ? 6 + s.diff * 3 : apples ? 3 + s.diff * 2 : 0;
        boolean food_ = has(kit, Items.GOLDEN_CARROT) || has(kit, Items.COOKED_BEEF) || apples;
        meals = sword || !food_ ? 0 : 4 + s.diff * 4;
        noRegen = sword || uhc || !food_;
        waters = has(kit, Items.WATER_BUCKET) ? 2 + s.diff : 0;
        totems = has(kit, Items.TOTEM_OF_UNDYING) ? s.diff : 0;
        ranged = first(kit, i -> i.isOf(Items.BOW) || i.isOf(Items.CROSSBOW) || i.isOf(Items.TRIDENT));
        sprintReady = true;
        sTap = smashing = false;
        tapTicks = draw = boomStep = doubleTap = strikes = digCool = 0;
        rangedCool = 60;
        boomCool = 60;
        maceCool = 160;
        lastBlast = -100;
        stuckAt = null;
        water = null;
        lava = null;
        rail = null;
        base = null;
        cart = null;
        pillar = null;
        selfWeb = mining = null;
        counterWait = mineTime = defuseWait = 0;
        lastBuilt = -100;
        throwCool = 100;
        countered = wantCounter = anchor = false;
        spotted = null;
        recobAt = turtleCool = jabCool = mendCool = 0;
        doubled = mending = totemUp = false;
        java.util.Arrays.fill(stashed, ItemStack.EMPTY);
        // a kit with several ways to fight: it sticks with one and only sometimes uses the other
        styleCart = RNG.nextInt(3) == 0 ? 1 : 0;
        if (crystalFight(s)) totems = 99;
        tech = Tech.NONE;
        techTime = lookTime = 0;
        look = pearlTo = null;
        if (thrown != null) thrown.discard();
        thrown = null;
        critPlan = jumpNext = false;
        path = List.of();
        goal = null;
        seen.clear();
        if (s.bot != null) {
            s.bot.setPose(EntityPose.STANDING);
            s.bot.clearActiveItem();
            s.bot.extinguish();
            glide(s.bot, false);
            s.bot.clearStatusEffects();
        }
    }

    static boolean crystalFight(Practice.Session s) { return s.mode == Practice.Mode.CRYSTALPVP; }

    private static void glide(MannequinEntity bot, boolean on) {
        ((com.scriptedsmp.mixin.EntityFlagInvoker) bot).scriptedsmp$setFlag(7, on);
        bot.setPose(on ? EntityPose.GLIDING : EntityPose.STANDING);
    }

    private void hold(Practice.Session s, ServerWorld w, String item) {
        ItemStack mine = first(s.kit, i -> Practice.itemId(i).equals("minecraft:" + item));
        equip(s.bot, mine.isEmpty() ? Practice.gear(w, item, 1) : mine);
    }

    private void wield(Practice.Session s, ItemStack stack) {
        if (stack.isEmpty()) return;
        // a bare item means "whatever version of this is in the kit"
        if (stack.getEnchantments().isEmpty()) {
            var item = stack.getItem();
            ItemStack mine = first(s.kit, i -> i.isOf(item));
            if (!mine.isEmpty()) stack = mine;
        }
        equip(s.bot, stack);
    }

    private static void equip(MannequinEntity bot, ItemStack stack) {
        if (!ItemStack.areItemsAndComponentsEqual(bot.getMainHandStack(), stack)) bot.equipStack(EquipmentSlot.MAINHAND, stack.copy());
    }

    /** density from high up, breach from a short hop, whichever of the two the kit has */
    private static ItemStack mace(Practice.Session s, double height) {
        String want = height > 3 ? "density" : "breach";
        ItemStack best = first(s.kit, i -> i.isOf(Items.MACE) && i.getEnchantments().toString().contains(want));
        return best.isEmpty() ? first(s.kit, i -> i.isOf(Items.MACE)) : best;
    }

    private static ItemStack spear(Practice.Session s) {
        return first(s.kit, i -> Practice.itemId(i).endsWith("_spear"));
    }

    private static ItemStack food(Practice.Session s) {
        for (String id : new String[]{"golden_carrot", "cooked_beef", "bread", "golden_apple", "enchanted_golden_apple"}) {
            ItemStack stack = first(s.kit, i -> Practice.itemId(i).equals("minecraft:" + id));
            if (!stack.isEmpty()) return stack;
        }
        return ItemStack.EMPTY;
    }

    private static ItemStack blockItem(Practice.Session s) {
        return first(s.kit, i -> {
            String id = Practice.itemId(i);
            return i.getItem() instanceof net.minecraft.item.BlockItem
                && (id.endsWith("_planks") || id.endsWith("_log") || id.endsWith("cobblestone") || id.endsWith("stone")
                    || id.endsWith("obsidian") || id.endsWith("_wool"));
        });
    }

    private static ItemStack splashOf(Practice.Session s, String effect) {
        return first(s.kit, i -> i.isOf(Items.SPLASH_POTION)
            && String.valueOf(i.get(net.minecraft.component.DataComponentTypes.POTION_CONTENTS)).contains(effect));
    }

    /** a web needs a face to be clicked against, the same as yours does */
    private static boolean placeable(ServerWorld w, BlockPos spot) {
        if (!w.getBlockState(spot).isAir()) return false;
        for (var d : net.minecraft.util.math.Direction.values()) {
            if (w.getBlockState(spot.offset(d)).isSolidBlock(w, spot.offset(d))) return true;
        }
        return false;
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
        if (s.mode == Practice.Mode.SUMO) return true;
        if (s.mode == Practice.Mode.BOXING) {
            Practice.punch(p, w, s, true);
            return true;
        }
        Skill skill = skill(s);
        if (!s.npc()) jumpNext = RNG.nextDouble() < skill.jumpReset;
        combo = time - comboAt < 24 ? combo + 1 : 1;
        comboAt = time;
        if (combo >= (s.diff >= 2 ? 2 : 3) && s.diff > 0) { // getting comboed: reset it
            backOff = s.diff >= 2 ? 6 : 14;
            s.strafe = -s.strafe;
            combo = 0;
        }
        exhaustion += 0.4f;
        hurt(p, w, s, amount * armour(s)); // about what the armour would let through
        Practice.sparks(w, s, ParticleTypes.CRIT, 8);
        return true;
    }

    private static float armour(Practice.Session s) {
        return Practice.itemId(s.bot.getEquippedStack(EquipmentSlot.CHEST)).contains("netherite") ? 0.2f : 0.27f;
    }

    /** carts, crystals, creepers and TNT hurt it too */
    void blast(ServerPlayerEntity p, ServerWorld w, Practice.Session s, float amount) {
        if (s.resetIn > 0 || time - lastBlast < 8) return;
        lastBlast = lastHit = time;
        hurt(p, w, s, Math.min(14, amount * armour(s) * 1.4f));
    }

    private void hurt(ServerPlayerEntity p, ServerWorld w, Practice.Session s, float taken) {
        var res = s.bot.getStatusEffect(net.minecraft.entity.effect.StatusEffects.RESISTANCE);
        if (res != null) taken *= Math.max(0, 1 - 0.2f * (res.getAmplifier() + 1));
        for (EquipmentSlot slot : ARMOUR) {
            ItemStack piece = s.bot.getEquippedStack(slot);
            if (piece.isDamageable()) piece.setDamage(Math.min(piece.getMaxDamage() - 1, piece.getDamage() + (int) (taken * piece.getMaxDamage() / 90f)));
        }
        float soaked = Math.min(absorb, taken);
        absorb -= soaked;
        hp -= taken - soaked;
        if (hp > 0) {
            Practice.bar(p, "Bot " + (int) Math.ceil(hp + absorb) + " HP", Formatting.GOLD);
            return;
        }
        if (totems > 0) {
            totems--;
            hp = 20;
            absorb = 4;
            w.sendEntityStatus(s.bot, (byte) 35);
            Practice.bar(p, "Bot popped a totem!", Formatting.YELLOW);
            return;
        }
        s.wins++;
        s.streak++;
        Practice.record(p, s, s.streak);
        Practice.sound(p, SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0f);
        Practice.sparks(w, s, ParticleTypes.TOTEM_OF_UNDYING, 60);
        Practice.bar(p, "Round won!   You " + s.wins + " - " + s.losses + " Bot", Formatting.GREEN);
        s.resetIn = 40;
        if (Practice.setting(s.player, "free")) { // endless: it gets straight back up
            s.resetIn = 0;
            hp = 20;
            heals += 3;
            meals += 3;
            totems = has(s.kit, Items.TOTEM_OF_UNDYING) ? s.diff : 0;
        }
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

    private static void lookDown(MannequinEntity bot, Vec3d to) {
        double x = to.x - bot.getX(), z = to.z - bot.getZ(), y = to.y - bot.getEyeY(), flat = Math.sqrt(x * x + z * z);
        if (flat > 0.3) {
            float yaw = (float) Math.toDegrees(Math.atan2(z, x)) - 90;
            bot.setYaw(yaw);
            bot.setHeadYaw(yaw);
            bot.setBodyYaw(yaw);
        }
        bot.setPitch((float) -Math.toDegrees(Math.atan2(y, Math.max(0.05, flat))));
    }

    private void watch(MannequinEntity bot, Vec3d to, int ticks) {
        look = to;
        lookTime = ticks;
        lookDown(bot, to);
    }

    /** a real splash potion, thrown at its own feet */
    private void splashSelf(ServerWorld w, MannequinEntity bot, ItemStack potion) {
        bot.equipStack(EquipmentSlot.MAINHAND, potion.copyWithCount(1));
        watch(bot, new Vec3d(bot.getX(), bot.getY(), bot.getZ()), 7);
        var thrown = new net.minecraft.entity.projectile.thrown.SplashPotionEntity(w, bot.getX(), bot.getY() + 1.2, bot.getZ(), potion.copyWithCount(1));
        thrown.setVelocity(0, -0.6, 0);
        w.spawnEntity(thrown);
        bot.swingHand(Hand.MAIN_HAND, true);
        noise(w, bot, SoundEvents.ENTITY_SPLASH_POTION_THROW, 1);
    }

    private void place(ServerWorld w, Practice.Session s, BlockPos pos, net.minecraft.block.Block block, String held, SoundEvent sound) {
        hold(s, w, held);
        watch(s.bot, Vec3d.ofBottomCenter(pos).add(0, 0.1, 0), 8);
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
        if (s.mode == Practice.Mode.SUMO) {
            if (bot.getY() < Practice.FLOOR - 3 && s.resetIn == 0) { Practice.ringOut(p, w, s); return; }
        } else if (bot.getY() < Practice.FLOOR - 12 || Math.max(Math.abs(fx), Math.abs(fz)) > s.arena + 1) Practice.placeBot(s);
        if (s.npc() || s.layout > 0 || s.resetIn > 0) {
            return;
        }
        time++;
        Skill skill = skill(s);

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
        if (rangedCool > 0) rangedCool--;
        if (boomCool > 0) boomCool--;
        if (maceCool > 0) maceCool--;
        if (digCool > 0) digCool--;
        if (throwCool > 0) throwCool--;
        if (backOff > 0) backOff--;
        high = p.isOnGround() && p.getY() - bot.getY() >= 2.8 ? high + 1 : Math.max(0, high - 2);
        float aim = face(bot, at, skill.turn);
        if (lookTime > 0) { // eyes on the block or the potion it is using
            lookTime--;
            lookDown(bot, look);
        }
        // opens a fight by potting up, like you would
        if (!buffed && s.diff > 0 && bot.isOnGround() && (time == 6 || time == 14)) {
            String effect = time == 6 ? "strength" : "swiftness";
            ItemStack potion = first(s.kit, i -> i.isOf(Items.SPLASH_POTION) && String.valueOf(i.get(net.minecraft.component.DataComponentTypes.POTION_CONTENTS)).contains(effect));
            if (!potion.isEmpty()) splashSelf(w, bot, potion);
            if (time == 14) buffed = true;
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
        if (selfWeb == null && (inWeb || (burning && waters > 0)) && water == null) {
            if (state == State.EAT) stopEating(s);
            stuck++;
            if (waters > 0 && stuck > skill.react + 3 && !trapped(w, feet)) {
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
            boolean pot = potted && !snack;
            if (!ready) {
                ready = true;
                if (pot) {
                    timer = skill.react + 4;
                    bot.equipStack(EquipmentSlot.MAINHAND, PotionContentsComponent.createStack(Items.SPLASH_POTION, Potions.STRONG_HEALING));
                } else {
                    ItemStack meal = snack ? food(s) : first(s.kit, i -> Practice.itemId(i).endsWith("golden_apple"));
                    if (!meal.isEmpty()) equip(bot, meal);
                    bot.setCurrentHand(Hand.MAIN_HAND);
                }
            }
            if (pot) lookDown(bot, new Vec3d(bot.getX(), bot.getY(), bot.getZ()));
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
                        splashSelf(w, bot, PotionContentsComponent.createStack(Items.SPLASH_POTION, Potions.STRONG_HEALING));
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

        if (selfWeb != null) { // it webbed itself on purpose: stay put until it has healed
            if (state == State.FIGHT || !w.getBlockState(selfWeb).isOf(Blocks.COBWEB)) {
                if (w.getBlockState(selfWeb).isOf(Blocks.COBWEB)) Practice.set(w, selfWeb, Blocks.AIR.getDefaultState());
                selfWeb = null;
            }
        }
        if (state == State.RETREAT && selfWeb == null && s.diff >= 2 && hp <= skill.healAt && flat < 7 && bot.isOnGround()
            && has(s.kit, Items.COBWEB) && allowed(s, "botweb") && w.getBlockState(bot.getBlockPos()).isAir()) {
            selfWeb = bot.getBlockPos().toImmutable();
            place(w, s, selfWeb, Blocks.COBWEB, "cobweb", SoundEvents.BLOCK_COBWEB_PLACE);
            state = State.EAT;
            ready = false;
            timer = 32;
            return;
        }
        counter(w, s, p, skill, flat);
        if (extras(w, s, p, skill, at, flat, inWeb)) return;
        if (state == State.FIGHT && defuse(w, s, skill)) return;
        if (state == State.FIGHT && mine(w, s, p, skill, at, flat)) return;
        if (state == State.FIGHT && s.diff >= 2 && throwCool == 0 && flat < 4.5 && flat > 1.5) {
            ItemStack bad = first(s.kit, i -> i.isOf(Items.SPLASH_POTION) && java.util.List.of("harming", "slowness", "poison", "weakness")
                .stream().anyMatch(e -> String.valueOf(i.get(net.minecraft.component.DataComponentTypes.POTION_CONTENTS)).contains(e)));
            if (!bad.isEmpty() && canSee(w, bot, p.getEyePos())) {
                throwCool = 200 - s.diff * 30;
                bot.equipStack(EquipmentSlot.MAINHAND, bad.copyWithCount(1));
                var splash = new net.minecraft.entity.projectile.thrown.SplashPotionEntity(w, bot.getX(), bot.getEyeY(), bot.getZ(), bad.copyWithCount(1));
                splash.setVelocity(x, at.y - bot.getEyeY() + flat * 0.12, z, 0.75f, (float) (1 - skill.accuracy) * 8);
                w.spawnEntity(splash);
                bot.swingHand(Hand.MAIN_HAND, true);
                return;
            }
        }
        if (s.mode == Practice.Mode.CREEPER && state == State.FIGHT && boomCool == 0 && flat < 9 && creep(w, s, skill, at)) return;
        // cart duels: rail, cart, then light it - slow enough to walk out of
        if ((s.mode == Practice.Mode.CARTPVP || s.kit.values().stream().anyMatch(i -> i.isOf(Items.TNT_MINECART)) && s.diff > 1)
            && state == State.FIGHT && allowed(s, "botkit") && carts(w, s, skill, at, flat)) return;
        if (((has(s.kit, Items.END_CRYSTAL) && has(s.kit, Items.OBSIDIAN)) || has(s.kit, Items.RESPAWN_ANCHOR)) && s.diff > 0
            && state == State.FIGHT && allowed(s, "botkit") && crystals(w, s, skill, at, flat)) return;
        if (allowed(s, "botkit") && ranged(w, s, p, skill, at, flat)) return;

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

        if (state == State.FIGHT && allowed(s, "botkit") && maceTech(w, s, p, skill, at, x, z, flat)) return;

        boolean shieldKit = has(s.kit, Items.SHIELD);
        // shield: when you close in, crouched behind it
        if (shieldKit && state == State.FIGHT) {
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
        if (allowed(s, "botweb") && state == State.FIGHT && !s.shieldOn) {
            if (webCool == 0 && has(s.kit, Items.COBWEB) && p.isOnGround()) {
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
                lavaCool = 150 - s.diff * 30;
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

        boolean climbing = tech == Tech.NONE && build(w, s, p, at, flat);
        if (!climbing) move(w, s, skill, p, at, flat, inLava);
        watchdog(w, s, bot, at, flat);

        // a spear reaches further than a sword: poke while you're just out of range
        if (state == State.FIGHT && jabCool == 0 && s.diff > 0 && allowed(s, "botkit") && !spear(s).isEmpty()) {
            double d = distance(bot, p);
            if (d > skill.reach && d <= 4.4 && aim < 20 && canSee(w, bot, p.getEyePos())) {
                jabCool = 50 - s.diff * 8;
                wield(s, spear(s));
                attack(w, s, p, skill, false);
                return;
            }
        }
        // swing
        if (state == State.FIGHT && !climbing && pearlWait == 0) {
            boolean breaker = p.isBlocking() && s.diff > 0 && has(s.kit, Items.SHIELD);
            ItemStack blade = weapon(s.kit, s.mode == Practice.Mode.AXE);
            if (breaker) blade = first(s.kit, i -> i.isIn(ItemTags.AXES));
            if (swing < 5) wield(s, blade.isEmpty() ? weapon(s.kit, false) : blade);
            // jump first so that the hit lands on the way down
            if (swing == 6 && critCool == 0 && !sprintReady && allowed(s, "botcrit") && bot.isOnGround() && flat < skill.reach + 1
                && !s.shieldOn && RNG.nextDouble() < skill.crit) {
                critCool = s.diff >= 2 ? 24 : 50;
                critPlan = true;
                jump(bot, s);
            }
            if (swing == 0 && !s.shieldOn) {
                boolean falling = !bot.isOnGround() && bot.getVelocity().y < 0;
                if (critPlan && !falling && !bot.isOnGround()) return; // still going up
                // never wastes a hit while you can't be hurt yet
                if (aim < 20 && backOff == 0 && (s.diff < 2 || p.timeUntilRegen <= 10) && distance(bot, p) <= skill.reach
                    && canSee(w, bot, p.getEyePos())) attack(w, s, p, skill, falling);
            }
        }
    }

    private boolean maceTech(ServerWorld w, Practice.Session s, ServerPlayerEntity p, Skill skill, Vec3d at, double x, double z, double flat) {
        MannequinEntity bot = s.bot;
        boolean mace = has(s.kit, Items.MACE), spear = !spear(s).isEmpty();
        double dx = x / flat, dz = z / flat;
        if (tech == Tech.NONE) {
            if (s.diff == 0 || maceCool > 0 || !bot.isOnGround() || s.shieldOn || time - lastHit < 10 || !canSee(w, bot, p.getEyePos())) return false;
            boolean wind = has(s.kit, Items.WIND_CHARGE), pearl = has(s.kit, Items.ENDER_PEARL);
            java.util.List<Tech> options = new java.util.ArrayList<>();
            if (mace && wind && flat < 5.5) options.add(Tech.SMASH);
            if (s.diff >= 2 && mace && pearl && wind && flat > 4 && flat < 22) options.add(Tech.PEARL);
            if (s.diff >= 1 && spear && flat > 4.5 && flat < 12) options.add(Tech.LUNGE);
            if (s.diff >= 2 && mace && has(s.kit, Items.ELYTRA) && has(s.kit, Items.FIREWORK_ROCKET)) { // from any range: it flies out and comes back
                options.add(Tech.FLY); // an elytra kit should mostly fly
                options.add(Tech.FLY);
                options.add(Tech.FLY);
            }
            if (options.isEmpty()) return false;
            tech = options.get(RNG.nextInt(options.size()));
            techTime = 0;
            bounced = false;
            peak = bot.getY();
            side = s.diff >= 3 && RNG.nextBoolean();
            if (state == State.EAT) stopEating(s);
        }
        techTime++;
        peak = Math.max(peak, bot.getY());
        maceCool = (200 - s.diff * 55) * (styleCart == 1 && has(s.kit, Items.TNT_MINECART) ? 3 : 1); // counts from the end of the move
        Vec3d v = bot.getVelocity();
        if (techTime > 90) return finishTech(s, w);

        switch (tech) {
            case SMASH -> {
                if (techTime == 1) { // wind charge at its own feet
                    wield(s, new ItemStack(Items.WIND_CHARGE));
                    watch(bot, new Vec3d(bot.getX(), bot.getY(), bot.getZ()), 3);
                    bot.swingHand(Hand.MAIN_HAND, true);
                    noise(w, bot, SoundEvents.ENTITY_WIND_CHARGE_WIND_BURST.value(), 1);
                    w.spawnParticles(ParticleTypes.GUST, bot.getX(), bot.getY(), bot.getZ(), 1, 0, 0, 0, 0);
                    bot.setVelocity(dx * 0.22, 1.05, dz * 0.22);
                    return true;
                }
                return fall(w, s, p, skill, dx, dz, flat);
            }
            case PEARL -> {
                if (techTime == 1) { // throw the pearl, then the wind charge after it
                    wield(s, new ItemStack(Items.ENDER_PEARL));
                    bot.swingHand(Hand.MAIN_HAND, true);
                    noise(w, bot, SoundEvents.ENTITY_ENDER_PEARL_THROW, 1);
                    Vec3d flank = side ? new Vec3d(-dz * 3.5, 0, dx * 3.5) : new Vec3d(-dx * 1.5, 0, -dz * 1.5);
                    pearlTo = at.add(flank.x, 6 + s.diff, flank.z);
                    thrown = new net.minecraft.entity.projectile.thrown.EnderPearlEntity(EntityType.ENDER_PEARL, w);
                    thrown.setPosition(bot.getX(), bot.getEyeY(), bot.getZ());
                    thrown.setNoGravity(true);
                    Vec3d step = pearlTo.subtract(bot.getEyePos()).multiply(1.0 / 9);
                    thrown.setVelocity(step);
                    w.spawnEntity(thrown);
                    return true;
                }
                if (techTime == 4) {
                    wield(s, new ItemStack(Items.WIND_CHARGE));
                    bot.swingHand(Hand.MAIN_HAND, true);
                    noise(w, bot, SoundEvents.ENTITY_WIND_CHARGE_THROW, 1);
                }
                if (techTime < 9) return true;
                if (techTime == 9) { // the catch
                    if (thrown != null) thrown.discard();
                    thrown = null;
                    if (!w.getBlockState(BlockPos.ofFloored(pearlTo)).isAir()) return finishTech(s, w);
                    bot.refreshPositionAndAngles(pearlTo.x, pearlTo.y, pearlTo.z, bot.getYaw(), bot.getPitch());
                    bot.setVelocity(dx * 0.2, 0.35, dz * 0.2);
                    peak = pearlTo.y;
                    noise(w, bot, SoundEvents.ENTITY_PLAYER_TELEPORT, 1);
                    noise(w, bot, SoundEvents.ENTITY_WIND_CHARGE_WIND_BURST.value(), 1);
                    w.spawnParticles(ParticleTypes.GUST, pearlTo.x, pearlTo.y, pearlTo.z, 1, 0, 0, 0, 0);
                    return true;
                }
                return fall(w, s, p, skill, dx, dz, flat);
            }
            case LUNGE -> {
                if (techTime == 1) {
                    wield(s, spear(s));
                    bot.swingHand(Hand.MAIN_HAND, true);
                    noise(w, bot, SoundEvents.ITEM_TRIDENT_THROW.value(), 1.3f);
                    bot.setVelocity(dx * 0.95, 0.42, dz * 0.95);
                    return true;
                }
                if (!doubled && s.diff >= 2 && techTime == 8 && flat > 4) { // double lunge: swap back and go again
                    wield(s, spear(s));
                    bot.swingHand(Hand.MAIN_HAND, true);
                    noise(w, bot, SoundEvents.ITEM_TRIDENT_THROW.value(), 1.5f);
                    bot.setVelocity(dx * 0.9, 0.32, dz * 0.9);
                    doubled = true;
                    return true;
                }
                // lunge swap: the mace (or sword) comes out mid flight
                if (techTime > 3) wield(s, mace ? mace(s, 0) : weapon(s.kit, false));
                return fall(w, s, p, skill, dx, dz, flat);
            }
            case FLY -> {
                if (techTime == 1) {
                    bot.equipStack(EquipmentSlot.CHEST, first(s.kit, i -> i.isOf(Items.ELYTRA)).copy());
                    jump(bot, s);
                    noise(w, bot, SoundEvents.ITEM_ARMOR_EQUIP_ELYTRA.value(), 1);
                    return true;
                }
                if (techTime < 22) { // open the wings and rocket up
                    glide(bot, true);
                    wield(s, new ItemStack(Items.FIREWORK_ROCKET));
                    if (techTime == 3 || techTime == 12) {
                        bot.swingHand(Hand.MAIN_HAND, true);
                        noise(w, bot, SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, 1);
                    }
                    w.spawnParticles(ParticleTypes.FIREWORK, bot.getX(), bot.getY(), bot.getZ(), 3, 0.1, 0.1, 0.1, 0.02);
                    bot.setPitch(-60);
                    double away = flat < 7 && techTime < 14 ? -0.55 : 0.25; // make room first if you're close
                    bot.setVelocity(dx * away, 0.75, dz * away);
                    return true;
                }
                if (flat > 4 && bot.getY() > at.y + 4 && techTime < 60) { // dive at you, nose down
                    glide(bot, true);
                    bot.setPitch(35);
                    double fast = Math.min(1.1, flat / 6);
                    bot.setVelocity(dx * fast, -0.3, dz * fast);
                    return true;
                }
                // swap the chestplate back on and come down with the mace
                glide(bot, false);
                bot.equipStack(EquipmentSlot.CHEST, chestplate(s));
                return fall(w, s, p, skill, dx, dz, flat);
            }
            default -> { return finishTech(s, w); }
        }
    }

    /** coming down: steer onto you, stun slam a shield, smash, and at the top level bounce and go again */
    private boolean fall(ServerWorld w, Practice.Session s, ServerPlayerEntity p, Skill skill, double dx, double dz, double flat) {
        MannequinEntity bot = s.bot;
        Vec3d v = bot.getVelocity();
        if (bot.isOnGround() && v.y <= 0 && techTime > 4) return finishTech(s, w);
        double steer = Math.min(s.diff >= 2 ? 0.42 : 0.2, flat / 6);
        bot.setVelocity(dx * steer, v.y, dz * steer);
        ItemStack mace = mace(s, peak - bot.getY());
        if (v.y < -0.15) wield(s, mace.isEmpty() ? weapon(s.kit, false) : mace);
        if (v.y >= -0.15 || distance(bot, p) > skill.reach + 0.4 || !canSee(w, bot, p.getEyePos())) return true;
        if (RNG.nextDouble() > skill.accuracy) return finishTech(s, w);
        if (p.isBlocking() && s.diff >= 2 && has(s.kit, Items.SHIELD) | !first(s.kit, i -> i.isIn(ItemTags.AXES)).isEmpty()) { // stun slam
            p.getItemCooldownManager().set(p.getActiveItem(), 100);
            p.clearActiveItem();
            noise(w, bot, SoundEvents.ITEM_SHIELD_BREAK.value(), 1);
        }
        double height = Math.max(0, peak - bot.getY());
        bot.swingHand(Hand.MAIN_HAND, true);
        noise(w, bot, mace.isEmpty() ? SoundEvents.ENTITY_PLAYER_ATTACK_CRIT : height > 4 ? SoundEvents.ITEM_MACE_SMASH_GROUND_HEAVY : SoundEvents.ITEM_MACE_SMASH_GROUND, 1);
        w.spawnParticles(ParticleTypes.CRIT, p.getX(), p.getY() + 1, p.getZ(), 24, 0.4, 0.5, 0.4, 0.3);
        p.damage(w, source(w, new Vec3d(bot.getX(), bot.getY(), bot.getZ())), (float) (12 + Math.min(34, height * (mace.isEmpty() ? 0 : 4))));
        swing = skill.swing;
        if (s.diff >= 3 && !bounced && !mace.isEmpty()) { // wind burst: straight back up for a second one
            bounced = true;
            peak = bot.getY();
            techTime = 5;
            noise(w, bot, SoundEvents.ENTITY_WIND_CHARGE_WIND_BURST.value(), 1);
            bot.setVelocity(dx * 0.1, 1.15, dz * 0.1);
            return true;
        }
        return finishTech(s, w);
    }

    private static ItemStack chestplate(Practice.Session s) {
        ItemStack worn = s.kit.getOrDefault(38, ItemStack.EMPTY);
        if (!worn.isOf(Items.ELYTRA)) return worn.copy();
        ItemStack plate = first(s.kit, i -> Practice.itemId(i).endsWith("_chestplate"));
        return (plate.isEmpty() ? worn : plate).copy();
    }

    private boolean finishTech(Practice.Session s, ServerWorld w) {
        if (thrown != null) thrown.discard();
        thrown = null;
        tech = Tech.NONE;
        doubled = false;
        glide(s.bot, false);
        s.bot.equipStack(EquipmentSlot.CHEST, chestplate(s));
        return true;
    }

    /** you're dropping on it with a mace, or hanging above: wind charge you away, or get the shield up. Not every time. */
    private void counter(ServerWorld w, Practice.Session s, ServerPlayerEntity p, Skill skill, double flat) {
        MannequinEntity bot = s.bot;
        double up = p.getY() - bot.getY();
        boolean diving = !p.isOnGround() && up > 2 && up < 16 && flat < 7;
        if (!diving) {
            if (p.isOnGround()) countered = false;
            counterWait = 0;
            return;
        }
        boolean wind = has(s.kit, Items.WIND_CHARGE), shield = has(s.kit, Items.SHIELD);
        if (!countered) { // one decision per dive
            countered = true;
            double[] chance = {0.05, 0.35, 0.6, 0.8};
            wantCounter = s.diff >= 0 && (wind || shield) && RNG.nextDouble() < chance[Math.max(0, Math.min(3, s.diff))];
            counterWait = 1 + skill.react / 2 + RNG.nextInt(8 - Math.min(3, s.diff) * 2); // sometimes it is slow
        }
        if (!wantCounter || counterWait == 0 || --counterWait > 0 || state != State.FIGHT || !canSee(w, bot, p.getEyePos())) return;
        wantCounter = false;
        boolean mace = p.getMainHandStack().isOf(Items.MACE);
        if (wind && mace && p.fallDistance > 0.5 && (!shield || RNG.nextBoolean())) {
            Vec3d eye = bot.getEyePos(), to = new Vec3d(p.getX(), p.getY() + 0.5, p.getZ()).subtract(eye).normalize();
            var charge = new net.minecraft.entity.projectile.WindChargeEntity(w, eye.x + to.x, eye.y + to.y, eye.z + to.z, to.multiply(1.3));
            w.spawnEntity(charge);
            wield(s, new ItemStack(Items.WIND_CHARGE));
            watch(bot, new Vec3d(p.getX(), p.getY(), p.getZ()), 5);
            bot.swingHand(Hand.MAIN_HAND, true);
            noise(w, bot, SoundEvents.ENTITY_WIND_CHARGE_THROW, 1);
            swing = Math.max(swing, 6);
        } else if (shield && !s.shieldOn) {
            this.shield = 30;
            shieldCool = 40;
            Practice.raiseShield(s, true);
            noise(w, bot, SoundEvents.ITEM_ARMOR_EQUIP_IRON.value(), 0.8f);
        }
    }

    /** takes your TNT cart off the rail before you light it */
    private boolean defuse(ServerWorld w, Practice.Session s, Skill skill) {
        MannequinEntity bot = s.bot;
        if (s.diff == 0 || time % 2 != 0) return false;
        var near = w.getEntitiesByClass(TntMinecartEntity.class, bot.getBoundingBox().expand(3.2), c -> c != cart && c.isAlive());
        if (near.isEmpty()) { spotted = null; return false; }
        if (spotted != near.get(0)) {
            spotted = near.get(0);
            double[] chance = {0, 0.35, 0.65, 0.95};
            defuseWait = RNG.nextDouble() < chance[Math.min(3, s.diff)] ? skill.react / 2 + 2 : -1;
        }
        if (defuseWait < 0) return false;
        watch(bot, new Vec3d(spotted.getX(), spotted.getY() + 0.3, spotted.getZ()), 3);
        defuseWait -= 2;
        if (defuseWait > 0) return false;
        wield(s, weapon(s.kit, false));
        bot.swingHand(Hand.MAIN_HAND, true);
        noise(w, bot, SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 1);
        if (RNG.nextBoolean()) { // knocks it off and leaves it lying; otherwise it takes it
            var drop = new net.minecraft.entity.ItemEntity(w, spotted.getX(), spotted.getY() + 0.3, spotted.getZ(), new ItemStack(Items.TNT_MINECART));
            w.spawnEntity(drop);
        } else noise(w, bot, SoundEvents.ENTITY_ITEM_PICKUP, 1);
        spotted.discard();
        spotted = null;
        return true;
    }

    /** something you built is between you: break through it, or dig down to you */
    private boolean mine(ServerWorld w, Practice.Session s, ServerPlayerEntity p, Skill skill, Vec3d at, double flat) {
        MannequinEntity bot = s.bot;
        boolean field = Arenas.field(s.map) != null, cave = s.map.equals("molefield");
        if (mining == null) {
            if (!cave && (s.diff == 0 || flat > 4.5) || time % (cave ? 2 : 5) != 0) return false;
            BlockPos next = null;
            if (field && at.y < bot.getY() - 1.5 && flat < 3) next = bot.getBlockPos().down();
            else if (cave && !canSee(w, bot, p.getEyePos())) { // tunnels towards you, two high
                double tx = at.x - bot.getX(), tz = at.z - bot.getZ();
                BlockPos ahead = Math.abs(tx) > Math.abs(tz) ? bot.getBlockPos().add(tx > 0 ? 1 : -1, 0, 0) : bot.getBlockPos().add(0, 0, tz > 0 ? 1 : -1);
                if (at.y > bot.getY() + 1.5) next = w.getBlockState(bot.getBlockPos().up(2)).isAir() ? ahead.up(2) : bot.getBlockPos().up(2);
                if (next == null || w.getBlockState(next).isAir()) next = w.getBlockState(ahead.up()).isAir() ? ahead : ahead.up();
                if (w.getBlockState(next).isAir()) next = null;
            }
            else if (!canSee(w, bot, p.getEyePos())) {
                var hit = w.raycast(new RaycastContext(bot.getEyePos(), p.getEyePos(), RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE, bot));
                if (hit.getType() == HitResult.Type.BLOCK) next = hit.getBlockPos();
            }
            if (next == null || w.getBlockState(next).isAir() || bot.getEyePos().distanceTo(Vec3d.ofCenter(next)) > 4.5) return false;
            float hardness = w.getBlockState(next).getHardness(w, next);
            if (hardness < 0 || hardness > 5 || (!field && s.built.containsKey(next))) return false; // never the map itself
            mining = next.toImmutable();
            mineTime = (int) (6 + hardness * 4) + skill.react;
        }
        if (w.getBlockState(mining).isAir()) { mining = null; return false; }
        watch(bot, Vec3d.ofCenter(mining), 3);
        ItemStack tool = first(s.kit, i -> i.isIn(ItemTags.PICKAXES) || i.isIn(ItemTags.SHOVELS) || i.isIn(ItemTags.AXES));
        wield(s, tool);
        if (mineTime % 4 == 0) bot.swingHand(Hand.MAIN_HAND, true);
        if (--mineTime <= 0) {
            w.breakBlock(mining, false);
            mining = null;
        }
        return true;
    }

    /** standing around doing nothing: hop, find another way, and if all else fails step closer */
    private void watchdog(ServerWorld w, Practice.Session s, MannequinEntity bot, Vec3d at, double flat) {
        if (time % 30 != 0 || state != State.FIGHT) return;
        Vec3d here = new Vec3d(bot.getX(), bot.getY(), bot.getZ());
        if (stuckAt != null && flat > 3.5 && stuckAt.squaredDistanceTo(here) < 0.6) {
            strikes++;
            path = List.of();
            goal = null;
            s.strafe = -s.strafe;
            if (bot.isOnGround()) jump(bot, s);
            if (strikes >= 3) {
                Vec3d to = at.add((here.x - at.x) / flat * 3, 0, (here.z - at.z) / flat * 3);
                if (Paths.standable(w, BlockPos.ofFloored(to.x, to.y + 0.1, to.z)) && Paths.straight(w, at, to) && canSee(w, bot, at.add(0, 1, 0))) {
                    bot.refreshPositionAndAngles(to.x, to.y, to.z, bot.getYaw(), bot.getPitch());
                }
                strikes = 0;
            }
        } else strikes = 0;
        stuckAt = here;
    }

    private boolean ranged(ServerWorld w, Practice.Session s, ServerPlayerEntity p, Skill skill, Vec3d at, double flat) {
        MannequinEntity bot = s.bot;
        if (tech != Tech.NONE || ranged.isEmpty() || s.diff == 0 || state != State.FIGHT) return false;
        if (draw == 0) {
            if (rangedCool > 0 || flat < 7 || !canSee(w, bot, p.getEyePos())) return false;
            draw = 24 - s.diff * 5;
            wield(s, ranged);
            bot.setCurrentHand(Hand.MAIN_HAND);
            return true;
        }
        if (--draw > 0) return true;
        bot.clearActiveItem();
        rangedCool = 110 - s.diff * 25;
        if (!canSee(w, bot, p.getEyePos())) return true; // you ducked behind something: it holds the shot
        Vec3d eye = bot.getEyePos();
        Vec3d look = bot.getRotationVector();
        double speed = 3.0, ticks = flat / speed;
        // leads the shot with where you are heading
        Vec3d was = seen.peekFirst() == null ? at : seen.peekFirst();
        Vec3d lead = s.diff >= 2 ? at.subtract(was).multiply((ticks + skill.react) / Math.max(1, skill.react)) : Vec3d.ZERO;
        Vec3d to = at.add(lead.x, 1.0 + 0.025 * ticks * ticks, lead.z).subtract(eye);
        Vec3d from = eye.add(0, -0.1, 0); // from its own eye, so it can never start on the far side of a wall
        net.minecraft.entity.projectile.PersistentProjectileEntity shot = ranged.isOf(Items.TRIDENT)
            ? new net.minecraft.entity.projectile.TridentEntity(w, from.x, from.y, from.z, ranged.copy())
            : new net.minecraft.entity.projectile.ArrowEntity(w, from.x, from.y, from.z, new ItemStack(Items.ARROW), ranged.copy());
        shot.setOwner(bot);
        shot.pickupType = net.minecraft.entity.projectile.PersistentProjectileEntity.PickupPermission.DISALLOWED;
        shot.setVelocity(to.x, to.y, to.z, (float) speed, (float) ((1 - skill.accuracy) * 9));
        w.spawnEntity(shot);
        bot.swingHand(Hand.MAIN_HAND, true);
        noise(w, bot, ranged.isOf(Items.CROSSBOW) ? SoundEvents.ITEM_CROSSBOW_SHOOT : SoundEvents.ENTITY_ARROW_SHOOT, 1);
        return true;
    }

    private boolean creep(ServerWorld w, Practice.Session s, Skill skill, Vec3d at) {
        BlockPos spot = target(w, s.bot, at, (1 - skill.accuracy) * 4);
        if (spot == null) return false;
        if (has(s.kit, Items.TNT) && RNG.nextInt(4) == 0) { // lights some TNT instead
            var tnt = new net.minecraft.entity.TntEntity(EntityType.TNT, w);
            tnt.setPosition(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
            tnt.setFuse(30);
            w.spawnEntity(tnt);
            wield(s, new ItemStack(Items.TNT));
            watch(s.bot, Vec3d.ofBottomCenter(spot), 6);
            s.bot.swingHand(Hand.MAIN_HAND, true);
            noise(w, s.bot, SoundEvents.ENTITY_TNT_PRIMED, 1);
            boomCool = 140 - s.diff * 28;
            return true;
        }
        var creeper = EntityType.CREEPER.create(w, net.minecraft.entity.SpawnReason.SPAWN_ITEM_USE);
        if (creeper == null) return false;
        boomCool = 120 - s.diff * 28;
        creeper.refreshPositionAndAngles(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 0, 0);
        w.spawnEntity(creeper); // the normal 1.5s fuse from the moment it is lit
        wield(s, new ItemStack(Items.CREEPER_SPAWN_EGG));
        s.bot.swingHand(Hand.MAIN_HAND, true);
        swing = 8;
        return true;
    }

    private net.minecraft.entity.decoration.EndCrystalEntity crystal;

    private boolean crystals(ServerWorld w, Practice.Session s, Skill skill, Vec3d at, double flat) {
        MannequinEntity bot = s.bot;
        if (boomStep == 0) {
            if (boomCool > 0 || flat > 5 || flat < 2) return false;
            BlockPos spot = target(w, bot, at, (1 - skill.accuracy) * 2);
            if (spot == null) return false;
            rail = spot;
            anchor = has(s.kit, Items.RESPAWN_ANCHOR) && (!has(s.kit, Items.END_CRYSTAL) || RNG.nextInt(3) == 0);
            if (anchor) {
                place(w, s, rail, Blocks.RESPAWN_ANCHOR, "respawn_anchor", SoundEvents.BLOCK_STONE_PLACE);
                boomStep = skill.react + 6;
                return true;
            }
            place(w, s, rail, Blocks.OBSIDIAN, "obsidian", SoundEvents.BLOCK_STONE_PLACE);
            boomStep = skill.react + 5;
            doubleTap = s.diff >= 2 ? 1 : 0;
            return true;
        }
        boomStep--;
        if (anchor) {
            if (boomStep == 3) { // charge it
                hold(s, w, "glowstone");
                watch(bot, Vec3d.ofCenter(rail), 6);
                bot.swingHand(Hand.MAIN_HAND, true);
                noise(w, bot, SoundEvents.BLOCK_RESPAWN_ANCHOR_CHARGE, 1);
            }
            if (boomStep <= 0) {
                Vec3d boom = Vec3d.ofCenter(rail);
                Practice.set(w, rail, Blocks.AIR.getDefaultState());
                bot.swingHand(Hand.MAIN_HAND, true);
                w.createExplosion(null, boom.x, boom.y, boom.z, 3.0f + s.diff * 0.5f, false, World.ExplosionSourceType.TNT);
                anchor = false;
                boomCool = 140 - s.diff * 25;
            }
            return true;
        }
        if (crystal == null) {
            if (boomStep <= skill.react + 1) {
                crystal = new net.minecraft.entity.decoration.EndCrystalEntity(w, rail.getX() + 0.5, rail.getY() + 1, rail.getZ() + 0.5);
                crystal.setShowBottom(false);
                w.spawnEntity(crystal);
                hold(s, w, "end_crystal");
                bot.swingHand(Hand.MAIN_HAND, true);
                boomStep = skill.react + 3;
            }
            return true;
        }
        if (boomStep == 0) {
            Vec3d boom = new Vec3d(crystal.getX(), crystal.getY(), crystal.getZ());
            crystal.discard();
            crystal = null;
            bot.swingHand(Hand.MAIN_HAND, true);
            w.createExplosion(null, boom.x, boom.y, boom.z, 3.5f + s.diff * 0.5f, false, World.ExplosionSourceType.TNT);
            if (doubleTap-- > 0) boomStep = 4; // d-tap: a second crystal on the same block
            else boomCool = 100 - s.diff * 25;
        }
        return true;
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
        if (noRegen) return; // UHC, sword, or a kit with no food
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
        if (smashing) return false;
        MannequinEntity bot = s.bot;
        double up = at.y - bot.getY();
        ItemStack planks = blockItem(s);
        if (planks.isEmpty()) return false;
        var material = ((net.minecraft.item.BlockItem) planks.getItem()).getBlock();
        if (base == null) {
            // only after you have clearly been up there for a while
            int[] patience = {80, 36, 14, 5};
            boolean tower = time - lastBuilt < 30; // already going up: finish the job
            if (state != State.FIGHT || blocks == 0 || !allowed(s, "botbuild") || !bot.isOnGround()
                || !tower && high < patience[Math.max(0, Math.min(3, s.diff))] || up < (tower ? 1.2 : 2.8) || flat > 6 || time - lastHit < 8) return false;
            base = bot.getBlockPos();
            jump(bot, s);
        }
        Vec3d v = bot.getVelocity();
        // hold still over the middle of the block
        bot.setVelocity((base.getX() + 0.5 - bot.getX()) * 0.3, v.y, (base.getZ() + 0.5 - bot.getZ()) * 0.3);
        equip(bot, planks);
        if (bot.getY() >= base.getY() + 1.02 && w.getBlockState(base).isAir()) {
            blocks--;
            place(w, s, base, material, Practice.itemId(planks).substring(10), SoundEvents.BLOCK_WOOD_PLACE);
            base = null;
            lastBuilt = time;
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
        if (time - lastHit <= skill.recover) return;
        if (bot.isTouchingWater()) bot.setVelocity(bot.getVelocity().add(0, 0.05, 0));
        if (inLava) {
            double cx = s.center.getX() + 0.5 - bot.getX(), cz = s.center.getZ() + 0.5 - bot.getZ(), d = Math.max(1, Math.hypot(cx, cz));
            bot.setVelocity(cx / d * 0.15, 0.25, cz / d * 0.15);
            return;
        }
        if (!bot.isOnGround()) {
            // a little air control, like a player holding W
            Vec3d v = bot.getVelocity();
            double ax = v.x + (at.x - bot.getX()) / flat * 0.02, az = v.z + (at.z - bot.getZ()) / flat * 0.02, now = Math.hypot(ax, az);
            double keep = time - lastHit > 10 && now > skill.speed * 1.2 ? skill.speed * 1.2 / now : 1;
            bot.setVelocity(ax * keep, v.y, az * keep);
            return;
        }

        boolean fleeing = state == State.RETREAT || state == State.MEND;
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
        if (buffed && (splash(s.kit, "swiftness"))) speed *= 1.12;
        if (bot.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.SLOWNESS)) speed *= 0.6;
        double forward = 1, side = 0;
        if (state == State.EAT) speed *= 0.35;
        else if (!fleeing) {
            if (s.shieldOn) speed *= 0.35;
            forward = backOff > 0 ? -0.8 : flat > skill.reach - 0.3 ? 1 : flat < 1.8 ? -0.6 : 0.1;
            // w-tap stops, s-tap steps back; either way the next hit is a sprint hit again
            if (tapTicks > 0) {
                forward = sTap ? -1 : 0;
                if (--tapTicks == 0) sprintReady = true;
            }
            if (flat > 4.5) sprintReady = true;
            side = flat < 5.5 && s.diff > 0 ? s.strafe * (s.diff >= 2 ? 0.8 : 0.5) : 0;
        }
        if (RNG.nextInt(s.diff >= 2 ? 14 : 30) == 0) s.strafe = -s.strafe;
        double length = Math.max(1, Math.hypot(forward, side)); // diagonals are not faster
        double vx = (dx * forward - dz * side) * speed / length, vz = (dz * forward + dx * side) * speed / length;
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
            swing = 10;
            noise(w, bot, SoundEvents.ENTITY_PLAYER_ATTACK_NODAMAGE, 1);
            return;
        }
        float damage = 9 + Math.min(2, s.diff) * 1.5f;
        if (s.mode == Practice.Mode.SUMO || s.mode == Practice.Mode.BOXING) damage = 0.01f;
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
        if (s.mode == Practice.Mode.BOXING) Practice.punch(p, w, s, false);
        if (crit) {
            noise(w, bot, SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 1);
            w.spawnParticles(ParticleTypes.CRIT, p.getX(), p.getY() + 1.2, p.getZ(), 16, 0.3, 0.4, 0.3, 0.2);
        } else if (sprintReady && s.diff > 0) { // sprint hit: extra knockback
            sprintReady = false;
            noise(w, bot, SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, 1);
            p.takeKnockback(0.5, bot.getX() - p.getX(), bot.getZ() - p.getZ());
            p.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(p));
        } else noise(w, bot, SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 1);
        if (!sprintReady && RNG.nextDouble() < skill.tap) { // reset the sprint
            sTap = s.diff >= 2 && RNG.nextInt(3) == 0;
            tapTicks = s.diff >= 2 ? 3 : 5;
        } else if (!sprintReady) {
            tapTicks = 14; // a slower player takes a while to sprint again
            sTap = false;
        }
        if (s.diff >= 2 && RNG.nextDouble() < 0.4) s.strafe = -s.strafe; // a-d tapping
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
            watch(bot, new Vec3d(cart.getX(), cart.getY() + 0.3, cart.getZ()), skill.react + 2);
            wield(s, has(s.kit, Items.CROSSBOW) ? first(s.kit, i -> i.isOf(Items.CROSSBOW)) : new ItemStack(Items.BOW));
            noise(w, bot, SoundEvents.ENTITY_ARROW_SHOOT, 1);
        }
        if (cart != null && cartStep == 0) {
            Vec3d boom = new Vec3d(cart.getX(), cart.getY(), cart.getZ());
            cart.discard();
            cart = null;
            var type = Arenas.field(s.map) != null ? World.ExplosionSourceType.TNT : World.ExplosionSourceType.NONE;
            Practice.set(w, rail, Blocks.AIR.getDefaultState());
            // no block damage
            w.createExplosion(null, boom.x, boom.y + 0.3, boom.z, 3.0f + s.diff * 0.5f, type);
            cartCool = (160 - s.diff * 30) * (styleCart == 0 && has(s.kit, Items.MACE) ? 3 : 1);
        }
        return true;
    }

    /** a pressure plate or TNT next to its web: water won't save it from that */
    private static boolean trapped(ServerWorld w, BlockPos feet) {
        for (BlockPos pos : BlockPos.iterate(feet.add(-1, -1, -1), feet.add(1, 1, 1))) {
            var state = w.getBlockState(pos);
            if (state.isIn(net.minecraft.registry.tag.BlockTags.PRESSURE_PLATES) || state.isOf(Blocks.TNT)) return true;
        }
        return false;
    }

    /** turtle master, web tricks, mending, totem swapping, water saves and pearl escapes */
    private boolean extras(ServerWorld w, Practice.Session s, ServerPlayerEntity p, Skill skill, Vec3d at, double flat, boolean inWeb) {
        MannequinEntity bot = s.bot;
        if (!allowed(s, "botkit")) return false;
        if (turtleCool > 0) turtleCool--;
        if (jabCool > 0) jabCool--;
        if (mendCool > 0) mendCool--;
        boolean low = hp <= skill.healAt;

        // the totem comes out when it is in danger, the shield goes back when it isn't
        ItemStack totem = first(s.kit, i -> i.isOf(Items.TOTEM_OF_UNDYING));
        if (s.diff > 0 && !totem.isEmpty() && !crystalFight(s)) {
            boolean want = hp <= 9 && totems > 0;
            if (want != totemUp) {
                totemUp = want;
                Practice.raiseShield(s, false);
                bot.equipStack(EquipmentSlot.OFFHAND, want ? totem.copy() : has(s.kit, Items.SHIELD) ? Practice.redShield() : ItemStack.EMPTY);
            }
        }

        // turtle master when it is low or caught in a trap, then an apple under it
        BlockPos feet = bot.getBlockPos();
        boolean caught = inWeb && trapped(w, feet);
        ItemStack turtle = splashOf(s, "turtle");
        if (s.diff >= 2 && turtleCool == 0 && !turtle.isEmpty() && (caught || low && state != State.FIGHT)) {
            turtleCool = 500;
            splashSelf(w, bot, turtle);
            if (heals > 0) {
                state = State.EAT;
                snack = ready = false;
                timer = 36;
            }
            return true;
        }

        // broke its web? it waits a moment (your chance) and webs itself again
        if (selfWeb != null && !w.getBlockState(selfWeb).isOf(Blocks.COBWEB) && state != State.FIGHT) {
            selfWeb = null;
            recobAt = time + 14 + skill.react * 2;
        }
        if (recobAt != 0 && time >= recobAt) {
            recobAt = 0;
            if (low && has(s.kit, Items.COBWEB) && allowed(s, "botweb") && placeable(w, feet)) {
                selfWeb = feet.toImmutable();
                place(w, s, selfWeb, Blocks.COBWEB, "cobweb", SoundEvents.BLOCK_COBWEB_PLACE);
                return true;
            }
        }

        // you're in the air right by it: it looks up and webs you down
        if (s.diff >= 1 && webCool == 0 && state == State.FIGHT && !p.isOnGround() && p.getY() > bot.getY() + 1
            && allowed(s, "botweb") && has(s.kit, Items.COBWEB) && distance(bot, p) <= 4.5 && canSee(w, bot, p.getEyePos())) {
            webCool = 90 - s.diff * 15;
            BlockPos spot = BlockPos.ofFloored(p.getX(), p.getY(), p.getZ());
            for (int down = 0; down < 3 && !placeable(w, spot); down++) spot = spot.down();
            if (RNG.nextDouble() < skill.web && placeable(w, spot) && bot.getEyePos().distanceTo(Vec3d.ofCenter(spot)) <= 4.5) {
                place(w, s, spot.toImmutable(), Blocks.COBWEB, "cobweb", SoundEvents.BLOCK_COBWEB_PLACE);
                return true;
            }
        }

        // falling hard: water under its own feet
        if (s.diff >= 1 && tech == Tech.NONE && waters > 0 && water == null && bot.getVelocity().y < -0.8
            && !w.getBlockState(feet.down(2)).isAir() && w.getBlockState(feet.down()).isAir()) {
            water = feet.down().toImmutable();
            timer = 16;
            place(w, s, water, Blocks.WATER, "water_bucket", SoundEvents.ITEM_BUCKET_EMPTY);
            bot.setVelocity(bot.getVelocity().x, -0.1, bot.getVelocity().z);
            return true;
        }

        // pearl out when it is low and you're on top of it
        if (s.diff >= 2 && pearls > 0 && low && state == State.RETREAT && flat < 4 && RNG.nextInt(20) == 0) {
            Vec3d here = new Vec3d(bot.getX(), bot.getY(), bot.getZ());
            Vec3d out = escape(w, s, escape(w, s, here, at), at);
            if (out.squaredDistanceTo(here) > 16) {
                pearls--;
                wield(s, new ItemStack(Items.ENDER_PEARL));
                noise(w, bot, SoundEvents.ENTITY_ENDER_PEARL_THROW, 1);
                bot.refreshPositionAndAngles(out.x, out.y, out.z, bot.getYaw(), bot.getPitch());
                noise(w, bot, SoundEvents.ENTITY_PLAYER_TELEPORT, 1);
                return true;
            }
        }
        return mend(w, s, skill, flat);
    }

    private static float left(ItemStack piece) {
        return piece.isDamageable() ? 1 - piece.getDamage() / (float) piece.getMaxDamage() : 1;
    }

    /** XP bottles: the weakest piece first, the healthy ones are left alone (and taken off by good players) */
    private boolean mend(ServerWorld w, Practice.Session s, Skill skill, double flat) {
        MannequinEntity bot = s.bot;
        ItemStack bottles = first(s.kit, i -> i.isOf(Items.EXPERIENCE_BOTTLE));
        if (bottles.isEmpty() || tech != Tech.NONE) return false;
        float worst = 1;
        for (EquipmentSlot slot : ARMOUR) {
            ItemStack piece = bot.getEquippedStack(slot);
            if (piece.isDamageable()) worst = Math.min(worst, left(piece));
        }
        if (!mending) {
            if (worst > 0.35f || mendCool > 0 || state != State.FIGHT) return false;
            mending = true;
            state = State.MEND;
            timer = 60; // longest it runs before just doing it
            if (s.shieldOn) Practice.raiseShield(s, false);
        }
        // get some room first: run, or web itself in
        if (state == State.MEND && timer > 0 && flat < 6) {
            timer--;
            if (s.diff >= 2 && flat < 4 && selfWeb == null && has(s.kit, Items.COBWEB) && allowed(s, "botweb") && placeable(w, bot.getBlockPos())) {
                selfWeb = bot.getBlockPos().toImmutable();
                place(w, s, selfWeb, Blocks.COBWEB, "cobweb", SoundEvents.BLOCK_COBWEB_PLACE);
                timer = 0;
            }
            if (s.diff >= 1) return false; // keep running
        }
        if (s.diff >= 2) { // take the good pieces off so no XP is wasted on them
            for (int i = 0; i < 4; i++) {
                ItemStack piece = bot.getEquippedStack(ARMOUR[i]);
                if (piece.isDamageable() && left(piece) > 0.75f && stashed[i].isEmpty()) {
                    stashed[i] = piece.copy();
                    bot.equipStack(ARMOUR[i], ItemStack.EMPTY);
                }
            }
        }
        equip(bot, bottles);
        watch(bot, new Vec3d(bot.getX(), bot.getY(), bot.getZ()), 6);
        if (time % (6 - Math.min(3, s.diff)) == 0) {
            bot.swingHand(Hand.MAIN_HAND, true);
            noise(w, bot, SoundEvents.ENTITY_EXPERIENCE_BOTTLE_THROW, 0.6f);
            w.syncWorldEvent(2002, bot.getBlockPos(), 0x385dc6);
            ItemStack lowest = ItemStack.EMPTY;
            for (EquipmentSlot slot : ARMOUR) {
                ItemStack piece = bot.getEquippedStack(slot);
                if (piece.isDamageable() && left(piece) < 0.8f && (lowest.isEmpty() || left(piece) < left(lowest))) lowest = piece;
            }
            if (!lowest.isEmpty()) lowest.setDamage(Math.max(0, lowest.getDamage() - lowest.getMaxDamage() / 9));
            else {
                for (int i = 0; i < 4; i++) {
                    if (!stashed[i].isEmpty()) bot.equipStack(ARMOUR[i], stashed[i]);
                    stashed[i] = ItemStack.EMPTY;
                }
                mending = false;
                mendCool = 200;
                state = State.FIGHT;
            }
        }
        return true;
    }
}
