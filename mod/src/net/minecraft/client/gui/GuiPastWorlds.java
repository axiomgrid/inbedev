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
	private boolean sortByScore = false;
	private int filterMode = 0; // 0=All, 1=Normal, 2=Sweet, 3=Nightmare, 4=Pinned
	private boolean fullscreenMap = false;
	private InbedevSaveManager.JournalStats journalStats = new InbedevSaveManager.JournalStats();
	private boolean renaming = false;
	private String renameBuffer = "";
	private int cursorTicks = 0;
	private int refreshCounter = 0;
	private InbedevTexture currentTexture = null;
	private String statusMessage = null;
	private int statusTicks = 0;
	private GuiButton btnSort;
	private GuiButton btnFilter;
	private GuiButton btnPin;
	private GuiButton btnRename;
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

	private String getFilterCategory() {
		if(this.filterMode == 1) {
			return InbedevSaveManager.CATEGORY_NORMAL;
		} else if(this.filterMode == 2) {
			return InbedevSaveManager.CATEGORY_SWEET;
		} else if(this.filterMode == 3) {
			return InbedevSaveManager.CATEGORY_NIGHTMARE;
		} else {
			return this.filterMode == 4 ? InbedevSaveManager.FILTER_PINNED : null;
		}
	}

	private String getFilterButtonLabel() {
		if(this.filterMode == 1) {
			return "Show: Normal";
		} else if(this.filterMode == 2) {
			return "Show: Sweet";
		} else if(this.filterMode == 3) {
			return "Show: Nightmare";
		} else {
			return this.filterMode == 4 ? "Show: Pinned" : "Show: All";
		}
	}

	public final void initGui() {
		this.controlList.clear();
		this.journalStats = InbedevSaveManager.readJournalStats(this.mc.mcDataDir);
		this.entries = InbedevSaveManager.listDayDreamEntries(this.mc.mcDataDir, this.sortByScore, this.getFilterCategory());
		if(this.currentIndex < 0) {
			this.currentIndex = 0;
		}

		if(this.currentIndex >= this.entries.size()) {
			this.currentIndex = Math.max(0, this.entries.size() - 1);
		}

		this.btnSort = new GuiButton(6, 6, 6, 78, 20, this.sortByScore ? "Sort: Dreamt" : "Sort: Recent");
		this.btnFilter = new GuiButton(8, 86, 6, 90, 20, this.getFilterButtonLabel());
		this.btnPin = new GuiButton(9, this.width - 122, 6, 48, 20, "Pin");
		this.btnRename = new GuiButton(7, this.width - 70, 6, 64, 20, "Rename");
		int var1 = this.height - 28;
		this.btnPrev = new GuiButton(1, this.width / 2 - 170, var1, 68, 20, "< Prev");
		this.btnOpenSave = new GuiButton(5, this.width / 2 - 98, var1, 104, 20, "Open .mclevel");
		this.btnDone = new GuiButton(0, this.width / 2 + 10, var1, 88, 20, "Done");
		this.btnNext = new GuiButton(2, this.width / 2 + 102, var1, 68, 20, "Next >");
		this.controlList.add(this.btnSort);
		this.controlList.add(this.btnFilter);
		this.controlList.add(this.btnPin);
		this.controlList.add(this.btnRename);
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
		this.btnSort.displayString = this.sortByScore ? "Sort: Dreamt" : "Sort: Recent";
		this.btnSort.enabled = !this.renaming && this.entries.size() > 1;
		this.btnFilter.displayString = this.getFilterButtonLabel();
		this.btnFilter.enabled = !this.renaming;
		this.btnPrev.enabled = !this.renaming && this.currentIndex > 0;
		this.btnNext.enabled = !this.renaming && this.currentIndex + 1 < this.entries.size();
		InbedevSaveManager.DreamEntry var1 = this.getCurrentEntry();
		boolean var2 = var1 != null && !var1.isWakingWorld && !InbedevSaveManager.ORIGIN_LEGACY.equals(var1.origin) && var1.folder != null;
		this.btnPin.displayString = var1 != null && var1.pinned ? "Unpin" : "Pin";
		this.btnPin.enabled = !this.renaming && var2;
		this.btnRename.displayString = this.renaming ? "Save Name" : "Rename";
		this.btnRename.enabled = var2;
		this.btnDone.displayString = this.renaming ? "Cancel" : "Done";
		if(var1 == null || this.renaming) {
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
		++this.cursorTicks;
		if(this.statusTicks > 0) {
			--this.statusTicks;
			if(this.statusTicks == 0) {
				this.statusMessage = null;
			}
		}

		// Auto-refresh if an async PNG write completes while viewing Day Dreams
		if(this.currentTexture == null) {
			++this.refreshCounter;
			if(this.refreshCounter >= 5) {
				this.refreshCounter = 0;
				InbedevSaveManager.DreamEntry var1 = this.getCurrentEntry();
				if(var1 != null) {
					File var2 = var1.screenshotFile;
					if(var2 == null && var1.isWakingWorld && this.mc != null && this.mc.mcDataDir != null) {
						var2 = InbedevSaveManager.getScreenshotFile(this.mc.mcDataDir);
					} else if(var2 == null && var1.folder != null) {
						var2 = new File(var1.folder, InbedevSaveManager.DREAM_MAP_FILE_NAME);
					}

					if(var2 != null && var2.exists() && var2.isFile() && var2.length() > 0L) {
						this.currentTexture = InbedevTexture.loadFromFile(var2, 1024);
					}
				}
			}
		}

	}

	public final void onGuiClosed() {
		if(this.currentTexture != null) {
			this.currentTexture.dispose();
			this.currentTexture = null;
		}

	}

	private void commitRename() {
		InbedevSaveManager.DreamEntry var1 = this.getCurrentEntry();
		this.renaming = false;
		if(var1 != null && InbedevSaveManager.renameDreamEntry(var1, this.renameBuffer)) {
			this.statusMessage = var1.customName.length() > 0 ? "Named: " + var1.customName : "Cleared custom name";
			this.statusTicks = 80;
		}

		this.updateButtons();
	}

	protected final void handleMouseWheel(int var1) {
		if(!this.renaming) {
			if(var1 > 0 && this.currentIndex > 0) {
				--this.currentIndex;
				this.loadCurrentImage();
				this.updateButtons();
			} else if(var1 < 0 && this.currentIndex + 1 < this.entries.size()) {
				++this.currentIndex;
				this.loadCurrentImage();
				this.updateButtons();
			}
		}

	}

	protected final void drawSlotInventory(int var1, int var2, int var3) {
		if(var3 == 0) {
			if(this.fullscreenMap) {
				this.fullscreenMap = false;
				return;
			}

			if(!this.renaming && this.currentTexture != null && var1 >= 12 && var1 <= this.width - 12 && var2 >= 30 && var2 <= this.height - 38) {
				this.fullscreenMap = true;
				return;
			}
		}

		super.drawSlotInventory(var1, var2, var3);
	}

	protected final void keyTyped(char var1, int var2) {
		if(this.renaming) {
			if(var2 == Keyboard.KEY_ESCAPE) {
				this.renaming = false;
				this.updateButtons();
			} else if(var2 == Keyboard.KEY_RETURN) {
				this.commitRename();
			} else if(var2 == Keyboard.KEY_BACK) {
				if(this.renameBuffer.length() > 0) {
					this.renameBuffer = this.renameBuffer.substring(0, this.renameBuffer.length() - 1);
				}
			} else if(var1 >= 32 && var1 < 127 && var1 != '=' && this.renameBuffer.length() < 28) {
				this.renameBuffer = this.renameBuffer + var1;
			}

		} else if(this.fullscreenMap) {
			if(var2 == Keyboard.KEY_ESCAPE || var2 == Keyboard.KEY_F || var2 == Keyboard.KEY_Z) {
				this.fullscreenMap = false;
			} else if(var2 == Keyboard.KEY_LEFT && this.currentIndex > 0) {
				--this.currentIndex;
				this.loadCurrentImage();
				this.updateButtons();
			} else if(var2 == Keyboard.KEY_RIGHT && this.currentIndex + 1 < this.entries.size()) {
				++this.currentIndex;
				this.loadCurrentImage();
				this.updateButtons();
			} else if(var2 == Keyboard.KEY_HOME && !this.entries.isEmpty() && this.currentIndex != 0) {
				this.currentIndex = 0;
				this.loadCurrentImage();
				this.updateButtons();
			} else if(var2 == Keyboard.KEY_END && !this.entries.isEmpty() && this.currentIndex != this.entries.size() - 1) {
				this.currentIndex = this.entries.size() - 1;
				this.loadCurrentImage();
				this.updateButtons();
			}

		} else {
			if(var2 == Keyboard.KEY_ESCAPE) {
				this.mc.displayGuiScreen(this.parent);
			} else if((var2 == Keyboard.KEY_F || var2 == Keyboard.KEY_Z) && this.currentTexture != null) {
				this.fullscreenMap = true;
			} else if(var2 == Keyboard.KEY_LEFT && this.currentIndex > 0) {
				--this.currentIndex;
				this.loadCurrentImage();
				this.updateButtons();
			} else if(var2 == Keyboard.KEY_RIGHT && this.currentIndex + 1 < this.entries.size()) {
				++this.currentIndex;
				this.loadCurrentImage();
				this.updateButtons();
			} else if(var2 == Keyboard.KEY_HOME && !this.entries.isEmpty() && this.currentIndex != 0) {
				this.currentIndex = 0;
				this.loadCurrentImage();
				this.updateButtons();
			} else if(var2 == Keyboard.KEY_END && !this.entries.isEmpty() && this.currentIndex != this.entries.size() - 1) {
				this.currentIndex = this.entries.size() - 1;
				this.loadCurrentImage();
				this.updateButtons();
			}

		}
	}

	protected final void actionPerformed(GuiButton var1) {
		if(var1.enabled) {
			if(var1.id == 0) {
				if(this.renaming) {
					this.renaming = false;
					this.updateButtons();
				} else {
					this.mc.displayGuiScreen(this.parent);
				}
			} else if(var1.id == 6 && !this.renaming) {
				File var4 = null;
				InbedevSaveManager.DreamEntry var5 = this.getCurrentEntry();
				if(var5 != null) {
					var4 = var5.folder;
				}

				this.sortByScore = !this.sortByScore;
				this.entries = InbedevSaveManager.listDayDreamEntries(this.mc.mcDataDir, this.sortByScore, this.getFilterCategory());
				this.currentIndex = 0;
				if(var4 != null) {
					for(int var6 = 0; var6 < this.entries.size(); ++var6) {
						InbedevSaveManager.DreamEntry var7 = (InbedevSaveManager.DreamEntry)this.entries.get(var6);
						if(var4.equals(var7.folder) && (var5 == null || var5.isWakingWorld == var7.isWakingWorld)) {
							this.currentIndex = var6;
							break;
						}
					}
				}

				this.loadCurrentImage();
				this.updateButtons();
			} else if(var1.id == 8 && !this.renaming) {
				this.filterMode = (this.filterMode + 1) % 5;
				this.entries = InbedevSaveManager.listDayDreamEntries(this.mc.mcDataDir, this.sortByScore, this.getFilterCategory());
				this.currentIndex = 0;
				this.loadCurrentImage();
				this.updateButtons();
			} else if(var1.id == 9 && !this.renaming) {
				InbedevSaveManager.DreamEntry var9 = this.getCurrentEntry();
				if(var9 != null && InbedevSaveManager.toggleDreamPin(var9)) {
					this.statusMessage = var9.pinned ? "Pinned dream" : "Unpinned dream";
					this.statusTicks = 70;
					if(this.filterMode == 4 && !var9.pinned) {
						this.entries = InbedevSaveManager.listDayDreamEntries(this.mc.mcDataDir, this.sortByScore, this.getFilterCategory());
						if(this.currentIndex >= this.entries.size()) {
							this.currentIndex = Math.max(0, this.entries.size() - 1);
						}
						this.loadCurrentImage();
					}
					this.updateButtons();
				}
			} else if(var1.id == 7) {
				if(this.renaming) {
					this.commitRename();
				} else {
					InbedevSaveManager.DreamEntry var8 = this.getCurrentEntry();
					if(var8 != null && !var8.isWakingWorld && !InbedevSaveManager.ORIGIN_LEGACY.equals(var8.origin)) {
						this.renaming = true;
						this.renameBuffer = var8.customName != null ? var8.customName : "";
						this.updateButtons();
					}
				}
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

	private void drawDreamyVignette(int var1, int var2, int var3, int var4) {
		int var5 = Math.min(18, var4 / 5);
		int var6 = Math.min(18, var3 / 5);
		if(var5 > 2 && var6 > 2) {
			// Soft hazy lavender-dark top/bottom/side vignette to give Day Dreams a dreamlike framing
			drawGradientRect(var1, var2, var1 + var3, var2 + var5, -1726606816, 1445904);
			drawGradientRect(var1, var2 + var4 - var5, var1 + var3, var2 + var4, 1445904, -1726606816);
			drawRect(var1, var2, var1 + var6 / 2, var2 + var4, 1142304816);
			drawRect(var1 + var3 - var6 / 2, var2, var1 + var3, var2 + var4, 1142304816);
		}
	}

	public final void drawScreen(int var1, int var2, float var3) {
		InbedevSaveManager.DreamEntry var4 = this.getCurrentEntry();
		if(this.fullscreenMap && this.currentTexture != null && var4 != null) {
			drawRect(0, 0, this.width, this.height, -16777216);
			this.currentTexture.drawContain(4, 4, this.width - 8, this.height - 8);
			this.drawDreamyVignette(4, 4, this.width - 8, this.height - 8);
			String var16 = var4.customName != null && var4.customName.length() > 0 ? "\"" + var4.customName + "\" - " + var4.getDisplayCategory() : var4.getDisplayCategory();
			drawCenteredString(this.fontRenderer, var16 + "  (Click / F / ESC to exit)", this.width / 2, this.height - 12, 12632256);
			return;
		}

		this.fullscreenMap = false;
		this.drawDefaultBackground();
		drawCenteredString(this.fontRenderer, "Day Dreams", this.width / 2, 6, 16777215);
		if(var4 == null) {
			String var13 = this.filterMode == 1 ? "No normal dreams yet." : (this.filterMode == 2 ? "No sweet dreams yet." : (this.filterMode == 3 ? "No nightmares yet." : (this.filterMode == 4 ? "No pinned dreams yet." : "No day dreams yet.")));
			drawCenteredString(this.fontRenderer, var13, this.width / 2, this.height / 2 - 4, 10526880);
		} else {
			String var5 = (var4.pinned ? "* " : "") + (this.currentIndex + 1) + "/" + this.entries.size() + " - ";
			if(var4.customName != null && var4.customName.length() > 0) {
				var5 = var5 + "\"" + var4.customName + "\" | " + var4.getDisplayCategory();
			} else {
				var5 = var5 + var4.getDisplayCategory();
			}

			if(var4.worldDesc != null && var4.worldDesc.length() > 0) {
				var5 = var5 + " (" + var4.worldDesc + ")";
			}

			if(!var4.isWakingWorld && !InbedevSaveManager.ORIGIN_LEGACY.equals(var4.origin)) {
				var5 = var5 + (var4.score >= 3 ? " | Recurring " : " | Dreamt ") + var4.score + "x";
			}

			int var6 = 13421823;
			if(var4.isWakingWorld) {
				var6 = 16777045;
			} else if(InbedevSaveManager.CATEGORY_SWEET.equals(var4.category)) {
				var6 = 5636095;
			} else if(InbedevSaveManager.CATEGORY_NIGHTMARE.equals(var4.category)) {
				var6 = 16733525;
			}

			drawCenteredString(this.fontRenderer, var5, this.width / 2, 18, var6);
			int var7 = 12;
			int var8 = 30;
			int var9 = this.width - 24;
			int var10 = this.height - (this.renaming ? 86 : 68);
			if(var9 > 16 && var10 > 16) {
				drawRect(var7 - 2, var8 - 2, var7 + var9 + 2, var8 + var10 + 2, -6250336);
				drawRect(var7, var8, var7 + var9, var8 + var10, -16777216);
				if(this.currentTexture != null) {
					this.currentTexture.drawContain(var7 + 2, var8 + 2, var9 - 4, var10 - 4);
					this.drawDreamyVignette(var7 + 2, var8 + 2, var9 - 4, var10 - 4);
				} else {
					drawCenteredString(this.fontRenderer, "Capturing day dream...", this.width / 2, var8 + var10 / 2 - 4, 10526880);
				}
			}

			if(this.renaming) {
				int var11 = this.height - 52;
				drawRect(this.width / 2 - 120, var11, this.width / 2 + 120, var11 + 18, -16777216);
				drawRect(this.width / 2 - 121, var11 - 1, this.width / 2 + 121, var11, -6250336);
				drawRect(this.width / 2 - 121, var11 + 18, this.width / 2 + 121, var11 + 19, -6250336);
				String var12 = "Name: " + this.renameBuffer + (this.cursorTicks / 6 % 2 == 0 ? "_" : "");
				drawString(this.fontRenderer, var12, this.width / 2 - 114, var11 + 5, 16777215);
			} else if(this.statusMessage != null) {
				drawCenteredString(this.fontRenderer, this.statusMessage, this.width / 2, this.height - 38, 5635925);
			} else {
				String var14 = var4.timestampLabel != null ? var4.timestampLabel : "";
				if(var4.worldSizeLabel != null && var4.worldSizeLabel.length() > 0) {
					var14 = var14.length() > 0 ? var14 + "  |  " + var4.worldSizeLabel : var4.worldSizeLabel;
				}

				String var15 = InbedevSaveManager.formatPlayTime(var4.playTimeTicks);
				if(var15.length() > 0) {
					var14 = var14.length() > 0 ? var14 + "  |  " + var15 : var15;
				}

				if(!var4.isWakingWorld && var4.bedColorLabel != null && var4.bedColorLabel.length() > 0) {
					var14 = var14.length() > 0 ? var14 + "  |  " + var4.bedColorLabel + " Bed" : var4.bedColorLabel + " Bed";
				}

				if(!var4.isWakingWorld && var4.deepestLayer > 0) {
					var14 = var14.length() > 0 ? var14 + "  |  Layer " + var4.deepestLayer : "Layer " + var4.deepestLayer;
				}

				if(var4.isWakingWorld && this.journalStats != null && this.journalStats.deepestLayer > 0) {
					String var17 = "Max Layer " + this.journalStats.deepestLayer;
					if(this.journalStats.totalDreamVisits > 0) {
						var17 = var17 + " (" + this.journalStats.totalDreamVisits + " visits)";
					}
					var14 = var14.length() > 0 ? var14 + "  |  " + var17 : var17;
				}

				if(var14.length() > 0) {
					drawCenteredString(this.fontRenderer, var14, this.width / 2, this.height - 38, 10526880);
				}
			}
		}

		super.drawScreen(var1, var2, var3);
	}
}
