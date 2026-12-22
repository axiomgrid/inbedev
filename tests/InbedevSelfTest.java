import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.InbedevSaveManager;
import net.minecraft.game.entity.monster.EntityZombie;
import net.minecraft.game.entity.player.EntityPlayer;
import net.minecraft.game.item.Item;
import net.minecraft.game.item.ItemStack;
import net.minecraft.game.item.recipe.CraftingManager;
import net.minecraft.game.level.LevelLoader;
import net.minecraft.game.level.World;
import net.minecraft.game.level.block.Block;
import net.minecraft.game.level.block.BlockBed;
import util.IProgressUpdate;

public class InbedevSelfTest {
	static class TestPlayer extends EntityPlayer {
		List messages = new ArrayList();
		int sleepGuiOpens = 0;
		int nightCaptureCallbacks = 0;
		boolean nightCallbackWasNighttime = false;
		int wakeUpCompletedCount = 0;
		int wakeUpEarlyCount = 0;
		File gameDir;

		TestPlayer(World w, File dir) {
			super(w);
			this.gameDir = dir;
		}

		public void addChatMessage(String msg) {
			this.messages.add(msg);
		}

		public void onSleepGuiOpen() {
			++this.sleepGuiOpens;
		}

		public void onBeforeAdvanceToMorning() {
			++this.nightCaptureCallbacks;
			this.nightCallbackWasNighttime = this.worldObj.isNighttime();
		}

		public void onWakeUpFromSleep(boolean completed) {
			if(completed) {
				++this.wakeUpCompletedCount;
				try {
					InbedevSaveManager.saveSingleWorld(this.gameDir, this.worldObj, new LevelLoader((IProgressUpdate)null) {});
				} catch (Exception e) {
					throw new RuntimeException(e);
				}
			} else {
				++this.wakeUpEarlyCount;
			}
		}
	}

	private static void check(boolean cond, String msg) {
		if(!cond) {
			throw new AssertionError("FAILED: " + msg);
		}
	}

	private static World createFlatTestWorld() {
		World w = new World();
		w.waterLevel = 4;
		w.groundLevel = 4;
		w.skyBrightness = 15;
		w.skylightSubtracted = 15;
		byte[] blocks = new byte[32 * 32 * 32];
		for(int x = 1; x < 31; ++x) {
			for(int z = 1; z < 31; ++z) {
				for(int y = 0; y <= 10; ++y) {
					blocks[(y * 32 + z) * 32 + x] = (byte)Block.stone.blockID;
				}
			}
		}
		w.generate(32, 32, 32, blocks, (byte[])null);
		w.name = "Inbedev World";
		w.authorName = "Tester";
		return w;
	}

	private static void deleteRecursive(File f) {
		if(f.isDirectory()) {
			File[] children = f.listFiles();
			if(children != null) {
				for(int i = 0; i < children.length; ++i) {
					deleteRecursive(children[i]);
				}
			}
		}
		f.delete();
	}

