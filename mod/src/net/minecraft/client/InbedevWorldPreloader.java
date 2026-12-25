package net.minecraft.client;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Random;
import javax.imageio.ImageIO;
import net.minecraft.game.entity.monster.EntityGiantZombie;
import net.minecraft.game.level.World;
import net.minecraft.game.level.block.Block;
import net.minecraft.game.level.block.BlockBed;
import net.minecraft.game.level.generator.LevelGenerator;
import net.minecraft.game.level.material.Material;
import util.IProgressUpdate;

public final class InbedevWorldPreloader {
	public static final IProgressUpdate SILENT_PROGRESS = new IProgressUpdate() {
		public void displayProgressMessage(String var1) {
		}

		public void displayLoadingString(String var1) {
		}

		public void setLoadingProgress(int var1) {
		}
	};

	public static final class PreloadedDream {
		public final World world;
		public final File folder;
		public final File saveFile;
		public final String category;
		public final String origin;
		public final int score;
		public final String worldDesc;
		public final String customName;
		public final String worldSizeLabel;
		public final long playTimeTicks;
		public final String bedColorLabel;
		public final int deepestLayer;
		public final boolean isBrandNew;
		public final boolean isFalseAwakening;

		public PreloadedDream(World var1, File var2, File var3, String var4, String var5, int var6, String var7, String var8, String var9, long var10, boolean var12) {
			this(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, "", 0, var12, false);
		}

		public PreloadedDream(World var1, File var2, File var3, String var4, String var5, int var6, String var7, String var8, String var9, long var10, String var12, int var13, boolean var14, boolean var15) {
			this.world = var1;
			this.folder = var2;
			this.saveFile = var3;
			this.category = InbedevSaveManager.normalizeCategory(var4);
			this.origin = var5;
			this.score = var6 > 0 ? var6 : 1;
			this.worldDesc = var7 != null ? var7 : "";
			this.customName = var8 != null ? var8.trim() : "";
			this.worldSizeLabel = var9 != null && var9.trim().length() > 0 ? var9.trim() : InbedevSaveManager.formatWorldSize(var1);
			this.playTimeTicks = var10 > 0L ? var10 : 0L;
			this.bedColorLabel = var12 != null ? var12.trim() : "";
			this.deepestLayer = var13 > 0 ? var13 : 0;
			this.isBrandNew = var14;
			this.isFalseAwakening = var15;
		}
	}

	private final Minecraft mc;
	private final Object lock = new Object();
	private final Random rand = new Random();
	private Thread workerThread = null;
	private volatile boolean running = false;

	private boolean wakingDesired = false;
	private int wakingEpoch = 0;
	private World readyWakingWorld = null;
	private boolean readyWakingWasGenerated = false;

	private File upTargetFile = null;
	private int upEpoch = 0;
	private World readyUpWorld = null;
	private File readyUpLoadedFile = null;

	private boolean dreamSlotsDesired = false;
	private File activeDreamFolder = null;
	private int desiredDownBedColor = -1;
	private int readyDownBedColor = -2;
	private InbedevSaveManager.BedShrineProfile desiredDownShrine = null;
	private String readyDownShrineSig = "";
	private int downEpoch = 0;
	private PreloadedDream readyDownDream = null;
	private int sidewaysEpoch = 0;
	private PreloadedDream readySidewaysDream = null;

	public InbedevWorldPreloader(Minecraft var1) {
		this.mc = var1;
	}

	public final void start() {
		synchronized(this.lock) {
			if(this.running) {
				return;
			}

			this.running = true;
			this.workerThread = new Thread(new Runnable() {
				public void run() {
					InbedevWorldPreloader.this.workerLoop();
				}
			}, "Inbedev-Preloader");
			this.workerThread.setDaemon(true);
			this.workerThread.setPriority(Math.max(Thread.MIN_PRIORITY, Thread.NORM_PRIORITY - 1));
			this.workerThread.start();
		}
	}

	public final void shutdown() {
		synchronized(this.lock) {
			this.running = false;
			this.lock.notifyAll();
		}
	}

	public final void requestWakingWorld() {
		synchronized(this.lock) {
			this.wakingDesired = true;
			this.lock.notifyAll();
		}
	}

