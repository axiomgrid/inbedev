package net.minecraft.client;

import java.awt.Desktop;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Random;
import net.minecraft.game.item.ItemStack;
import net.minecraft.game.level.LevelLoader;
import net.minecraft.game.level.World;
import net.minecraft.game.level.block.Block;

public final class InbedevSaveManager {
	public static final String SAVES_DIR_NAME = "inbedev-saves";
	public static final String SAVE_FILE_NAME = "save.mclevel";
	public static final String SCREENSHOT_FILE_NAME = "save.png";
	public static final String DREAMS_DIR_NAME = "dreams";
	public static final String DREAM_SAVE_FILE_NAME = "world.mclevel";
	public static final String DREAM_MAP_FILE_NAME = "map.png";
	public static final String DREAM_META_FILE_NAME = "meta.txt";
	public static final String WAKING_META_FILE_NAME = "waking_meta.txt";
	public static final String FIRST_DREAM_MARKER_NAME = "first_dream_seen";
	public static final String LEGACY_ARCHIVE_DIR_NAME = "archive";
	public static final String HISTORY_DIR_NAME = "previous-worlds";

	public static final String CATEGORY_NORMAL = "normal";
	public static final String CATEGORY_SWEET = "sweet";
	public static final String CATEGORY_NIGHTMARE = "nightmare";
	public static final String FILTER_PINNED = "pinned";

	public static final String ORIGIN_WAKING = "waking";
	public static final String ORIGIN_DREAM = "dream";
	public static final String ORIGIN_LEGACY = "legacy";

	public static final class JournalStats {
		public long wakingPlayTimeTicks = 0L;
		public int deepestLayer = 0;
		public int totalDreamVisits = 0;
		public int lastBedColor = -1;
	}

	public static JournalStats readJournalStats(File var0) {
		JournalStats var1 = new JournalStats();
		if(var0 == null) {
			return var1;
		} else {
			File var2 = new File(new File(var0, SAVES_DIR_NAME), WAKING_META_FILE_NAME);
			if(var2.exists() && var2.isFile()) {
				try {
					BufferedReader var3 = new BufferedReader(new InputStreamReader(new FileInputStream(var2), "UTF-8"));

					try {
						String var4;
						while((var4 = var3.readLine()) != null) {
							int var5 = var4.indexOf(61);
							if(var5 > 0) {
								String var6 = var4.substring(0, var5).trim().toLowerCase();
								String var7 = var4.substring(var5 + 1).trim();

								try {
									if("playtime".equals(var6)) {
										long var8 = Long.parseLong(var7);
										if(var8 > 0L) {
											var1.wakingPlayTimeTicks = var8;
										}
									} else if("deepest_layer".equals(var6)) {
										int var10 = Integer.parseInt(var7);
										if(var10 > 0) {
											var1.deepestLayer = var10;
										}
									} else if("dream_visits".equals(var6)) {
										int var11 = Integer.parseInt(var7);
										if(var11 > 0) {
											var1.totalDreamVisits = var11;
										}
									} else if("last_bed_color".equals(var6)) {
										int var12 = Integer.parseInt(var7);
										if(var12 >= -1 && var12 < 16) {
											var1.lastBedColor = var12;
										}
									}
								} catch (NumberFormatException var14) {
								}
							}
						}
					} finally {
						var3.close();
					}
				} catch (IOException var16) {
				}
			}

			return var1;
		}
	}

	public static void writeJournalStats(File var0, JournalStats var1) {
		if(var0 != null && var1 != null) {
			try {
				File var2 = getSavesRoot(var0);
				File var3 = new File(var2, WAKING_META_FILE_NAME + ".tmp");
				File var4 = new File(var2, WAKING_META_FILE_NAME);
				OutputStreamWriter var5 = new OutputStreamWriter(new FileOutputStream(var3), "UTF-8");

				try {
					var5.write("playtime=" + Math.max(0L, var1.wakingPlayTimeTicks) + "\n");
					var5.write("deepest_layer=" + Math.max(0, var1.deepestLayer) + "\n");
					var5.write("dream_visits=" + Math.max(0, var1.totalDreamVisits) + "\n");
					var5.write("last_bed_color=" + var1.lastBedColor + "\n");
				} finally {
					var5.close();
				}

				replaceFileAtomically(var3, var4);
			} catch (IOException var9) {
				var9.printStackTrace();
			}
		}

	}

	public static void recordWakingPlayTime(File var0, long var1) {
		if(var0 != null && var1 > 0L) {
			JournalStats var3 = readJournalStats(var0);
			var3.wakingPlayTimeTicks += var1;
			writeJournalStats(var0, var3);
		}

	}

	public static void recordDreamVisit(File var0, int var1) {
		if(var0 != null && var1 > 0) {
			JournalStats var2 = readJournalStats(var0);
			++var2.totalDreamVisits;
			if(var1 > var2.deepestLayer) {
				var2.deepestLayer = var1;
			}

			writeJournalStats(var0, var2);
		}

	}

	public static void recordPreferredBedColor(File var0, int var1) {
		if(var0 != null && var1 >= 0 && var1 < 16) {
			JournalStats var2 = readJournalStats(var0);
			if(var2.lastBedColor != var1) {
				var2.lastBedColor = var1;
				writeJournalStats(var0, var2);
			}
		}

	}

	public static final class BedShrineProfile {
		public int bookshelves = 0;
		public int flowers = 0;
		public int darkBlocks = 0;
		public int preciousBlocks = 0;

		public int getMemoryMultiplier() {
			return this.bookshelves >= 6 ? 3 : (this.bookshelves >= 2 ? 2 : 1);
		}

		public int getSweetBonusPct() {
			return this.flowers >= 4 ? 15 : (this.flowers >= 2 ? 8 : 0);
		}

		public int getNightmareBonusPct() {
			return this.darkBlocks >= 3 ? 15 : (this.darkBlocks >= 1 ? 8 : 0);
		}

		public int getAnomalyBonusPct() {
			return this.preciousBlocks >= 2 ? 25 : (this.preciousBlocks >= 1 ? 12 : 0);
		}

