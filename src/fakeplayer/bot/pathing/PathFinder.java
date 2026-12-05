package vexbot.fakeplayer.bot.pathing;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import net.minecraft.class_1294;
import net.minecraft.class_1657;
import net.minecraft.class_1934;
import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.class_5134;

public class PathFinder {
   private static final int NO_FALL = 256;
   private static final Moves[] ALL_MOVES = Moves.values();

   private static int getMaxFallDistance(class_1657 player) {
      return player instanceof class_3222 sp && sp.field_13974.method_14257() == class_1934.field_9220 ? 256 : (int)player.method_45325(class_5134.field_49079);
   }

   private static int getMaxJumpHeight(class_1657 player) {
      int level = 0;
      if (player.method_6059(class_1294.field_5913)) {
         level = Objects.requireNonNull(player.method_6112(class_1294.field_5913)).method_5578() + 1;
      }

      double velocity = 0.42 + level * 0.1;
      return (int)(velocity * velocity / 0.16);
   }

   public static List<class_2338> findPath(class_1937 world, class_2338 start, class_243 target, PathSettings settings, class_1657 player) {
      return findPath(world, start, target, settings, player, 50000);
   }

   public static List<class_2338> findPath(class_1937 world, class_2338 start, class_243 target, PathSettings settings, class_1657 player, int maxIterations) {
      int maxJump = getMaxJumpHeight(player);
      int maxFall = getMaxFallDistance(player);
      double waterEfficiency = player.method_45325(class_5134.field_51578);
      boolean dolphinsGrace = player.method_6059(class_1294.field_5900);
      settings.calculateSwimCost(waterEfficiency, dolphinsGrace);
      PathFinder.Search search = PathFinder.Search.acquire();

      List var13;
      try (BlockProbe probe = BlockProbe.open(world, settings)) {
         var13 = search.run(probe, start, target, maxJump, maxFall, maxIterations);
      } finally {
         search.release();
      }

      return var13;
   }

   private static boolean isWithinGoal(int x, int y, int z, class_243 target, PathSettings settings) {
      double hDist = closestHDistToBlock(x, z, target);
      double vDist = Math.abs(y - target.field_1351);
      return settings.isWithinTarget(hDist, vDist);
   }

   private static double heuristic(int x, int y, int z, class_243 target) {
      double dx = x + 0.5 - target.field_1352;
      double dy = y - target.field_1351;
      double dz = z + 0.5 - target.field_1350;
      return Math.sqrt(dx * dx + dy * dy + dz * dz);
   }

   private static double closestHDistToBlock(int x, int z, class_243 target) {
      double closestX = Math.clamp(target.field_1352, (double)x, x + 1.0);
      double closestZ = Math.clamp(target.field_1350, (double)z, z + 1.0);
      double dx = closestX - target.field_1352;
      double dz = closestZ - target.field_1350;
      return Math.sqrt(dx * dx + dz * dz);
   }

   public static double closestHDistToBlock(class_2338 pos, class_243 target) {
      double closestX = Math.clamp(target.field_1352, (double)pos.method_10263(), pos.method_10263() + 1.0);
      double closestZ = Math.clamp(target.field_1350, (double)pos.method_10260(), pos.method_10260() + 1.0);
      double dx = closestX - target.field_1352;
      double dz = closestZ - target.field_1350;
      return Math.sqrt(dx * dx + dz * dz);
   }

