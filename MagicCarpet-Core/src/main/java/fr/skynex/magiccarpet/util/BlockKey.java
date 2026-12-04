package fr.skynex.magiccarpet.util;

import org.bukkit.block.Block;

import java.util.Objects;

public final class BlockKey {
    private final String worldName;
    private final int x;
    private final int y;
    private final int z;

    public BlockKey(String worldName, int x, int y, int z) {
        this.worldName = worldName != null ? worldName : "";
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public static BlockKey fromBlock(Block block) {
        if (block == null) {
            return new BlockKey("", 0, 0, 0);
        }
        return new BlockKey(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
    }

    public String getWorldName() {
        return worldName;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getZ() {
        return z;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BlockKey blockKey = (BlockKey) o;
        return x == blockKey.x && y == blockKey.y && z == blockKey.z && Objects.equals(worldName, blockKey.worldName);
    }

    @Override
    public int hashCode() {
        int result = worldName.hashCode();
        result = 31 * result + x;
        result = 31 * result + y;
        result = 31 * result + z;
        return result;
    }
}
