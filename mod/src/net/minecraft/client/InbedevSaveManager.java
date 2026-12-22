package net.minecraft.client;

import java.awt.Desktop;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import net.minecraft.game.level.LevelLoader;
import net.minecraft.game.level.World;

public final class InbedevSaveManager {
	public static final String SAVES_DIR_NAME = "inbedev-saves";
	public static final String SAVE_FILE_NAME = "save.mclevel";
	public static final String SCREENSHOT_FILE_NAME = "save.png";
	public static final String CURRENT_ISLAND_DIR_NAME = "current-island";
	public static final String ARCHIVE_DIR_NAME = "archive";
	public static final String ARCHIVE_SAVE_FILE_NAME = "world.mclevel";
	public static final String HISTORY_DIR_NAME = "previous-worlds";

	public static final class SlideFrame {
		public final int sequence;
		public final boolean isNight;
		public final File file;
		public final String label;

		public SlideFrame(int var1, boolean var2, File var3, String var4) {
			this.sequence = var1;
			this.isNight = var2;
			this.file = var3;
			this.label = var4;
		}
	}

	public static final class ArchiveIsland {
		public final boolean isCurrent;
		public final String title;
		public final String subtitle;
		public final File folder;
		public final File saveFile;
		public final List dayFrames;
		public final List nightFrames;

		public ArchiveIsland(boolean var1, String var2, String var3, File var4, File var5, List var6, List var7) {
			this.isCurrent = var1;
			this.title = var2;
			this.subtitle = var3;
			this.folder = var4;
			this.saveFile = var5;
			this.dayFrames = var6;
			this.nightFrames = var7;
		}

		public boolean hasSaveFile() {
			return this.saveFile != null && this.saveFile.exists() && this.saveFile.isFile() && this.saveFile.length() > 0L;
		}

		public List getFrames(boolean var1) {
			return var1 ? this.nightFrames : this.dayFrames;
		}

		public int getTotalShots() {
			return this.dayFrames.size() + this.nightFrames.size();
		}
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

	public static File getCurrentIslandDir(File var0) {
		File var1 = new File(getSavesRoot(var0), CURRENT_ISLAND_DIR_NAME);
		if(!var1.exists()) {
			var1.mkdirs();
		}

		return var1;
	}

	public static File getArchiveRootDir(File var0) {
		File var1 = new File(getSavesRoot(var0), ARCHIVE_DIR_NAME);
		if(!var1.exists()) {
			var1.mkdirs();
		}

		return var1;
	}

	public static File getHistoryDir(File var0) {
		File var1 = new File(getSavesRoot(var0), HISTORY_DIR_NAME);
		if(!var1.exists()) {
			var1.mkdirs();
		}

		return var1;
	}

	public static int getNextSlideSequence(File var0) {
		int var1 = 0;
		if(var0 != null && var0.exists() && var0.isDirectory()) {
			File[] var2 = var0.listFiles();
			if(var2 != null) {
				for(int var3 = 0; var3 < var2.length; ++var3) {
					File var4 = var2[var3];
					if(var4.isFile() && var4.getName().toLowerCase().endsWith(".png")) {
						int var5 = parseLeadingSequence(var4.getName());
						if(var5 > var1) {
							var1 = var5;
						}
					}
				}
			}
		}

		return var1 + 1;
	}

	public static File getSlideFile(File var0, int var1, boolean var2, boolean var3) {
		if(!var0.exists()) {
			var0.mkdirs();
		}

		String var4 = pad4(var1);
		String var5 = var4 + (var3 ? "_final" : "") + (var2 ? "_night.png" : "_day.png");
		return new File(var0, var5);
	}

	public static void clearCurrentIslandSlides(File var0) {
		if(var0 != null) {
			File var1 = new File(new File(var0, SAVES_DIR_NAME), CURRENT_ISLAND_DIR_NAME);
			if(var1.exists() && var1.isDirectory()) {
				File[] var2 = var1.listFiles();
				if(var2 != null) {
					for(int var3 = 0; var3 < var2.length; ++var3) {
						deleteRecursive(var2[var3]);
					}
				}
			}
		}

	}