	public final void invalidateWakingWorld(boolean var1) {
		synchronized(this.lock) {
			++this.wakingEpoch;
			this.readyWakingWorld = null;
			this.readyWakingWasGenerated = false;
			this.wakingDesired = var1;
			this.lock.notifyAll();
		}
	}

	public final void setUpTargetFile(File var1) {
		synchronized(this.lock) {
			boolean var3 = var1 == null ? this.upTargetFile == null : var1.equals(this.upTargetFile);
			if(!var3) {
				this.upTargetFile = var1;
				++this.upEpoch;
				this.readyUpWorld = null;
				this.readyUpLoadedFile = null;
			} else if(var1 != null && this.readyUpWorld == null) {
				// Keep desired target queued
			}

			this.lock.notifyAll();
		}
	}

	public final void invalidateUpWorld() {
		synchronized(this.lock) {
			++this.upEpoch;
			this.readyUpWorld = null;
			this.readyUpLoadedFile = null;
			this.lock.notifyAll();
		}
	}

	public final void requestDreamSlots() {
		synchronized(this.lock) {
			this.dreamSlotsDesired = true;
			this.lock.notifyAll();
		}
	}

	private static boolean sameBedColorBias(int var0, int var1) {
		String var2 = InbedevSaveManager.getDreamBiasForBedColor(var0);
		String var3 = InbedevSaveManager.getDreamBiasForBedColor(var1);
		return var2 == null ? var3 == null : var2.equals(var3);
	}

	private static String shrineSignature(InbedevSaveManager.BedShrineProfile var0) {
		return var0 != null ? var0.signature() : "";
	}

	public final void setNextDownBedColor(int var1) {
		this.setNextDownBedContext(var1, (InbedevSaveManager.BedShrineProfile)null);
	}

	public final void setNextDownBedContext(int var1, InbedevSaveManager.BedShrineProfile var2) {
		synchronized(this.lock) {
			String var4 = shrineSignature(var2);
			if(this.readyDownDream != null && (!sameBedColorBias(this.readyDownBedColor, var1) || !var4.equals(this.readyDownShrineSig))) {
				this.readyDownDream = null;
				this.readyDownBedColor = -2;
				this.readyDownShrineSig = "";
				++this.downEpoch;
			}

			this.desiredDownBedColor = var1;
			this.desiredDownShrine = var2;
			this.dreamSlotsDesired = true;
			this.lock.notifyAll();
		}
	}

	public final void setActiveDreamFolder(File var1) {
		synchronized(this.lock) {
			this.activeDreamFolder = var1;
			if(var1 != null) {
				if(this.readyDownDream != null && var1.equals(this.readyDownDream.folder)) {
					this.readyDownDream = null;
					++this.downEpoch;
				}

				if(this.readySidewaysDream != null && var1.equals(this.readySidewaysDream.folder)) {
					this.readySidewaysDream = null;
					++this.sidewaysEpoch;
				}
			}

			this.lock.notifyAll();
		}
	}

	public final void invalidateSavedDreamFolder(File var1) {
		if(var1 != null) {
			synchronized(this.lock) {
				if(this.readyDownDream != null && var1.equals(this.readyDownDream.folder)) {
					this.readyDownDream = null;
					++this.downEpoch;
				}

				if(this.readySidewaysDream != null && var1.equals(this.readySidewaysDream.folder)) {
					this.readySidewaysDream = null;
					++this.sidewaysEpoch;
				}

				if(this.upTargetFile != null && var1.equals(this.upTargetFile.getParentFile())) {
					this.readyUpWorld = null;
					this.readyUpLoadedFile = null;
					++this.upEpoch;
				}

				this.lock.notifyAll();
			}
		}
	}

	public final World takeWakingWorld(boolean var1) {
		World var2 = null;
		boolean var3 = false;
		synchronized(this.lock) {
			if(this.readyWakingWorld != null && this.readyWakingWasGenerated == var1) {
				var2 = this.readyWakingWorld;
				var3 = this.readyWakingWasGenerated;
				this.readyWakingWorld = null;
				this.readyWakingWasGenerated = false;
				++this.wakingEpoch;
				this.lock.notifyAll();
			}
		}

		if(var2 != null) {
			return var2;
		} else {
			return var1 ? this.buildDefaultWakingWorld() : this.loadWorldFileSilent(InbedevSaveManager.getSaveFile(this.mc.mcDataDir));
		}
	}

