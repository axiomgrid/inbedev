package net.minecraft.client.gui;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.InbedevSaveManager;
import net.minecraft.client.InbedevTexture;
import org.lwjgl.input.Keyboard;

public final class GuiPastWorlds extends GuiScreen {
	private GuiScreen parent;
	private List islands = new ArrayList();
	private int islandIndex = 0;
	private boolean nightMode = false;
	private int slideIndex = 0;
	private InbedevTexture currentTexture = null;
	private String statusMessage = null;
	private int statusTicks = 0;
	private GuiButton btnPrevIsland;
	private GuiButton btnNextIsland;
	private GuiButton btnPrevShot;
	private GuiButton btnToggleMode;
	private GuiButton btnNextShot;
	private GuiButton btnVisitOrPlay;
	private GuiButton btnOpenSave;
	private GuiButton btnDone;

	public GuiPastWorlds(GuiScreen var1) {
		this(var1, 0);
	}

	public GuiPastWorlds(GuiScreen var1, int var2) {
		this.parent = var1;
		this.islandIndex = var2;
	}

	public final void initGui() {
		this.controlList.clear();
		this.islands = InbedevSaveManager.listArchiveIslands(this.mc.mcDataDir);
		if(this.islandIndex < 0) {
			this.islandIndex = 0;
		}

		if(this.islandIndex >= this.islands.size()) {
			this.islandIndex = Math.max(0, this.islands.size() - 1);
		}

		this.btnPrevIsland = new GuiButton(10, 8, 6, 74, 20, "< Island");
		this.btnNextIsland = new GuiButton(11, this.width - 82, 6, 74, 20, "Island >");
		int var1 = this.height - 46;
		int var2 = this.height - 24;
		this.btnPrevShot = new GuiButton(1, this.width / 2 - 152, var1, 96, 20, "< Prev Shot");
		this.btnToggleMode = new GuiButton(3, this.width / 2 - 52, var1, 104, 20, "View: Day");
		this.btnNextShot = new GuiButton(2, this.width / 2 + 56, var1, 96, 20, "Next Shot >");
		this.btnVisitOrPlay = new GuiButton(4, this.width / 2 - 152, var2, 96, 20, "Visit Island");
		this.btnOpenSave = new GuiButton(5, this.width / 2 - 52, var2, 104, 20, "Open .mclevel");
		this.btnDone = new GuiButton(0, this.width / 2 + 56, var2, 96, 20, "Done");
		this.controlList.add(this.btnPrevIsland);
		this.controlList.add(this.btnNextIsland);
		this.controlList.add(this.btnPrevShot);
		this.controlList.add(this.btnToggleMode);
		this.controlList.add(this.btnNextShot);
		this.controlList.add(this.btnVisitOrPlay);
		this.controlList.add(this.btnOpenSave);
		this.controlList.add(this.btnDone);
		this.selectIsland(this.islandIndex);
	}

	private InbedevSaveManager.ArchiveIsland getCurrentIsland() {
		return this.islandIndex >= 0 && this.islandIndex < this.islands.size() ? (InbedevSaveManager.ArchiveIsland)this.islands.get(this.islandIndex) : null;
	}

	private List getActiveFrames() {
		InbedevSaveManager.ArchiveIsland var1 = this.getCurrentIsland();
		return var1 != null ? var1.getFrames(this.nightMode) : new ArrayList();
	}

	private void selectIsland(int var1) {
		if(this.islands.isEmpty()) {
			this.islandIndex = 0;
			this.slideIndex = 0;
			this.loadCurrentImage();
			this.updateButtons();
		} else {
			if(var1 < 0) {
				var1 = 0;
			}

			if(var1 >= this.islands.size()) {
				var1 = this.islands.size() - 1;
			}

			this.islandIndex = var1;
			InbedevSaveManager.ArchiveIsland var2 = this.getCurrentIsland();
			if(var2 != null && var2.getFrames(this.nightMode).isEmpty() && !var2.getFrames(!this.nightMode).isEmpty()) {
				this.nightMode = !this.nightMode;
			}

			this.slideIndex = 0;
			this.loadCurrentImage();
			this.updateButtons();
		}
	}

