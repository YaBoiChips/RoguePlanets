package yaboichips.rogue_planets.common.world.carver;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The shape of the void caverns, worked out from the seed alone. Deliberately free of Minecraft classes:
 * {@link VoidCavernCarver} turns the codes it produces into blocks.
 * <p>
 * There are two layers. The small caverns sit not far under the surface, with plenty of ways in from above. The
 * deep caverns are much bigger and have no way in from the surface: a few of the small caverns have a passage
 * out to a spiral ramp that leads down to them.
 * <p>
 * Each layer is divided into square cells. Each cell holds one hall with a mostly level floor, the passages to
 * its east and south neighbours, and everything belonging to the hall: pillars, sideways pillars (beams), raised
 * aquifers, the cracks and spiral ramps that open it up, and the small caves that burrow down from its floor.
 * Nothing here depends on the order chunks are generated in, so a shape crossing a chunk border lines up on
 * both sides.
 */
public final class CavernLayout {
    public static final byte ROCK = 0;
    public static final byte AIR = 1;
    public static final byte WATER = 2;
    public static final byte PILLAR = 3;
    public static final byte BEAM = 4;
    public static final byte SHELL = 5; // the rock bowl holding an aquifer
    public static final byte VINE = 6;
    public static final byte VINE_TIP = 7;

    // How many cells out anything belonging to one cell can reach.
    private static final int REACH = 2;
    private static final int SHELL_THICKNESS = 3;
    private static final int BEAM_MAX_REACH = 150;
    // How far a small cave may wander from its hall, in cells. Keeps it within REACH.
    private static final double BURROW_MAX_REACH = 1.2;
    private static final int MAX_CACHED_CELLS = 1024;

    public record Range(int min, int max) {
        int pick(Random random) {
            return max <= min ? min : min + random.nextInt(max - min + 1);
        }
    }

    /**
     * The sizes of one layer. {@code scale} shrinks whatever has no range of its own: passages, the thickness of
     * pillars and beams, aquifers, cracks, ramps and small caves. 1 is the size of the deep caverns.
     */
    public record Settings(int floorY, int topY, int cellSize, Range hallRadius, Range hallHeight,
                           Range pillars, Range beams, Range aquifers, Range cracks, Range entrances,
                           float vineChance, int floorUnevenness, int smallCaveBottomY, Range smallCaves,
                           float scale) {
    }

    private record Hall(double x, double z, double rx, double rz, double height) {
    }

    private record Passage(double x0, double z0, double xm, double zm, double x1, double z1,
                           double halfWidth, double height) {
    }

    private record Pillar(double x, double z, double radius, double top) {
    }

    private record Beam(double x0, double z0, double x1, double z1, double y, double arch, double radius) {
    }

    private record Aquifer(double x, double z, int level, double rx, double rz, double depth) {
    }

    private record Crack(double x, double z, double dirX, double dirZ, double halfLength, double topHalf,
                         double bottomHalf, double wiggle, double phase, Hall hall) {
    }

    // A ramp or passage that can be walked along, as points a block apart.
    private record Tunnel(double[] x, double[] y, double[] z, double radius) {
    }

    // A small cave: a string of rounded chambers, each point with its own width.
    private record Burrow(double[] x, double[] y, double[] z, double[] radius) {
    }

    private record Cell(List<Pillar> pillars, List<Beam> beams, List<Aquifer> aquifers, List<Crack> cracks,
                        List<Burrow> burrows) {
    }

    // One cell near the chunk being built.
    private record Nearby(Layer layer, Cell cell, List<Tunnel> ways) {
    }

    private final long seed;
    private final Layer deep;
    private final Layer small;
    private final float deepEntranceChance;

    public CavernLayout(long seed, Settings deep, Settings small, float deepEntranceChance) {
        this.seed = seed;
        this.deep = new Layer(seed, deep);
        this.small = new Layer(mix(seed ^ 0x536D616C6CL), small);
        this.deepEntranceChance = deepEntranceChance;
    }

    /** The lowest y in a built grid: as deep as the small caves go. */
    public int bottomY() {
        return Math.min(deep.bottomY(), small.bottomY());
    }

    /** The highest y in a built grid. */
    public int topY() {
        return Math.max(deep.settings.topY(), small.settings.topY());
    }

    public int height() {
        return topY() - bottomY() + 1;
    }

    public int index(int localX, int y, int localZ) {
        return ((y - bottomY()) * 16 + localZ) * 16 + localX;
    }

