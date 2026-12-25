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
		int wakeUpCompletedCount = 0;
		int wakeUpEarlyCount = 0;
		int sidewaysDriftCount = 0;
		boolean dreamMode = false;
		File gameDir;

		TestPlayer(World w, File dir) {
			super(w);
			this.gameDir = dir;
		}

		public void addChatMessage(String msg) {
			this.messages.add(msg);
		}

		public boolean canSleepAnytime() {
			return this.dreamMode;
		}

		public void onSleepGuiOpen() {
			++this.sleepGuiOpens;
		}

		public void onDreamSidewaysDrift() {
			++this.sidewaysDriftCount;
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

			// 7. Vanilla waking border (no death, no pushback), bottom void death, and 2.5s outside-border sideways drift in dreams
			w.difficultySetting = 0;
			TestPlayer wakingOutside = new TestPlayer(w, tempGameDir);
			wakingOutside.health = 20;
			wakingOutside.setPositionAndRotation(-1.5F, 12.62F, 16.0F, 0.0F, 0.0F);
			wakingOutside.onLivingUpdate();
			check(wakingOutside.health == 20 && wakingOutside.dreamEdgeTicks == 0, "Waking player outside horizontal border stays alive (vanilla Indev behavior)");

			// Bottom void still kills immediately (kick up in dreams, respawn while awake)
			TestPlayer voidPlayer = new TestPlayer(w, tempGameDir);
			voidPlayer.health = 20;
			voidPlayer.setPositionAndRotation(16.0F, -1.0F, 16.0F, 0.0F, 0.0F);
			voidPlayer.onLivingUpdate();
			check(voidPlayer.health == 0 && voidPlayer.diedAtWorldBorder && !voidPlayer.diedAtHorizontalBorder, "Bottom void kills immediately");

			// Dream horizontal border: inside border does NOT charge; 2.5s (50 ticks) outside border drifts sideways
			TestPlayer dreamEdge = new TestPlayer(w, tempGameDir);
			dreamEdge.dreamMode = true;
			dreamEdge.health = 20;
			dreamEdge.setPositionAndRotation(0.5F, 12.62F, 16.0F, 0.0F, 0.0F);
			dreamEdge.onLivingUpdate();
			check(!dreamEdge.isOutsideHorizontalBorder() && dreamEdge.dreamEdgeTicks == 0, "Standing inside dream border does not start sideways timer");

			for(int t = 0; t < 20; ++t) {
				dreamEdge.setPositionAndRotation(-1.0F, 12.62F, 16.0F, 0.0F, 0.0F);
				dreamEdge.motionX = dreamEdge.motionY = dreamEdge.motionZ = 0.0F;
				dreamEdge.onLivingUpdate();
			}
			check(dreamEdge.dreamEdgeTicks == 20 && dreamEdge.sidewaysDriftCount == 0 && dreamEdge.health == 20, "20 ticks outside border charges dreamEdgeTicks without triggering early");
			// Returning inside border decays ticks
			dreamEdge.setPositionAndRotation(16.0F, 12.62F, 16.0F, 0.0F, 0.0F);
			dreamEdge.motionX = dreamEdge.motionY = dreamEdge.motionZ = 0.0F;
			dreamEdge.onLivingUpdate();
			check(dreamEdge.dreamEdgeTicks == 18, "Returning inside border decays dreamEdgeTicks");
			// 50 ticks outside border triggers sideways drift cleanly
			dreamEdge.dreamEdgeTicks = 0;
			for(int t = 0; t < 50; ++t) {
				dreamEdge.setPositionAndRotation(33.0F, 12.62F, 16.0F, 0.0F, 0.0F);
				dreamEdge.motionX = dreamEdge.motionY = dreamEdge.motionZ = 0.0F;
				dreamEdge.onLivingUpdate();
			}
			check(dreamEdge.sidewaysDriftCount == 1 && dreamEdge.dreamEdgeTicks == 0 && dreamEdge.health == 20, "50 ticks outside border triggers sideways drift without dying");

			TestPlayer safePlayer = new TestPlayer(w, tempGameDir);
			safePlayer.health = 20;
			safePlayer.setPositionAndRotation(16.0F, 12.62F, 16.0F, 0.0F, 0.0F);
			check(!safePlayer.isOutsideHorizontalBorder(), "Center of world is inside border");
			safePlayer.onLivingUpdate();
			check(safePlayer.health == 20, "Player in center stays alive");
			safePlayer.attackEntityFrom(null, 20);
			check(safePlayer.health <= 0 && !safePlayer.diedAtWorldBorder, "Normal death leaves diedAtWorldBorder=false");
			System.out.println("[PASS] Vanilla waking border, bottom void death, and 2.5s outside-border dream sideways drift");

			// 8. Category roll (50/25/25), weighted dream selection (new weight = sum + 1), score persistence & Day Dreams
			java.util.Random rng = new java.util.Random(42L);
			int cNormal = 0, cSweet = 0, cNight = 0;
			for(int i = 0; i < 4000; ++i) {
				String cat = InbedevSaveManager.rollDreamCategory(rng);
				if(InbedevSaveManager.CATEGORY_NORMAL.equals(cat)) ++cNormal;
				else if(InbedevSaveManager.CATEGORY_SWEET.equals(cat)) ++cSweet;
				else if(InbedevSaveManager.CATEGORY_NIGHTMARE.equals(cat)) ++cNight;
			}
			check(cNormal > 1800 && cNormal < 2200, "Normal roll ~50% (got " + cNormal + "/4000)");
			check(cSweet > 850 && cSweet < 1150, "Sweet roll ~25% (got " + cSweet + "/4000)");
			check(cNight > 850 && cNight < 1150, "Nightmare roll ~25% (got " + cNight + "/4000)");

			// Create 2 normal dreams (score 1 and score 4), 1 sweet dream (score 1)
			File normDirA = InbedevSaveManager.createNextDreamDir(tempGameDir, "normal");
			InbedevSaveManager.saveWorldToFile(w2, new File(normDirA, InbedevSaveManager.DREAM_SAVE_FILE_NAME), new LevelLoader((IProgressUpdate)null) {});
			writeDummyPng(new File(normDirA, InbedevSaveManager.DREAM_MAP_FILE_NAME));
			InbedevSaveManager.writeDreamMeta(normDirA, InbedevSaveManager.CATEGORY_NORMAL, 1, InbedevSaveManager.ORIGIN_DREAM);

			File normDirB = InbedevSaveManager.createNextDreamDir(tempGameDir, "normal");
			InbedevSaveManager.saveWorldToFile(w, new File(normDirB, InbedevSaveManager.DREAM_SAVE_FILE_NAME), new LevelLoader((IProgressUpdate)null) {});
			writeDummyPng(new File(normDirB, InbedevSaveManager.DREAM_MAP_FILE_NAME));
			InbedevSaveManager.writeDreamMeta(normDirB, InbedevSaveManager.CATEGORY_NORMAL, 4, InbedevSaveManager.ORIGIN_DREAM);

			File sweetDir = InbedevSaveManager.createNextDreamDir(tempGameDir, "sweet");
			InbedevSaveManager.saveWorldToFile(w, new File(sweetDir, InbedevSaveManager.DREAM_SAVE_FILE_NAME), new LevelLoader((IProgressUpdate)null) {});
			writeDummyPng(new File(sweetDir, InbedevSaveManager.DREAM_MAP_FILE_NAME));
			InbedevSaveManager.writeDreamMeta(sweetDir, InbedevSaveManager.CATEGORY_SWEET, 1, InbedevSaveManager.ORIGIN_DREAM);

			InbedevSaveManager.saveSingleWorld(tempGameDir, w, new LevelLoader((IProgressUpdate)null) {});
			check(normDirA.exists() && normDirB.exists() && sweetDir.exists(), "dreams/ preserved across saveSingleWorld");

			// Category filtering strictly separates categories
			List normDreams = InbedevSaveManager.listDreamableEntriesByCategory(tempGameDir, InbedevSaveManager.CATEGORY_NORMAL);
			List sweetDreams = InbedevSaveManager.listDreamableEntriesByCategory(tempGameDir, InbedevSaveManager.CATEGORY_SWEET);
			List nightDreams = InbedevSaveManager.listDreamableEntriesByCategory(tempGameDir, InbedevSaveManager.CATEGORY_NIGHTMARE);
			check(normDreams.size() == 2, "2 Normal dreams found (got " + normDreams.size() + ")");
			check(sweetDreams.size() == 1, "1 Sweet dream found");
			check(nightDreams.size() == 0, "0 Nightmare dreams found");

			// Empty category always returns null (brand-new dream)
			check(InbedevSaveManager.pickWeightedDreamOrNew(nightDreams, rng) == null, "Empty category always picks brand-new dream");

			// Weighted selection with scores 1 + 4 -> new weight = 6, total = 11 (A: 1/11, B: 4/11, New: 6/11)
			int pickA = 0, pickB = 0, pickNew = 0;
			for(int i = 0; i < 11000; ++i) {
				InbedevSaveManager.DreamEntry picked = InbedevSaveManager.pickWeightedDreamOrNew(normDreams, rng);
				if(picked == null) ++pickNew;
				else if(picked.folder.equals(normDirA)) ++pickA;
				else if(picked.folder.equals(normDirB)) ++pickB;
			}
			check(pickA > 800 && pickA < 1200, "Score 1 dream picked ~1/11 (got " + pickA + "/11000)");
			check(pickB > 3600 && pickB < 4400, "Score 4 dream picked ~4/11 (got " + pickB + "/11000)");
			check(pickNew > 5600 && pickNew < 6400, "Brand-new dream picked ~6/11 (got " + pickNew + "/11000)");

			// Score increment persists to meta.txt
			InbedevSaveManager.DreamEntry sweetEntry = (InbedevSaveManager.DreamEntry)sweetDreams.get(0);
			check(sweetEntry.score == 1, "Initial score is 1");
			int newScore = InbedevSaveManager.incrementDreamScore(sweetEntry);
			check(newScore == 2, "incrementDreamScore returns 2");
			List reloadedSweet = InbedevSaveManager.listDreamableEntriesByCategory(tempGameDir, InbedevSaveManager.CATEGORY_SWEET);
			check(((InbedevSaveManager.DreamEntry)reloadedSweet.get(0)).score == 2, "Incremented score persisted to meta.txt");

			// Day Dreams lists Waking + 3 saved dreams + 1 legacy PNG = 5 entries
			List dayDreams = InbedevSaveManager.listDayDreamEntries(tempGameDir);
			check(dayDreams.size() == 5, "Day Dreams lists Waking + 3 dreams + 1 legacy PNG (got " + dayDreams.size() + ")");
			check(((InbedevSaveManager.DreamEntry)dayDreams.get(0)).isWakingWorld, "First Day Dream is Waking Island");

			// Lighting flush & sleeping anytime in a Paradise dream (skyBrightness = 16)
			World paradise = createFlatTestWorld();
			paradise.skyBrightness = 16;
			paradise.skylightSubtracted = 15;
			paradise.worldTime = 0;
			paradise.flushAllLighting();
			check(!paradise.isNighttime(), "Paradise is perpetual daytime");
			paradise.setBlockWithNotify(15, 11, 15, Block.bed.blockID);
			paradise.setBlockMetadata(15, 11, 15, 0);
			paradise.setBlockWithNotify(15, 11, 16, Block.bed.blockID);
			paradise.setBlockMetadata(15, 11, 16, 8);
			TestPlayer dreamer = new TestPlayer(paradise, tempGameDir);
			dreamer.dreamMode = true;
			dreamer.setPositionAndRotation(15.5F, 12.62F, 14.5F, 0.0F, 0.0F);
			Block.bed.blockActivated(paradise, 15, 11, 16, dreamer);
			check(dreamer.isPlayerSleeping(), "Can sleep anytime inside a Paradise dream");
			for(int t = 0; t < 100; ++t) {
				dreamer.onLivingUpdate();
			}
			check(!dreamer.isPlayerSleeping() && dreamer.wakeUpCompletedCount == 1, "Dream sleep completes after 100 ticks even in Paradise");

			// 9. Uniform dream generation across all layers (all 4 Types, 3 Shapes, Small/Normal, 25% Woods in Normal) + background preloader
			int[] typeCounts = new int[4];
			int[] shapeCounts = new int[3];
			int normWoods = 0;
			for(int i = 0; i < 2000; ++i) {
				int[] p1 = InbedevSaveManager.rollDreamWorldParams(InbedevSaveManager.CATEGORY_NORMAL, rng);
				check(p1[2] == 0 || p1[2] == 1, "Dream size is Small or Normal only");
				check(p1[3] == 0 || p1[3] == 3, "Normal Dream theme is Normal or Woods");
				if(p1[3] == 3) ++normWoods;
				++typeCounts[p1[0]];
				++shapeCounts[p1[1]];

				int[] ps = InbedevSaveManager.rollDreamWorldParams(InbedevSaveManager.CATEGORY_SWEET, rng);
				check(ps[3] == 2, "Sweet Dream is always Paradise");

				int[] pn = InbedevSaveManager.rollDreamWorldParams(InbedevSaveManager.CATEGORY_NIGHTMARE, rng);
				check(pn[3] == 1, "Nightmare is always Hell");
			}
			check(normWoods > 400 && normWoods < 600, "Normal Dreams ~25% Woods (got " + normWoods + "/2000)");
			for(int t = 0; t < 4; ++t) {
				check(typeCounts[t] > 380 && typeCounts[t] < 620, "Dream type " + t + " uniform ~25% (got " + typeCounts[t] + "/2000)");
			}
			for(int s = 0; s < 3; ++s) {
				check(shapeCounts[s] > 550 && shapeCounts[s] < 790, "Dream shape " + s + " uniform ~33% (got " + shapeCounts[s] + "/2000)");
			}
			check(InbedevSaveManager.formatDreamWorldDesc(2, 2, 1, 2).equals("Floating Deep"), "formatDreamWorldDesc formats Floating Deep");
			check(InbedevSaveManager.formatDreamWorldDesc(1, 1, 0, 3).equals("Woods Island Long"), "formatDreamWorldDesc includes Woods prefix");

			// Verify silent preloader generates valid Small dream world with starter-house bed off-thread without loading screen
			net.minecraft.client.InbedevWorldPreloader preloader = new net.minecraft.client.InbedevWorldPreloader((net.minecraft.client.Minecraft)null);
			World preGen = preloader.generateDreamWorldSilent(2, 0, 0, 1, "Nightmare");
			check(preGen != null && preGen.width == 128 && preGen.length == 128 && preGen.height == 64 && preGen.skyBrightness == 7, "Silent preloader generates Floating Hell Small dream");
			check(preGen.getBlockId(preGen.xSpawn + 2, preGen.ySpawn - 1, preGen.zSpawn + 1) == Block.bed.blockID, "Preloaded dream has bed placed inside starter house");

			// 10. v1.0.3: Custom dream naming, Day Dreams sorting by score, reversed Normal Dream sun arc, & first-dream tip marker
			check(InbedevSaveManager.renameDreamEntry(sweetEntry, "Sky Garden"), "renameDreamEntry succeeded");
			int scoreAfterRename = InbedevSaveManager.incrementDreamScoreForFolder(sweetEntry.folder, sweetEntry.category, sweetEntry.origin, sweetEntry.worldDesc);
			check(scoreAfterRename == 3, "incrementDreamScoreForFolder increments score from 2 to 3");
			List sortedByScore = InbedevSaveManager.listDayDreamEntries(tempGameDir, true);
			check(((InbedevSaveManager.DreamEntry)sortedByScore.get(0)).isWakingWorld, "Sorted Day Dreams keeps Waking Island first");
			InbedevSaveManager.DreamEntry topDream = (InbedevSaveManager.DreamEntry)sortedByScore.get(1);
			InbedevSaveManager.DreamEntry secondDream = (InbedevSaveManager.DreamEntry)sortedByScore.get(2);
			check(topDream.score == 4 && secondDream.score == 3, "Day Dreams sorted descending by dream count (got " + topDream.score + ", " + secondDream.score + ")");
			check("Sky Garden".equals(secondDream.customName), "Custom dream name preserved across score increment");

			// Reversed celestial angle in Normal Dream (dreamAtmosphere == 1)
			World normalDreamWorld = createFlatTestWorld();
			normalDreamWorld.worldTime = 6000;
			normalDreamWorld.dreamAtmosphere = 0;
			float wakeAngle = normalDreamWorld.getCelestialAngle(0.0F);
			int wakeSky = normalDreamWorld.getSkyBrightness();
			normalDreamWorld.dreamAtmosphere = 1;
			float dreamAngle = normalDreamWorld.getCelestialAngle(0.0F);
			int dreamSky = normalDreamWorld.getSkyBrightness();
			check(Math.abs(dreamAngle + wakeAngle) < 0.0001F && dreamSky == wakeSky, "Normal Dream reverses sun arc while preserving sky brightness");

			// First-dream tip marker persists across saveSingleWorld
			check(!InbedevSaveManager.hasSeenFirstDreamTip(tempGameDir), "First-dream tip starts unseen");
			InbedevSaveManager.markFirstDreamTipSeen(tempGameDir);
			InbedevSaveManager.saveSingleWorld(tempGameDir, w, new LevelLoader((IProgressUpdate)null) {});
			check(InbedevSaveManager.hasSeenFirstDreamTip(tempGameDir), "First-dream tip marker preserved across saveSingleWorld");
			System.out.println("[PASS] Uniform dream types, naming, sorting, atmosphere cues, onboarding marker, & silent preloader");

			// 11. v1.0.4: 16-color wool beds, dyeing recipes, dream category biasing, Day Dreams category filter, & dream stats
			for(int ci = 0; ci < 16; ++ci) {
				check(Block.coloredBeds[ci] != null && Block.coloredBeds[ci].blockID == 63 + ci, "Colored bed " + ci + " registered at ID " + (63 + ci));
				check(BlockBed.isBedBlock(63 + ci) && BlockBed.getBedColorIndex(63 + ci) == ci, "BlockBed helpers match color " + ci);
			}
			// Dyeing recipes
			ItemStack dyedYellow = cm.findMatchingRecipe(new int[]{Block.clothGray.blockID, Block.plantYellow.blockID, -1, -1, -1, -1, -1, -1, -1});
			check(dyedYellow != null && dyedYellow.itemID == Block.clothYellow.blockID, "Gray wool + Dandelion crafts Yellow wool");
			ItemStack dyedRed = cm.findMatchingRecipe(new int[]{-1, Block.clothGray.blockID, -1, Block.plantRed.blockID, -1, -1, -1, -1, -1});
			check(dyedRed != null && dyedRed.itemID == Block.clothRed.blockID, "Gray wool + Rose crafts Red wool");
			ItemStack dyedGreen = cm.findMatchingRecipe(new int[]{Block.clothGray.blockID, Block.sapling.blockID, -1, -1, -1, -1, -1, -1, -1});
			check(dyedGreen != null && dyedGreen.itemID == Block.clothGreen.blockID, "Gray wool + Sapling crafts Green wool");
			// Colored bed crafting preserves wool color index in itemDamage
			ItemStack yellowBed = cm.findMatchingRecipe(new int[]{Block.clothYellow.blockID, Block.clothYellow.blockID, Block.clothYellow.blockID, p, p, p, -1, -1, -1});
			check(yellowBed != null && yellowBed.itemID == Item.bed.shiftedIndex && yellowBed.itemDamage == 2, "Yellow wool bed has itemDamage=2 (got " + (yellowBed != null ? yellowBed.itemDamage : -1) + ")");
			check(Item.bed.getIconIndex(yellowBed) == 146, "Yellow bed icon index is 144+2=146");
			check(Item.bed.getMaxDamage() == 0, "ItemBed maxDamage is 0 so no durability bar renders");
			// Colored bed placement places colored block ID & sleeping works on colored bed
			player.rotationYaw = 0.0F;
			check(Item.bed.onItemUse(yellowBed, w, 18, 10, 15, 1), "Place yellow bed");
			check(w.getBlockId(18, 11, 15) == 65 && w.getBlockId(18, 11, 16) == 65, "Yellow bed places block ID 65 for both halves");
			// Dream color biasing distributions
			int sweetBiasSweet = 0, nightBiasNight = 0, normBiasNorm = 0;
			for(int i = 0; i < 4000; ++i) {
				if(InbedevSaveManager.CATEGORY_SWEET.equals(InbedevSaveManager.rollDreamCategory(rng, 2))) ++sweetBiasSweet;
				if(InbedevSaveManager.CATEGORY_NIGHTMARE.equals(InbedevSaveManager.rollDreamCategory(rng, 0))) ++nightBiasNight;
				if(InbedevSaveManager.CATEGORY_NORMAL.equals(InbedevSaveManager.rollDreamCategory(rng, 4))) ++normBiasNorm;
			}
			check(sweetBiasSweet > 2000 && sweetBiasSweet < 2400, "Yellow bed biases Sweet ~55% (got " + sweetBiasSweet + "/4000)");
			check(nightBiasNight > 2000 && nightBiasNight < 2400, "Red bed biases Nightmare ~55% (got " + nightBiasNight + "/4000)");
			check(normBiasNorm > 2600 && normBiasNorm < 3000, "Green bed biases Normal ~70% (got " + normBiasNorm + "/4000)");
			// Theme-colored starter house beds in preloaded dreams
			World sweetGen = preloader.generateDreamWorldSilent(1, 0, 0, 2, "Sweet Dream");
			check(sweetGen.getBlockId(sweetGen.xSpawn + 2, sweetGen.ySpawn - 1, sweetGen.zSpawn + 1) == 65, "Sweet Dream starter bed is Yellow (ID 65)");
			World normGen = preloader.generateDreamWorldSilent(1, 0, 0, 0, "Normal Dream");
			check(normGen.getBlockId(normGen.xSpawn + 2, normGen.ySpawn - 1, normGen.zSpawn + 1) == 77, "Normal Dream starter bed is Gray (ID 77)");
			// Dream stats (size & playtime) persistence & formatting + Day Dreams category filtering
			InbedevSaveManager.updateDreamStatsForFolder(sweetEntry.folder, sweetEntry.category, sweetEntry.origin, sweetEntry.worldDesc, "128x128x64", 74400L);
			List filteredSweet = InbedevSaveManager.listDayDreamEntries(tempGameDir, false, InbedevSaveManager.CATEGORY_SWEET);
			check(filteredSweet.size() == 1, "Day Dreams Sweet filter returns only 1 Sweet Dream (got " + filteredSweet.size() + ")");
			InbedevSaveManager.DreamEntry statEntry = (InbedevSaveManager.DreamEntry)filteredSweet.get(0);
			check("128x128x64".equals(statEntry.worldSizeLabel) && statEntry.playTimeTicks == 74400L, "World size & playtime persisted in meta.txt");
			check("1h 02m".equals(InbedevSaveManager.formatPlayTime(74400L)) && "5m".equals(InbedevSaveManager.formatPlayTime(6000L)) && "<1m".equals(InbedevSaveManager.formatPlayTime(200L)), "formatPlayTime formats hours, minutes, and <1m");
			List filteredNorm = InbedevSaveManager.listDayDreamEntries(tempGameDir, false, InbedevSaveManager.CATEGORY_NORMAL);
			check(filteredNorm.size() == 2, "Day Dreams Normal filter returns only 2 Normal Dreams (got " + filteredNorm.size() + ")");
			List filteredNight = InbedevSaveManager.listDayDreamEntries(tempGameDir, false, InbedevSaveManager.CATEGORY_NIGHTMARE);
			check(filteredNight.size() == 0, "Day Dreams Nightmare filter returns 0 Nightmares");
			System.out.println("[PASS] 16-color wool beds, dyeing, dream color biasing, category filter, & dream stats");

			// 12. v1.0.5: Dream sound pitch scaling, lifetime waking journal stats, remembered bed color, & smooth lie-down ease
			net.minecraft.client.sound.SoundManager sm = new net.minecraft.client.sound.SoundManager();
			sm.setDreamAtmosphere(0);
			check(Math.abs(sm.getDreamPitchScale() - 1.0F) < 0.001F, "Waking pitch scale is 1.0");
			sm.setDreamAtmosphere(1);
			check(Math.abs(sm.getDreamPitchScale() - 0.95F) < 0.001F, "Normal Dream pitch scale is 0.95");
			sm.setDreamAtmosphere(2);
			check(Math.abs(sm.getDreamPitchScale() - 1.10F) < 0.001F, "Sweet Dream pitch scale is 1.10");
			sm.setDreamAtmosphere(3);
			check(Math.abs(sm.getDreamPitchScale() - 0.84F) < 0.001F, "Nightmare pitch scale is 0.84");

			InbedevSaveManager.recordWakingPlayTime(tempGameDir, 3600L);
			InbedevSaveManager.recordDreamVisit(tempGameDir, 1);
			InbedevSaveManager.recordDreamVisit(tempGameDir, 4);
			InbedevSaveManager.recordDreamVisit(tempGameDir, 2);
			InbedevSaveManager.recordPreferredBedColor(tempGameDir, 2);
			InbedevSaveManager.saveSingleWorld(tempGameDir, w, new LevelLoader((IProgressUpdate)null) {});
			InbedevSaveManager.JournalStats js = InbedevSaveManager.readJournalStats(tempGameDir);
			check(js.wakingPlayTimeTicks == 3600L && js.deepestLayer == 4 && js.totalDreamVisits == 3 && js.lastBedColor == 2, "waking_meta.txt persists playtime, deepestLayer, visits, & lastBedColor across saveSingleWorld");
			List wakeDayDreams = InbedevSaveManager.listDayDreamEntries(tempGameDir);
			check(((InbedevSaveManager.DreamEntry)wakeDayDreams.get(0)).playTimeTicks == 3600L, "Waking Island Day Dream card loads waking playtime");

			// Verify smooth lie-down camera ease from standing (~bedY+1.52) down to pillow (bedY+0.75) over 10 ticks
			w.worldTime = 15600;
			player.setPositionAndRotation(18.5F, 12.62F, 14.5F, 0.0F, 0.0F);
			Block.coloredBeds[2].blockActivated(w, 18, 11, 16, player);
			check(player.isPlayerSleeping() && player.posY > 12.4F, "Sleep starts near standing eye height before easing down");
			for(int t = 0; t < 10; ++t) {
				player.onLivingUpdate();
			}
			check(Math.abs(player.posY - 11.75F) < 0.01F, "After 10 ticks camera eased smoothly onto pillow height");
			player.wakeUpPlayer(true, false);
			System.out.println("[PASS] Dream pitch scaling, lifetime waking journal stats, preferred bed color, & smooth lie-down ease");

			// 13. v1.0.6: 4 wool-blending recipes, C418 music depth pitch, time dilation, Sweet fall cushion, Dream Shrines, Souvenirs, Giants, Anomalies, & Pinning
			ItemStack blendChart = cm.findMatchingRecipe(new int[]{Block.clothYellow.blockID, Block.clothGreen.blockID, -1, -1, -1, -1, -1, -1, -1});
			check(blendChart != null && blendChart.itemID == Block.clothChartreuse.blockID && blendChart.stackSize == 2, "Yellow + Green blends 2 Chartreuse wool");
			ItemStack blendUltra = cm.findMatchingRecipe(new int[]{Block.clothPurple.blockID, Block.clothCyan.blockID, -1, -1, -1, -1, -1, -1, -1});
			check(blendUltra != null && blendUltra.itemID == Block.clothUltramarine.blockID && blendUltra.stackSize == 2, "Cyan + Purple blends 2 Ultramarine wool");
			ItemStack blendViolet = cm.findMatchingRecipe(new int[]{Block.clothCyan.blockID, Block.clothRose.blockID, -1, -1, -1, -1, -1, -1, -1});
			check(blendViolet != null && blendViolet.itemID == Block.clothViolet.blockID && blendViolet.stackSize == 2, "Cyan + Rose blends 2 Violet wool");
			ItemStack blendMagenta = cm.findMatchingRecipe(new int[]{Block.clothRose.blockID, Block.clothPurple.blockID, -1, -1, -1, -1, -1, -1, -1});
			check(blendMagenta != null && blendMagenta.itemID == Block.clothMagenta.blockID && blendMagenta.stackSize == 2, "Purple + Rose blends 2 Magenta wool");

			// Depth-scaled music pitch
			sm.setDreamAtmosphere(3, 4);
			check(sm.getDreamMusicPitchScale() < 0.85F && sm.getDreamPitchScale() < 0.80F, "Deep Layer 4 Nightmare lowers music & SFX pitch further");
			sm.setDreamAtmosphere(2, 4);
			check(sm.getDreamMusicPitchScale() > 1.08F && sm.getDreamPitchScale() > 1.15F, "Deep Layer 4 Sweet Dream brightens music & SFX pitch further");

			// Time dilation in deep dreams
			World dilateW = createFlatTestWorld();
			dilateW.worldTime = 100;
			dilateW.dreamDepth = 4;
			dilateW.tick();
			check(dilateW.worldTime == 103, "Layer 4 dream advances worldTime 3x faster (got " + dilateW.worldTime + ")");

			// Bedroom Dream Shrine scanning & memory recall boost
			World shrineW = createFlatTestWorld();
			for(int sx = 12; sx <= 17; ++sx) {
				shrineW.setBlock(sx, 11, 13, Block.bookShelf.blockID);
			}
			for(int fx = 12; fx <= 15; ++fx) {
				shrineW.setBlock(fx, 11, 17, Block.plantYellow.blockID);
			}
			shrineW.setBlock(14, 11, 14, Block.blockDiamond.blockID);
			InbedevSaveManager.BedShrineProfile sp = InbedevSaveManager.scanBedShrine(shrineW, 15, 11, 15);
			check(sp.bookshelves == 6 && sp.flowers == 4 && sp.preciousBlocks == 1, "scanBedShrine counts bookshelves, flowers, & diamond blocks");
			check(sp.getMemoryMultiplier() == 3 && sp.getSweetBonusPct() == 15 && sp.getAnomalyBonusPct() == 12, "BedShrineProfile computes memory multiplier, Sweet bonus, & anomaly bonus");

			// Deep Dream Souvenir roll (guaranteed non-null within 40 rolls at Layer 4 with precious shrine)
			ItemStack souvenir = null;
			for(int si = 0; si < 40 && souvenir == null; ++si) {
				souvenir = InbedevSaveManager.rollDreamSouvenir(rng, InbedevSaveManager.CATEGORY_SWEET, 4, sp);
			}
			check(souvenir != null, "Deep Layer 4 Sweet Dream rolls a rare Indev souvenir");

			// Nightmare Giant & Liminal Anomaly placement on generated Hell dream
			World hellW = preloader.generateDreamWorldSilent(3, 0, 0, 1, "Nightmare");
			check(preloader.trySpawnNightmareGiant(hellW) && hellW.entitiesInLevelList(net.minecraft.game.entity.monster.EntityGiantZombie.class) >= 1, "Nightmare spawns forgotten Indev Giant Zombie");
			check(preloader.placeLiminalAnomaly(hellW, 1), "Liminal anomaly places cleanly on dream terrain");

			// Pinning & origin metadata (bed color & deepest layer) + Show: Pinned filter
			InbedevSaveManager.updateDreamStatsForFolder(sweetEntry.folder, sweetEntry.category, sweetEntry.origin, sweetEntry.worldDesc, "128x128x64", 74400L, "Yellow", 3);
			check(InbedevSaveManager.toggleDreamPin(sweetEntry) && sweetEntry.pinned, "toggleDreamPin pins dream");
			List pinnedOnly = InbedevSaveManager.listDayDreamEntries(tempGameDir, false, InbedevSaveManager.FILTER_PINNED);
			check(pinnedOnly.size() == 1, "Show: Pinned filter returns strictly 1 pinned dream (got " + pinnedOnly.size() + ")");
			InbedevSaveManager.DreamEntry pe = (InbedevSaveManager.DreamEntry)pinnedOnly.get(0);
			check(pe.pinned && "Yellow".equals(pe.bedColorLabel) && pe.deepestLayer == 3, "Pinned flag, origin bed color, & deepest layer persisted in meta.txt");
			System.out.println("[PASS] Wool blending (all 16 colors), music depth pitch, time dilation, Dream Shrines, Souvenirs, Nightmare Giants, Anomalies, & Pinning");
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
