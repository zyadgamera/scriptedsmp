package com.scriptedsmp;

import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/** A small A* for the bot: walk, jump up one block, drop up to three, stay out of lava. */
final class Paths {
    private record Node(BlockPos pos, double cost, double score) {}

    static boolean open(ServerWorld w, BlockPos pos) {
        return w.getBlockState(pos).getCollisionShape(w, pos).isEmpty() && !w.getFluidState(pos).isIn(FluidTags.LAVA);
    }

    static boolean standable(ServerWorld w, BlockPos pos) {
        return open(w, pos) && open(w, pos.up()) && !w.getBlockState(pos.down()).getCollisionShape(w, pos.down()).isEmpty();
    }

    /** can it just run straight there? */
    static boolean straight(ServerWorld w, Vec3d from, Vec3d to) {
        double dx = to.x - from.x, dz = to.z - from.z;
        int steps = (int) Math.ceil(Math.sqrt(dx * dx + dz * dz) * 2);
        for (int i = 1; i <= steps; i++) {
            BlockPos pos = BlockPos.ofFloored(from.x + dx * i / steps, from.y + 0.1, from.z + dz * i / steps);
            if (!standable(w, pos) || w.getBlockState(pos).isOf(Blocks.COBWEB) || w.getBlockState(pos).isOf(Blocks.FIRE)) return false;
        }
        return true;
    }

    /** The way to the goal, or to the closest place it could get to. */
    static List<BlockPos> find(ServerWorld w, BlockPos start, BlockPos goal) {
        PriorityQueue<Node> todo = new PriorityQueue<>((a, b) -> Double.compare(a.score, b.score));
        Map<BlockPos, BlockPos> from = new HashMap<>();
        Map<BlockPos, Double> best = new HashMap<>();
        todo.add(new Node(start, 0, 0));
        best.put(start, 0.0);
        BlockPos closest = start;
        double closestD = Double.MAX_VALUE;
        for (int expanded = 0; expanded < 900 && !todo.isEmpty(); expanded++) {
            Node node = todo.poll();
            double d = node.pos.getSquaredDistance(goal);
            if (d < closestD) { closestD = d; closest = node.pos; }
            if (d <= 2) break;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    BlockPos flat = node.pos.add(dx, 0, dz);
                    if (dx != 0 && dz != 0 && (!open(w, node.pos.add(dx, 0, 0)) || !open(w, node.pos.add(0, 0, dz)))) continue;
                    BlockPos next = null;
                    if (standable(w, flat)) next = flat;
                    else if (standable(w, flat.up()) && open(w, node.pos.up(2))) next = flat.up();
                    else if (open(w, flat) && open(w, flat.up())) {
                        for (int drop = 1; drop <= 3; drop++) {
                            if (standable(w, flat.down(drop))) { next = flat.down(drop); break; }
                            if (!open(w, flat.down(drop))) break;
                        }
                    }
                    if (next == null) continue;
                    double step = (dx != 0 && dz != 0 ? 1.41 : 1) + (next.getY() != node.pos.getY() ? 0.6 : 0)
                        + (w.getBlockState(next).isOf(Blocks.COBWEB) ? 12 : 0) + (w.getBlockState(next).isOf(Blocks.FIRE) ? 8 : 0);
                    double cost = node.cost + step;
                    if (cost >= best.getOrDefault(next, Double.MAX_VALUE)) continue;
                    best.put(next, cost);
                    from.put(next, node.pos);
                    todo.add(new Node(next, cost, cost + Math.sqrt(next.getSquaredDistance(goal))));
                }
            }
        }
        List<BlockPos> path = new ArrayList<>();
        for (BlockPos at = closest; at != null && !at.equals(start); at = from.get(at)) path.add(at);
        Collections.reverse(path);
        return path;
    }
}