   private static List<class_2338> smoothPath(List<class_2338> path, BlockProbe probe) {
      if (path.size() <= 2) {
         return path;
      } else {
         List<class_2338> smoothed = new ArrayList<>();
         smoothed.add(path.getFirst());
         int current = 0;

         label54:
         while (current < path.size() - 1) {
            if (!isParkourSegment(path, current, probe)) {
               int farthest = current + 1;
               int i = path.size() - 1;

               while (i > current + 1) {
                  label47: {
                     if (!containsParkourSegment(path, current + 1, i, probe)) {
                        boolean bothWater = probe.isWater(path.get(current).method_10263(), path.get(current).method_10264(), path.get(current).method_10260())
                           && probe.isWater(path.get(i).method_10263(), path.get(i).method_10264(), path.get(i).method_10260());
                        if (bothWater) {
                           if (hasWaterLineOfSight(probe, path.get(current), path.get(i))) {
                              farthest = i;
                              break label47;
                           }
                        } else if (path.get(i).method_10264() == path.get(current).method_10264() && hasLineOfSight(probe, path.get(current), path.get(i))) {
                           farthest = i;
                           break label47;
                        }
                     }

                     i--;
                     continue;
                  }

                  smoothed.add(path.get(farthest));
                  current = farthest;
                  continue label54;
               }
            }

            smoothed.add(path.get(current + 1));
            current++;
         }

         return smoothed;
      }
   }

   private static boolean isParkourSegment(List<class_2338> path, int index, BlockProbe probe) {
      if (index + 1 >= path.size()) {
         return false;
      } else {
         class_2338 from = path.get(index);
         class_2338 to = path.get(index + 1);
         int dx = Math.abs(to.method_10263() - from.method_10263());
         int dz = Math.abs(to.method_10260() - from.method_10260());
         int dist = dx + dz;
         if (dist < 2 || dist > 4) {
            return false;
         } else if (dx != 0 && dz != 0) {
            return false;
         } else {
            int stepX = Integer.compare(to.method_10263() - from.method_10263(), 0);
            int stepZ = Integer.compare(to.method_10260() - from.method_10260(), 0);
            return !probe.canWalkOn(from.method_10263() + stepX, from.method_10264() - 1, from.method_10260() + stepZ);
         }
      }
   }

   private static boolean containsParkourSegment(List<class_2338> path, int startIdx, int endIdx, BlockProbe probe) {
      for (int i = startIdx; i < endIdx; i++) {
         if (isParkourSegment(path, i, probe)) {
            return true;
         }
      }

      return false;
   }

   private static boolean hasLineOfSight(BlockProbe probe, class_2338 from, class_2338 to) {
      int y = from.method_10264();
      int dx = to.method_10263() - from.method_10263();
      int dz = to.method_10260() - from.method_10260();
      int sx = Integer.compare(dx, 0);
      int sz = Integer.compare(dz, 0);
      int adx = Math.abs(dx);
      int adz = Math.abs(dz);
      int x = from.method_10263();
      int z = from.method_10260();
      int error = adx - adz;

      while (x != to.method_10263() || z != to.method_10260()) {
         int e2 = error * 2;
         if (e2 > -adz) {
            error -= adz;
            x += sx;
         }

         if (e2 < adx) {
            error += adx;
            z += sz;
         }

         if (!probe.isWalkable(x, y, z)) {
            return false;
         }
      }

      return true;
   }

   private static boolean hasWaterLineOfSight(BlockProbe probe, class_2338 from, class_2338 to) {
      int dx = to.method_10263() - from.method_10263();
      int dy = to.method_10264() - from.method_10264();
      int dz = to.method_10260() - from.method_10260();
      int steps = Math.max(Math.max(Math.abs(dx), Math.abs(dy)), Math.abs(dz));
      if (steps == 0) {
         return true;
      } else {
         for (int step = 1; step <= steps; step++) {
            int x = from.method_10263() + dx * step / steps;
            int y = from.method_10264() + dy * step / steps;
            int z = from.method_10260() + dz * step / steps;
            if (!probe.canSwimThrough(x, y, z)) {
               return false;
            }
         }

         return true;
      }
   }