	public final World takeUpWorld(File var1) {
		World var2 = null;
		synchronized(this.lock) {
			if(var1 != null && this.readyUpWorld != null && var1.equals(this.readyUpLoadedFile)) {
				var2 = this.readyUpWorld;
				this.readyUpWorld = null;
				this.readyUpLoadedFile = null;
				++this.upEpoch;
				this.lock.notifyAll();
			}
		}

		if(var2 != null) {
			return var2;
		} else {
			return this.loadWorldFileSilent(var1);
		}
	}

	public final PreloadedDream takeDownDream() {
		return this.takeDownDream(-1);
	}

	public final PreloadedDream takeDownDream(int var1) {
		return this.takeDownDream(var1, (InbedevSaveManager.BedShrineProfile)null);
	}

	public final PreloadedDream takeDownDream(int var1, InbedevSaveManager.BedShrineProfile var2Shrine) {
		PreloadedDream var2 = null;
		String var5 = shrineSignature(var2Shrine);
		synchronized(this.lock) {
			if(this.readyDownDream != null && sameBedColorBias(this.readyDownBedColor, var1) && var5.equals(this.readyDownShrineSig)) {
				var2 = this.readyDownDream;
				this.readyDownDream = null;
				this.readyDownBedColor = -2;
				this.readyDownShrineSig = "";
				++this.downEpoch;
			} else if(this.readySidewaysDream != null && InbedevSaveManager.getDreamBiasForBedColor(var1) == null && var5.length() == 0) {
				var2 = this.readySidewaysDream;
				this.readySidewaysDream = null;
				++this.sidewaysEpoch;
			}

			this.desiredDownBedColor = -1;
			this.desiredDownShrine = null;
			this.dreamSlotsDesired = true;
			this.lock.notifyAll();
		}

		return var2 != null ? var2 : this.buildNextDream(var1, var2Shrine);
	}

	public final PreloadedDream takeSidewaysDream() {
		PreloadedDream var1 = null;
		synchronized(this.lock) {
			if(this.readySidewaysDream != null) {
				var1 = this.readySidewaysDream;
				this.readySidewaysDream = null;
				++this.sidewaysEpoch;
			} else if(this.readyDownDream != null && InbedevSaveManager.getDreamBiasForBedColor(this.readyDownBedColor) == null) {
				var1 = this.readyDownDream;
				this.readyDownDream = null;
				this.readyDownBedColor = -2;
				++this.downEpoch;
			}

			this.dreamSlotsDesired = true;
			this.lock.notifyAll();
		}

		return var1 != null ? var1 : this.buildNextDream(-1);
	}

	public final boolean hasReadyWakingWorld() {
		synchronized(this.lock) {
			return this.readyWakingWorld != null;
		}
	}

	public final boolean hasReadyDreamSlots() {
		synchronized(this.lock) {
			return this.readyDownDream != null && this.readySidewaysDream != null;
		}
	}