    /** What belongs at every block of the 16x16 column starting at these coordinates. */
    public byte[] build(int minX, int minZ) {
        byte[] grid = new byte[height() * 256];

        List<Nearby> near = new ArrayList<>();
        for (Layer layer : new Layer[]{deep, small}) {
            int cellX = Math.floorDiv(minX + 8, layer.settings.cellSize());
            int cellZ = Math.floorDiv(minZ + 8, layer.settings.cellSize());
            for (int i = -REACH; i <= REACH; i++) {
                for (int j = -REACH; j <= REACH; j++) {
                    layer.carveHall(grid, minX, minZ, layer.hall(cellX + i, cellZ + j));
                    for (Passage passage : layer.passages(cellX + i, cellZ + j)) {
                        layer.carvePassage(grid, minX, minZ, passage);
                    }
                    near.add(new Nearby(layer, layer.cell(cellX + i, cellZ + j), layer.ways(cellX + i, cellZ + j)));
                }
            }
        }
        // Each pass covers every nearby cell before the next, so that overlapping neighbours can't undo it.
        for (Nearby n : near) {
            n.cell().pillars().forEach(pillar -> n.layer().placePillar(grid, minX, minZ, pillar));
        }
        for (Nearby n : near) {
            n.cell().beams().forEach(beam -> n.layer().placeBeam(grid, minX, minZ, beam));
        }
        for (Nearby n : near) {
            n.cell().cracks().forEach(crack -> n.layer().carveCrack(grid, minX, minZ, crack));
        }
        for (Nearby n : near) {
            n.ways().forEach(way -> n.layer().layLedge(grid, minX, minZ, way));
        }
        for (Nearby n : near) {
            n.ways().forEach(way -> n.layer().carveTunnel(grid, minX, minZ, way));
        }
        for (Nearby n : near) {
            n.cell().burrows().forEach(burrow -> n.layer().carveBurrow(grid, minX, minZ, burrow));
        }
        // Aquifers come after the openings, so nothing can puncture one and leave water hanging in the air.
        for (Nearby n : near) {
            n.cell().aquifers().forEach(pool ->
                    n.layer().fillEllipsoid(grid, minX, minZ, pool, 0, pool.depth() + n.layer().shell(), true, AIR));
        }
        for (Nearby n : near) {
            n.cell().aquifers().forEach(pool -> n.layer().fillEllipsoid(grid, minX, minZ, pool, n.layer().shell(),
                    pool.depth() + n.layer().shell(), false, SHELL));
        }
        for (Nearby n : near) {
            n.cell().aquifers().forEach(pool ->
                    n.layer().fillEllipsoid(grid, minX, minZ, pool, 0, pool.depth(), false, WATER));
        }
        hangVines(grid, minX, minZ);
        return grid;
    }