   private static final class Search {
      private static final int NODES = 4096;
      private static final int KEEP_NODES = 16384;
      private static final int CELL_BITS = 13;
      private static final int KEEP_BITS = 15;
      private static PathFinder.Search.Owned shared;
      private final MoveResult result = new MoveResult();
      private boolean busy;
      private int[] nx;
      private int[] ny;
      private int[] nz;
      private int[] parent;
      private double[] ng;
      private boolean[] stale;
      private int nodes;
      private int[] heap;
      private double[] heapF;
      private int size;
      private int cellBits;
      private long[] cellKeys;
      private int[] cellNodes;
      private int[] cellStamps;
      private int cellCount;
      private int cellStamp;

      private Search() {
         this.allocNodes(4096);
         this.allocCells(13);
      }

      static PathFinder.Search acquire() {
         Thread thread = Thread.currentThread();
         PathFinder.Search.Owned owned = shared;
         PathFinder.Search search;
         if (owned != null && owned.owner() == thread && !owned.search().busy) {
            search = owned.search();
         } else {
            search = new PathFinder.Search();
            if (owned == null || owned.owner() != thread) {
               shared = new PathFinder.Search.Owned(thread, search);
            }
         }

         search.busy = true;
         return search;
      }

      void release() {
         this.busy = false;
         if (this.nx.length > 16384) {
            this.allocNodes(4096);
         }

         if (this.cellBits > 15) {
            this.allocCells(13);
         }
      }

      List<class_2338> run(BlockProbe probe, class_2338 start, class_243 target, int maxJump, int maxFall, int maxIterations) {
         PathSettings settings = probe.settings();
         this.nodes = 0;
         this.size = 0;
         this.cellCount = 0;
         if (++this.cellStamp == 0) {
            Arrays.fill(this.cellStamps, 0);
            this.cellStamp = 1;
         }

         int root = this.addNode(start.method_10263(), start.method_10264(), start.method_10260(), 0.0, -1);
         this.push(root, PathFinder.heuristic(start.method_10263(), start.method_10264(), start.method_10260(), target));
         this.putCell(this.cellSlot(start.method_10063()), start.method_10063(), root);

         while (this.size > 0 && maxIterations-- > 0) {
            int current = this.poll();
            int cx = this.nx[current];
            int cy = this.ny[current];
            int cz = this.nz[current];
            if (PathFinder.isWithinGoal(cx, cy, cz, target, settings)) {
               return PathFinder.smoothPath(this.reconstructPath(current, start), probe);
            }

            if (!this.stale[current]) {
               double gCost = this.ng[current];

               for (Moves move : PathFinder.ALL_MOVES) {
                  this.result.reset();
                  move.apply(probe, cx, cy, cz, maxJump, maxFall, this.result);
                  if (!(this.result.cost >= Double.POSITIVE_INFINITY)) {
                     double tentativeG = gCost + this.result.cost;
                     long key = class_2338.method_10064(this.result.x, this.result.y, this.result.z);
                     int slot = this.cellSlot(key);
                     int prev = slot >= 0 ? this.cellNodes[slot] : -1;
                     if (tentativeG < (prev >= 0 ? this.ng[prev] : Double.MAX_VALUE)) {
                        int node = this.addNode(this.result.x, this.result.y, this.result.z, tentativeG, current);
                        if (prev >= 0) {
                           this.stale[prev] = true;
                        }

                        this.putCell(slot, key, node);
                        this.push(node, tentativeG + PathFinder.heuristic(this.result.x, this.result.y, this.result.z, target));
                     }
                  }
               }
            }
         }

         return null;
      }

      private List<class_2338> reconstructPath(int node, class_2338 start) {
         List<class_2338> path = new ArrayList<>();

         while (node >= 0) {
            path.add(node == 0 ? start : new class_2338(this.nx[node], this.ny[node], this.nz[node]));
            node = this.parent[node];
         }

         Collections.reverse(path);
         return path;
      }