	private void workerLoop() {
		while(this.running) {
			int var1 = 0; // 1=waking, 2=up, 3=downDream, 4=sidewaysDream
			int var2 = 0;
			int var18 = -1;
			InbedevSaveManager.BedShrineProfile var19 = null;
			File var3 = null;
			synchronized(this.lock) {
				while(this.running) {
					if(this.wakingDesired && this.readyWakingWorld == null) {
						var1 = 1;
						var2 = this.wakingEpoch;
						break;
					}

					if(this.upTargetFile != null && (this.readyUpWorld == null || !this.upTargetFile.equals(this.readyUpLoadedFile))) {
						var1 = 2;
						var2 = this.upEpoch;
						var3 = this.upTargetFile;
						break;
					}

					if(this.dreamSlotsDesired && this.readyDownDream == null) {
						var1 = 3;
						var2 = this.downEpoch;
						var18 = this.desiredDownBedColor;
						var19 = this.desiredDownShrine;
						break;
					}

					if(this.dreamSlotsDesired && this.readySidewaysDream == null) {
						var1 = 4;
						var2 = this.sidewaysEpoch;
						break;
					}

					try {
						this.lock.wait(500L);
					} catch (InterruptedException var11) {
					}
				}
			}

			if(!this.running) {
				return;
			}

			try {
				if(var1 == 1) {
					boolean var4 = !InbedevSaveManager.hasWorldSave(this.mc.mcDataDir);
					World var5 = var4 ? this.buildDefaultWakingWorld() : this.loadWorldFileSilent(InbedevSaveManager.getSaveFile(this.mc.mcDataDir));
					synchronized(this.lock) {
						if(this.wakingEpoch == var2 && var5 != null) {
							this.readyWakingWorld = var5;
							this.readyWakingWasGenerated = var4;
						}
					}
				} else if(var1 == 2) {
					World var15 = this.loadWorldFileSilent(var3);
					synchronized(this.lock) {
						if(this.upEpoch == var2 && var15 != null) {
							this.readyUpWorld = var15;
							this.readyUpLoadedFile = var3;
						}
					}
				} else if(var1 == 3) {
					PreloadedDream var16 = this.buildNextDream(var18, var19);
					synchronized(this.lock) {
						if(this.downEpoch == var2 && var16 != null) {
							this.readyDownDream = var16;
							this.readyDownBedColor = var18;
							this.readyDownShrineSig = shrineSignature(var19);
						}
					}
				} else if(var1 == 4) {
					PreloadedDream var17 = this.buildNextDream(-1, (InbedevSaveManager.BedShrineProfile)null);
					synchronized(this.lock) {
						if(this.sidewaysEpoch == var2 && var17 != null) {
							this.readySidewaysDream = var17;
						}
					}
				}
			} catch (Throwable var14) {
				var14.printStackTrace();

				try {
					Thread.sleep(250L);
				} catch (InterruptedException var10) {
				}
			}
		}

	}

	public final World buildDefaultWakingWorld() {
		String var1 = this.mc != null && this.mc.session != null ? this.mc.session.username : "anonymous";
		LevelGenerator var2 = new LevelGenerator(SILENT_PROGRESS);
		var2.islandGen = true;
		var2.floatingGen = false;
		var2.flatGen = false;
		var2.levelType = 0;
		World var3 = var2.generate(var1, 256, 256, 64);
		var3.name = "Inbedev World";
		var3.saveFolderName = InbedevSaveManager.SAVES_DIR_NAME;
		return var3;
	}

	public final PreloadedDream buildNextDream() {
		return this.buildNextDream(-1, (InbedevSaveManager.BedShrineProfile)null);
	}

	public final PreloadedDream buildNextDream(int var14) {
		return this.buildNextDream(var14, (InbedevSaveManager.BedShrineProfile)null);
	}

