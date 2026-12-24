package net.minecraft.game.item;

import net.minecraft.game.level.World;
import net.minecraft.game.level.block.Block;
import net.minecraft.game.level.block.BlockBed;
import net.minecraft.game.level.block.StepSound;
import util.MathHelper;

public final class ItemBed extends Item {
	public ItemBed(int var1) {
		super(var1);
		this.maxStackSize = 1;
		this.maxDamage = 0;
	}

	public final int getIconIndex(ItemStack var1) {
		if(var1 != null) {
			int var2 = var1.itemDamage & 15;
			if(var2 > 0) {
				return 144 + var2;
			}
		}

		return this.getIconIndex();
	}

	public final boolean onItemUse(ItemStack var1, World var2, int var3, int var4, int var5, int var6) {
		if(var6 != 1) {
			return false;
		} else {
			++var4;
			if(var1.stackSize == 0) {
				return false;
			} else if(var3 > 0 && var4 > 0 && var5 > 0 && var3 < var2.width - 1 && var4 < var2.height - 1 && var5 < var2.length - 1) {
				int var7 = 0;
				if(var2.playerEntity != null) {
					var7 = MathHelper.floor_double((double)(var2.playerEntity.rotationYaw * 4.0F / 360.0F) + 0.5D) & 3;
				}

				int var8 = BlockBed.directionOffsets[var7][0];
				int var9 = BlockBed.directionOffsets[var7][1];
				int var10 = var3 + var8;
				int var11 = var5 + var9;
				if(var10 <= 0 || var11 <= 0 || var10 >= var2.width - 1 || var11 >= var2.length - 1) {
					return false;
				} else if(canReplace(var2, var3, var4, var5) && canReplace(var2, var10, var4, var11) && var2.isBlockNormalCube(var3, var4 - 1, var5) && var2.isBlockNormalCube(var10, var4 - 1, var11)) {
					int var13 = BlockBed.getBlockIdForColor(var1.itemDamage);
					var2.setBlockAndMetadataWithNotify(var3, var4, var5, var13, var7);
					if(var2.getBlockId(var3, var4, var5) == var13) {
						var2.setBlockAndMetadataWithNotify(var10, var4, var11, var13, var7 | 8);
					}

					StepSound var12 = Block.bed.stepSound;
					var2.playSoundAtPlayer((float)var3 + 0.5F, (float)var4 + 0.5F, (float)var5 + 0.5F, var12.stepSoundDir2(), (var12.soundVolume + 1.0F) / 2.0F, var12.soundPitch * 0.8F);
					--var1.stackSize;
					return true;
				} else {
					return false;
				}
			} else {
				return false;
			}
		}
	}

	private static boolean canReplace(World var0, int var1, int var2, int var3) {
		int var4 = var0.getBlockId(var1, var2, var3);
		if(var4 == 0) {
			return true;
		} else {
			Block var5 = Block.blocksList[var4];
			return var5 == Block.waterMoving || var5 == Block.waterStill || var5 == Block.lavaMoving || var5 == Block.lavaStill || var5 == Block.fire;
		}
	}
}
