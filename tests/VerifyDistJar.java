import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class VerifyDistJar {
	public static void main(String[] args) throws Exception {
		// Verify all key reobfuscated classes load & initialize cleanly with zero VerifyError/LinkageError
		Class cBlock = Class.forName("net.minecraft.a.a.b.x");
		Class cBlockBed = Class.forName("net.minecraft.a.a.b.BlockBed");
		Class cItem = Class.forName("net.minecraft.a.b.i");
		Class cItemBed = Class.forName("net.minecraft.a.b.ItemBed");
		Class cWorld = Class.forName("net.minecraft.a.a.g");
		Class cLight = Class.forName("net.minecraft.a.a.h");
		Class cPlayer = Class.forName("net.minecraft.a.c.e.a");
		Class cPlayerSP = Class.forName("net.minecraft.client.g.a");
		Class cMinecraft = Class.forName("net.minecraft.client.d");
		Class cGuiSleep = Class.forName("net.minecraft.client.c.GuiSleep");
		Class cGuiPast = Class.forName("net.minecraft.client.c.GuiPastWorlds");
		Class cGuiLoad = Class.forName("net.minecraft.client.c.e");
		Class cGuiNew = Class.forName("net.minecraft.client.c.n");
		Class cGuiMenu = Class.forName("net.minecraft.client.c.b");
		Class cGuiOver = Class.forName("net.minecraft.client.c.d");
		Class cGuiMain = Class.forName("net.minecraft.client.r");
		Class cRenderBlocks = Class.forName("net.minecraft.client.a.f");
		Class cSaveMgr = Class.forName("net.minecraft.client.InbedevSaveManager");
		Class cDreamEntry = Class.forName("net.minecraft.client.InbedevSaveManager$DreamEntry");
		Class cDreamLayer = Class.forName("net.minecraft.client.InbedevSaveManager$DreamLayer");
		Class cPreloader = Class.forName("net.minecraft.client.InbedevWorldPreloader");
		Class cPreloadedDream = Class.forName("net.minecraft.client.InbedevWorldPreloader$PreloadedDream");
		Class cTexture = Class.forName("net.minecraft.client.InbedevTexture");
		Class cCraft = Class.forName("net.minecraft.a.b.a.f");

		Field fBedBlock = cBlock.getField("bed");
		Object bedBlock = fBedBlock.get(null);
		if(bedBlock == null || !cBlockBed.isInstance(bedBlock)) {
			throw new AssertionError("Reobf Block.bed missing or wrong type!");
		}

		Field fBedItem = cItem.getField("bed");
		Object bedItem = fBedItem.get(null);
		if(bedItem == null || !cItemBed.isInstance(bedItem)) {
			throw new AssertionError("Reobf Item.bed missing or wrong type!");
		}

		// Verify crafting manager initializes in reobfuscated jar
		Method mGetInst = cCraft.getMethod("a");
		Object craftMgr = mGetInst.invoke(null);
		if(craftMgr == null) {
			throw new AssertionError("Reobf CraftingManager.getInstance() returned null!");
		}

		// Verify patched textures exist in dist jar
		InputStream t = VerifyDistJar.class.getResourceAsStream("/terrain.png");
		InputStream it = VerifyDistJar.class.getResourceAsStream("/gui/items.png");
		if(t == null || it == null) {
			throw new AssertionError("Missing patched textures in dist jar!");
		}
		t.close();
		it.close();

		// Verify GuiSleep can be instantiated in reobf package
		Object sleepGui = cGuiSleep.newInstance();
		if(sleepGui == null) {
			throw new AssertionError("Failed to instantiate reobf GuiSleep!");
		}

		System.out.println("[PASS] Reobfuscated dist/inbedev-client.jar verified cleanly!");
	}
}