	public final PreloadedDream buildNextDream(int var14, InbedevSaveManager.BedShrineProfile var16Shrine) {
		File var1 = this.mc != null ? this.mc.mcDataDir : null;
		File var9;
		synchronized(this.lock) {
			var9 = this.activeDreamFolder;
		}

		String var17 = var14 >= 0 ? BlockBed.getColorName(var14) : "";
		String var2 = InbedevSaveManager.rollDreamCategory(this.rand, var14, var16Shrine);
		String var3 = InbedevSaveManager.getCategoryLabel(var2);
		List var4 = InbedevSaveManager.listDreamableEntriesByCategory(var1, var2);
		// Avoid re-entering the exact dream folder the player is currently standing in
		if(var9 != null && !var4.isEmpty()) {
			java.util.ArrayList var10 = new java.util.ArrayList();

			for(int var12 = 0; var12 < var4.size(); ++var12) {
				InbedevSaveManager.DreamEntry var13 = (InbedevSaveManager.DreamEntry)var4.get(var12);
				if(!var9.equals(var13.folder)) {
					var10.add(var13);
				}
			}

			var4 = var10;
		}

		InbedevSaveManager.DreamEntry var5 = InbedevSaveManager.pickWeightedDreamOrNew(var4, this.rand, var16Shrine);
		if(var5 != null && var5.hasSaveFile()) {
			World var6 = this.loadWorldFileSilent(var5.saveFile);
			if(var6 != null) {
				// Recurring Nightmares (3x+) have a chance to awaken a forgotten Indev Giant out in the fog
				if(InbedevSaveManager.CATEGORY_NIGHTMARE.equals(var5.category) && var5.score >= 3 && var6.entitiesInLevelList(EntityGiantZombie.class) == 0 && this.rand.nextInt(3) == 0) {
					this.trySpawnNightmareGiant(var6);
				}

				String var15 = var5.worldSizeLabel != null && var5.worldSizeLabel.length() > 0 ? var5.worldSizeLabel : InbedevSaveManager.formatWorldSize(var6);
				return new PreloadedDream(var6, var5.folder, var5.saveFile, var5.category, var5.origin, var5.score, var5.worldDesc, var5.customName, var15, var5.playTimeTicks, var5.bedColorLabel, var5.deepestLayer, false, false);
			}
		}

		// Rare False Awakening: clones the player's own Waking Island into a dream (backwards sun, detuned audio, never alters real save)
		int var18 = 8 + (var16Shrine != null ? var16Shrine.getAnomalyBonusPct() / 3 : 0);
		if(InbedevSaveManager.CATEGORY_NORMAL.equals(var2) && var1 != null && InbedevSaveManager.hasWorldSave(var1) && this.rand.nextInt(100) < var18) {
			World var19 = this.loadWorldFileSilent(InbedevSaveManager.getSaveFile(var1));
			if(var19 != null) {
				var19.name = "False Awakening";
				var19.saveFolderName = InbedevSaveManager.DREAMS_DIR_NAME;
				return new PreloadedDream(var19, (File)null, (File)null, var2, InbedevSaveManager.ORIGIN_DREAM, 1, "False Awakening", "", InbedevSaveManager.formatWorldSize(var19), 0L, var17, 0, true, true);
			}
		}

		int[] var11 = InbedevSaveManager.rollDreamWorldParams(var2, this.rand);
		String var7 = InbedevSaveManager.formatDreamWorldDesc(var11[0], var11[1], var11[2], var11[3]);
		World var8 = this.generateDreamWorldSilent(var11[0], var11[1], var11[2], var11[3], var3, var16Shrine);
		return new PreloadedDream(var8, (File)null, (File)null, var2, InbedevSaveManager.ORIGIN_DREAM, 1, var7, "", InbedevSaveManager.formatWorldSize(var8), 0L, var17, 0, true, false);
	}

	public final World generateDreamWorldSilent(int var1, int var2, int var3, int var4, String var5) {
		return this.generateDreamWorldSilent(var1, var2, var3, var4, var5, (InbedevSaveManager.BedShrineProfile)null);
	}