    // Vines hang below the beams and below the bowls of the aquifers.
    private void hangVines(byte[] grid, int minX, int minZ) {
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                for (int y = topY(); y > bottomY() + 2; y--) {
                    byte above = grid[index(dx, y, dz)];
                    if ((above != BEAM && above != SHELL) || grid[index(dx, y - 1, dz)] != AIR) continue;

                    Random random = new Random(mix(seed ^ mix(minX + dx) ^ mix((minZ + dz) * 31L + 7) ^ mix(y * 961L)));
                    Settings settings = y >= small.bottomY() ? small.settings : deep.settings;
                    if (random.nextFloat() >= settings.vineChance()) continue;
                    // Mostly short, with the odd long one that can be climbed from the floor.
                    int length = random.nextFloat() < 0.14F ? 14 + random.nextInt(20) : 2 + random.nextInt(9);
                    int at = y - 1;
                    int placed = 0;
                    // Stops short of the floor or water, leaving room underneath.
                    while (placed < length && at > bottomY() + 1 && grid[index(dx, at, dz)] == AIR
                            && grid[index(dx, at - 1, dz)] == AIR) {
                        grid[index(dx, at, dz)] = VINE;
                        at--;
                        placed++;
                    }
                    if (placed > 0) {
                        grid[index(dx, at + 1, dz)] = VINE_TIP;
                    }
                }
            }
        }
    }

    // Whether this aquifer's water or bowl would close off a ramp or passage, of either layer.
    private boolean blocksWay(Aquifer pool, int shell) {
        for (Layer layer : new Layer[]{deep, small}) {
            int cellX = Math.floorDiv((int) Math.floor(pool.x()), layer.settings.cellSize());
            int cellZ = Math.floorDiv((int) Math.floor(pool.z()), layer.settings.cellSize());
            for (int i = -REACH; i <= REACH; i++) {
                for (int j = -REACH; j <= REACH; j++) {
                    for (Tunnel way : layer.ways(cellX + i, cellZ + j)) {
                        for (int k = 0; k < way.x().length; k++) {
                            double y = way.y()[k];
                            if (y + way.radius() <= pool.level() - pool.depth() - shell
                                    || y - way.radius() * 0.65 >= pool.level() + 1) continue;
                            double nx = (way.x()[k] - pool.x()) / (pool.rx() + shell + way.radius());
                            double nz = (way.z()[k] - pool.z()) / (pool.rz() + shell + way.radius());
                            if (nx * nx + nz * nz < 1) return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    // A passage from inside a small cavern out to the top of a spiral ramp that climbs from a deep one.
    private Tunnel descent(Hall from, Random random) {
        Hall below = deep.nearestHall(from.x(), from.z());
        // Starts from the side of the deep cavern that faces the small one.
        double angle = Math.atan2(from.z() - below.z(), from.x() - below.x()) + (random.nextDouble() - 0.5) * 0.8;
        double radius = 3 + random.nextDouble() * 0.6;
        // Puts the floor of the passage level with the floor of the small cavern.
        double level = small.settings.floorY() + radius * 0.65 + 0.5;
        List<double[]> points = deep.ramp(below, angle, radius, 14 + random.nextDouble() * 5, level, random);

        double[] top = points.get(points.size() - 1);
        double length = Math.max(1, Math.hypot(from.x() - top[0], from.z() - top[2]));
        for (int step = 0; step <= length; step++) {
            double x = top[0] + (from.x() - top[0]) * step / length;
            double z = top[2] + (from.z() - top[2]) * step / length;
            points.add(new double[]{x, level, z});
            // Far enough in to be sure of having broken through the wall.
            if (small.footprint(from, x, z) < 0.6) break;
        }
        return tunnel(points, radius);
    }

    private static Tunnel tunnel(List<double[]> points, double radius) {
        return new Tunnel(
                points.stream().mapToDouble(point -> point[0]).toArray(),
                points.stream().mapToDouble(point -> point[1]).toArray(),
                points.stream().mapToDouble(point -> point[2]).toArray(),
                radius);
    }

    /** One layer of caverns: its own halls and everything in them. */
    private final class Layer {
        private final long seed;
        private final Settings settings;
        private final double scale;
        private final Map<Long, Cell> cells = new ConcurrentHashMap<>();
        private final Map<Long, List<Tunnel>> ways = new ConcurrentHashMap<>();
        private final Map<Long, Hall> halls = new ConcurrentHashMap<>();
        private final Map<Long, Passage[]> passages = new ConcurrentHashMap<>();

        private Layer(long seed, Settings settings) {
            this.seed = seed;
            this.settings = settings;
            this.scale = settings.scale();
        }

        private int bottomY() {
            return Math.min(settings.smallCaveBottomY(), settings.floorY() - settings.floorUnevenness() + 1);
        }

        private int shell() {
            return Math.max(2, (int) Math.round(SHELL_THICKNESS * scale));
        }

        // ---- rasterising ----

        private void carveHall(byte[] grid, int minX, int minZ, Hall hall) {
            double reachX = hall.rx() * 1.35;
            double reachZ = hall.rz() * 1.35;
            if (outside(minX, minZ, hall.x() - reachX, hall.z() - reachZ, hall.x() + reachX, hall.z() + reachZ)) return;

            for (int dx = 0; dx < 16; dx++) {
                for (int dz = 0; dz < 16; dz++) {
                    int x = minX + dx;
                    int z = minZ + dz;
                    double flat = footprint(hall, x, z);
                    if (flat >= 1.09) continue;
                    double ceiling = ceiling(hall, x, z, flat);
                    for (int y = floorAt(x, z) + 1; y <= ceiling && y <= settings.topY(); y++) {
                        // Only blocks near the wall need the extra noise that roughens it.
                        if (flat < 0.91 || flat + 0.08 * noise(x / 9.0, y / 9.0, z / 9.0) < 1) {
                            grid[index(dx, y, dz)] = AIR;
                        }
                    }
                }
            }
        }

        private void carvePassage(byte[] grid, int minX, int minZ, Passage p) {
            double reach = p.halfWidth() + 4;
            if (outside(minX, minZ, Math.min(p.x0(), Math.min(p.xm(), p.x1())) - reach,
                    Math.min(p.z0(), Math.min(p.zm(), p.z1())) - reach,
                    Math.max(p.x0(), Math.max(p.xm(), p.x1())) + reach,
                    Math.max(p.z0(), Math.max(p.zm(), p.z1())) + reach)) return;

            for (int dx = 0; dx < 16; dx++) {
                for (int dz = 0; dz < 16; dz++) {
                    int x = minX + dx;
                    int z = minZ + dz;
                    double distance = passageDistance(p, x, z);
                    if (distance >= p.halfWidth() + 3) continue;
                    for (int y = floorAt(x, z) + 1; y <= settings.floorY() + p.height() + 4 && y <= settings.topY(); y++) {
                        if (inPassage(p, distance, x, y, z)) {
                            grid[index(dx, y, dz)] = AIR;
                        }
                    }
                }
            }
        }

        private void placePillar(byte[] grid, int minX, int minZ, Pillar pillar) {
            double reach = pillar.radius() * 1.5 + 3;
            if (outside(minX, minZ, pillar.x() - reach, pillar.z() - reach, pillar.x() + reach, pillar.z() + reach)) return;

            int top = Math.min(settings.topY(), (int) pillar.top() + 8);
            for (int y = bottomY(); y <= top; y++) {
                double radius = pillarRadius(pillar, y);
                for (int dx = 0; dx < 16; dx++) {
                    for (int dz = 0; dz < 16; dz++) {
                        int index = index(dx, y, dz);
                        if (grid[index] != AIR) continue;
                        int x = minX + dx;
                        int z = minZ + dz;
                        double distance = Math.hypot(x - pillar.x(), z - pillar.z());
                        if (distance < radius + 1.7 * scale * noise(x / 6.0, y / 6.0, z / 6.0)) {
                            grid[index] = PILLAR;
                        }
                    }
                }
            }
        }

        private void placeBeam(byte[] grid, int minX, int minZ, Beam beam) {
            double reach = beam.radius() + 1;
            if (outside(minX, minZ, Math.min(beam.x0(), beam.x1()) - reach, Math.min(beam.z0(), beam.z1()) - reach,
                    Math.max(beam.x0(), beam.x1()) + reach, Math.max(beam.z0(), beam.z1()) + reach)) return;

            double ax = beam.x1() - beam.x0();
            double az = beam.z1() - beam.z0();
            double lengthSquared = ax * ax + az * az;
            for (int dx = 0; dx < 16; dx++) {
                for (int dz = 0; dz < 16; dz++) {
                    int x = minX + dx;
                    int z = minZ + dz;
                    double s = clamp(((x - beam.x0()) * ax + (z - beam.z0()) * az) / lengthSquared, 0, 1);
                    double distance = Math.hypot(x - (beam.x0() + ax * s), z - (beam.z0() + az * s));
                    double radius = beam.radius() + 0.6 * scale * noise(x / 5.0, beam.y(), z / 5.0);
                    if (distance > radius) continue;
                    double centre = beam.y() + beam.arch() * Math.sin(Math.PI * s);
                    for (int y = (int) (centre - radius) - 1; y <= centre + radius + 1; y++) {
                        if (y < bottomY() || y > settings.topY()) continue;
                        double across = distance / radius;
                        double up = (y - centre) / (radius * 0.85);
                        if (across * across + up * up <= 1 && grid[index(dx, y, dz)] == AIR) {
                            grid[index(dx, y, dz)] = BEAM;
                        }
                    }
                }
            }
        }

        private void carveCrack(byte[] grid, int minX, int minZ, Crack crack) {
            double reach = crack.halfLength() + crack.wiggle() + crack.topHalf() + 3;
            if (outside(minX, minZ, crack.x() - reach, crack.z() - reach, crack.x() + reach, crack.z() + reach)) return;

            for (int dx = 0; dx < 16; dx++) {
                for (int dz = 0; dz < 16; dz++) {
                    int x = minX + dx;
                    int z = minZ + dz;
                    double along = (x - crack.x()) * crack.dirX() + (z - crack.z()) * crack.dirZ();
                    double s = along / crack.halfLength();
                    if (Math.abs(s) >= 1) continue;
                    double across = (z - crack.z()) * crack.dirX() - (x - crack.x()) * crack.dirZ();
                    across -= crack.wiggle() * Math.sin(s * 3.6 + crack.phase()) + 2.5 * scale * noise(along / 11.0, crack.phase(), 0);
                    double taper = 1 - s * s * s * s;
                    if (Math.abs(across) > crack.topHalf() * taper + 2) continue;

                    // Reaches a few blocks below the hall's ceiling here, so that it always breaks through.
                    double flat = footprint(crack.hall(), x, z);
                    double bottom = flat < 1 ? ceiling(crack.hall(), x, z, flat) - Math.max(2, 5 * scale)
                            : settings.floorY() + 44 * scale;
                    for (int y = Math.max(floorAt(x, z) + 1, (int) bottom); y <= settings.topY(); y++) {
                        double widening = clamp((y - bottom) / Math.max(1, 120 - bottom), 0, 1);
                        double half = (crack.bottomHalf() + (crack.topHalf() - crack.bottomHalf()) * widening) * taper
                                + 1.3 * scale * noise(x / 5.0, y / 7.0, z / 5.0);
                        if (Math.abs(across) < half) {
                            grid[index(dx, y, dz)] = AIR;
                        }
                    }
                }
            }
        }

        // Leaves rock under each ramp, so that it carries on as a ledge or bridge where it crosses a cavern or
        // a crack instead of dropping away. Carving the ramps afterwards trims this to a smooth slope.
        private void layLedge(byte[] grid, int minX, int minZ, Tunnel tunnel) {
            double reach = tunnel.radius() * 0.8;
            for (int i = 0; i < tunnel.x().length; i++) {
                double cx = tunnel.x()[i];
                double cz = tunnel.z()[i];
                if (outside(minX, minZ, cx - reach, cz - reach, cx + reach, cz + reach)) continue;

                int floor = (int) Math.ceil(tunnel.y()[i] - tunnel.radius() * 0.65);
                for (int dx = 0; dx < 16; dx++) {
                    for (int dz = 0; dz < 16; dz++) {
                        if (Math.hypot(minX + dx - cx, minZ + dz - cz) > reach) continue;
                        // Ramps from the deep caverns climb past the top of their own layer.
                        for (int y = Math.max(CavernLayout.this.bottomY(), floor - 3); y < floor && y <= CavernLayout.this.topY(); y++) {
                            if (grid[index(dx, y, dz)] == AIR) {
                                grid[index(dx, y, dz)] = ROCK;
                            }
                        }
                    }
                }
            }
        }

        private void carveTunnel(byte[] grid, int minX, int minZ, Tunnel tunnel) {
            double reach = tunnel.radius() + 2;
            double roughness = tunnel.radius() * 0.25;
            for (int i = 0; i < tunnel.x().length; i++) {
                double cx = tunnel.x()[i];
                double cy = tunnel.y()[i];
                double cz = tunnel.z()[i];
                if (outside(minX, minZ, cx - reach, cz - reach, cx + reach, cz + reach)) continue;

                int fromX = Math.max(0, (int) Math.floor(cx - reach) - minX);
                int toX = Math.min(15, (int) Math.ceil(cx + reach) - minX);
                int fromZ = Math.max(0, (int) Math.floor(cz - reach) - minZ);
                int toZ = Math.min(15, (int) Math.ceil(cz + reach) - minZ);
                // Cut off below, which gives a floor to walk on.
                int fromY = Math.max(CavernLayout.this.bottomY(), (int) Math.ceil(cy - tunnel.radius() * 0.65));
                int toY = Math.min(CavernLayout.this.topY(), (int) Math.floor(cy + reach));
                for (int dx = fromX; dx <= toX; dx++) {
                    for (int dz = fromZ; dz <= toZ; dz++) {
                        for (int y = fromY; y <= toY; y++) {
                            int x = minX + dx;
                            int z = minZ + dz;
                            double radius = tunnel.radius() + roughness * noise(x / 6.0, y / 6.0, z / 6.0);
                            double distanceSquared = (x - cx) * (x - cx) + (y - cy) * (y - cy) + (z - cz) * (z - cz);
                            if (distanceSquared < radius * radius) {
                                grid[index(dx, y, dz)] = AIR;
                            }
                        }
                    }
                }
            }
        }

        private void carveBurrow(byte[] grid, int minX, int minZ, Burrow burrow) {
            for (int i = 0; i < burrow.x().length; i++) {
                double cx = burrow.x()[i];
                double cy = burrow.y()[i];
                double cz = burrow.z()[i];
                double across = burrow.radius()[i];
                double up = Math.min(across, 3.2);
                if (outside(minX, minZ, cx - across - 1, cz - across - 1, cx + across + 1, cz + across + 1)) continue;

                int fromX = Math.max(0, (int) Math.floor(cx - across - 1) - minX);
                int toX = Math.min(15, (int) Math.ceil(cx + across + 1) - minX);
                int fromZ = Math.max(0, (int) Math.floor(cz - across - 1) - minZ);
                int toZ = Math.min(15, (int) Math.ceil(cz + across + 1) - minZ);
                int fromY = Math.max(bottomY(), (int) Math.ceil(cy - up * 0.75));
                int toY = Math.min(settings.topY(), (int) Math.floor(cy + up));
                for (int dx = fromX; dx <= toX; dx++) {
                    for (int dz = fromZ; dz <= toZ; dz++) {
                        for (int y = fromY; y <= toY; y++) {
                            int x = minX + dx;
                            int z = minZ + dz;
                            double wide = across + 0.6 * noise(x / 4.0, y / 4.0, z / 4.0);
                            double flatX = (x - cx) / wide;
                            double flatZ = (z - cz) / wide;
                            double tall = (y - cy) / up;
                            if (flatX * flatX + flatZ * flatZ + tall * tall < 1) {
                                grid[index(dx, y, dz)] = AIR;
                            }
                        }
                    }
                }
            }
        }

        // The part of an aquifer's ellipsoid above or below its water line. Pillars are left standing through it.
        private void fillEllipsoid(byte[] grid, int minX, int minZ, Aquifer pool, double grow, double depth,
                                   boolean above, byte code) {
            double rx = pool.rx() + grow;
            double rz = pool.rz() + grow;
            if (outside(minX, minZ, pool.x() - rx, pool.z() - rz, pool.x() + rx, pool.z() + rz)) return;

            int fromY = above ? pool.level() + 1 : (int) Math.ceil(pool.level() - depth);
            int toY = above ? (int) Math.floor(pool.level() + depth) : pool.level();
            for (int dx = 0; dx < 16; dx++) {
                for (int dz = 0; dz < 16; dz++) {
                    double nx = (minX + dx - pool.x()) / rx;
                    double nz = (minZ + dz - pool.z()) / rz;
                    for (int y = Math.max(bottomY(), fromY); y <= Math.min(settings.topY(), toY); y++) {
                        double ny = (y - pool.level()) / depth;
                        int index = index(dx, y, dz);
                        if (nx * nx + ny * ny + nz * nz <= 1 && grid[index] != PILLAR) {
                            grid[index] = code;
                        }
                    }
                }
            }
        }

        // ---- shapes ----

        private Hall hall(int cellX, int cellZ) {
            long key = key(cellX, cellZ);
            Hall known = halls.get(key);
            if (known != null) return known;

            Random random = random(cellX, cellZ, 1);
            double size = settings.cellSize();
            Hall hall = new Hall(
                    (cellX + 0.5 + (random.nextDouble() - 0.5) * 0.3) * size,
                    (cellZ + 0.5 + (random.nextDouble() - 0.5) * 0.3) * size,
                    settings.hallRadius().pick(random),
                    settings.hallRadius().pick(random),
                    settings.hallHeight().pick(random));
            trim(halls);
            halls.put(key, hall);
            return hall;
        }

        private Hall nearestHall(double x, double z) {
            int cellX = Math.floorDiv((int) Math.floor(x), settings.cellSize());
            int cellZ = Math.floorDiv((int) Math.floor(z), settings.cellSize());
            Hall nearest = hall(cellX, cellZ);
            for (int i = -1; i <= 1; i++) {
                for (int j = -1; j <= 1; j++) {
                    Hall hall = hall(cellX + i, cellZ + j);
                    if (Math.hypot(x - hall.x(), z - hall.z()) < Math.hypot(x - nearest.x(), z - nearest.z())) {
                        nearest = hall;
                    }
                }
            }
            return nearest;
        }

        // Passages east and south, so every hall links to all four of its neighbours.
        private Passage[] passages(int cellX, int cellZ) {
            long key = key(cellX, cellZ);
            Passage[] known = passages.get(key);
            if (known != null) return known;

            Random random = random(cellX, cellZ, 2);
            Hall from = hall(cellX, cellZ);
            Passage[] made = new Passage[2];
            for (int direction = 0; direction < 2; direction++) {
                Hall to = hall(cellX + 1 - direction, cellZ + direction);
                made[direction] = new Passage(from.x(), from.z(),
                        (from.x() + to.x()) / 2 + (random.nextDouble() - 0.5) * 36 * scale,
                        (from.z() + to.z()) / 2 + (random.nextDouble() - 0.5) * 36 * scale,
                        to.x(), to.z(),
                        (9 + random.nextInt(7)) * scale,
                        (18 + random.nextInt(13)) * scale);
            }
            trim(passages);
            passages.put(key, made);
            return made;
        }

        // Every ramp and passage that starts from this cell. Kept apart from the rest of the cell, as aquifers
        // have to look at the neighbours' to stay out of their way.
        private List<Tunnel> ways(int cellX, int cellZ) {
            long key = key(cellX, cellZ);
            List<Tunnel> known = ways.get(key);
            if (known != null) return known;

            Random random = random(cellX, cellZ, 4);
            Hall hall = hall(cellX, cellZ);
            List<Tunnel> made = new ArrayList<>();
            // Ramps up past the surface. Wherever the ground happens to be, that is where the mouth opens.
            int entrances = settings.entrances().pick(random);
            double firstAngle = random.nextDouble() * Math.PI * 2;
            for (int i = 0; i < entrances; i++) {
                double angle = firstAngle + i * Math.PI * 2 / entrances + (random.nextDouble() - 0.5) * 0.6;
                double radius = Math.max(2.6, (4 + random.nextDouble() * 1.5) * scale);
                double turnRadius = (17 + random.nextDouble() * 7) * scale;
                made.add(tunnel(ramp(hall, angle, radius, turnRadius, settings.topY() - 4, random), radius));
            }
            if (this == small && random.nextFloat() < deepEntranceChance) {
                made.add(descent(hall, random));
            }
            trim(ways);
            ways.put(key, made);
            return made;
        }

        // A spiral ramp climbing from the floor at the hall's edge, through the rock outside it, up to endY.
        private List<double[]> ramp(Hall hall, double angle, double radius, double turnRadius, double endY, Random random) {
            double outX = Math.cos(angle);
            double outZ = Math.sin(angle);
            double footX = hall.x() + outX * hall.rx() * 0.86;
            double footZ = hall.z() + outZ * hall.rz() * 0.86;
            double slope = 0.55 + random.nextDouble() * 0.15;
            double spin = random.nextBoolean() ? 1 : -1;
            double phase = random.nextDouble() * Math.PI * 2;
            // How far above the floor the middle of the ramp has to be for its own floor to be level with it.
            double rise = radius * 0.65 + 0.5;
            double startY = floorAt(footX, footZ) + rise;

            List<double[]> points = new ArrayList<>();
            // A run in from the hall along its floor, in case the rough wall has closed over the foot of the ramp.
            for (int step = (int) (hall.rx() * 0.3); step > 0; step--) {
                double x = footX - outX * step;
                double z = footZ - outZ * step;
                points.add(new double[]{x, floorAt(x, z) + rise, z});
            }
            double centreX = footX + outX * turnRadius;
            double centreZ = footZ + outZ * turnRadius;
            for (double run = 0; startY + slope * run <= endY; run += 1) {
                double turn = angle + Math.PI + spin * run / turnRadius;
                // The wobble and drift both start at nothing, so the ramp begins exactly at its foot.
                double wobble = turnRadius + 3 * scale * (Math.sin(run / 17 + phase) - Math.sin(phase));
                double drift = Math.min(10 * scale, run * 0.04);
                points.add(new double[]{
                        centreX + Math.cos(turn) * wobble + outX * drift,
                        startY + slope * run,
                        centreZ + Math.sin(turn) * wobble + outZ * drift});
            }
            return points;
        }

        private Cell cell(int cellX, int cellZ) {
            long key = key(cellX, cellZ);
            Cell known = cells.get(key);
            if (known != null) return known;

            Random random = random(cellX, cellZ, 3);
            Hall hall = hall(cellX, cellZ);
            List<Pillar> pillars = pillars(hall, random);
            Cell cell = new Cell(pillars, beams(hall, random), aquifers(hall, pillars, random),
                    cracks(hall, random), burrows(hall, pillars, random));
            trim(cells);
            cells.put(key, cell);
            return cell;
        }

        private List<Pillar> pillars(Hall hall, Random random) {
            List<Pillar> pillars = new ArrayList<>();
            int count = settings.pillars().pick(random);
            double firstAngle = random.nextDouble() * Math.PI * 2;
            for (int i = 0; i < count; i++) {
                double angle = firstAngle + i * Math.PI * 2 / count + (random.nextDouble() - 0.5) * 0.8;
                double out = 0.2 + random.nextDouble() * 0.45;
                pillars.add(new Pillar(
                        hall.x() + Math.cos(angle) * hall.rx() * out,
                        hall.z() + Math.sin(angle) * hall.rz() * out,
                        (5 + random.nextDouble() * 5) * scale,
                        settings.floorY() + hall.height() * (1 - 0.42 * out * out)));
            }
            return pillars;
        }

        private List<Beam> beams(Hall hall, Random random) {
            List<Beam> beams = new ArrayList<>();
            int count = settings.beams().pick(random);
            double firstAngle = random.nextDouble() * Math.PI;
            double low = settings.floorY() + 10 * scale;
            double high = settings.floorY() + hall.height() * 0.68;
            for (int i = 0; i < count; i++) {
                // Spread evenly up the hall, each crossing the last, to make something to climb.
                double y = low + (i + random.nextDouble()) * (high - low) / count;
                // A few tries, as a line can set off from inside rock or never find a far wall.
                for (int attempt = 0; attempt < 4; attempt++) {
                    double angle = firstAngle + i * 2.4 + random.nextDouble() * 0.5;
                    double dirX = Math.cos(angle);
                    double dirZ = Math.sin(angle);
                    double offset = (random.nextDouble() - 0.5) * Math.min(hall.rx(), hall.rz());
                    double midX = hall.x() - dirZ * offset;
                    double midZ = hall.z() + dirX * offset;
                    if (!open(midX, y, midZ)) continue;
                    double forward = distanceToWall(midX, y, midZ, dirX, dirZ);
                    double back = distanceToWall(midX, y, midZ, -dirX, -dirZ);
                    if (forward < 0 || back < 0) continue;
                    beams.add(new Beam(midX - dirX * back, midZ - dirZ * back, midX + dirX * forward, midZ + dirZ * forward,
                            y, (random.nextDouble() - 0.5) * 6 * scale, Math.max(1, (1.8 + random.nextDouble() * 1.4) * scale)));
                    break;
                }
            }
            return beams;
        }

        // How far along this line to a few blocks inside solid rock, or -1 if there is no wall in reach.
        private double distanceToWall(double x, double y, double z, double dirX, double dirZ) {
            int enough = Math.max(3, (int) Math.round(5 * scale));
            int solid = 0;
            for (int distance = 1; distance <= BEAM_MAX_REACH * scale; distance++) {
                solid = open(x + dirX * distance, y, z + dirZ * distance) ? 0 : solid + 1;
                if (solid == enough) return distance;
            }
            return -1;
        }

        private List<Aquifer> aquifers(Hall hall, List<Pillar> pillars, Random random) {
            List<Aquifer> pools = new ArrayList<>();
            int count = settings.aquifers().pick(random);
            int lift = (int) Math.round(15 * scale);
            for (int i = 0; i < count; i++) {
                int level = settings.floorY() + lift + random.nextInt(Math.max(1, (int) (hall.height() * 0.5) - lift));
                double depth = Math.max(2, (4 + random.nextDouble() * 3) * scale);
                if (!pillars.isEmpty() && random.nextFloat() < 0.35F) {
                    // A ring of water around a pillar.
                    Pillar pillar = pillars.get(random.nextInt(pillars.size()));
                    double radius = pillarRadius(pillar, level) + (6 + random.nextDouble() * 4) * scale;
                    Aquifer ring = new Aquifer(pillar.x(), pillar.z(), level, radius, radius, depth);
                    if (!blocksWay(ring, shell())) pools.add(ring);
                    continue;
                }
                // A shelf half sunk into the wall, kept clear of the ramps.
                for (int attempt = 0; attempt < 10; attempt++) {
                    double angle = random.nextDouble() * Math.PI * 2;
                    Aquifer shelf = new Aquifer(
                            hall.x() + Math.cos(angle) * hall.rx() * 0.86,
                            hall.z() + Math.sin(angle) * hall.rz() * 0.86,
                            level, (9 + random.nextDouble() * 6) * scale, (9 + random.nextDouble() * 6) * scale, depth);
                    if (blocksWay(shelf, shell())) continue;
                    pools.add(shelf);
                    break;
                }
            }
            return pools;
        }

        private List<Crack> cracks(Hall hall, Random random) {
            List<Crack> cracks = new ArrayList<>();
            int count = settings.cracks().pick(random);
            for (int i = 0; i < count; i++) {
                double angle = random.nextDouble() * Math.PI;
                cracks.add(new Crack(
                        hall.x() + (random.nextDouble() - 0.5) * hall.rx(),
                        hall.z() + (random.nextDouble() - 0.5) * hall.rz(),
                        Math.cos(angle), Math.sin(angle),
                        (24 + random.nextDouble() * 26) * scale,
                        (4 + random.nextDouble() * 3.5) * scale,
                        Math.max(1, (1.8 + random.nextDouble()) * scale),
                        (3 + random.nextDouble() * 6) * scale,
                        random.nextDouble() * Math.PI * 2,
                        hall));
            }
            return cracks;
        }

        // Small caves: each drops through a hole in the hall floor and wanders about in the rock beneath, with a
        // side branch. They stay far enough under the floor not to break back up through it.
        private List<Burrow> burrows(Hall hall, List<Pillar> pillars, Random random) {
            List<Burrow> burrows = new ArrayList<>();
            int count = settings.smallCaves().pick(random);
            for (int i = 0; i < count; i++) {
                for (int attempt = 0; attempt < 8; attempt++) {
                    double angle = random.nextDouble() * Math.PI * 2;
                    double out = Math.sqrt(random.nextDouble()) * 0.72;
                    double x = hall.x() + Math.cos(angle) * hall.rx() * out;
                    double z = hall.z() + Math.sin(angle) * hall.rz() * out;
                    if (pillars.stream().anyMatch(p -> Math.hypot(x - p.x(), z - p.z()) < p.radius() * 1.5 + 5 * scale)) continue;

                    List<double[]> points = walk(hall, x, floorAt(x, z) + 1, z, random.nextDouble() * Math.PI * 2,
                            (int) ((70 + random.nextInt(70)) * scale), random);
                    burrows.add(burrow(points));
                    // The branch starts somewhere along the deeper part, heading off to one side.
                    int margin = (int) Math.round(20 * scale);
                    if (points.size() > 2 * margin) {
                        double[] from = points.get(margin + random.nextInt(points.size() - margin * 3 / 2));
                        double heading = from[4] + (random.nextBoolean() ? 1.6 : -1.6);
                        burrows.add(burrow(walk(hall, from[0], from[1], from[2], heading,
                                (int) ((30 + random.nextInt(35)) * scale), random)));
                    }
                    break;
                }
            }
            return burrows;
        }

        // Points of one small cave, a block apart, as {x, y, z, radius, heading}.
        private List<double[]> walk(Hall hall, double x, double y, double z, double heading, int length, Random random) {
            double deepest = bottomY();
            // The highest a cave may reach once under way, safely below the deepest dip in the floor.
            double roof = settings.floorY() - settings.floorUnevenness() - 2;
            double turn = 0;
            // Never so narrow that it can't be walked through.
            double width = Math.max(1.7, 2.1 * scale) + random.nextDouble() * 0.6 * scale;
            double phase = random.nextDouble() * Math.PI * 2;
            double depthGoal = 0;
            int chamber = (int) ((25 + random.nextInt(50)) * scale);

            List<double[]> points = new ArrayList<>();
            for (int step = 0; step < length; step++) {
                double radius = width + 0.5 * scale * Math.sin(step / 7.0 + phase);
                // Now and then it opens out into a little chamber, swelling and closing again gradually.
                double fromChamber = Math.abs(step - chamber) / 8.0;
                if (fromChamber < 1) radius += 2.4 * scale * (1 - fromChamber * fromChamber);
                if (step == chamber + 8) chamber += 30 + random.nextInt(45);

                double up = Math.min(radius, 3.2);
                double low = deepest + up * 0.6;
                double high = Math.max(low, roof - up);
                // Half of the time make for the very bottom.
                if (step % 24 == 0) depthGoal = random.nextBoolean() ? 0 : random.nextDouble();
                double target = low + depthGoal * (high - low);
                y += clamp(target - y, -0.55, 0.45);

                points.add(new double[]{x, y, z, radius, heading});
                turn = turn * 0.9 + (random.nextDouble() - 0.5) * 0.09;
                heading += turn;
                x += Math.cos(heading);
                z += Math.sin(heading);
                if (Math.hypot(x - hall.x(), z - hall.z()) > settings.cellSize() * BURROW_MAX_REACH) break;
            }
            return points;
        }

        // Whether a point is inside a hall or passage, before anything is built in it.
        private boolean open(double x, double y, double z) {
            if (y <= settings.floorY()) return false;
            int cellX = Math.floorDiv((int) Math.floor(x), settings.cellSize());
            int cellZ = Math.floorDiv((int) Math.floor(z), settings.cellSize());
            for (int i = -1; i <= 1; i++) {
                for (int j = -1; j <= 1; j++) {
                    Hall hall = hall(cellX + i, cellZ + j);
                    double flat = footprint(hall, x, z);
                    if (flat < 1.09 && y <= ceiling(hall, x, z, flat) && flat + 0.08 * noise(x / 9.0, y / 9.0, z / 9.0) < 1) {
                        return true;
                    }
                    for (Passage passage : passages(cellX + i, cellZ + j)) {
                        if (inPassage(passage, passageDistance(passage, x, z), x, y, z)) return true;
                    }
                }
            }
            return false;
        }

        // The highest rock of the cavern floor here. Level over most of its area, with low rises and shallow dips.
        private int floorAt(double x, double z) {
            double swell = noise(x / 27.0, 31, z / 27.0) + 0.35 * noise(x / 10.0, 63, z / 10.0);
            double beyondLevel = Math.max(0, Math.abs(swell) - 0.42);
            double offset = Math.copySign(Math.min(1, beyondLevel / 0.55) * settings.floorUnevenness(), swell);
            return settings.floorY() + (int) Math.round(offset);
        }

        // Under 1 inside a hall's outline, seen from above.
        private double footprint(Hall hall, double x, double z) {
            double dx = (x - hall.x()) / hall.rx();
            double dz = (z - hall.z()) / hall.rz();
            double distance = Math.sqrt(dx * dx + dz * dz);
            return distance > 1.3 ? distance : distance + 0.16 * noise(x / 24.0, 0.5, z / 24.0);
        }

        private double ceiling(Hall hall, double x, double z, double flat) {
            double edge = Math.min(1, Math.max(0, flat));
            return settings.floorY() + hall.height() * (1 - 0.42 * edge * edge) + 4 * scale * noise(x / 18.0, 7.5, z / 18.0);
        }

        private boolean inPassage(Passage p, double distance, double x, double y, double z) {
            if (distance >= p.halfWidth() + 3) return false;
            double across = (distance + 3 * scale * noise(x / 14.0, y / 14.0, z / 14.0)) / p.halfWidth();
            return across < 1 && y <= settings.floorY() + p.height() * (1 - 0.4 * across * across)
                    + 2.5 * scale * noise(x / 11.0, 3.5, z / 11.0);
        }

        // Widest where it meets the floor and ceiling, narrowest in the middle.
        private double pillarRadius(Pillar pillar, double y) {
            double up = clamp((y - settings.floorY()) / (pillar.top() - settings.floorY()), 0, 1);
            double fromMiddle = 2 * up - 1;
            return pillar.radius() * (0.8 + 0.7 * fromMiddle * fromMiddle);
        }

        private Random random(int cellX, int cellZ, int salt) {
            return new Random(mix(mix(seed + salt) ^ key(cellX, cellZ)));
        }

        // Smooth value noise in [-1, 1].
        private double noise(double x, double y, double z) {
            int x0 = (int) Math.floor(x);
            int y0 = (int) Math.floor(y);
            int z0 = (int) Math.floor(z);
            double tx = smooth(x - x0);
            double ty = smooth(y - y0);
            double tz = smooth(z - z0);
            double low = lerp(tz,
                    lerp(tx, lattice(x0, y0, z0), lattice(x0 + 1, y0, z0)),
                    lerp(tx, lattice(x0, y0, z0 + 1), lattice(x0 + 1, y0, z0 + 1)));
            double high = lerp(tz,
                    lerp(tx, lattice(x0, y0 + 1, z0), lattice(x0 + 1, y0 + 1, z0)),
                    lerp(tx, lattice(x0, y0 + 1, z0 + 1), lattice(x0 + 1, y0 + 1, z0 + 1)));
            return lerp(ty, low, high);
        }

        private double lattice(int x, int y, int z) {
            long hash = mix(seed ^ (x * 0x9E3779B97F4A7C15L) ^ (y * 0xC2B2AE3D27D4EB4FL) ^ (z * 0x165667B19E3779F9L));
            return (hash >>> 11) * 0x1.0p-52 - 1;
        }
    }

    // ---- maths ----

    private static double passageDistance(Passage p, double x, double z) {
        return Math.min(segmentDistance(x, z, p.x0(), p.z0(), p.xm(), p.zm()),
                segmentDistance(x, z, p.xm(), p.zm(), p.x1(), p.z1()));
    }

    private static Burrow burrow(List<double[]> points) {
        return new Burrow(
                points.stream().mapToDouble(point -> point[0]).toArray(),
                points.stream().mapToDouble(point -> point[1]).toArray(),
                points.stream().mapToDouble(point -> point[2]).toArray(),
                points.stream().mapToDouble(point -> point[3]).toArray());
    }

    private static boolean outside(int minX, int minZ, double fromX, double fromZ, double toX, double toZ) {
        return toX < minX || fromX > minX + 15 || toZ < minZ || fromZ > minZ + 15;
    }

    private static double segmentDistance(double x, double z, double x0, double z0, double x1, double z1) {
        double ax = x1 - x0;
        double az = z1 - z0;
        double lengthSquared = ax * ax + az * az;
        double s = lengthSquared == 0 ? 0 : clamp(((x - x0) * ax + (z - z0) * az) / lengthSquared, 0, 1);
        return Math.hypot(x - (x0 + ax * s), z - (z0 + az * s));
    }

    private static double clamp(double value, double min, double max) {
        return value < min ? min : Math.min(value, max);
    }

    private static <K, V> void trim(Map<K, V> cache) {
        if (cache.size() >= MAX_CACHED_CELLS) cache.clear();
    }

    private static long key(int cellX, int cellZ) {
        return ((long) cellX << 32) ^ (cellZ & 0xFFFFFFFFL);
    }

    private static long mix(long value) {
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }

    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }

    private static double lerp(double t, double from, double to) {
        return from + t * (to - from);
    }
}
