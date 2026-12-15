package net.minecraft.client.gui;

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
		}

	}

	public final void drawScreen(int var1, int var2, float var3) {
		if(this.mc != null && this.mc.thePlayer != null && this.mc.thePlayer.isPlayerSleeping()) {
			float var4 = ((float)this.mc.thePlayer.getSleepTimer() + var3) / 100.0F;
			if(var4 > 1.0F) {
				var4 = 1.0F;
			}

			int var5 = (int)(var4 * 220.0F) << 24;
			drawRect(0, 0, this.width, this.height, var5);
			drawCenteredString(this.fontRenderer, "Sleeping...", this.width / 2, this.height - 60, 16777215);
		}

		super.drawScreen(var1, var2, var3);
	}

	public final boolean doesGuiPauseGame() {
		return false;
	}
}
