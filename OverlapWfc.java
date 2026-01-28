import java.util.*;
/**
 * WFC implmementation 
 * 
 * @author Denny Ung
 * @version Version 1.0.1 (November 7th)
 */
public final class OverlapWfc {

    public static boolean[][] generateFromSample(boolean[][] sampleArray,
                                                 int outW,
                                                 int outH,
                                                 int patternSize,
                                                 long seed) {
        if (patternSize <= 0 || patternSize * patternSize > 64) {
            throw new IllegalArgumentException("patternSize must be 1..8");
        }
        
        
        int srcH = sampleArray.length;
        int srcW = sampleArray[0].length;
        if (srcW < patternSize || srcH < patternSize) {
            throw new IllegalArgumentException("sample too small for patternSize");
        }
        
        
        
        int cellsW = outW - patternSize + 1;
        int cellsH = outH - patternSize + 1;
        if (cellsW <= 0 || cellsH <= 0) {
            throw new IllegalArgumentException("output smaller than patternSize");
        }

        Patterns P = extractPatterns(sampleArray, patternSize);
        Compat C = buildCompat(P.masks, patternSize);

        int[][] solved = solve(P, C, cellsW, cellsH, seed, 80);
        if (solved == null) {
            throw new RuntimeException("WFC failed");
        }

        return stitch(P.masks, solved, patternSize, outW, outH);
    }

    private static final class Patterns {
        final ArrayList<Long> masks;
        final double[] weights;
        Patterns(ArrayList<Long> masks, double[] weights) {
            this.masks = masks; 
            this.weights = weights;
        }
    }

    private static Patterns extractPatterns(boolean[][] src, int N) {
        int srcH = src.length;
        int srcW = src[0].length;
        
        HashMap<Long, Integer> index = new HashMap<>();
        ArrayList<Long> masks = new ArrayList<>();
        ArrayList<Integer> counts = new ArrayList<>();

        for (int y = 0; y <= srcH - N; y++) {
            for (int x = 0; x <= srcW - N; x++) {
                long m = encode(src, x, y, N);
                Integer idx = index.get(m);
                if (idx == null) {
                    index.put(m, masks.size());
                    masks.add(m);
                    counts.add(1);
                } else {
                    counts.set(idx, counts.get(idx) + 1);
                }
            }
        }

        double[] weights = new double[masks.size()];
        for (int i = 0; i < masks.size(); i++) {
            weights[i] = (double)counts.get(i);
        }
        
        
        return new Patterns(masks, weights);
    }