	public static File createNextArchiveIslandDir(File var0) {
		File var1 = getArchiveRootDir(var0);
		String var2 = (new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss")).format(new Date());
		File var3 = new File(var1, "island_" + var2);
		int var4 = 2;

		while(var3.exists()) {
			var3 = new File(var1, "island_" + var2 + "_" + var4);
			++var4;
		}

		var3.mkdirs();
		return var3;
	}

	public static void moveCurrentIslandSlidesToArchive(File var0, File var1) throws IOException {
		if(var0 != null && var1 != null) {
			if(!var1.exists()) {
				var1.mkdirs();
			}

			int var2 = 0;
			File var3 = new File(new File(var0, SAVES_DIR_NAME), CURRENT_ISLAND_DIR_NAME);
			if(var3.exists() && var3.isDirectory()) {
				File[] var4 = var3.listFiles();
				if(var4 != null) {
					for(int var5 = 0; var5 < var4.length; ++var5) {
						File var6 = var4[var5];
						if(var6.isFile() && var6.getName().toLowerCase().endsWith(".png") && var6.length() > 0L) {
							File var7 = new File(var1, var6.getName());
							replaceFileAtomically(var6, var7);
							++var2;
						}
					}
				}
			}

			if(var2 == 0) {
				File var8 = getScreenshotFile(var0);
				if(var8.exists() && var8.isFile() && var8.length() > 0L) {
					copyFile(var8, getSlideFile(var1, 1, false, false));
				}
			}
		}

	}

	public static void copyScreenshotToMainMenuBackground(File var0, File var1) throws IOException {
		if(var0 != null && var1 != null && var0.exists() && var0.isFile() && var0.length() > 0L) {
			File var2 = getSavesRoot(var1);
			File var3 = new File(var2, SCREENSHOT_FILE_NAME + ".tmp");
			File var4 = new File(var2, SCREENSHOT_FILE_NAME);
			copyFile(var0, var3);
			replaceFileAtomically(var3, var4);
		}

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

	public static List listArchiveIslands(File var0) {
		ArrayList var1 = new ArrayList();
		if(var0 == null) {
			return var1;
		} else {
			File var2 = new File(var0, SAVES_DIR_NAME);
			// 1. Current active island first (if a save or current-island screenshots exist)
			File var3 = new File(var2, SAVE_FILE_NAME);
			File var4 = new File(var2, CURRENT_ISLAND_DIR_NAME);
			ArrayList var5 = new ArrayList();
			ArrayList var6 = new ArrayList();
			collectSlidesFromDir(var4, var5, var6);
			boolean var7 = var3.exists() && var3.isFile() && var3.length() > 0L;
			if(var5.isEmpty() && var6.isEmpty()) {
				File var8 = new File(var2, SCREENSHOT_FILE_NAME);
				if(var8.exists() && var8.isFile() && var8.length() > 0L) {
					var5.add(new SlideFrame(1, false, var8, "Current Save"));
				}
			}

			if(var7 || !var5.isEmpty() || !var6.isEmpty()) {
				var1.add(new ArchiveIsland(true, "Current Island", "Active survival world", var2, var7 ? var3 : null, var5, var6));
			}

			// 2. Archived islands in inbedev-saves/archive/ (newest first)
			File var18 = new File(var2, ARCHIVE_DIR_NAME);
			if(var18.exists() && var18.isDirectory()) {
				File[] var9 = var18.listFiles();
				ArrayList var10 = new ArrayList();
				if(var9 != null) {
					for(int var11 = 0; var11 < var9.length; ++var11) {
						if(var9[var11].isDirectory()) {
							var10.add(var9[var11]);
						}
					}
				}

				Collections.sort(var10, new Comparator() {
					public int compare(Object var1, Object var2) {
						File var3 = (File)var1;
						File var4 = (File)var2;
						int var5 = var4.getName().compareToIgnoreCase(var3.getName());
						if(var5 != 0) {
							return var5;
						} else {
							return var4.lastModified() > var3.lastModified() ? 1 : (var4.lastModified() < var3.lastModified() ? -1 : 0);
						}
					}
				});

				for(int var12 = 0; var12 < var10.size(); ++var12) {
					File var13 = (File)var10.get(var12);
					ArrayList var14 = new ArrayList();
					ArrayList var15 = new ArrayList();
					collectSlidesFromDir(var13, var14, var15);
					File var16 = new File(var13, ARCHIVE_SAVE_FILE_NAME);
					boolean var17 = var16.exists() && var16.isFile() && var16.length() > 0L;
					if(var17 || !var14.isEmpty() || !var15.isEmpty()) {
						var1.add(new ArchiveIsland(false, "Abandoned Island", formatArchiveFolderLabel(var13), var13, var17 ? var16 : null, var14, var15));
					}
				}
			}

			// 3. Legacy v1.0.0 single-PNG memorials in inbedev-saves/previous-worlds/
			List var19 = listPreviousWorldScreenshots(var0);

			for(int var20 = 0; var20 < var19.size(); ++var20) {
				File var21 = (File)var19.get(var20);
				ArrayList var22 = new ArrayList();
				var22.add(new SlideFrame(1, false, var21, "Final Map"));
				var1.add(new ArchiveIsland(false, "Abandoned Island (Legacy)", formatScreenshotLabel(var21), var21.getParentFile(), (File)null, var22, new ArrayList()));
			}

			return var1;
		}
	}

	private static void collectSlidesFromDir(File var0, List var1, List var2) {
		if(var0 != null && var0.exists() && var0.isDirectory()) {
			File[] var3 = var0.listFiles();
			if(var3 != null) {
				for(int var4 = 0; var4 < var3.length; ++var4) {
					File var5 = var3[var4];
					if(var5.isFile() && var5.length() > 0L) {
						String var6 = var5.getName().toLowerCase();
						if(var6.endsWith(".png")) {
							int var7 = parseLeadingSequence(var6);
							boolean var8 = var6.indexOf("_night") >= 0;
							boolean var9 = var6.indexOf("_final") >= 0;
							String var10;
							if(var9) {
								var10 = var8 ? "Final (Night)" : "Final (Day)";
							} else if(var7 <= 1 && !var8) {
								var10 = "World Created";
							} else {
								int var11 = var7 > 1 ? var7 - 1 : 1;
								var10 = "Sleep #" + var11 + (var8 ? " (Night)" : " (Day)");
							}

							SlideFrame var12 = new SlideFrame(var7 > 0 ? var7 : 1, var8, var5, var10);
							if(var8) {
								var2.add(var12);
							} else {
								var1.add(var12);
							}
						}
					}
				}
			}

			Comparator var13 = new Comparator() {
				public int compare(Object var1, Object var2) {
					SlideFrame var3 = (SlideFrame)var1;
					SlideFrame var4 = (SlideFrame)var2;
					if(var3.sequence != var4.sequence) {
						return var3.sequence < var4.sequence ? -1 : 1;
					} else {
						return var3.file.getName().compareToIgnoreCase(var4.file.getName());
					}
				}
			};
			Collections.sort(var1, var13);
			Collections.sort(var2, var13);
		}
	}

	private static int parseLeadingSequence(String var0) {
		int var1 = 0;

		int var2;
		for(var2 = 0; var2 < var0.length(); ++var2) {
			char var3 = var0.charAt(var2);
			if(var3 < '0' || var3 > '9') {
				break;
			}

			var1 = var1 * 10 + (var3 - '0');
		}

		return var2 > 0 ? var1 : 0;
	}

	private static String pad4(int var0) {
		if(var0 < 10) {
			return "000" + var0;
		} else if(var0 < 100) {
			return "00" + var0;
		} else {
			return var0 < 1000 ? "0" + var0 : "" + var0;
		}
	}

	private static String formatArchiveFolderLabel(File var0) {
		if(var0 == null) {
			return "";
		} else {
			String var1 = var0.getName();
			if(var1.startsWith("island_") && var1.length() >= 23) {
				String var2 = var1.substring(7, 17);
				String var3 = var1.substring(18, 23).replace('-', ':');
				return var2 + " " + var3;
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

		// Keep strictly one active world while preserving current-island/, archive/, and legacy previous-worlds/
		File[] var7 = var3.listFiles();
		if(var7 != null) {
			for(int var8 = 0; var8 < var7.length; ++var8) {
				File var9 = var7[var8];
				String var10 = var9.getName();
				if(!var9.equals(var4) && !var10.equals(SCREENSHOT_FILE_NAME) && !var10.equals(CURRENT_ISLAND_DIR_NAME) && !var10.equals(ARCHIVE_DIR_NAME) && !var10.equals(HISTORY_DIR_NAME)) {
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
