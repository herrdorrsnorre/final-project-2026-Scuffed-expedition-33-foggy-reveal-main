import greenfoot.*;

public class GridBuilder {

    /**
     * Builds a TILE grid inside the given world.
     *
     * @param world       the GameWorld instance to add tiles into
     * @param gridWidth   number of tiles horizontally
     * @param gridHeight  number of tiles vertically
     * @param tileSize    pixel size of each tile
     * @author Joshua Stevens & Adam Fung
     */
    public static void buildGrid(World world, int gridWidth, int gridHeight, int tileSize, int offsetX) {
        for (int y = 0; y < gridHeight; y++) {
            for (int x = 0; x < gridWidth; x++) {
                world.addObject(
                    new Tile(tileSize, x, y),
                    offsetX + x * tileSize + tileSize / 2,
                    y * tileSize + tileSize / 2
                );
            }
        }
    }

}