	private void toggleDayNight() {
		InbedevSaveManager.ArchiveIsland var1 = this.getCurrentIsland();
		if(var1 != null) {
			boolean var2 = !this.nightMode;
			List var3 = var1.getFrames(var2);
			if(var3.isEmpty()) {
				return;
			}

			int var4 = -1;
			List var5 = var1.getFrames(this.nightMode);
			if(this.slideIndex >= 0 && this.slideIndex < var5.size()) {
				var4 = ((InbedevSaveManager.SlideFrame)var5.get(this.slideIndex)).sequence;
			}

			this.nightMode = var2;
			int var6 = 0;
			if(var4 > 0) {
				int var7 = Integer.MAX_VALUE;

				for(int var8 = 0; var8 < var3.size(); ++var8) {
					int var9 = Math.abs(((InbedevSaveManager.SlideFrame)var3.get(var8)).sequence - var4);
					if(var9 < var7) {
						var7 = var9;
						var6 = var8;
					}
				}
			}

			this.slideIndex = var6;
			this.loadCurrentImage();
			this.updateButtons();
		}

	}

	private void updateButtons() {
		InbedevSaveManager.ArchiveIsland var1 = this.getCurrentIsland();
		this.btnPrevIsland.enabled = this.islandIndex > 0;
		this.btnNextIsland.enabled = this.islandIndex + 1 < this.islands.size();
		if(var1 == null) {
			this.btnPrevShot.enabled = false;
			this.btnNextShot.enabled = false;
			this.btnToggleMode.enabled = false;
			this.btnToggleMode.displayString = "View: Day";
			this.btnVisitOrPlay.enabled = false;
			this.btnVisitOrPlay.displayString = "Visit Island";
			this.btnOpenSave.enabled = false;
			this.btnOpenSave.displayString = "Open .mclevel";
		} else {
			List var2 = var1.getFrames(this.nightMode);
			List var3 = var1.getFrames(!this.nightMode);
			this.btnPrevShot.enabled = this.slideIndex > 0;
			this.btnNextShot.enabled = this.slideIndex + 1 < var2.size();
			this.btnToggleMode.enabled = !var3.isEmpty();
			if(this.nightMode) {
				this.btnToggleMode.displayString = var3.isEmpty() ? "Night Only" : "View: Night";
			} else {
				this.btnToggleMode.displayString = var3.isEmpty() ? "Day Only" : "View: Day";
			}

			if(var1.isCurrent) {
				this.btnVisitOrPlay.displayString = "Play World";
				this.btnVisitOrPlay.enabled = var1.hasSaveFile();
			} else if(var1.hasSaveFile()) {
				this.btnVisitOrPlay.displayString = "Visit Island";
				this.btnVisitOrPlay.enabled = true;
			} else {
				this.btnVisitOrPlay.displayString = "No Save";
				this.btnVisitOrPlay.enabled = false;
			}

			if(var1.hasSaveFile()) {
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

	}

	private void loadCurrentImage() {
		if(this.currentTexture != null) {
			this.currentTexture.dispose();
			this.currentTexture = null;
		}

		List var1 = this.getActiveFrames();
		if(this.slideIndex >= var1.size()) {
			this.slideIndex = Math.max(0, var1.size() - 1);
		}

		if(this.slideIndex >= 0 && this.slideIndex < var1.size()) {
			InbedevSaveManager.SlideFrame var2 = (InbedevSaveManager.SlideFrame)var1.get(this.slideIndex);
			this.currentTexture = InbedevTexture.loadFromFile(var2.file, 1024);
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
		} else if(var2 == Keyboard.KEY_LEFT && this.slideIndex > 0) {
			--this.slideIndex;
			this.loadCurrentImage();
			this.updateButtons();
		} else if(var2 == Keyboard.KEY_RIGHT && this.slideIndex + 1 < this.getActiveFrames().size()) {
			++this.slideIndex;
			this.loadCurrentImage();
			this.updateButtons();
		} else if(var2 == Keyboard.KEY_UP && this.islandIndex > 0) {
			this.selectIsland(this.islandIndex - 1);
		} else if(var2 == Keyboard.KEY_DOWN && this.islandIndex + 1 < this.islands.size()) {
			this.selectIsland(this.islandIndex + 1);
		} else if(var2 == Keyboard.KEY_SPACE || var2 == Keyboard.KEY_T) {
			this.toggleDayNight();
		}

	}

	protected final void actionPerformed(GuiButton var1) {
		if(var1.enabled) {
			if(var1.id == 0) {
				this.mc.displayGuiScreen(this.parent);
			} else if(var1.id == 10 && this.islandIndex > 0) {
				this.selectIsland(this.islandIndex - 1);
			} else if(var1.id == 11 && this.islandIndex + 1 < this.islands.size()) {
				this.selectIsland(this.islandIndex + 1);
			} else if(var1.id == 1 && this.slideIndex > 0) {
				--this.slideIndex;
				this.loadCurrentImage();
				this.updateButtons();
			} else if(var1.id == 2 && this.slideIndex + 1 < this.getActiveFrames().size()) {
				++this.slideIndex;
				this.loadCurrentImage();
				this.updateButtons();
			} else if(var1.id == 3) {
				this.toggleDayNight();
			} else if(var1.id == 4) {
				InbedevSaveManager.ArchiveIsland var2 = this.getCurrentIsland();
				if(var2 != null && var2.hasSaveFile()) {
					if(var2.isCurrent) {
						if(this.parent instanceof GuiIngameMenu && this.mc.theWorld != null && !this.mc.visitingArchive) {
							this.mc.displayGuiScreen((GuiScreen)null);
							this.mc.setIngameFocus();
						} else if(this.mc.loadCurrentWorld()) {
							this.mc.displayGuiScreen((GuiScreen)null);
							this.mc.setIngameFocus();
						}
					} else {
						this.mc.enterArchivedWorld(var2.saveFile, this.islandIndex);
					}
				}
			} else if(var1.id == 5) {
				InbedevSaveManager.ArchiveIsland var3 = this.getCurrentIsland();
				if(var3 != null) {
					File var4 = var3.hasSaveFile() ? var3.saveFile : var3.folder;
					if(InbedevSaveManager.openInFileManager(var4)) {
						this.statusMessage = "Opened: " + var4.getName();
					} else {
						this.statusMessage = "Saved at: " + (var4 != null ? var4.getAbsolutePath() : "");
					}

					this.statusTicks = 100;
				}
			}
		}

	}

	public final void drawScreen(int var1, int var2, float var3) {
		this.drawDefaultBackground();
		drawCenteredString(this.fontRenderer, "Archive", this.width / 2, 6, 16777215);
		InbedevSaveManager.ArchiveIsland var4 = this.getCurrentIsland();
		if(var4 == null) {
			drawCenteredString(this.fontRenderer, "No islands recorded yet.", this.width / 2, this.height / 2 - 4, 10526880);
		} else {
			String var5 = "Island " + (this.islandIndex + 1) + "/" + this.islands.size() + " - " + var4.title;
			if(var4.subtitle != null && var4.subtitle.length() > 0 && !var4.isCurrent) {
				var5 = var5 + " (" + var4.subtitle + ")";
			}

			drawCenteredString(this.fontRenderer, var5, this.width / 2, 18, var4.isCurrent ? 16777045 : 10526880);
			int var6 = 12;
			int var7 = 30;
			int var8 = this.width - 24;
			int var9 = this.height - 92;
			if(var8 > 16 && var9 > 16) {
				drawRect(var6 - 2, var7 - 2, var6 + var8 + 2, var7 + var9 + 2, -6250336);
				drawRect(var6, var7, var6 + var8, var7 + var9, -16777216);
				if(this.currentTexture != null) {
					this.currentTexture.drawContain(var6 + 2, var7 + 2, var8 - 4, var9 - 4);
				} else {
					drawCenteredString(this.fontRenderer, "No screenshots yet for this island", this.width / 2, var7 + var9 / 2 - 4, 10526880);
				}
			}

			if(this.statusMessage != null) {
				drawCenteredString(this.fontRenderer, this.statusMessage, this.width / 2, this.height - 58, 5635925);
			} else {
				List var10 = var4.getFrames(this.nightMode);
				if(!var10.isEmpty() && this.slideIndex >= 0 && this.slideIndex < var10.size()) {
					InbedevSaveManager.SlideFrame var11 = (InbedevSaveManager.SlideFrame)var10.get(this.slideIndex);
					String var12 = (this.nightMode ? "Night " : "Day ") + (this.slideIndex + 1) + "/" + var10.size() + " - " + var11.label + " (" + InbedevSaveManager.formatScreenshotLabel(var11.file) + ")";
					drawCenteredString(this.fontRenderer, var12, this.width / 2, this.height - 58, 14737632);
				}
			}
		}

		super.drawScreen(var1, var2, var3);
	}
}
