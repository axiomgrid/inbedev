package net.minecraft.game.level.block;

import java.util.Random;
import net.minecraft.game.entity.player.EntityPlayer;
import net.minecraft.game.item.Item;
import net.minecraft.game.level.World;
import net.minecraft.game.level.material.Material;

public final class BlockBed extends Block {
	public static final int[][] directionOffsets = new int[][]{{0, 1}, {-1, 0}, {0, -1}, {1, 0}};
	private static final String[] COLOR_NAMES = new String[]{"Red", "Orange", "Yellow", "Chartreuse", "Green", "Spring Green", "Cyan", "Capri", "Ultramarine", "Violet", "Purple", "Magenta", "Rose", "Dark Gray", "Gray", "White"};
	public final int clothColorIndex;

	public BlockBed(int var1) {
		this(var1, 0);
	}

	public BlockBed(int var1, int var2) {
		super(var1, 134, Material.cloth);
		this.clothColorIndex = var2 & 15;
		this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 9.0F / 16.0F, 1.0F);
	}

	public final boolean blockActivated(World var1, int var2, int var3, int var4, EntityPlayer var5) {
		int var6 = var1.getBlockMetadata(var2, var3, var4);
		if(!isBlockHeadOfBed(var6)) {
			int var7 = getDirectionFromMetadata(var6);
			var2 += directionOffsets[var7][0];
			var4 += directionOffsets[var7][1];
			if(var1.getBlockId(var2, var3, var4) != this.blockID) {
				return true;
			}
		}

		var5.sleepInBedAt(var2, var3, var4);
		return true;
	}

	public final int getBlockTextureFromSideAndMetadata(int var1, int var2) {
		if(var1 == 0) {
			return Block.planks.blockIndexInTexture;
		} else if(var1 == 1) {
			return isBlockHeadOfBed(var2) ? 135 : 134;
		} else {
			return isBlockHeadOfBed(var2) ? 151 : 150;
		}
	}

	public final int getRenderType() {
		return 14;
	}

	public final boolean renderAsNormalBlock() {
		return false;
	}

	public final boolean isOpaqueCube() {
		return false;
	}

	public final void onNeighborBlockChange(World var1, int var2, int var3, int var4, int var5) {
		int var6 = var1.getBlockMetadata(var2, var3, var4);
		int var7 = getDirectionFromMetadata(var6);
		if(isBlockHeadOfBed(var6)) {
			if(var1.getBlockId(var2 - directionOffsets[var7][0], var3, var4 - directionOffsets[var7][1]) != this.blockID) {
				var1.setBlockWithNotify(var2, var3, var4, 0);
			}
		} else if(var1.getBlockId(var2 + directionOffsets[var7][0], var3, var4 + directionOffsets[var7][1]) != this.blockID) {
			var1.setBlockWithNotify(var2, var3, var4, 0);
		}

	}

	public final void onBlockRemoval(World var1, int var2, int var3, int var4) {
		if(var1.playerEntity instanceof EntityPlayer) {
			EntityPlayer var5 = (EntityPlayer)var1.playerEntity;
			if(var5.isPlayerSleeping() && var5.isSleepingAtOrNearBed(var2, var3, var4)) {
				var5.wakeUpPlayer(true, false);
			}
		}

	}

	public final int idDropped(int var1, Random var2) {
		return Item.bed.shiftedIndex;
	}

	protected final int damageDropped(int var1) {
		return this.clothColorIndex;
	}

	public static boolean isBedBlock(int var0) {
		return var0 >= 63 && var0 <= 78;
	}

	public static int getBedColorIndex(int var0) {
		return isBedBlock(var0) ? var0 - 63 : -1;
	}

	public static int getBlockIdForColor(int var0) {
		return 63 + (var0 & 15);
	}

	public static String getColorName(int var0) {
		return var0 >= 0 && var0 < COLOR_NAMES.length ? COLOR_NAMES[var0] : "Gray";
	}

	public static int getDirectionFromMetadata(int var0) {
		return var0 & 3;
	}

	public static boolean isBlockHeadOfBed(int var0) {
		return (var0 & 8) != 0;
	}

	public static boolean isBedOccupied(int var0) {
		return (var0 & 4) != 0;
	}

	public static void setBedOccupied(World var0, int var1, int var2, int var3, boolean var4) {
		if(isBedBlock(var0.getBlockId(var1, var2, var3))) {
			int var5 = var0.getBlockMetadata(var1, var2, var3);
			int var6 = var4 ? (var5 | 4) : (var5 & -5);
			var0.setBlockMetadata(var1, var2, var3, var6);
			int var7 = getDirectionFromMetadata(var5);
			int var8 = isBlockHeadOfBed(var5) ? var1 - directionOffsets[var7][0] : var1 + directionOffsets[var7][0];
			int var9 = isBlockHeadOfBed(var5) ? var3 - directionOffsets[var7][1] : var3 + directionOffsets[var7][1];
			if(isBedBlock(var0.getBlockId(var8, var2, var9))) {
				int var10 = var0.getBlockMetadata(var8, var2, var9);
				int var11 = var4 ? (var10 | 4) : (var10 & -5);
				var0.setBlockMetadata(var8, var2, var9, var11);
			}
		}

	}

	public static int[] getNearestEmptyChunkCoordinates(World var0, int var1, int var2, int var3) {
		int var4 = var0.getBlockMetadata(var1, var2, var3);
		int var5 = getDirectionFromMetadata(var4);
		int var6 = directionOffsets[var5][0];
		int var7 = directionOffsets[var5][1];
		int var8 = isBlockHeadOfBed(var4) ? var1 - var6 : var1 + var6;
		int var9 = isBlockHeadOfBed(var4) ? var3 - var7 : var3 + var7;

		int[][] var10 = new int[][]{
			{var1, var3},
			{var8, var9}
		};

		for(int var11 = 0; var11 < 2; ++var11) {
			int var12 = var10[var11][0];
			int var13 = var10[var11][1];

			for(int var14 = var12 - 1; var14 <= var12 + 1; ++var14) {
				for(int var15 = var13 - 1; var15 <= var13 + 1; ++var15) {
					if(isSafeWakeSpot(var0, var14, var2, var15)) {
						return new int[]{var14, var2, var15};
					}
				}
			}
		}

		for(int var16 = 0; var16 < 2; ++var16) {
			int var17 = var10[var16][0];
			int var18 = var10[var16][1];
			if(isPassable(var0, var17, var2 + 1, var18) && isPassable(var0, var17, var2 + 2, var18)) {
				return new int[]{var17, var2 + 1, var18};
			}
		}

		return new int[]{var1, var2 + 1, var3};
	}

	private static boolean isSafeWakeSpot(World var0, int var1, int var2, int var3) {
		if(var1 <= 0 || var2 <= 1 || var3 <= 0 || var1 >= var0.width - 1 || var2 >= var0.height - 2 || var3 >= var0.length - 1) {
			return false;
		} else {
			return var0.isBlockNormalCube(var1, var2 - 1, var3) && isPassable(var0, var1, var2, var3) && isPassable(var0, var1, var2 + 1, var3);
		}
	}

	private static boolean isPassable(World var0, int var1, int var2, int var3) {
		int var4 = var0.getBlockId(var1, var2, var3);
		if(var4 == 0) {
			return true;
		} else {
			Block var5 = Block.blocksList[var4];
			return var5 != null && !var5.isOpaqueCube() && !isBedBlock(var5.blockID) && var5.material != Material.lava && var5.material != Material.fire;
		}
	}
}
