package net.minecraft.client.gui;

import net.minecraft.client.InbedevSaveManager;
import org.lwjgl.input.Keyboard;

public final class GuiSleep extends GuiScreen {
	public final void initGui() {
		this.controlList.clear();
		this.controlList.add(new GuiButton(0, this.width / 2 - 100, this.height - 40, "Leave Bed"));
	}

	protected final void keyTyped(char var1, int var2) {
		if(var2 == Keyboard.KEY_ESCAPE) {
			this.wakeUpEarly();
		}

	}

	protected final void actionPerformed(GuiButton var1) {
		if(var1.id == 0) {
			this.wakeUpEarly();
		}

	}

	private void wakeUpEarly() {
		if(this.mc != null && this.mc.thePlayer != null && this.mc.thePlayer.isPlayerSleeping()) {
			if(this.mc.thePlayer.getSleepTimer() >= 92) {
				return;
			}
			this.mc.thePlayer.wakeUpPlayer(true, false);
		} else if(this.mc != null) {
			this.mc.displayGuiScreen((GuiScreen)null);
		}

	}

	public final void updateScreen() {
		if(this.mc == null || this.mc.thePlayer == null || !this.mc.thePlayer.isPlayerSleeping()) {
			if(this.mc != null) {
				this.mc.displayGuiScreen((GuiScreen)null);
			}
		} else if(!this.controlList.isEmpty()) {
			((GuiButton)this.controlList.get(0)).enabled = this.mc.thePlayer.getSleepTimer() < 92;
		}

	}

	public final void drawScreen(int var1, int var2, float var3) {
		if(this.mc != null && this.mc.thePlayer != null && this.mc.thePlayer.isPlayerSleeping()) {
			float var4 = ((float)this.mc.thePlayer.getSleepTimer() + var3) / 92.0F;
			if(var4 > 1.0F) {
				var4 = 1.0F;
			}

			int var7 = 0;
			String var8 = InbedevSaveManager.getDreamBiasForBedColor(this.mc.getSleepingBedColor());
			if(InbedevSaveManager.CATEGORY_SWEET.equals(var8)) {
				var7 = 2826764;
			} else if(InbedevSaveManager.CATEGORY_NIGHTMARE.equals(var8)) {
				var7 = 2623498;
			} else if(InbedevSaveManager.CATEGORY_NORMAL.equals(var8)) {
				var7 = 727574;
			}

			int var5 = (int)(var4 * 245.0F) << 24 | var7;
			drawRect(0, 0, this.width, this.height, var5);
			String var6 = this.mc.isInDream() ? "Descending to Dream Layer " + (this.mc.getDreamDepth() + 1) + "..." : "Falling asleep...";
			drawCenteredString(this.fontRenderer, var6, this.width / 2, this.height - 60, 16777215);
		}

		super.drawScreen(var1, var2, var3);
	}

	public final boolean doesGuiPauseGame() {
		return false;
	}
}
