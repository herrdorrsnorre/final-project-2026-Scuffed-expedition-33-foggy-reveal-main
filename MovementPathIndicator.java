import greenfoot.*;
import java.util.*;

/**
 * Displays an arrow path from the selected mech to the mouse cursor,
 * showing the path the mech will take when moving.
 * 
 * @author Joshua Stevens
 */
public class MovementPathIndicator extends Actor {
    
    private Mech sourceMech;
    private int targetGridX = -1;
    private int targetGridY = -1;
    private List<int[]> currentPath = new ArrayList<>();
    
    private static final Color PATH_COLOR = new Color(100, 180, 255, 150);
    private static final Color ARROW_COLOR = new Color(80, 160, 255, 200);
    private static final Color BLOCKED_COLOR = new Color(255, 100, 100, 150);
    
    public MovementPathIndicator(Mech mech) {
        this.sourceMech = mech;
        setImage(new GreenfootImage(1, 1));
    }
    
    @Override
    public void act() {
        if (getWorld() == null || sourceMech == null || sourceMech.getWorld() == null) {
            remove();
            return;
        }
        
        GameWorld world = (GameWorld) getWorld();
        MouseInfo mouse = Greenfoot.getMouseInfo();
        
        if (mouse == null) return;
        
        // Only update if mouse is on the grid
        if (!world.isOnGridPixel(mouse.getX(), mouse.getY())) {
            setImage(new GreenfootImage(1, 1));
            return;
        }
        
        int mouseGX = world.screenToGridX(mouse.getX());
        int mouseGY = world.screenToGridY(mouse.getY());
        
        // Only redraw if target changed
        if (mouseGX != targetGridX || mouseGY != targetGridY) {
            targetGridX = mouseGX;
            targetGridY = mouseGY;
            updatePath(world);
        }
    }
    
    private void updatePath(GameWorld world) {
        int startX = sourceMech.getGridX();
        int startY = sourceMech.getGridY();
        
        // Calculate simple path (straight line or L-shaped)
        currentPath = calculatePath(world, startX, startY, targetGridX, targetGridY);
        
        if (currentPath.isEmpty()) {
            setImage(new GreenfootImage(1, 1));
            return;
        }
        
        drawPath(world);
    }
    
