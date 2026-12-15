package net.minecraft.client.gui;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.InbedevSaveManager;
import net.minecraft.client.InbedevTexture;
import org.lwjgl.input.Keyboard;

public final class GuiPastWorlds extends GuiScreen {
	private GuiScreen parent;
	private List screenshots = new ArrayList();
	private int currentIndex = 0;
	private InbedevTexture currentTexture = null;

	public GuiPastWorlds(GuiScreen var1) {
		this.parent = var1;
	}

	public final void initGui() {
		this.controlList.clear();
		this.screenshots = InbedevSaveManager.listPreviousWorldScreenshots(this.mc.mcDataDir);
		if(this.currentIndex >= this.screenshots.size()) {
			this.currentIndex = Math.max(0, this.screenshots.size() - 1);
		}

		int var1 = this.height - 28;
		GuiButton var2 = new GuiButton(1, this.width / 2 - 154, var1, 98, 20, "< Prev");
		GuiButton var3 = new GuiButton(0, this.width / 2 - 50, var1, 100, 20, "Done");
		GuiButton var4 = new GuiButton(2, this.width / 2 + 56, var1, 98, 20, "Next >");
		this.controlList.add(var2);
		this.controlList.add(var3);
		this.controlList.add(var4);
		this.loadCurrentImage();
		this.updateButtons();
	}

	private void updateButtons() {
		if(this.controlList.size() >= 3) {
			((GuiButton)this.controlList.get(0)).enabled = this.currentIndex > 0;
			((GuiButton)this.controlList.get(2)).enabled = this.currentIndex + 1 < this.screenshots.size();
		}

	}

	private void loadCurrentImage() {
		if(this.currentTexture != null) {
			this.currentTexture.dispose();
			this.currentTexture = null;
		}

		if(this.currentIndex >= 0 && this.currentIndex < this.screenshots.size()) {
			File var1 = (File)this.screenshots.get(this.currentIndex);
			this.currentTexture = InbedevTexture.loadFromFile(var1, 1024);
		}

	}

	public final void onGuiClosed() {
		if(this.currentTexture != null) {
			this.currentTexture.dispose();
			this.currentTexture = null;
		}

	}

	protected final void keyTyped(char var1, int var2) {
		if(var2 == Keyboard.KEY_ESCAPE) {
			this.mc.displayGuiScreen(this.parent);
		} else if(var2 == Keyboard.KEY_LEFT && this.currentIndex > 0) {
			--this.currentIndex;
			this.loadCurrentImage();
			this.updateButtons();
		} else if(var2 == Keyboard.KEY_RIGHT && this.currentIndex + 1 < this.screenshots.size()) {
			++this.currentIndex;
			this.loadCurrentImage();
			this.updateButtons();
		}

	}

	protected final void actionPerformed(GuiButton var1) {
		if(var1.enabled) {
			if(var1.id == 0) {
				this.mc.displayGuiScreen(this.parent);
			} else if(var1.id == 1 && this.currentIndex > 0) {
				--this.currentIndex;
				this.loadCurrentImage();
				this.updateButtons();
			} else if(var1.id == 2 && this.currentIndex + 1 < this.screenshots.size()) {
				++this.currentIndex;
				this.loadCurrentImage();
				this.updateButtons();
			}
		}

	}

	public final void drawScreen(int var1, int var2, float var3) {
		this.drawDefaultBackground();
		drawCenteredString(this.fontRenderer, "Past Worlds", this.width / 2, 10, 16777215);
		if(this.screenshots.isEmpty()) {
			drawCenteredString(this.fontRenderer, "No retired worlds yet.", this.width / 2, this.height / 2 - 4, 10526880);
		} else {
			File var4 = (File)this.screenshots.get(this.currentIndex);
			String var5 = "World " + (this.currentIndex + 1) + " of " + this.screenshots.size() + " - " + InbedevSaveManager.formatScreenshotLabel(var4);
			drawCenteredString(this.fontRenderer, var5, this.width / 2, 22, 10526880);
			int var6 = 16;
			int var7 = 36;
			int var8 = this.width - 32;
			int var9 = this.height - 72;
			if(var8 > 16 && var9 > 16) {
				drawRect(var6 - 2, var7 - 2, var6 + var8 + 2, var7 + var9 + 2, -6250336);
				drawRect(var6, var7, var6 + var8, var7 + var9, -16777216);
				if(this.currentTexture != null) {
					this.currentTexture.drawContain(var6 + 2, var7 + 2, var8 - 4, var9 - 4);
				} else {
					drawCenteredString(this.fontRenderer, "Unable to load screenshot", this.width / 2, var7 + var9 / 2 - 4, 16733525);
				}
			}
		}

		super.drawScreen(var1, var2, var3);
	}
}