	public final World generateDreamWorldSilent(int var1, int var2, int var3, int var4, String var5, InbedevSaveManager.BedShrineProfile var22Shrine) {
		String var6 = this.mc != null && this.mc.session != null ? this.mc.session.username : "anonymous";
		LevelGenerator var7 = new LevelGenerator(SILENT_PROGRESS);
		var7.islandGen = var1 == 1;
		var7.floatingGen = var1 == 2;
		var7.flatGen = var1 == 3;
		var7.levelType = var4;
		int var8 = 128 << var3;
		int var9 = var8;
		short var10 = 64;
		if(var2 == 1) {
			var8 /= 2;
			var9 <<= 1;
		} else if(var2 == 2) {
			var8 /= 2;
			var9 = var8;
			var10 = 256;
		}

		World var11 = var7.generate(var6, var8, var9, var10);
		var11.name = var5;
		var11.saveFolderName = InbedevSaveManager.DREAMS_DIR_NAME;
		// Guard against rare findSpawn() fallback (ySpawn == height + 100) so dreams never drop players 100 blocks to death
		if(var11.ySpawn >= var11.height - 2 || var11.ySpawn < 3) {
			int var16 = var11.width / 2;
			int var17 = var11.length / 2;
			int var18 = Math.max(var11.waterLevel + 2, Math.min(var11.height - 6, var11.groundLevel + 4));
			for(int var19 = var16 - 3; var19 <= var16 + 3; ++var19) {
				for(int var20 = var17 - 3; var20 <= var17 + 3; ++var20) {
					var11.setBlock(var19, var18 - 2, var20, Block.planks.blockID);
					for(int var21 = var18 - 1; var21 <= var18 + 2; ++var21) {
						var11.setBlock(var19, var21, var20, 0);
					}
				}
			}
			var11.xSpawn = var16;
			var11.ySpawn = var18;
			var11.zSpawn = var17;
		}
		// Place a theme-colored bed inside the starter house (Red in Hell/Nightmare, Yellow in Paradise/Sweet, Gray in Normal/Woods)
		int var15 = var4 == 1 ? Block.bed.blockID : (var4 == 2 ? BlockBed.getBlockIdForColor(2) : BlockBed.getBlockIdForColor(14));
		int var12 = var11.xSpawn + 2;
		int var13 = var11.ySpawn - 1;
		int var14 = var11.zSpawn + 1;
		if(var12 > 1 && var12 < var11.width - 2 && var13 > 1 && var13 < var11.height - 2 && var14 > 1 && var14 + 1 < var11.length - 2) {
			var11.setBlock(var12, var13, var14, var15);
			var11.setBlockMetadata(var12, var13, var14, 0);
			var11.setBlock(var12, var13, var14 + 1, var15);
			var11.setBlockMetadata(var12, var13, var14 + 1, 8);
		}

		// Liminal Anomaly: small chance of placing an eerie unexplained landmark out in the dream
		int var23 = 35 + (var22Shrine != null ? var22Shrine.getAnomalyBonusPct() : 0);
		if(this.rand.nextInt(100) < var23) {
			this.placeLiminalAnomaly(var11, var4);
		}

		// Forgotten Indev Giant stalking Nightmares out in the crimson fog
		int var24 = 35 + (var22Shrine != null ? var22Shrine.getAnomalyBonusPct() : 0);
		if(var4 == 1 && this.rand.nextInt(100) < var24) {
			this.trySpawnNightmareGiant(var11);
		}

		return var11;
	}

	private int findTopSolidY(World var1, int var2, int var3) {
		for(int var4 = var1.height - 2; var4 >= 2; --var4) {
			int var5 = var1.getBlockId(var2, var4, var3);
			if(var5 != 0) {
				Block var6 = Block.blocksList[var5];
				if(var6 != null && var6.material != Material.air && !var6.material.getIsLiquid()) {
					return var4;
				}
			}
		}

		return -1;
	}

	public final boolean trySpawnNightmareGiant(World var1) {
		if(var1 == null) {
			return false;
		} else {
			for(int var2 = 0; var2 < 40; ++var2) {
				int var3 = var1.xSpawn + (this.rand.nextInt(72) - 36);
				int var4 = var1.zSpawn + (this.rand.nextInt(72) - 36);
				int var5 = var3 - var1.xSpawn;
				int var6 = var4 - var1.zSpawn;
				if(var5 * var5 + var6 * var6 >= 484 && var3 > 8 && var3 < var1.width - 8 && var4 > 8 && var4 < var1.length - 8) {
					int var7 = this.findTopSolidY(var1, var3, var4);
					if(var7 > var1.waterLevel && var7 < var1.height - 14) {
						int var8 = var1.getBlockId(var3, var7 + 1, var4);
						if(var8 == 0) {
							EntityGiantZombie var9 = new EntityGiantZombie(var1);
							var9.setPositionAndRotation((float)var3 + 0.5F, (float)(var7 + 1), (float)var4 + 0.5F, this.rand.nextFloat() * 360.0F, 0.0F);
							var1.spawnEntityInWorld(var9);
							return true;
						}
					}
				}
			}

			return false;
		}
	}