		public boolean hasAnyShrine() {
			return this.bookshelves >= 2 || this.flowers >= 2 || this.darkBlocks >= 1 || this.preciousBlocks >= 1;
		}

		public String signature() {
			return "b" + this.getMemoryMultiplier() + "_s" + this.getSweetBonusPct() + "_n" + this.getNightmareBonusPct() + "_a" + this.getAnomalyBonusPct();
		}
	}

	public static BedShrineProfile scanBedShrine(World var0, int var1, int var2, int var3) {
		BedShrineProfile var4 = new BedShrineProfile();
		if(var0 == null) {
			return var4;
		} else {
			for(int var5 = var1 - 4; var5 <= var1 + 4; ++var5) {
				if(var5 >= 0 && var5 < var0.width) {
					for(int var6 = var2 - 1; var6 <= var2 + 2; ++var6) {
						if(var6 >= 0 && var6 < var0.height) {
							for(int var7 = var3 - 4; var7 <= var3 + 4; ++var7) {
								if(var7 >= 0 && var7 < var0.length) {
									int var8 = var0.getBlockId(var5, var6, var7);
									if(var8 == Block.bookShelf.blockID) {
										++var4.bookshelves;
									} else if(var8 == Block.plantYellow.blockID || var8 == Block.plantRed.blockID) {
										++var4.flowers;
									} else if(var8 == Block.obsidian.blockID || var8 == Block.fire.blockID || var8 == Block.lavaMoving.blockID || var8 == Block.lavaStill.blockID) {
										++var4.darkBlocks;
									} else if(var8 == Block.blockGold.blockID || var8 == Block.blockDiamond.blockID) {
										++var4.preciousBlocks;
									}
								}
							}
						}
					}
				}
			}

			return var4;
		}
	}

	// Rare Indev curiosity souvenir when waking from a deep dream (Layer 3+, or Layer 2+ with precious shrine blocks)
	public static ItemStack rollDreamSouvenir(Random var0, String var1, int var2, BedShrineProfile var3) {
		int var4 = var3 != null && var3.preciousBlocks > 0 ? 2 : 3;
		if(var0 != null && var2 >= var4) {
			int var5 = var2 >= 4 ? 35 : 25;
			if(var3 != null && var3.preciousBlocks > 0) {
				var5 += 15;
			}

			if(var5 > 60) {
				var5 = 60;
			}

			if(var0.nextInt(100) >= var5) {
				return null;
			} else if(var2 >= 4 && var0.nextInt(3) == 0) {
				return new ItemStack(Block.cog, 1);
			} else {
				String var6 = normalizeCategory(var1);
				if(CATEGORY_SWEET.equals(var6)) {
					if(var0.nextBoolean()) {
						return new ItemStack(Block.sponge, 1);
					} else {
						int var7 = Block.clothUltramarine.blockID + var0.nextInt(4);
						return new ItemStack(Block.blocksList[var7], 1);
					}
				} else if(CATEGORY_NIGHTMARE.equals(var6)) {
					return var0.nextBoolean() ? new ItemStack(Block.cobblestoneMossy, 1) : new ItemStack(Block.obsidian, 1);
				} else {
					return var0.nextBoolean() ? new ItemStack(Block.sponge, 1) : new ItemStack(Block.cobblestoneMossy, 1);
				}
			}
		} else {
			return null;
		}
	}

	public static final class DreamEntry {
		public final boolean isWakingWorld;
		public final String category;
		public final String origin;
		public int score;
		public final String worldDesc;
		public String customName;
		public final String worldSizeLabel;
		public long playTimeTicks;
		public boolean pinned;
		public final String bedColorLabel;
		public int deepestLayer;
		public final File folder;
		public final File saveFile;
		public final File screenshotFile;
		public final File metaFile;
		public final String timestampLabel;

		public DreamEntry(boolean var1, String var2, String var3, int var4, String var5, String var6, File var7, File var8, File var9, File var10, String var11) {
			this(var1, var2, var3, var4, var5, var6, "", 0L, false, "", 0, var7, var8, var9, var10, var11);
		}

		public DreamEntry(boolean var1, String var2, String var3, int var4, String var5, String var6, String var7, long var8, File var10, File var11, File var12, File var13, String var14) {
			this(var1, var2, var3, var4, var5, var6, var7, var8, false, "", 0, var10, var11, var12, var13, var14);
		}

		public DreamEntry(boolean var1, String var2, String var3, int var4, String var5, String var6, String var7, long var8, boolean var10, String var11, int var12, File var13, File var14, File var15, File var16, String var17) {
			this.isWakingWorld = var1;
			this.category = normalizeCategory(var2);
			this.origin = var3;
			this.score = var4 > 0 ? var4 : 1;
			this.worldDesc = var5 != null ? var5 : "";
			this.customName = var6 != null ? var6.trim() : "";
			this.worldSizeLabel = var7 != null ? var7.trim() : "";
			this.playTimeTicks = var8 > 0L ? var8 : 0L;
			this.pinned = var10;
			this.bedColorLabel = var11 != null ? var11.trim() : "";
			this.deepestLayer = var12 > 0 ? var12 : 0;
			this.folder = var13;
			this.saveFile = var14;
			this.screenshotFile = var15;
			this.metaFile = var16;
			this.timestampLabel = var17;
		}

		public boolean hasSaveFile() {
			return this.saveFile != null && this.saveFile.exists() && this.saveFile.isFile() && this.saveFile.length() > 0L;
		}

		public boolean hasScreenshot() {
			return this.screenshotFile != null && this.screenshotFile.exists() && this.screenshotFile.isFile() && this.screenshotFile.length() > 0L;
		}

		public String getDisplayCategory() {
			if(this.isWakingWorld) {
				return "Waking Island";
			} else if(ORIGIN_LEGACY.equals(this.origin)) {
				return "Legacy Day Dream";
			} else if(CATEGORY_SWEET.equals(this.category)) {
				return "Sweet Dream";
			} else if(CATEGORY_NIGHTMARE.equals(this.category)) {
				return "Nightmare";
			} else {
				return "Normal Dream";
			}
		}

