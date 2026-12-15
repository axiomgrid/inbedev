package net.minecraft.client;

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
	public static final String HISTORY_DIR_NAME = "previous-worlds";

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

		// Keep strictly one world in inbedev-saves/: remove any legacy subfolders or stale .mclevel files
		File[] var7 = var3.listFiles();
		if(var7 != null) {
			for(int var8 = 0; var8 < var7.length; ++var8) {
				File var9 = var7[var8];
				if(!var9.equals(var4) && !var9.getName().equals(SCREENSHOT_FILE_NAME) && !var9.getName().equals(HISTORY_DIR_NAME)) {
					deleteRecursive(var9);
				}
			}
		}

		if(!var4.renameTo(var5)) {
			copyFile(var4, var5);
			var4.delete();
		}

		return var5;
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

	private static void copyFile(File var0, File var1) throws IOException {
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
}