	public final boolean placeLiminalAnomaly(World var1, int var2) {
		if(var1 == null) {
			return false;
		} else {
			int var3 = this.rand.nextInt(3);

			for(int var4 = 0; var4 < 36; ++var4) {
				int var5 = var1.xSpawn + (this.rand.nextInt(64) - 32);
				int var6 = var1.zSpawn + (this.rand.nextInt(64) - 32);
				int var7 = var5 - var1.xSpawn;
				int var8 = var6 - var1.zSpawn;
				if(var7 * var7 + var8 * var8 >= 324 && var5 > 6 && var5 < var1.width - 6 && var6 > 6 && var6 < var1.length - 6) {
					int var9 = this.findTopSolidY(var1, var5, var6);
					if(var9 > 3 && var9 < var1.height - 12 && var9 >= var1.waterLevel) {
						if(var3 == 0) {
							// 1. Solitary empty bed sitting on a mossy-cobble pad out in the wild
							int var10 = BlockBed.getBlockIdForColor(this.rand.nextInt(16));
							for(int var11 = var5 - 1; var11 <= var5 + 1; ++var11) {
								for(int var12 = var6 - 1; var12 <= var6 + 2; ++var12) {
									var1.setBlock(var11, var9, var12, Block.cobblestoneMossy.blockID);
									var1.setBlock(var11, var9 + 1, var12, 0);
									var1.setBlock(var11, var9 + 2, var12, 0);
								}
							}
							var1.setBlock(var5, var9 + 1, var6, var10);
							var1.setBlockMetadata(var5, var9 + 1, var6, 0);
							var1.setBlock(var5, var9 + 1, var6 + 1, var10);
							var1.setBlockMetadata(var5, var9 + 1, var6 + 1, 8);
							return true;
						} else if(var3 == 1) {
							// 2. Unnatural flower or mushroom ring
							int var13 = var2 == 1 ? Block.mushroomRed.blockID : (this.rand.nextBoolean() ? Block.plantYellow.blockID : Block.plantRed.blockID);
							for(int var14 = -3; var14 <= 3; ++var14) {
								for(int var15 = -3; var15 <= 3; ++var15) {
									int var16 = var14 * var14 + var15 * var15;
									if(var16 >= 7 && var16 <= 11) {
										int var17 = this.findTopSolidY(var1, var5 + var14, var6 + var15);
										if(var17 > var1.waterLevel && var17 < var1.height - 2 && var1.getBlockId(var5 + var14, var17 + 1, var6 + var15) == 0) {
											var1.setBlock(var5 + var14, var17 + 1, var6 + var15, var13);
										}
									}
								}
							}
							return true;
						} else {
							// 3. Silent tall obsidian monolith rising from terrain
							int var18 = 7 + this.rand.nextInt(4);
							for(int var19 = 1; var19 <= var18 && var9 + var19 < var1.height - 2; ++var19) {
								var1.setBlock(var5, var9 + var19, var6, Block.obsidian.blockID);
							}
							return true;
						}
					}
				}
			}

			return false;
		}
	}

	public final World loadWorldFileSilent(File var1) {
		if(var1 != null && var1.exists() && var1.isFile() && var1.length() > 0L) {
			try {
				FileInputStream var2 = new FileInputStream(var1);

				World var3;
				try {
					var3 = (new PlayerLoader(this.mc, SILENT_PROGRESS)).load(var2);
				} finally {
					var2.close();
				}

				return var3;
			} catch (IOException var8) {
				var8.printStackTrace();
				return null;
			}
		} else {
			return null;
		}
	}

	public static void writePngAsync(final BufferedImage var0, final File var1) {
		if(var0 != null && var1 != null) {
			Thread var2 = new Thread(new Runnable() {
				public void run() {
					try {
						File var1x = var1.getParentFile();
						if(var1x != null && !var1x.exists()) {
							var1x.mkdirs();
						}

						File var2x = new File(var1.getAbsolutePath() + ".tmp");
						FileOutputStream var3 = new FileOutputStream(var2x);

						try {
							ImageIO.write(var0, "png", var3);
						} finally {
							var3.close();
						}

						InbedevSaveManager.replaceFileAtomically(var2x, var1);
					} catch (Throwable var7) {
						var7.printStackTrace();
					}

				}
			}, "Inbedev-PngWriter");
			var2.setDaemon(true);
			var2.start();
		}
	}
}
