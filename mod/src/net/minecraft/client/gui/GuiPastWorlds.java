package net.minecraft.client.gui;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.InbedevSaveManager;
import net.minecraft.client.InbedevTexture;
import org.lwjgl.input.Keyboard;

public final class GuiPastWorlds extends GuiScreen {
	private GuiScreen parent;
	private List entries = new ArrayList();
	private int currentIndex = 0;
	private InbedevTexture currentTexture = null;
	private String statusMessage = null;
	private int statusTicks = 0;
	private GuiButton btnPrev;
	private GuiButton btnOpenSave;
	private GuiButton btnDone;
	private GuiButton btnNext;

	public GuiPastWorlds(GuiScreen var1) {
		this(var1, 0);
	}

	public GuiPastWorlds(GuiScreen var1, int var2) {
		this.parent = var1;
		this.currentIndex = var2;
	}

	public final void initGui() {
		this.controlList.clear();
		this.entries = InbedevSaveManager.listDayDreamEntries(this.mc.mcDataDir);
		if(this.currentIndex < 0) {
			this.currentIndex = 0;
		}

		if(this.currentIndex >= this.entries.size()) {
			this.currentIndex = Math.max(0, this.entries.size() - 1);
		}

		int var1 = this.height - 28;
		this.btnPrev = new GuiButton(1, this.width / 2 - 170, var1, 68, 20, "< Prev");
		this.btnOpenSave = new GuiButton(5, this.width / 2 - 98, var1, 104, 20, "Open .mclevel");
		this.btnDone = new GuiButton(0, this.width / 2 + 10, var1, 88, 20, "Done");
		this.btnNext = new GuiButton(2, this.width / 2 + 102, var1, 68, 20, "Next >");
		this.controlList.add(this.btnPrev);
		this.controlList.add(this.btnOpenSave);
		this.controlList.add(this.btnDone);
		this.controlList.add(this.btnNext);
		this.loadCurrentImage();
		this.updateButtons();
	}

	private InbedevSaveManager.DreamEntry getCurrentEntry() {
		return this.currentIndex >= 0 && this.currentIndex < this.entries.size() ? (InbedevSaveManager.DreamEntry)this.entries.get(this.currentIndex) : null;
	}

	private void updateButtons() {
		this.btnPrev.enabled = this.currentIndex > 0;
		this.btnNext.enabled = this.currentIndex + 1 < this.entries.size();
		InbedevSaveManager.DreamEntry var1 = this.getCurrentEntry();
		if(var1 == null) {
			this.btnOpenSave.displayString = "Open .mclevel";
			this.btnOpenSave.enabled = false;
		} else if(var1.hasSaveFile()) {
			this.btnOpenSave.displayString = "Open .mclevel";
			this.btnOpenSave.enabled = true;
		} else if(var1.folder != null && var1.folder.exists()) {
			this.btnOpenSave.displayString = "Open Folder";
			this.btnOpenSave.enabled = true;
		} else {
			this.btnOpenSave.displayString = "Open .mclevel";
			this.btnOpenSave.enabled = false;
		}

	}

	private void loadCurrentImage() {
		if(this.currentTexture != null) {
			this.currentTexture.dispose();
			this.currentTexture = null;
		}

		InbedevSaveManager.DreamEntry var1 = this.getCurrentEntry();
		if(var1 != null && var1.hasScreenshot()) {
			this.currentTexture = InbedevTexture.loadFromFile(var1.screenshotFile, 1024);
		}

	}

	public final void updateScreen() {
		if(this.statusTicks > 0) {
			--this.statusTicks;
			if(this.statusTicks == 0) {
				this.statusMessage = null;
			}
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
		} else if(var2 == Keyboard.KEY_RIGHT && this.currentIndex + 1 < this.entries.size()) {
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
			} else if(var1.id == 2 && this.currentIndex + 1 < this.entries.size()) {
				++this.currentIndex;
				this.loadCurrentImage();
				this.updateButtons();
			} else if(var1.id == 5) {
				InbedevSaveManager.DreamEntry var2 = this.getCurrentEntry();
				if(var2 != null) {
					File var3 = var2.hasSaveFile() ? var2.saveFile : var2.folder;
					if(InbedevSaveManager.openInFileManager(var3)) {
						this.statusMessage = "Opened: " + var3.getName();
					} else {
						this.statusMessage = "Saved at: " + (var3 != null ? var3.getAbsolutePath() : "");
					}

					this.statusTicks = 100;
				}
			}
		}

	}

	public final void drawScreen(int var1, int var2, float var3) {
		this.drawDefaultBackground();
		drawCenteredString(this.fontRenderer, "Day Dreams", this.width / 2, 8, 16777215);
		InbedevSaveManager.DreamEntry var4 = this.getCurrentEntry();
		if(var4 == null) {
			drawCenteredString(this.fontRenderer, "No day dreams yet.", this.width / 2, this.height / 2 - 4, 10526880);
		} else {
			String var5 = (this.currentIndex + 1) + "/" + this.entries.size() + " - " + var4.getDisplayCategory();
			if(var4.worldDesc != null && var4.worldDesc.length() > 0) {
				var5 = var5 + " (" + var4.worldDesc + ")";
			}

			if(!var4.isWakingWorld && !InbedevSaveManager.ORIGIN_LEGACY.equals(var4.origin)) {
				var5 = var5 + " | Dreamt " + var4.score + "x";
			}

			if(var4.timestampLabel != null && var4.timestampLabel.length() > 0) {
				var5 = var5 + " - " + var4.timestampLabel;
			}

			int var6 = 13421823;
			if(var4.isWakingWorld) {
				var6 = 16777045;
			} else if(InbedevSaveManager.CATEGORY_SWEET.equals(var4.category)) {
				var6 = 5636095;
			} else if(InbedevSaveManager.CATEGORY_NIGHTMARE.equals(var4.category)) {
				var6 = 16733525;
			}

			drawCenteredString(this.fontRenderer, var5, this.width / 2, 20, var6);
			int var7 = 12;
			int var8 = 32;
			int var9 = this.width - 24;
			int var10 = this.height - 70;
			if(var9 > 16 && var10 > 16) {
				drawRect(var7 - 2, var8 - 2, var7 + var9 + 2, var8 + var10 + 2, -6250336);
				drawRect(var7, var8, var7 + var9, var8 + var10, -16777216);
				if(this.currentTexture != null) {
					this.currentTexture.drawContain(var7 + 2, var8 + 2, var9 - 4, var10 - 4);
				} else {
					drawCenteredString(this.fontRenderer, "No screenshot saved for this island", this.width / 2, var8 + var10 / 2 - 4, 10526880);
				}
			}

			if(this.statusMessage != null) {
				drawCenteredString(this.fontRenderer, this.statusMessage, this.width / 2, this.height - 38, 5635925);
			}
		}

		super.drawScreen(var1, var2, var3);
	}
}