		public String getDreamTypeLabel() {
			return getCategoryLabel(this.category);
		}
	}

	public static final class DreamLayer {
		public final File folder;
		public final File saveFile;
		public final String category;
		public final String origin;
		public final int score;
		public final String worldDesc;
		public final String customName;
		public final String worldSizeLabel;
		public long playTimeTicks;
		public final String bedColorLabel;
		public int deepestLayer;
		public final boolean isFalseAwakening;

		public DreamLayer(File var1, File var2, String var3, String var4, int var5, String var6, String var7) {
			this(var1, var2, var3, var4, var5, var6, var7, "", 0L, "", 0, false);
		}

		public DreamLayer(File var1, File var2, String var3, String var4, int var5, String var6, String var7, String var8, long var9) {
			this(var1, var2, var3, var4, var5, var6, var7, var8, var9, "", 0, false);
		}

		public DreamLayer(File var1, File var2, String var3, String var4, int var5, String var6, String var7, String var8, long var9, String var11, int var12, boolean var13) {
			this.folder = var1;
			this.saveFile = var2;
			this.category = normalizeCategory(var3);
			this.origin = var4;
			this.score = var5 > 0 ? var5 : 1;
			this.worldDesc = var6 != null ? var6 : "";
			this.customName = var7 != null ? var7.trim() : "";
			this.worldSizeLabel = var8 != null ? var8.trim() : "";
			this.playTimeTicks = var9 > 0L ? var9 : 0L;
			this.bedColorLabel = var11 != null ? var11.trim() : "";
			this.deepestLayer = var12 > 0 ? var12 : 0;
			this.isFalseAwakening = var13;
		}
	}

	public static String formatWorldSize(World var0) {
		return var0 != null ? var0.width + "x" + var0.length + "x" + var0.height : "";
	}

	public static String formatPlayTime(long var0) {
		if(var0 < 60L) {
			return "";
		} else {
			long var2 = var0 / 20L;
			if(var2 < 60L) {
				return "<1m";
			} else {
				long var4 = var2 / 60L;
				if(var4 < 60L) {
					return var4 + "m";
				} else {
					long var6 = var4 / 60L;
					long var8 = var4 % 60L;
					return var6 + "h " + (var8 < 10L ? "0" : "") + var8 + "m";
				}
			}
		}
	}

	public static int getAtmosphereForCategory(String var0) {
		String var1 = normalizeCategory(var0);
		if(CATEGORY_SWEET.equals(var1)) {
			return 2;
		} else {
			return CATEGORY_NIGHTMARE.equals(var1) ? 3 : 1;
		}
	}

	// Returns {worldType (0=Inland,1=Island,2=Floating,3=Flat), worldShape (0=Square,1=Long,2=Deep), worldSize (0=Small,1=Normal), worldTheme (0=Normal,1=Hell,2=Paradise,3=Woods)}
	// Identical distribution across all dream layers.
	public static int[] rollDreamWorldParams(String var0, Random var1) {
		String var2 = normalizeCategory(var0);
		int var3;
		if(CATEGORY_SWEET.equals(var2)) {
			var3 = 2;
		} else if(CATEGORY_NIGHTMARE.equals(var2)) {
			var3 = 1;
		} else {
			// Normal Dreams: 25% Woods (3), 75% Normal (0)
			var3 = var1.nextInt(4) == 0 ? 3 : 0;
		}

		int var4 = var1.nextInt(4);
		int var5 = var1.nextInt(3);
		int var6 = var1.nextBoolean() ? 1 : 0;
		return new int[]{var4, var5, var6, var3};
	}

	public static String formatDreamWorldDesc(int var0, int var1, int var2, int var3) {
		String var4 = var0 == 0 ? "Inland" : (var0 == 2 ? "Floating" : (var0 == 3 ? "Flat" : "Island"));
		String var5 = var1 == 1 ? "Long" : (var1 == 2 ? "Deep" : "Square");
		if(var3 == 3) {
			return "Woods " + var4 + " " + var5;
		} else {
			return var4 + " " + var5;
		}
	}

	public static String normalizeCategory(String var0) {
		if(var0 != null) {
			String var1 = var0.trim().toLowerCase();
			if(CATEGORY_SWEET.equals(var1)) {
				return CATEGORY_SWEET;
			}

			if(CATEGORY_NIGHTMARE.equals(var1)) {
				return CATEGORY_NIGHTMARE;
			}
		}

		return CATEGORY_NORMAL;
	}

	public static String getCategoryLabel(String var0) {
		String var1 = normalizeCategory(var0);
		if(CATEGORY_SWEET.equals(var1)) {
			return "Sweet Dream";
		} else {
			return CATEGORY_NIGHTMARE.equals(var1) ? "Nightmare" : "Normal Dream";
		}
	}

	public static int getLevelTypeForCategory(String var0) {
		String var1 = normalizeCategory(var0);
		if(CATEGORY_SWEET.equals(var1)) {
			return 2;
		} else {
			return CATEGORY_NIGHTMARE.equals(var1) ? 1 : 0;
		}
	}

	// Returns which dream category a cloth color (0..15) biases toward, or null for balanced (Gray=14 or -1).
	public static String getDreamBiasForBedColor(int var0) {
		if(var0 == 0 || var0 == 1 || var0 == 10 || var0 == 13) {
			return CATEGORY_NIGHTMARE;
		} else if(var0 == 2 || var0 == 6 || var0 == 7 || var0 == 8 || var0 == 9 || var0 == 11 || var0 == 12 || var0 == 15) {
			return CATEGORY_SWEET;
		} else if(var0 == 3 || var0 == 4 || var0 == 5) {
			return CATEGORY_NORMAL;
		} else {
			return null;
		}
	}

	// Category roll: 50% Normal, 25% Sweet Dream, 25% Nightmare (neutral / Gray sheep bed)
	public static String rollDreamCategory(Random var0) {
		return rollDreamCategory(var0, -1);
	}