	public static void main(String[] args) throws Exception {
		// 1. Block & Item registration
		check(Block.bed != null && Block.bed.blockID == 63, "Block.bed ID should be 63");
		check(Block.bed.getRenderType() == 14, "Block.bed renderType should be 14");
		check(!Block.bed.isOpaqueCube() && !Block.bed.renderAsNormalBlock(), "Block.bed should be non-opaque");
		check(Item.bed != null && Item.bed.shiftedIndex == 322, "Item.bed shiftedIndex should be 322");
		check(Item.bed.getItemStackLimit() == 1, "Item.bed maxStackSize should be 1");
		check(Item.bed.getIconIndex() == 45, "Item.bed iconIndex should be 45");
		System.out.println("[PASS] Bed block & item registration");

		// 2. Crafting recipes
		CraftingManager cm = CraftingManager.getInstance();
		int c = Block.clothGray.blockID;
		int p = Block.planks.blockID;
		ItemStack r1 = cm.findMatchingRecipe(new int[]{c, c, c, p, p, p, -1, -1, -1});
		check(r1 != null && r1.itemID == Item.bed.shiftedIndex && r1.stackSize == 1, "Top-rows gray wool bed recipe");
		ItemStack r2 = cm.findMatchingRecipe(new int[]{-1, -1, -1, c, c, c, p, p, p});
		check(r2 != null && r2.itemID == Item.bed.shiftedIndex && r2.stackSize == 1, "Bottom-rows gray wool bed recipe");
		ItemStack r3 = cm.findMatchingRecipe(new int[]{Block.clothRed.blockID, Block.clothWhite.blockID, Block.clothCyan.blockID, p, p, p, -1, -1, -1});
		check(r3 != null && r3.itemID == Item.bed.shiftedIndex, "Mixed-color cloth bed recipe");
		ItemStack rInvalid = cm.findMatchingRecipe(new int[]{c, c, -1, p, p, p, -1, -1, -1});
		check(rInvalid == null, "Incomplete bed recipe must not match");
		System.out.println("[PASS] Bed crafting recipes (top, bottom, mixed wool, invalid)");

		File tempGameDir = new File("tests/tmp-gamedir");
		deleteRecursive(tempGameDir);
		tempGameDir.mkdirs();
		try {
			// 3. Bed placement (all 4 directions) & linked breaking
			World w = createFlatTestWorld();
			TestPlayer player = new TestPlayer(w, tempGameDir);
			w.spawnEntityInWorld(player);

			float[] yaws = new float[]{0.0F, 90.0F, 180.0F, 270.0F};
			int[][] expectedOffsets = new int[][]{{0, 1}, {-1, 0}, {0, -1}, {1, 0}};
			for(int d = 0; d < 4; ++d) {
				int bx = 10 + d * 4;
				int bz = 14;
				player.rotationYaw = yaws[d];
				ItemStack bedStack = new ItemStack(Item.bed, 1);
				check(!Item.bed.onItemUse(bedStack, w, bx, 10, bz, 2), "Side placement must fail");
				check(Item.bed.onItemUse(bedStack, w, bx, 10, bz, 1), "Top placement dir " + d + " must succeed");
				check(bedStack.stackSize == 0, "Bed stack decremented");
				int hx = bx + expectedOffsets[d][0];
				int hz = bz + expectedOffsets[d][1];
				check(w.getBlockId(bx, 11, bz) == Block.bed.blockID, "Foot placed dir " + d);
				check(w.getBlockId(hx, 11, hz) == Block.bed.blockID, "Head placed dir " + d);
				check(!BlockBed.isBlockHeadOfBed(w.getBlockMetadata(bx, 11, bz)), "Foot meta");
				check(BlockBed.isBlockHeadOfBed(w.getBlockMetadata(hx, 11, hz)), "Head meta");
				check(BlockBed.getDirectionFromMetadata(w.getBlockMetadata(bx, 11, bz)) == d, "Dir meta");
				if(d % 2 == 0) {
					w.setBlockWithNotify(bx, 11, bz, 0);
					check(w.getBlockId(hx, 11, hz) == 0, "Breaking foot removes head");
				} else {
					w.setBlockWithNotify(hx, 11, hz, 0);
					check(w.getBlockId(bx, 11, bz) == 0, "Breaking head removes foot");
				}
			}
			System.out.println("[PASS] Bed placement (all 4 orientations) & linked breaking");

			// 4. Single-world save lifecycle (no save initially -> auto-save on generation -> bed overwrite -> new world overwrite)
			check(!InbedevSaveManager.hasWorldSave(tempGameDir), "No world save initially");
			File savesRoot = InbedevSaveManager.getSavesRoot(tempGameDir);
			// Simulate legacy subfolder to verify single-world cleanup
			File legacySub = new File(savesRoot, "Old World");
			legacySub.mkdirs();
			w.setBlockWithNotify(12, 11, 12, Block.blockGold.blockID);
			InbedevSaveManager.saveSingleWorld(tempGameDir, w, new LevelLoader((IProgressUpdate)null) {});
			check(InbedevSaveManager.hasWorldSave(tempGameDir), "World save exists immediately after creation");
			check(!legacySub.exists(), "Legacy subfolder cleaned up when saving single world");
			check(savesRoot.listFiles().length == 1 && savesRoot.listFiles()[0].getName().equals("save.mclevel"), "Strictly 1 save.mclevel in inbedev-saves/");
			System.out.println("[PASS] Single-world auto-save on generation & cleanup");

			// 5. Sleeping rules & bed save overwrite
			player.rotationYaw = 0.0F;
			check(Item.bed.onItemUse(new ItemStack(Item.bed, 1), w, 15, 10, 15, 1), "Place bed");

			// Too far away
			player.setPositionAndRotation(5.5F, 11.0F, 5.5F, 0.0F, 0.0F);
			w.worldTime = 15600;
			Block.bed.blockActivated(w, 15, 11, 15, player);
			check(!player.isPlayerSleeping(), "Cannot sleep when too far");
			check(player.messages.get(player.messages.size() - 1).toString().contains("too far"), "Too far message");

			// Daytime rejection
			player.setPositionAndRotation(15.5F, 11.0F, 14.5F, 0.0F, 0.0F);
			w.worldTime = 3600;
			check(!w.isNighttime(), "Noon is not nighttime");
			Block.bed.blockActivated(w, 15, 11, 15, player);
			check(!player.isPlayerSleeping(), "Cannot sleep at noon");
			check(player.messages.get(player.messages.size() - 1).toString().contains("only sleep at night"), "Daytime message");

			// Monster nearby rejection
			w.worldTime = 15600;
			w.difficultySetting = 2;
			EntityZombie z = new EntityZombie(w);
			z.setPositionAndRotation(18.5F, 12.0F, 16.5F, 0.0F, 0.0F);
			w.spawnEntityInWorld(z);
			Block.bed.blockActivated(w, 15, 11, 15, player);
			check(!player.isPlayerSleeping(), "Cannot sleep with zombie nearby");
			check(player.messages.get(player.messages.size() - 1).toString().contains("monsters nearby"), "Monsters nearby message");
			z.setEntityDead();
			w.updateEntities();

			// Early wake-up (Leave Bed) -> does NOT advance time or overwrite save
			w.setBlockWithNotify(12, 11, 12, Block.obsidian.blockID);
			Block.bed.blockActivated(w, 15, 11, 15, player);
			check(player.isPlayerSleeping(), "Entered sleep at midnight");
			for(int t = 0; t < 20; ++t) {
				player.onLivingUpdate();
			}
			player.wakeUpPlayer(true, false);
			check(!player.isPlayerSleeping() && player.wakeUpCompletedCount == 0, "Early wake-up does not save");
			check(w.worldTime == 15600, "Time unchanged after Leave Bed");

			// Sleep full 100 ticks -> advances to morning and overwrites save.mclevel
			w.setBlockWithNotify(12, 11, 12, Block.blockDiamond.blockID);
			Block.bed.blockActivated(w, 15, 11, 16, player);
			for(int t = 0; t < 100; ++t) {
				player.onLivingUpdate();
			}
			check(!player.isPlayerSleeping() && player.wakeUpCompletedCount == 1, "Full sleep completed");
			check(player.nightCaptureCallbacks == 1 && player.nightCallbackWasNighttime, "Night screenshot callback fired at nighttime before advancing to morning");
			check(w.worldTime == 0, "Time advanced to morning");

			FileInputStream fis = new FileInputStream(InbedevSaveManager.getSaveFile(tempGameDir));
			World loaded;
			try {
				loaded = (new LevelLoader((IProgressUpdate)null) {}).load(fis);
			} finally {
				fis.close();
			}
			check(loaded.getBlockId(12, 11, 12) == Block.blockDiamond.blockID, "Respawn/reload gets latest wake-up state");
			check(loaded.getBlockId(15, 11, 15) == Block.bed.blockID && loaded.getBlockId(15, 11, 16) == Block.bed.blockID, "Bed preserved");
			System.out.println("[PASS] Night sleeping & bed save overwrite + reload");

			// 6. Generating a new world archives previous world's screenshot and overwrites save
			File curShot = InbedevSaveManager.getScreenshotFile(tempGameDir);
			java.io.FileOutputStream shotOut = new java.io.FileOutputStream(curShot);
			shotOut.write(new byte[]{1, 2, 3, 4});
			shotOut.close();
			File archived1 = InbedevSaveManager.archiveExistingScreenshotIfPresent(tempGameDir);
			check(archived1 != null && archived1.exists() && archived1.getParentFile().getName().equals("previous-worlds"), "Archived previous world screenshot");
			File nextArch = InbedevSaveManager.getNextPreviousWorldScreenshotFile(tempGameDir);
			check(!nextArch.equals(archived1), "Next archived screenshot path is unique");
			List pastShots = InbedevSaveManager.listPreviousWorldScreenshots(tempGameDir);
			check(pastShots.size() == 1 && ((File)pastShots.get(0)).equals(archived1), "listPreviousWorldScreenshots lists archived PNG");
			check(InbedevSaveManager.formatScreenshotLabel(archived1).length() > 0, "formatScreenshotLabel returns timestamp");

			World w2 = createFlatTestWorld();
			w2.setBlockWithNotify(12, 11, 12, Block.brick.blockID);
			InbedevSaveManager.saveSingleWorld(tempGameDir, w2, new LevelLoader((IProgressUpdate)null) {});
			check(archived1.exists(), "previous-worlds archive preserved after saveSingleWorld");
			check(curShot.exists(), "save.png preserved by saveSingleWorld until replaced");
			FileInputStream fis2 = new FileInputStream(InbedevSaveManager.getSaveFile(tempGameDir));
			World loaded2;
			try {
				loaded2 = (new LevelLoader((IProgressUpdate)null) {}).load(fis2);
			} finally {
				fis2.close();
			}
			check(loaded2.getBlockId(12, 11, 12) == Block.brick.blockID, "New world overwrote previous save");
			System.out.println("[PASS] Previous world screenshot archived & preserved across new world overwrite");

			// 7. World border instant death (all 4 horizontal edges + bottom void)
			w.difficultySetting = 0;
			float[][] borderCoords = new float[][]{
				{0.2F, 12.0F, 16.0F},
				{31.8F, 12.0F, 16.0F},
				{16.0F, 12.0F, 0.2F},
				{16.0F, 12.0F, 31.8F},
				{16.0F, -1.0F, 16.0F}
			};
			for(int b = 0; b < borderCoords.length; ++b) {
				TestPlayer bp = new TestPlayer(w, tempGameDir);
				bp.health = 20;
				bp.setPositionAndRotation(borderCoords[b][0], borderCoords[b][1], borderCoords[b][2], 0.0F, 0.0F);
				check(bp.isAtWorldBorder(), "Border case " + b + " detected");
				bp.onLivingUpdate();
				check(bp.health == 0 && bp.diedAtWorldBorder, "Border case " + b + " immediately killed player with diedAtWorldBorder=true");
			}
			TestPlayer safePlayer = new TestPlayer(w, tempGameDir);
			safePlayer.health = 20;
			safePlayer.setPositionAndRotation(16.0F, 12.0F, 16.0F, 0.0F, 0.0F);
			check(!safePlayer.isAtWorldBorder(), "Center of world is not at border");
			safePlayer.onLivingUpdate();
			check(safePlayer.health == 20 && !safePlayer.diedAtWorldBorder, "Player in center stays alive");
			// Normal death keeps diedAtWorldBorder == false (so Game Over shows Respawn only)
			safePlayer.attackEntityFrom(null, 20);
			check(safePlayer.health <= 0 && !safePlayer.diedAtWorldBorder, "Normal death leaves diedAtWorldBorder=false");
			System.out.println("[PASS] World border death (diedAtWorldBorder=true) vs normal death (diedAtWorldBorder=false)");

			// 8. Night/day lighting flush & per-island Archive slideshow + .mclevel preservation
			w.setTimeToNightForScreenshot();
			w.flushAllLighting();
			check(w.worldTime == 15600 && w.skylightSubtracted == 4 && w.isNighttime(), "Night screenshot lighting flushed to skylight 4");
			w.setTimeToMorning();
			w.flushAllLighting();
			check(w.worldTime == 0 && w.skylightSubtracted == 15 && !w.isNighttime(), "Morning lighting flushed to skylight 15");

			File curDir = InbedevSaveManager.getCurrentIslandDir(tempGameDir);
			InbedevSaveManager.clearCurrentIslandSlides(tempGameDir);
			check(InbedevSaveManager.getNextSlideSequence(curDir) == 1, "Fresh current-island starts at sequence 1");
			writeDummyPng(InbedevSaveManager.getSlideFile(curDir, 1, false, false));
			check(InbedevSaveManager.getNextSlideSequence(curDir) == 2, "Sequence increments to 2 after Day 1 shot");
			writeDummyPng(InbedevSaveManager.getSlideFile(curDir, 2, true, false));
			writeDummyPng(InbedevSaveManager.getSlideFile(curDir, 2, false, false));
			check(InbedevSaveManager.getNextSlideSequence(curDir) == 3, "Paired night+day sleep slides share sequence 2, next is 3");

			// Archive the island with its slides + final world.mclevel + final night/day slides
			File archDir = InbedevSaveManager.createNextArchiveIslandDir(tempGameDir);
			InbedevSaveManager.moveCurrentIslandSlidesToArchive(tempGameDir, archDir);
			File archSave = new File(archDir, InbedevSaveManager.ARCHIVE_SAVE_FILE_NAME);
			InbedevSaveManager.saveWorldToFile(w2, archSave, new LevelLoader((IProgressUpdate)null) {});
			int finalSeq = InbedevSaveManager.getNextSlideSequence(archDir);
			check(finalSeq == 3, "Archived island continues sequence at 3 for final shots");
			writeDummyPng(InbedevSaveManager.getSlideFile(archDir, finalSeq, true, true));
			writeDummyPng(InbedevSaveManager.getSlideFile(archDir, finalSeq, false, true));

			// Start a fresh current island with 1 day + 1 sleep pair
			InbedevSaveManager.clearCurrentIslandSlides(tempGameDir);
			writeDummyPng(InbedevSaveManager.getSlideFile(curDir, 1, false, false));
			writeDummyPng(InbedevSaveManager.getSlideFile(curDir, 2, true, false));
			writeDummyPng(InbedevSaveManager.getSlideFile(curDir, 2, false, false));
			InbedevSaveManager.saveSingleWorld(tempGameDir, w, new LevelLoader((IProgressUpdate)null) {});

			List archiveIslands = InbedevSaveManager.listArchiveIslands(tempGameDir);
			check(archiveIslands.size() == 3, "Archive lists Current + Archived + Legacy island (got " + archiveIslands.size() + ")");
			InbedevSaveManager.ArchiveIsland page0 = (InbedevSaveManager.ArchiveIsland)archiveIslands.get(0);
			InbedevSaveManager.ArchiveIsland page1 = (InbedevSaveManager.ArchiveIsland)archiveIslands.get(1);
			InbedevSaveManager.ArchiveIsland page2 = (InbedevSaveManager.ArchiveIsland)archiveIslands.get(2);
			check(page0.isCurrent && page0.hasSaveFile() && page0.dayFrames.size() == 2 && page0.nightFrames.size() == 1, "Page 0 is Current Island with 2 day / 1 night slides and save.mclevel");
			check(!page1.isCurrent && page1.hasSaveFile() && page1.dayFrames.size() == 3 && page1.nightFrames.size() == 2, "Page 1 is Archived Island with 3 day / 2 night slides and world.mclevel");
			check(!page2.isCurrent && !page2.hasSaveFile() && page2.dayFrames.size() == 1 && page2.nightFrames.size() == 0, "Page 2 is Legacy v1.0.0 memorial");
			System.out.println("[PASS] Per-island Archive slideshow, night/day pairing, .mclevel backup & legacy compatibility");
		} finally {
			deleteRecursive(tempGameDir);
		}

		System.out.println("ALL INBEDEV SELF-TESTS PASSED!");
	}

	private static void writeDummyPng(File f) throws Exception {
		java.io.FileOutputStream out = new java.io.FileOutputStream(f);
		out.write(new byte[]{(byte)137, 80, 78, 71, 13, 10, 26, 10});
		out.close();
	}
}