    private static long encode(boolean[][] src, int ox, int oy, int N) {
        long mask = 0L;
        int bit = 0;
        
        
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                if (src[oy + y][ox + x]) {
                    mask |= (1L << bit);
                }
                bit++;
            }
        }
        
        return mask;
    }

    private static boolean bit(long m, int N, int x, int y) {
        int i = y * N + x;
        return ((m >>> i) & 1L) != 0L;
    }

    private static final class Compat {
        final BitSet[][] allow;
        
        Compat(BitSet[][] allow) { this.allow = allow; }
    }

    private static Compat buildCompat(ArrayList<Long> masks, int N) {
        int T = masks.size();
        BitSet[][] allow = new BitSet[4][T];
        for (int d = 0; d < 4; d++) {
            for (int i = 0; i < T; i++) {
                allow[d][i] = new BitSet(T);
            }
        }
        for (int i = 0; i < T; i++) {
            long a = masks.get(i);
            for (int j = 0; j < T; j++) {
                long b = masks.get(j);
                if (northOk(a, b, N)) { allow[0][i].set(j); }
                if (eastOk(a, b, N))  { allow[1][i].set(j); }
                if (southOk(a, b, N)) { allow[2][i].set(j); }
                if (westOk(a, b, N))  { allow[3][i].set(j); }
            }
        }
        return new Compat(allow);
    }

    private static boolean northOk(long a, long b, int N) {
        for (int x = 0; x < N; x++) {
            for (int y = 1; y < N; y++) {
                if (bit(a, N, x, y) != bit(b, N, x, y - 1)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean eastOk(long a, long b, int N) {
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N - 1; x++) {
                if (bit(a, N, x + 1, y) != bit(b, N, x, y)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean southOk(long a, long b, int N) {
        for (int x = 0; x < N; x++) {
            for (int y = 0; y < N - 1; y++) {
                if (bit(a, N, x, y) != bit(b, N, x, y + 1)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean westOk(long a, long b, int N) {
        for (int y = 0; y < N; y++) {
            for (int x = 1; x < N; x++) {
                if (bit(a, N, x - 1, y) != bit(b, N, x, y)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static int[][] solve(Patterns P,
                                 Compat C,
                                 int w,
                                 int h,
                                 long seed,
                                 int maxAttempts) {
        int T = P.masks.size();
        Random rng = new Random(seed);

        for (int attempt = 0; attempt < maxAttempts; attempt++) {
            BitSet[] grid = new BitSet[w * h];
            for (int i = 0; i < grid.length; i++) {
                BitSet bs = new BitSet(T);
                bs.set(0, T);
                grid[i] = bs;
            }

            ArrayDeque<Integer> queue = new ArrayDeque<>();

            while (true) {
                int cell = lowestEntropy(grid, w, h, rng);
                if (cell < 0) {
                    break;
                }
                int choice = pickWeighted(grid[cell], P.weights, rng);
                if (choice < 0) {
                    grid = null;
                    break;
                }
                BitSet collapsed = new BitSet(T);
                collapsed.set(choice);
                grid[cell] = collapsed;
                queue.add(cell);
                if (!propagate(grid, queue, w, h, C)) {
                    grid = null;
                    break;
                }
            }

            if (grid != null) {
                int[][] out = new int[h][w];
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        BitSet bs = grid[y * w + x];
                        out[y][x] = bs.nextSetBit(0);
                    }
                }
                return out;
            }
        }
        return null;
    }

    private static int lowestEntropy(BitSet[] grid, int w, int h, Random rng) {
        int best = -1;
        int bestCount = Integer.MAX_VALUE;
        int ties = 0;

        for (int i = 0; i < grid.length; i++) {
            int c = grid[i].cardinality();
            if (c > 1 && c < bestCount) {
                best = i;
                bestCount = c;
                ties = 1;
            } else if (c > 1 && c == bestCount) {
                if (rng.nextInt(++ties) == 0) {
                    best = i;
                }
            }
        }
        return best;
    }

    private static boolean propagate(BitSet[] grid,
                                     ArrayDeque<Integer> queue,
                                     int w,
                                     int h,
                                     Compat C) {
        while (!queue.isEmpty()) {
            int i = queue.removeFirst();
            int x = i % w;
            int y = i / w;

            BitSet self = grid[i];

            BitSet allowN = unionCompat(self, C.allow[0]);
            BitSet allowE = unionCompat(self, C.allow[1]);
            BitSet allowS = unionCompat(self, C.allow[2]);
            BitSet allowW = unionCompat(self, C.allow[3]);

            if (y > 0) {
                int j = i - w;
                BitSet nm = (BitSet)grid[j].clone();
                nm.and(allowN);
                if (nm.isEmpty()) {
                    return false;
                }
                if (!nm.equals(grid[j])) {
                    grid[j] = nm;
                    queue.add(j);
                }
            }

            if (x < w - 1) {
                int j = i + 1;
                BitSet nm = (BitSet)grid[j].clone();
                nm.and(allowE);
                if (nm.isEmpty()) {
                    return false;
                }
                if (!nm.equals(grid[j])) {
                    grid[j] = nm;
                    queue.add(j);
                }
            }

            if (y < h - 1) {
                int j = i + w;
                BitSet nm = (BitSet)grid[j].clone();
                nm.and(allowS);
                if (nm.isEmpty()) {
                    return false;
                }
                if (!nm.equals(grid[j])) {
                    grid[j] = nm;
                    queue.add(j);
                }
            }

            if (x > 0) {
                int j = i - 1;
                BitSet nm = (BitSet)grid[j].clone();
                nm.and(allowW);
                if (nm.isEmpty()) {
                    return false;
                }
                if (!nm.equals(grid[j])) {
                    grid[j] = nm;
                    queue.add(j);
                }
            }
        }
        return true;
    }

    private static BitSet unionCompat(BitSet self, BitSet[] compatForDir) {
        BitSet allow = new BitSet();
        for (int p = self.nextSetBit(0); p >= 0; p = self.nextSetBit(p + 1)) {
            allow.or(compatForDir[p]);
        }
        return allow;
    }

    private static int pickWeighted(BitSet options, double[] weights, Random rng) {
        double sum = 0.0;
        for (int i = options.nextSetBit(0); i >= 0; i = options.nextSetBit(i + 1)) {
            sum += weights[i];
        }
        if (sum <= 0.0) {
            return -1;
        }
        double r = rng.nextDouble() * sum;
        double a = 0.0;
        for (int i = options.nextSetBit(0); i >= 0; i = options.nextSetBit(i + 1)) {
            a += weights[i];
            if (r <= a) {
                return i;
            }
        }
        return options.nextSetBit(0);
    }

    private static boolean[][] stitch(ArrayList<Long> masks,
                                      int[][] solved,
                                      int N,
                                      int outW,
                                      int outH) {
        boolean[][] out = new boolean[outH][outW];
        int cellsH = solved.length;
        int cellsW = solved[0].length;

        for (int cy = 0; cy < cellsH; cy++) {
            for (int cx = 0; cx < cellsW; cx++) {
                long m = masks.get(solved[cy][cx]);
                for (int py = 0; py < N; py++) {
                    for (int px = 0; px < N; px++) {
                        int gx = cx + px;
                        int gy = cy + py;
                        if (gx < outW && gy < outH) {
                            out[gy][gx] = bit(m, N, px, py);
                        }
                    }
                }
            }
        }
        return out;
    }
}