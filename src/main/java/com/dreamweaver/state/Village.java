package com.dreamweaver.state;

import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;

/** Проклятая деревня. Хранится в VillageState. */
public final class Village {
    private static final int MARGIN = 8;
    private static final int HEIGHT_MARGIN = 32;

    public final long id;
    public final BlockBox box;
    public final int groundY;
    public boolean cleansed;
    public boolean rewardPending;
    /** Позиция Корня в мире снов; null, пока он не вырос. */
    public BlockPos root;
    /** Сундук с наградой наяву. */
    public BlockPos chest;

    public Village(long id, BlockBox box, int groundY) {
        this.id = id;
        this.box = box;
        this.groundY = groundY;
    }

    public BlockPos center() {
        return new BlockPos(box.getCenter().getX(), groundY, box.getCenter().getZ());
    }

    public boolean contains(BlockPos pos) {
        return pos.getX() >= box.getMinX() - MARGIN && pos.getX() <= box.getMaxX() + MARGIN
                && pos.getZ() >= box.getMinZ() - MARGIN && pos.getZ() <= box.getMaxZ() + MARGIN
                && pos.getY() >= box.getMinY() - HEIGHT_MARGIN && pos.getY() <= box.getMaxY() + HEIGHT_MARGIN;
    }
}