      private int addNode(int x, int y, int z, double g, int from) {
         int i = this.nodes;
         if (i == this.nx.length) {
            this.growNodes();
         }

         this.nx[i] = x;
         this.ny[i] = y;
         this.nz[i] = z;
         this.ng[i] = g;
         this.parent[i] = from;
         this.stale[i] = false;
         this.nodes = i + 1;
         return i;
      }

      private void allocNodes(int n) {
         this.nx = new int[n];
         this.ny = new int[n];
         this.nz = new int[n];
         this.parent = new int[n];
         this.ng = new double[n];
         this.stale = new boolean[n];
         this.heap = new int[n];
         this.heapF = new double[n];
      }

      private void growNodes() {
         int n = this.nx.length * 2;
         this.nx = Arrays.copyOf(this.nx, n);
         this.ny = Arrays.copyOf(this.ny, n);
         this.nz = Arrays.copyOf(this.nz, n);
         this.parent = Arrays.copyOf(this.parent, n);
         this.ng = Arrays.copyOf(this.ng, n);
         this.stale = Arrays.copyOf(this.stale, n);
         this.heap = Arrays.copyOf(this.heap, n);
         this.heapF = Arrays.copyOf(this.heapF, n);
      }

      private void push(int node, double f) {
         int k = this.size;

         while (k > 0) {
            int up = k - 1 >>> 1;
            if (Double.compare(f, this.heapF[up]) >= 0) {
               break;
            }

            this.heap[k] = this.heap[up];
            this.heapF[k] = this.heapF[up];
            k = up;
         }

         this.heap[k] = node;
         this.heapF[k] = f;
         this.size++;
      }

      private int poll() {
         int top = this.heap[0];
         int n = --this.size;
         if (n > 0) {
            int x = this.heap[n];
            double xf = this.heapF[n];
            int k = 0;
            int half = n >>> 1;

            while (k < half) {
               int child = (k << 1) + 1;
               int right = child + 1;
               if (right < n && Double.compare(this.heapF[child], this.heapF[right]) > 0) {
                  child = right;
               }

               if (Double.compare(xf, this.heapF[child]) <= 0) {
                  break;
               }

               this.heap[k] = this.heap[child];
               this.heapF[k] = this.heapF[child];
               k = child;
            }

            this.heap[k] = x;
            this.heapF[k] = xf;
         }

         return top;
      }

      private void allocCells(int bits) {
         this.cellBits = bits;
         this.cellKeys = new long[1 << bits];
         this.cellNodes = new int[1 << bits];
         this.cellStamps = new int[1 << bits];
         this.cellCount = 0;
         this.cellStamp = 1;
      }

      private int cellSlot(long key) {
         int mask = (1 << this.cellBits) - 1;

         int i;
         for (i = (int)(key * -7046029254386353131L >>> 64 - this.cellBits); this.cellStamps[i] == this.cellStamp; i = i + 1 & mask) {
            if (this.cellKeys[i] == key) {
               return i;
            }
         }

         return ~i;
      }

      private void putCell(int slot, long key, int node) {
         if (slot >= 0) {
            this.cellNodes[slot] = node;
         } else {
            int i = ~slot;
            this.cellKeys[i] = key;
            this.cellNodes[i] = node;
            this.cellStamps[i] = this.cellStamp;
            if (++this.cellCount > 1 << this.cellBits >>> 1) {
               this.growCells();
            }
         }
      }

      private void growCells() {
         long[] keys = this.cellKeys;
         int[] vals = this.cellNodes;
         int[] stamps = this.cellStamps;
         int live = this.cellStamp;
         this.allocCells(this.cellBits + 1);

         for (int i = 0; i < keys.length; i++) {
            if (stamps[i] == live) {
               int slot = ~this.cellSlot(keys[i]);
               this.cellKeys[slot] = keys[i];
               this.cellNodes[slot] = vals[i];
               this.cellStamps[slot] = this.cellStamp;
               this.cellCount++;
            }
         }
      }

      private record Owned(Thread owner, PathFinder.Search search) {
      }
   }
}