	// Bed-color-biased category roll:
	// - Balanced (Gray / unspecified): 50% Normal, 25% Sweet, 25% Nightmare
	// - Sweet-leaning (Yellow/Cyan/Capri/Ultramarine/Violet/Magenta/Rose/White): 55% Sweet, 35% Normal, 10% Nightmare
	// - Nightmare-leaning (Red/Orange/Purple/Dark Gray): 55% Nightmare, 35% Normal, 10% Sweet
	// - Normal/Woods-leaning (Chartreuse/Green/Spring Green): 70% Normal, 15% Sweet, 15% Nightmare
	public static String rollDreamCategory(Random var0, int var1) {
		return rollDreamCategory(var0, var1, (BedShrineProfile)null);
	}

	public static String rollDreamCategory(Random var0, int var1, BedShrineProfile var2) {
		String var3 = getDreamBiasForBedColor(var1);
		int var4 = 50;
		int var5 = 25;
		int var6 = 25;
		if(CATEGORY_SWEET.equals(var3)) {
			var4 = 35;
			var5 = 55;
			var6 = 10;
		} else if(CATEGORY_NIGHTMARE.equals(var3)) {
			var4 = 35;
			var5 = 10;
			var6 = 55;
		} else if(CATEGORY_NORMAL.equals(var3)) {
			var4 = 70;
			var5 = 15;
			var6 = 15;
		}

		if(var2 != null) {
			var5 += var2.getSweetBonusPct();
			var6 += var2.getNightmareBonusPct();
		}

		int var7 = var4 + var5 + var6;
		int var8 = var0.nextInt(var7);
		if(var8 < var4) {
			return CATEGORY_NORMAL;
		} else {
			return var8 < var4 + var5 ? CATEGORY_SWEET : CATEGORY_NIGHTMARE;
		}
	}

	// Weighted pick: each existing dream in the category has weight = score * memoryMultiplier;
	// brand-new dream (returned as null) has weight = sum(raw existing scores) + 1.
	public static DreamEntry pickWeightedDreamOrNew(List var0, Random var1) {
		return pickWeightedDreamOrNew(var0, var1, (BedShrineProfile)null);
	}

	public static DreamEntry pickWeightedDreamOrNew(List var0, Random var1, BedShrineProfile var2) {
		int var12 = var2 != null ? var2.getMemoryMultiplier() : 1;
		int var13 = 0;
		int var14 = 0;

		for(int var3 = 0; var3 < var0.size(); ++var3) {
			DreamEntry var4 = (DreamEntry)var0.get(var3);
			int var5 = var4.score > 0 ? var4.score : 1;
			var13 += var5;
			var14 += var5 * var12;
		}

		int var8 = var13 + 1;
		int var9 = var14 + var8;
		int var6 = var1.nextInt(var9);

		for(int var7 = 0; var7 < var0.size(); ++var7) {
			DreamEntry var10 = (DreamEntry)var0.get(var7);
			int var11 = (var10.score > 0 ? var10.score : 1) * var12;
			if(var6 < var11) {
				return var10;
			}

			var6 -= var11;
		}

		return null;
	}

	public static File getSavesRoot(File var0) {
		File var1 = new File(var0, SAVES_DIR_NAME);
		if(!var1.exists()) {
			var1.mkdirs();
		}

		return var1;
	}

	public static File getSaveFile(File var0) {
		return new File(getSavesRoot(var0), SAVE_FILE_NAME);
	}

	public static File getScreenshotFile(File var0) {
		return new File(getSavesRoot(var0), SCREENSHOT_FILE_NAME);
	}

	public static File getDreamsRootDir(File var0) {
		File var1 = new File(getSavesRoot(var0), DREAMS_DIR_NAME);
		if(!var1.exists()) {
			var1.mkdirs();
		}

		return var1;
	}