    /**
     * Calculate a path from start to target using A* pathfinding.
     * Can navigate around obstacles to find the best route.
     */
    private List<int[]> calculatePath(GameWorld world, int startX, int startY, int endX, int endY) {
        if (startX == endX && startY == endY) {
            return new ArrayList<>(); // Already at target
        }
        
        double movesAvailable = sourceMech.getMovesLeft();
        int gridWidth = world.getGridWidth();
        int gridHeight = world.getGridHeight();
        
        // A* data structures
        // Node: [x, y, gCost (actual cost from start)]
        PriorityQueue<double[]> openSet = new PriorityQueue<>((a, b) -> Double.compare(a[3], b[3])); // Sort by fCost
        Map<String, double[]> cameFrom = new HashMap<>(); // Maps "x,y" -> [prevX, prevY, gCost]
        double[][] gCost = new double[gridWidth][gridHeight];
        boolean[][] closed = new boolean[gridWidth][gridHeight];
        
        // Initialize gCost to infinity
        for (int x = 0; x < gridWidth; x++) {
            for (int y = 0; y < gridHeight; y++) {
                gCost[x][y] = Double.MAX_VALUE;
            }
        }
        
        // Start node
        gCost[startX][startY] = 0;
        double hStart = heuristic(startX, startY, endX, endY);
        openSet.add(new double[]{startX, startY, 0, hStart}); // x, y, gCost, fCost
        
        // 8-directional movement
        int[][] dirs = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}, {-1, -1}, {-1, 1}, {1, -1}, {1, 1}};
        
        while (!openSet.isEmpty()) {
            double[] current = openSet.poll();
            int cx = (int) current[0];
            int cy = (int) current[1];
            double currentG = current[2];
            
            if (closed[cx][cy]) continue;
            closed[cx][cy] = true;
            
            // Check if we reached the target
            if (cx == endX && cy == endY) {
                return reconstructPath(cameFrom, endX, endY, startX, startY);
            }
            
            // Explore neighbors
            for (int[] dir : dirs) {
                int nx = cx + dir[0];
                int ny = cy + dir[1];
                
                // Bounds check
                if (nx < 0 || nx >= gridWidth || ny < 0 || ny >= gridHeight) continue;
                if (closed[nx][ny]) continue;
                
                // Check if tile is blocked (except for the target tile which we just want to path to)
                if (world.isTileOccupied(nx, ny) && !(nx == endX && ny == endY)) continue;
                
                // Calculate movement cost
                double moveCost = getMoveCost(world, nx, ny);
                double tentativeG = currentG + moveCost;
                
                // Skip if exceeds movement budget
                if (tentativeG > movesAvailable) continue;
                
                // Skip if not a better path
                if (tentativeG >= gCost[nx][ny]) continue;
                
                // This is a better path
                gCost[nx][ny] = tentativeG;
                cameFrom.put(nx + "," + ny, new double[]{cx, cy, tentativeG});
                
                double h = heuristic(nx, ny, endX, endY);
                double f = tentativeG + h;
                openSet.add(new double[]{nx, ny, tentativeG, f});
            }
        }
        
        // No path found to target - find the closest reachable tile
        return findClosestReachablePath(cameFrom, gCost, startX, startY, endX, endY, gridWidth, gridHeight);
    }
    
    /**
     * Heuristic function for A* (Chebyshev distance for 8-directional movement)
     */
    private double heuristic(int x1, int y1, int x2, int y2) {
        return Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
    }
    
    /**
     * Reconstructs the path from cameFrom map.
     */
    private List<int[]> reconstructPath(Map<String, double[]> cameFrom, int endX, int endY, int startX, int startY) {
        List<int[]> path = new ArrayList<>();
        int x = endX;
        int y = endY;
        
        while (x != startX || y != startY) {
            path.add(0, new int[]{x, y});
            String key = x + "," + y;
            double[] prev = cameFrom.get(key);
            if (prev == null) break;
            x = (int) prev[0];
            y = (int) prev[1];
        }
        
        return path;
    }
    
    /**
     * When target is unreachable, find path to closest reachable tile.
     */
    private List<int[]> findClosestReachablePath(Map<String, double[]> cameFrom, double[][] gCost, 
                                                   int startX, int startY, int endX, int endY,
                                                   int gridWidth, int gridHeight) {
        int bestX = startX;
        int bestY = startY;
        double bestDistance = heuristic(startX, startY, endX, endY);
        
        // Find the tile closest to target that we can reach
        for (String key : cameFrom.keySet()) {
            String[] parts = key.split(",");
            int x = Integer.parseInt(parts[0]);
            int y = Integer.parseInt(parts[1]);
            double dist = heuristic(x, y, endX, endY);
            if (dist < bestDistance) {
                bestDistance = dist;
                bestX = x;
                bestY = y;
            }
        }
        
        if (bestX == startX && bestY == startY) {
            return new ArrayList<>(); // Can't move at all
        }
        
        return reconstructPath(cameFrom, bestX, bestY, startX, startY);
    }
    
    private double getMoveCost(GameWorld world, int gx, int gy) {
        double cost = 1.0;
        for (TileEffect effect : world.getTileEffectsAt(gx, gy)) {
            if (effect instanceof SlowingTileEffect) {
                SlowingTileEffect slow = (SlowingTileEffect) effect;
                cost = slow.getMoveCost(null, gx, gy, world);
            }
        }
        return cost;
    }
    
    private void drawPath(GameWorld world) {
        if (currentPath.isEmpty()) {
            setImage(new GreenfootImage(1, 1));
            return;
        }
        
        int tileSize = world.getTileSize();
        int offsetX = world.getGridOffsetX();
        
        // Find bounding box
        int startX = sourceMech.getGridX();
        int startY = sourceMech.getGridY();
        
        int minX = startX, maxX = startX;
        int minY = startY, maxY = startY;
        
        for (int[] pos : currentPath) {
            minX = Math.min(minX, pos[0]);
            maxX = Math.max(maxX, pos[0]);
            minY = Math.min(minY, pos[1]);
            maxY = Math.max(maxY, pos[1]);
        }
        
        int imgWidth = (maxX - minX + 1) * tileSize;
        int imgHeight = (maxY - minY + 1) * tileSize;
        
        GreenfootImage img = new GreenfootImage(imgWidth, imgHeight);
        
        // Draw path tiles
        for (int[] pos : currentPath) {
            int localX = (pos[0] - minX) * tileSize;
            int localY = (pos[1] - minY) * tileSize;
            
            img.setColor(PATH_COLOR);
            img.fillRect(localX + 4, localY + 4, tileSize - 8, tileSize - 8);
        }
        
        // Draw arrow at the end
        if (!currentPath.isEmpty()) {
            int[] last = currentPath.get(currentPath.size() - 1);
            int localX = (last[0] - minX) * tileSize + tileSize / 2;
            int localY = (last[1] - minY) * tileSize + tileSize / 2;
            
            // Draw arrow pointing in the direction of movement
            img.setColor(ARROW_COLOR);
            int arrowSize = tileSize / 3;
            
            // Determine direction
            int prevX = currentPath.size() > 1 ? currentPath.get(currentPath.size() - 2)[0] : startX;
            int prevY = currentPath.size() > 1 ? currentPath.get(currentPath.size() - 2)[1] : startY;
            int dirX = last[0] - prevX;
            int dirY = last[1] - prevY;
            
            // Draw simple arrow head
            if (dirX > 0) { // Right
                int[] xPts = {localX, localX + arrowSize, localX};
                int[] yPts = {localY - arrowSize/2, localY, localY + arrowSize/2};
                img.fillPolygon(xPts, yPts, 3);
            } else if (dirX < 0) { // Left
                int[] xPts = {localX, localX - arrowSize, localX};
                int[] yPts = {localY - arrowSize/2, localY, localY + arrowSize/2};
                img.fillPolygon(xPts, yPts, 3);
            } else if (dirY > 0) { // Down
                int[] xPts = {localX - arrowSize/2, localX, localX + arrowSize/2};
                int[] yPts = {localY, localY + arrowSize, localY};
                img.fillPolygon(xPts, yPts, 3);
            } else if (dirY < 0) { // Up
                int[] xPts = {localX - arrowSize/2, localX, localX + arrowSize/2};
                int[] yPts = {localY, localY - arrowSize, localY};
                img.fillPolygon(xPts, yPts, 3);
            }
        }
        
        setImage(img);
        setLocation(offsetX + minX * tileSize + imgWidth / 2, minY * tileSize + imgHeight / 2);
    }
    
    /**
     * Gets the current path destination, or null if no valid path.
     */
    public int[] getDestination() {
        if (currentPath.isEmpty()) return null;
        return currentPath.get(currentPath.size() - 1);
    }
    
    /**
     * Gets the full path.
     */
    public List<int[]> getPath() {
        return new ArrayList<>(currentPath);
    }
    
    public void remove() {
        if (getWorld() != null) {
            getWorld().removeObject(this);
        }
    }
}
