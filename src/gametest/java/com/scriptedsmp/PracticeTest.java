package com.scriptedsmp;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.MannequinEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.Box;
import net.minecraft.entity.projectile.ArrowEntity;

import java.util.Set;
import java.util.function.BiConsumer;

public class PracticeTest implements FabricClientGameTest {
    ClientGameTestContext c;
    TestSingleplayerContext sp;
    static final int TOP = Practice.FLOOR + 1;

    static ServerPlayerEntity player(MinecraftServer s) { return s.getPlayerManager().getPlayerList().get(0); }
    static Practice.Session session(MinecraftServer s) { return Practice.SESSIONS.get(player(s).getUuid()); }
    static void out(String s) { System.out.println("PTEST " + s); }

    void on(BiConsumer<MinecraftServer, ServerPlayerEntity> f) { sp.getServer().runOnServer(s -> f.accept(s, player(s))); }

    static MannequinEntity bot(MinecraftClient mc) {
        for (Entity e : mc.world.getEntities()) if (e instanceof MannequinEntity m) return m;
        return null;
    }
    static void look(MinecraftClient mc, double x, double y, double z) {
        Vec3d eye = mc.player.getEyePos();
        double dx = x - eye.x, dy = y - eye.y, dz = z - eye.z;
        mc.player.setYaw((float) Math.toDegrees(Math.atan2(dz, dx)) - 90);
        mc.player.setPitch((float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
    }
    void aimBot(double h) { c.runOnClient(mc -> { var b = bot(mc); if (b != null) look(mc, b.getX(), b.getY() + h, b.getZ()); }); }
    /** aim at a point relative to the middle of the arena: x from block centre, y from floor top, z from block edge */
    void aim(double x, double y, double z) {
        final double[] o = new double[2];
        on((s, p) -> { o[0] = session(s).center.getX() + 0.5; o[1] = session(s).center.getZ(); });
        c.runOnClient(mc -> look(mc, o[0] + x, TOP + y, o[1] + z));
    }
    double reach() {
        return c.computeOnClient(mc -> { var b = bot(mc); return b == null ? 99d : Math.sqrt(b.getBoundingBox().squaredMagnitude(mc.player.getEyePos())); });
    }
    double cy() { return c.computeOnClient(mc -> mc.player.getY()); }
    boolean falling() { return c.computeOnClient(mc -> !mc.player.isOnGround() && mc.player.getVelocity().y < 0); }
    boolean grounded() { return c.computeOnClient(mc -> mc.player.isOnGround()); }

    void queue(java.util.function.Function<net.minecraft.client.option.GameOptions, net.minecraft.client.option.KeyBinding> k) { c.getInput().holdKey(k); c.getInput().releaseKey(k); }
    void slot(int n) { queue(o -> o.hotbarKeys[n]); c.waitTick(); }
    void hit(int n) { queue(o -> o.hotbarKeys[n]); queue(o -> o.attackKey); c.waitTick(); }
    void use(int n) { queue(o -> o.hotbarKeys[n]); queue(o -> o.useKey); c.waitTicks(3); }
    void useNow(int n) { queue(o -> o.hotbarKeys[n]); queue(o -> o.useKey); c.waitTick(); }
    void draw(int n, int ticks) { slot(n); c.getInput().holdKey(o -> o.useKey); c.waitTicks(ticks); c.getInput().releaseKey(o -> o.useKey); c.waitTick(); }
    /** would a click right now land on the bot? (same ray the game uses) */
    boolean canHit() {
        return c.computeOnClient(mc -> {
            var b = bot(mc);
            if (b == null) return false;
            Vec3d eye = mc.player.getEyePos();
            return b.getBoundingBox().raycast(eye, eye.add(mc.player.getRotationVec(1.0f).multiply(2.98))).isPresent();
        });
    }
    double cx() { return c.computeOnClient(mc -> mc.player.getX()); }
    double cz() { return c.computeOnClient(mc -> mc.player.getZ()); }

    void log(String label) {
        on((s, p) -> {
            Practice.Session x = session(s);
            String t = label + " | pos=" + String.format("%.1f,%.1f,%.1f", p.getX(), p.getY(), p.getZ()) + " held=" + p.getMainHandStack().getItem()
                + " glide=" + p.isGliding() + " ground=" + p.isOnGround();
            if (x != null) t += " | hits=" + x.hits + " tries=" + x.tries + " streak=" + x.streak + " shield=" + x.shieldOn + " down=" + x.shieldDownFor
                + " running=" + x.running + " resetIn=" + x.resetIn + " layout=" + x.layout + " startTick=" + x.startTick
                + " bot=" + String.format("%.1f,%.1f,%.1f", x.bot.getX() - x.center.getX(), x.bot.getY() - Practice.FLOOR, x.bot.getZ() - x.center.getZ());
            else t += " | nosession items=" + count(p) + " slot0=" + p.getInventory().getStack(0) + " mode=" + p.interactionManager.getGameMode();
            out(t);
        });
    }
    static int count(ServerPlayerEntity p) {
        int n = 0;
        for (int i = 0; i < p.getInventory().size(); i++) if (!p.getInventory().getStack(i).isEmpty()) n++;
        return n;
    }

    void command(String cmd) { sp.getServer().runCommand("execute as @a at @s run " + cmd); c.waitTicks(5); }
    void shot(String name) { c.takeScreenshot(name); }

    /** starts a mode and skips the layout timer the way a player does, by sneaking */
    void start(String args, int after) {
        command("smp practice " + args);
        c.waitTicks(25);
        c.getInput().holdKey(o -> o.sneakKey);
        c.waitTicks(3);
        c.getInput().releaseKey(o -> o.sneakKey);
        c.waitTicks(after);
        log("start " + args);
    }

    /** puts the player dist blocks in front of the bot */
    void near(double dist) {
        on((s, p) -> {
            var b = session(s).bot;
            p.setVelocity(Vec3d.ZERO);
            p.teleport(s.getOverworld(), b.getX(), TOP, b.getZ() - dist, Set.of(), 0, 10, true);
        });
        c.waitTicks(6);
    }

    void run(String name, Runnable r) {
        try { out("==== " + name); r.run(); }
        catch (Throwable t) { out("FAILED " + name + " " + t); t.printStackTrace(); }
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        c = context;
        context.runOnClient(mc -> mc.options.getViewDistance().setValue(8));
        Identifier early = Identifier.of("ptest", "early");
        ServerLivingEntityEvents.ALLOW_DAMAGE.addPhaseOrdering(early, Event.DEFAULT_PHASE);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(early, (entity, source, amount) -> {
            if (false && entity instanceof ServerPlayerEntity q) out("  player dmg " + source.getName() + " " + amount + " y=" + q.getY() + " feet=" + q.getBlockStateAtPos().getBlock()
                    + " under=" + q.getEntityWorld().getBlockState(q.getBlockPos().down()).getBlock() + " fall=" + q.fallDistance);
            if (false && entity instanceof MannequinEntity) {
                String t = "  dmg on bot type=" + source.getName() + " amt=" + amount;
                if (source.getAttacker() instanceof ServerPlayerEntity p) t += " fall=" + String.format("%.1f", p.fallDistance)
                    + " glide=" + p.isGliding() + " ground=" + p.isOnGround() + " item=" + p.getMainHandStack().getItem();
                out(t);
            }
            return true;
        });
        net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave save;
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            save = world.getWorldSave();
            sp = world;
            context.waitTicks(60);
            sp.getServer().runCommand("time set noon");
            sp.getServer().runCommand("weather clear 1000000");
            context.waitTicks(10);
            on((s, p) -> {
                p.getInventory().clear();
                p.getInventory().setStack(0, new ItemStack(Items.DIAMOND, 7));
                p.getInventory().setStack(20, new ItemStack(Items.EMERALD, 3));
            });
            log("before");

            run("kits", () -> {
                sp.getServer().runOnServer(s -> s.getPlayerManager().setCheatsAllowed(true));
                c.waitTicks(10);
                String[][] all = {{"swordpvp",""},{"smp","netherite"},{"smp","diamond"},{"smp","money"},{"axe",""},{"nethpot",""},{"potpvp",""},
                    {"spearpvp",""},{"uhc",""},{"cartpvp",""},{"stunweb",""},{"stunslam","wind"},{"lungemace",""},{"lungerace","uturn"},
                    {"mlg","random"},{"totem",""},{"pearl",""},{"rush",""},{"sword","netherite"}};
                for (String[] m : all) {
                    for (Practice.Mode mode : Practice.Mode.values()) if (mode.id.equals(m[0])) go(mode, 1, m[1]);
                    c.waitTicks(mIsDuel(m[0]) ? 60 : 10);
                    on((s, p) -> {
                        var x = session(s);
                        if (x == null) { out("FAILED to start " + m[0]); return; }
                        out(m[0] + " " + m[1] + " map=" + x.map + " items=" + count(p) + " off=" + p.getOffHandStack().getItem()
                            + " hp=" + p.getHealth() + (x.bot == null ? " nobot" : " bot=" + String.format("%.1f,%.1f", x.bot.getX() - x.center.getX(), x.bot.getZ() - x.center.getZ())));
                    });
                    if (m[0].equals("smp") && m[1].equals("netherite") || m[0].equals("lungemace")) shot(m[0]);
                }
                go(Practice.Mode.SMP, 2, "netherite");
                c.waitTicks(100);
                shot("arena_fight");
            });
            command("smp practice stop");
            c.waitTicks(20);
            run("stepblock", () -> {
                command("smp stepblock add @a");
                command("smp stepblock start letter 6");
                c.waitTicks(100);
                final int[] under = new int[1];
                final BlockPos[] at = new BlockPos[1];
                on((s, p) -> { at[0] = p.getBlockPos().add(3, 0, 3); under[0] = solid(s, at[0]); out("column before=" + under[0] + " y=" + p.getY()); });
                c.waitTicks(100 - 0);
                shot("rolling");
                for (int i = 0; i < 40; i++) {
                    c.waitTicks(10);
                    final int step = i;
                    on((s, p) -> { if (step % 2 == 0) out("t" + step + " column=" + solid(s, at[0]) + " y=" + String.format("%.0f", p.getY()) + " gm=" + p.interactionManager.getGameMode()); });
                    if (i % 4 == 0) shot("step" + i);
                }
            });
            command("smp practice stop");
            c.waitTicks(40);
            command("smp practice sword");
        }
        out("world closed cleanly");
        try (TestSingleplayerContext again = save.open()) {
            sp = again;
            context.waitTicks(60);
            log("after rejoin (expect own stuff back)");
        }
    }

    static boolean mIsDuel(String id) { for (Practice.Mode m : Practice.Mode.values()) if (m.id.equals(id)) return m.duel(); return false; }
    static int solid(MinecraftServer s, BlockPos at) {
        int n = 0;
        for (int y = s.getOverworld().getBottomY(); y < 200; y++) if (!s.getOverworld().getBlockState(new BlockPos(at.getX(), y, at.getZ())).isAir()) n++;
        return n;
    }

    void go(Practice.Mode m, int diff, String variant) {
        c.runOnClient(mc -> mc.setScreen(null));
        sp.getServer().runOnServer(s -> {
            Practice.set(player(s).getUuid(), "layout", false);
            Practice.start(player(s), m, diff, variant);
        });
        c.waitTicks(30);
    }

    void clickCanvas(int cx, int cy) {
        c.runOnClient(mc -> {
            var screen = mc.currentScreen;
            if (screen == null) return;
            float scale = Math.min(1f, Math.min((screen.width - 8f) / 420, (screen.height - 8f) / 260));
            double x = (screen.width - 420 * scale) / 2 + cx * scale;
            double y = (screen.height - 260 * scale) / 2 + cy * scale;
            screen.mouseClicked(new net.minecraft.client.gui.Click(x, y, new net.minecraft.client.input.MouseInput(0, 0)), false);
        });
    }

    void art(String name, Practice.Mode m, String variant, int time, double dx, double dy, double dz, float yaw, float pitch) {
        sp.getServer().runCommand("time set " + time);
        go(m, 0, variant);
        on((s, p) -> {
            var x = session(s);
            p.changeGameMode(GameMode.SPECTATOR);
            p.teleport(s.getOverworld(), x.center.getX() + 0.5 + dx, TOP + dy, x.center.getZ() + 0.5 + dz, Set.of(), yaw, pitch, true);
        });
        c.waitTicks(70);
        shot("art_" + name);
        on((s, p) -> p.changeGameMode(GameMode.SURVIVAL));
    }

    void clickScreen(double across) {
        c.runOnClient(mc -> mc.currentScreen.mouseClicked(new net.minecraft.client.gui.Click(mc.currentScreen.width * across, mc.currentScreen.height / 2.0,
            new net.minecraft.client.input.MouseInput(0, 0)), false));
    }

    /** clicks a card on the mode page: column/row of the 5 wide grid */
    void clickAt(int ignored, int ignored2, int col, int row) {
        c.runOnClient(mc -> {
            var screen = mc.currentScreen;
            if (screen == null) return;
            float scale = Math.min(1f, Math.min((screen.width - 8f) / 420, (screen.height - 8f) / 260));
            double x = (screen.width - 420 * scale) / 2 + (12 + col * 80 + 38) * scale;
            double y = (screen.height - 260 * scale) / 2 + (38 + row * 68 + 31) * scale;
            screen.mouseClicked(new net.minecraft.client.gui.Click(x, y, new net.minecraft.client.input.MouseInput(0, 0)), false);
        });
    }
}