	public static File createNextDreamDir(File var0, String var1) {
		File var2 = getDreamsRootDir(var0);
		String var3 = var1 != null && var1.length() > 0 ? var1 : "dream";
		String var4 = (new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss")).format(new Date());
		File var5 = new File(var2, var3 + "_" + var4);
		int var6 = 2;

		while(var5.exists()) {
			var5 = new File(var2, var3 + "_" + var4 + "_" + var6);
			++var6;
		}

		var5.mkdirs();
		return var5;
	}

	public static void writeDreamMeta(File var0, String var1, int var2, String var3) throws IOException {
		writeDreamMeta(var0, var1, var2, var3, "", "", "", 0L);
	}

	public static void writeDreamMeta(File var0, String var1, int var2, String var3, String var4) throws IOException {
		writeDreamMeta(var0, var1, var2, var3, var4, "", "", 0L);
	}

	public static void writeDreamMeta(File var0, String var1, int var2, String var3, String var4, String var5) throws IOException {
		writeDreamMeta(var0, var1, var2, var3, var4, var5, "", 0L);
	}

	public static void writeDreamMeta(File var0, String var1, int var2, String var3, String var4, String var5, String var6, long var7) throws IOException {
		writeDreamMeta(var0, var1, var2, var3, var4, var5, var6, var7, false, "", 0);
	}

	public static void writeDreamMeta(File var0, String var1, int var2, String var3, String var4, String var5, String var6, long var7, boolean var9Pin, String var10Bed, int var11Deep) throws IOException {
		if(var0 != null) {
			if(!var0.exists()) {
				var0.mkdirs();
			}

			File var9 = new File(var0, DREAM_META_FILE_NAME + ".tmp");
			File var10 = new File(var0, DREAM_META_FILE_NAME);
			OutputStreamWriter var11 = new OutputStreamWriter(new FileOutputStream(var9), "UTF-8");

			try {
				var11.write("category=" + normalizeCategory(var1) + "\n");
				var11.write("score=" + (var2 > 0 ? var2 : 1) + "\n");
				var11.write("origin=" + (var3 != null && var3.length() > 0 ? var3 : ORIGIN_DREAM) + "\n");
				if(var4 != null && var4.trim().length() > 0) {
					var11.write("desc=" + var4.trim() + "\n");
				}

				if(var5 != null && var5.trim().length() > 0) {
					var11.write("name=" + var5.trim() + "\n");
				}

				if(var6 != null && var6.trim().length() > 0) {
					var11.write("size=" + var6.trim() + "\n");
				}

				if(var7 > 0L) {
					var11.write("playtime=" + var7 + "\n");
				}

				if(var9Pin) {
					var11.write("pinned=1\n");
				}

				if(var10Bed != null && var10Bed.trim().length() > 0) {
					var11.write("bed=" + var10Bed.trim() + "\n");
				}

				if(var11Deep > 0) {
					var11.write("deepest=" + var11Deep + "\n");
				}
			} finally {
				var11.close();
			}

			replaceFileAtomically(var9, var10);
		}

	}

	public static boolean renameDreamEntry(DreamEntry var0, String var1) {
		if(var0 != null && !var0.isWakingWorld && !ORIGIN_LEGACY.equals(var0.origin) && var0.folder != null) {
			String var2 = var1 != null ? var1.trim() : "";
			if(var2.length() > 28) {
				var2 = var2.substring(0, 28);
			}

			DreamEntry var3 = readDreamFolderEntry(var0.folder, var0.origin);
			var0.customName = var2;
			int var5 = var3 != null ? var3.score : var0.score;
			String var6 = var3 != null && var3.worldSizeLabel.length() > 0 ? var3.worldSizeLabel : var0.worldSizeLabel;
			long var7 = var3 != null ? Math.max(var3.playTimeTicks, var0.playTimeTicks) : var0.playTimeTicks;
			boolean var9 = var3 != null ? var3.pinned : var0.pinned;
			String var10 = var3 != null && var3.bedColorLabel.length() > 0 ? var3.bedColorLabel : var0.bedColorLabel;
			int var11 = var3 != null ? Math.max(var3.deepestLayer, var0.deepestLayer) : var0.deepestLayer;

			try {
				writeDreamMeta(var0.folder, var0.category, var5, var0.origin, var0.worldDesc, var0.customName, var6, var7, var9, var10, var11);
				return true;
			} catch (IOException var4) {
				var4.printStackTrace();
				return false;
			}
		} else {
			return false;
		}
	}

	public static boolean toggleDreamPin(DreamEntry var0) {
		if(var0 != null && !var0.isWakingWorld && !ORIGIN_LEGACY.equals(var0.origin) && var0.folder != null) {
			DreamEntry var1 = readDreamFolderEntry(var0.folder, var0.origin);
			var0.pinned = !var0.pinned;
			int var3 = var1 != null ? var1.score : var0.score;
			String var4 = var1 != null && var1.customName.length() > 0 ? var1.customName : var0.customName;
			String var5 = var1 != null && var1.worldSizeLabel.length() > 0 ? var1.worldSizeLabel : var0.worldSizeLabel;
			long var6 = var1 != null ? Math.max(var1.playTimeTicks, var0.playTimeTicks) : var0.playTimeTicks;
			String var8 = var1 != null && var1.bedColorLabel.length() > 0 ? var1.bedColorLabel : var0.bedColorLabel;
			int var9 = var1 != null ? Math.max(var1.deepestLayer, var0.deepestLayer) : var0.deepestLayer;

			try {
				writeDreamMeta(var0.folder, var0.category, var3, var0.origin, var0.worldDesc, var4, var5, var6, var0.pinned, var8, var9);
				return true;
			} catch (IOException var2) {
				var2.printStackTrace();
				return false;
			}
		} else {
			return false;
		}
	}

	public static void updateDreamStatsForFolder(File var0, String var1, String var2, String var3, String var4, long var5) {
		updateDreamStatsForFolder(var0, var1, var2, var3, var4, var5, "", 0);
	}

	public static void updateDreamStatsForFolder(File var0, String var1, String var2, String var3, String var4, long var5, String var18Bed, int var19Deep) {
		if(var0 != null) {
			DreamEntry var7 = readDreamFolderEntry(var0, var2);
			int var8 = var7 != null ? var7.score : 1;
			String var9 = var7 != null ? var7.category : var1;
			String var10 = var7 != null ? var7.origin : var2;
			String var11 = var7 != null && var7.worldDesc.length() > 0 ? var7.worldDesc : var3;
			String var12 = var7 != null ? var7.customName : "";
			String var13 = var4 != null && var4.length() > 0 ? var4 : (var7 != null ? var7.worldSizeLabel : "");
			long var14 = var7 != null ? Math.max(var7.playTimeTicks, var5) : Math.max(0L, var5);
			boolean var15 = var7 != null && var7.pinned;
			String var16 = var7 != null && var7.bedColorLabel.length() > 0 ? var7.bedColorLabel : (var18Bed != null ? var18Bed : "");
			int var20 = Math.max(var7 != null ? var7.deepestLayer : 0, var19Deep);

			try {
				writeDreamMeta(var0, var9, var8, var10, var11, var12, var13, var14, var15, var16, var20);
			} catch (IOException var17) {
				var17.printStackTrace();
			}
		}

	}

	public static boolean hasSeenFirstDreamTip(File var0) {
		if(var0 == null) {
			return true;
		} else {
			File var1 = new File(new File(var0, SAVES_DIR_NAME), FIRST_DREAM_MARKER_NAME);
			return var1.exists();
		}
	}

	public static void markFirstDreamTipSeen(File var0) {
		if(var0 != null) {
			try {
				File var1 = new File(getSavesRoot(var0), FIRST_DREAM_MARKER_NAME);
				if(!var1.exists()) {
					FileOutputStream var2 = new FileOutputStream(var1);
					var2.write(49);
					var2.close();
				}
			} catch (IOException var3) {
			}
		}

	}

	public static int incrementDreamScore(DreamEntry var0) {
		if(var0 == null || var0.isWakingWorld || var0.folder == null) {
			return 1;
		} else {
			++var0.score;

			try {
				writeDreamMeta(var0.folder, var0.category, var0.score, var0.origin, var0.worldDesc, var0.customName, var0.worldSizeLabel, var0.playTimeTicks, var0.pinned, var0.bedColorLabel, var0.deepestLayer);
			} catch (IOException var2) {
				var2.printStackTrace();
			}

			return var0.score;
		}
	}

	public static int incrementDreamScoreForFolder(File var0, String var1, String var2, String var3) {
		return incrementDreamScoreForFolder(var0, var1, var2, var3, 0);
	}

	public static int incrementDreamScoreForFolder(File var0, String var1, String var2, String var3, int var14Depth) {
		if(var0 == null) {
			return 1;
		} else {
			DreamEntry var4 = readDreamFolderEntry(var0, var2);
			int var5 = (var4 != null ? var4.score : 1) + 1;
			String var6 = var4 != null ? var4.category : var1;
			String var7 = var4 != null ? var4.origin : var2;
			String var8 = var4 != null && var4.worldDesc.length() > 0 ? var4.worldDesc : var3;
			String var9 = var4 != null ? var4.customName : "";
			String var12 = var4 != null ? var4.worldSizeLabel : "";
			long var13 = var4 != null ? var4.playTimeTicks : 0L;
			boolean var15 = var4 != null && var4.pinned;
			String var16 = var4 != null ? var4.bedColorLabel : "";
			int var17 = Math.max(var4 != null ? var4.deepestLayer : 0, var14Depth);

			try {
				writeDreamMeta(var0, var6, var5, var7, var8, var9, var12, var13, var15, var16, var17);
			} catch (IOException var11) {
				var11.printStackTrace();
			}

			return var5;
		}
	}

	public static List listDreamableEntriesByCategory(File var0, String var1) {
		String var2 = normalizeCategory(var1);
		List var3 = listAllSavedDreamEntries(var0);
		ArrayList var4 = new ArrayList();

		for(int var5 = 0; var5 < var3.size(); ++var5) {
			DreamEntry var6 = (DreamEntry)var3.get(var5);
			if(!var6.isWakingWorld && var6.hasSaveFile() && var2.equals(var6.category)) {
				var4.add(var6);
			}
		}

		return var4;
	}

	public static List listDayDreamEntries(File var0) {
		return listDayDreamEntries(var0, false, (String)null);
	}

	public static List listDayDreamEntries(File var0, boolean var1) {
		return listDayDreamEntries(var0, var1, (String)null);
	}

	public static List listDayDreamEntries(File var0, final boolean var1, String var2Filter) {
		ArrayList var2 = new ArrayList();
		if(var0 == null) {
			return var2;
		} else {
			boolean var19 = var2Filter != null && FILTER_PINNED.equalsIgnoreCase(var2Filter.trim());
			String var14 = !var19 && var2Filter != null && var2Filter.trim().length() > 0 ? normalizeCategory(var2Filter) : null;
			File var3 = new File(var0, SAVES_DIR_NAME);
			// 1. Active waking island first (only when showing All)
			if(var14 == null && !var19) {
				File var4 = new File(var3, SAVE_FILE_NAME);
				File var5 = new File(var3, SCREENSHOT_FILE_NAME);
				boolean var6 = var4.exists() && var4.isFile() && var4.length() > 0L;
				boolean var7 = var5.exists() && var5.isFile() && var5.length() > 0L;
				if(var6 || var7) {
					File var8 = var7 ? var5 : null;
					String var9 = var6 ? formatScreenshotLabel(var4) : (var7 ? formatScreenshotLabel(var5) : "");
					JournalStats var18 = readJournalStats(var0);
					var2.add(new DreamEntry(true, CATEGORY_NORMAL, ORIGIN_WAKING, 1, "", "", "256x256x64", var18.wakingPlayTimeTicks, false, "", 0, var3, var6 ? var4 : null, var8, (File)null, var9));
				}
			}

			// 2. All saved dreamable worlds (optionally filtered by category or pinned, sorted by Recent or Most Dreamt)
			List var12 = listAllSavedDreamEntries(var0);
			if(var19 || var14 != null) {
				ArrayList var15 = new ArrayList();

				for(int var16 = 0; var16 < var12.size(); ++var16) {
					DreamEntry var17 = (DreamEntry)var12.get(var16);
					if(var19 ? var17.pinned : var14.equals(var17.category)) {
						var15.add(var17);
					}
				}

				var12 = var15;
			}

			if(var1) {
				Collections.sort(var12, new Comparator() {
					public int compare(Object var1x, Object var2x) {
						DreamEntry var3x = (DreamEntry)var1x;
						DreamEntry var4x = (DreamEntry)var2x;
						if(var3x.score != var4x.score) {
							return var4x.score > var3x.score ? 1 : -1;
						} else {
							long var5x = var3x.saveFile != null ? var3x.saveFile.lastModified() : var3x.folder.lastModified();
							long var7x = var4x.saveFile != null ? var4x.saveFile.lastModified() : var4x.folder.lastModified();
							if(var5x != var7x) {
								return var7x > var5x ? 1 : -1;
							} else {
								return var4x.folder.getName().compareToIgnoreCase(var3x.folder.getName());
							}
						}
					}
				});
			}

			var2.addAll(var12);

			// 3. Legacy v1.0.0 PNG-only memorials in previous-worlds/ (only when showing All)
			if(var14 == null && !var19) {
				List var10 = listPreviousWorldScreenshots(var0);

				for(int var11 = 0; var11 < var10.size(); ++var11) {
					File var13 = (File)var10.get(var11);
					var2.add(new DreamEntry(false, CATEGORY_NORMAL, ORIGIN_LEGACY, 1, "", "", "", 0L, false, "", 0, var13.getParentFile(), (File)null, var13, (File)null, formatScreenshotLabel(var13)));
				}
			}

			return var2;
		}
	}

	public static List listAllSavedDreamEntries(File var0) {
		ArrayList var1 = new ArrayList();
		if(var0 == null) {
			return var1;
		} else {
			File var2 = new File(var0, SAVES_DIR_NAME);
			collectDreamFolders(new File(var2, DREAMS_DIR_NAME), ORIGIN_DREAM, var1);
			// Backwards compatibility with v1.0.1 archive/ folders
			collectDreamFolders(new File(var2, LEGACY_ARCHIVE_DIR_NAME), ORIGIN_DREAM, var1);
			Collections.sort(var1, new Comparator() {
				public int compare(Object var1, Object var2) {
					DreamEntry var3 = (DreamEntry)var1;
					DreamEntry var4 = (DreamEntry)var2;
					long var5 = var3.saveFile != null ? var3.saveFile.lastModified() : var3.folder.lastModified();
					long var7 = var4.saveFile != null ? var4.saveFile.lastModified() : var4.folder.lastModified();
					if(var5 != var7) {
						return var7 > var5 ? 1 : -1;
					} else {
						return var4.folder.getName().compareToIgnoreCase(var3.folder.getName());
					}
				}
			});
			return var1;
		}
	}

	private static void collectDreamFolders(File var0, String var1, List var2) {
		if(var0 != null && var0.exists() && var0.isDirectory()) {
			File[] var3 = var0.listFiles();
			if(var3 != null) {
				for(int var4 = 0; var4 < var3.length; ++var4) {
					File var5 = var3[var4];
					if(var5.isDirectory()) {
						DreamEntry var6 = readDreamFolderEntry(var5, var1);
						if(var6 != null) {
							var2.add(var6);
						}
					}
				}
			}
		}

	}

	private static DreamEntry readDreamFolderEntry(File var0, String var1) {
		File var2 = new File(var0, DREAM_SAVE_FILE_NAME);
		boolean var3 = var2.exists() && var2.isFile() && var2.length() > 0L;
		File var4 = findSingleScreenshotInDir(var0);
		if(!var3 && var4 == null) {
			return null;
		} else {
			String var5 = CATEGORY_NORMAL;
			int var6 = 1;
			String var7 = var1;
			String var15 = "";
			String var16 = "";
			String var17 = "";
			long var18 = 0L;
			boolean var23 = false;
			String var24 = "";
			int var25 = 0;
			File var8 = new File(var0, DREAM_META_FILE_NAME);
			if(var8.exists() && var8.isFile()) {
				try {
					BufferedReader var9 = new BufferedReader(new InputStreamReader(new FileInputStream(var8), "UTF-8"));

					try {
						String var10;
						while((var10 = var9.readLine()) != null) {
							int var11 = var10.indexOf(61);
							if(var11 > 0) {
								String var12 = var10.substring(0, var11).trim().toLowerCase();
								String var13 = var10.substring(var11 + 1).trim();
								if("category".equals(var12)) {
									var5 = normalizeCategory(var13);
								} else if("score".equals(var12)) {
									try {
										int var14 = Integer.parseInt(var13);
										if(var14 > 0) {
											var6 = var14;
										}
									} catch (NumberFormatException var19) {
									}
								} else if("origin".equals(var12) && var13.length() > 0) {
									var7 = var13.toLowerCase();
								} else if("desc".equals(var12)) {
									var15 = var13;
								} else if("name".equals(var12)) {
									var16 = var13;
								} else if("size".equals(var12)) {
									var17 = var13;
								} else if("playtime".equals(var12)) {
									try {
										long var22 = Long.parseLong(var13);
										if(var22 > 0L) {
											var18 = var22;
										}
									} catch (NumberFormatException var20) {
									}
								} else if("pinned".equals(var12)) {
									var23 = "1".equals(var13) || "true".equalsIgnoreCase(var13);
								} else if("bed".equals(var12)) {
									var24 = var13;
								} else if("deepest".equals(var12)) {
									try {
										int var26 = Integer.parseInt(var13);
										if(var26 > 0) {
											var25 = var26;
										}
									} catch (NumberFormatException var27) {
									}
								}
							}
						}
					} finally {
						var9.close();
					}
				} catch (IOException var21) {
				}
			}

			return new DreamEntry(false, var5, var7, var6, var15, var16, var17, var18, var23, var24, var25, var0, var3 ? var2 : null, var4, var8, formatFolderLabel(var0));
		}
	}

	private static File findSingleScreenshotInDir(File var0) {
		File var1 = new File(var0, DREAM_MAP_FILE_NAME);
		if(var1.exists() && var1.isFile() && var1.length() > 0L) {
			return var1;
		} else {
			// Fallback for legacy v1.0.1 archive folders: pick the latest PNG
			File[] var2 = var0.listFiles();
			File var3 = null;
			if(var2 != null) {
				for(int var4 = 0; var4 < var2.length; ++var4) {
					File var5 = var2[var4];
					if(var5.isFile() && var5.length() > 0L && var5.getName().toLowerCase().endsWith(".png")) {
						if(var3 == null || var5.getName().compareToIgnoreCase(var3.getName()) > 0) {
							var3 = var5;
						}
					}
				}
			}

			return var3;
		}
	}

	public static File getHistoryDir(File var0) {
		File var1 = new File(getSavesRoot(var0), HISTORY_DIR_NAME);
		if(!var1.exists()) {
			var1.mkdirs();
		}

		return var1;
	}

	public static File getNextPreviousWorldScreenshotFile(File var0) {
		File var1 = getHistoryDir(var0);
		String var2 = (new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss")).format(new Date());
		File var3 = new File(var1, "world_" + var2 + ".png");
		int var4 = 2;

		while(var3.exists()) {
			var3 = new File(var1, "world_" + var2 + "_" + var4 + ".png");
			++var4;
		}

		return var3;
	}

	public static File archiveExistingScreenshotIfPresent(File var0) throws IOException {
		File var1 = getScreenshotFile(var0);
		if(var1.exists() && var1.isFile() && var1.length() > 0L) {
			File var2 = getNextPreviousWorldScreenshotFile(var0);
			copyFile(var1, var2);
			return var2;
		} else {
			return null;
		}
	}

	public static List listPreviousWorldScreenshots(File var0) {
		ArrayList var1 = new ArrayList();
		if(var0 == null) {
			return var1;
		} else {
			File var2 = new File(new File(var0, SAVES_DIR_NAME), HISTORY_DIR_NAME);
			if(var2.exists() && var2.isDirectory()) {
				File[] var3 = var2.listFiles();
				if(var3 != null) {
					for(int var4 = 0; var4 < var3.length; ++var4) {
						File var5 = var3[var4];
						if(var5.isFile() && var5.getName().toLowerCase().endsWith(".png") && var5.length() > 0L) {
							var1.add(var5);
						}
					}
				}
			}

			Collections.sort(var1, new Comparator() {
				public int compare(Object var1, Object var2) {
					File var3 = (File)var1;
					File var4 = (File)var2;
					if(var3.lastModified() != var4.lastModified()) {
						return var4.lastModified() > var3.lastModified() ? 1 : -1;
					} else {
						return var4.getName().compareToIgnoreCase(var3.getName());
					}
				}
			});
			return var1;
		}
	}

	private static String formatFolderLabel(File var0) {
		if(var0 == null) {
			return "";
		} else {
			String var1 = var0.getName();
			int var2 = var1.indexOf(95);
			if(var2 >= 0 && var1.length() >= var2 + 17) {
				String var3 = var1.substring(var2 + 1, var2 + 11);
				String var4 = var1.substring(var2 + 12, var2 + 17).replace('-', ':');
				return var3 + " " + var4;
			} else {
				return (new SimpleDateFormat("yyyy-MM-dd HH:mm")).format(new Date(var0.lastModified()));
			}
		}
	}

	public static String formatScreenshotLabel(File var0) {
		if(var0 == null) {
			return "";
		} else {
			return (new SimpleDateFormat("yyyy-MM-dd HH:mm")).format(new Date(var0.lastModified()));
		}
	}

	public static boolean hasWorldSave(File var0) {
		if(var0 == null) {
			return false;
		} else {
			File var1 = getSaveFile(var0);
			return var1.exists() && var1.isFile() && var1.length() > 0L;
		}
	}

	public static File saveWorldToFile(World var0, File var1, LevelLoader var2) throws IOException {
		File var3 = var1.getParentFile();
		if(var3 != null && !var3.exists()) {
			var3.mkdirs();
		}

		File var4 = new File(var3, var1.getName() + ".tmp");
		FileOutputStream var5 = new FileOutputStream(var4);

		try {
			var2.save(var0, var5);
		} finally {
			try {
				var5.close();
			} catch (IOException var10) {
			}
		}

		replaceFileAtomically(var4, var1);
		return var1;
	}

	public static File saveSingleWorld(File var0, World var1, LevelLoader var2) throws IOException {
		File var3 = getSavesRoot(var0);
		if(var1.name == null || var1.name.trim().length() == 0) {
			var1.name = "Inbedev World";
		}

		var1.saveFolderName = SAVES_DIR_NAME;
		File var4 = new File(var3, SAVE_FILE_NAME + ".tmp");
		File var5 = new File(var3, SAVE_FILE_NAME);
		FileOutputStream var6 = new FileOutputStream(var4);

		try {
			var2.save(var1, var6);
		} finally {
			try {
				var6.close();
			} catch (IOException var11) {
			}
		}

		// Keep strictly one active waking world while preserving dreams/ and legacy archive/ + previous-worlds/
		File[] var7 = var3.listFiles();
		if(var7 != null) {
			for(int var8 = 0; var8 < var7.length; ++var8) {
				File var9 = var7[var8];
				String var10 = var9.getName();
				if(!var9.equals(var4) && !var10.equals(SCREENSHOT_FILE_NAME) && !var10.equals(WAKING_META_FILE_NAME) && !var10.equals(DREAMS_DIR_NAME) && !var10.equals(FIRST_DREAM_MARKER_NAME) && !var10.equals(LEGACY_ARCHIVE_DIR_NAME) && !var10.equals(HISTORY_DIR_NAME)) {
					deleteRecursive(var9);
				}
			}
		}

		replaceFileAtomically(var4, var5);
		return var5;
	}

	public static boolean openInFileManager(File var0) {
		if(var0 == null || !var0.exists()) {
			return false;
		} else {
			String var1 = System.getProperty("os.name", "").toLowerCase();

			try {
				if(var1.indexOf("win") >= 0) {
					if(var0.isFile()) {
						Runtime.getRuntime().exec(new String[]{"explorer.exe", "/select," + var0.getAbsolutePath()});
					} else {
						Runtime.getRuntime().exec(new String[]{"explorer.exe", var0.getAbsolutePath()});
					}

					return true;
				}

				if(var1.indexOf("mac") >= 0) {
					if(var0.isFile()) {
						Runtime.getRuntime().exec(new String[]{"open", "-R", var0.getAbsolutePath()});
					} else {
						Runtime.getRuntime().exec(new String[]{"open", var0.getAbsolutePath()});
					}

					return true;
				}
			} catch (Exception var4) {
			}

			File var2 = var0.isDirectory() ? var0 : var0.getParentFile();

			try {
				if(var2 != null && Desktop.isDesktopSupported()) {
					Desktop.getDesktop().open(var2);
					return true;
				}
			} catch (Exception var5) {
			}

			try {
				if(var2 != null) {
					Runtime.getRuntime().exec(new String[]{"xdg-open", var2.getAbsolutePath()});
					return true;
				}
			} catch (Exception var3) {
			}

			return false;
		}
	}

	public static void replaceFileAtomically(File var0, File var1) throws IOException {
		if(var1.exists()) {
			var1.delete();
		}

		if(!var0.renameTo(var1)) {
			copyFile(var0, var1);
			var0.delete();
		}

	}

	public static void copyFile(File var0, File var1) throws IOException {
		FileInputStream var2 = new FileInputStream(var0);
		FileOutputStream var3 = new FileOutputStream(var1);

		try {
			byte[] var4 = new byte[8192];

			int var5;
			while((var5 = var2.read(var4)) >= 0) {
				var3.write(var4, 0, var5);
			}
		} finally {
			var2.close();
			var3.close();
		}

	}

	private static void deleteRecursive(File var0) {
		if(var0.isDirectory()) {
			File[] var1 = var0.listFiles();
			if(var1 != null) {
				for(int var2 = 0; var2 < var1.length; ++var2) {
					deleteRecursive(var1[var2]);
				}
			}
		}

		var0.delete();
	}
}
