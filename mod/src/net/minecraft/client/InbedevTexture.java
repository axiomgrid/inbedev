package net.minecraft.client;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import javax.imageio.ImageIO;
import net.minecraft.client.render.Tessellator;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

public final class InbedevTexture {
	public final int textureId;
	public final int width;
	public final int height;
	public final long lastModified;

	private InbedevTexture(int var1, int var2, int var3, long var4) {
		this.textureId = var1;
		this.width = var2;
		this.height = var3;
		this.lastModified = var4;
	}

	public static InbedevTexture loadFromFile(File var0, int var1) {
		if(var0 != null && var0.exists() && var0.isFile() && var0.length() > 0L) {
			try {
				BufferedImage var2 = ImageIO.read(var0);
				if(var2 == null) {
					return null;
				} else {
					int var3 = var2.getWidth();
					int var4 = var2.getHeight();
					if(var3 <= 0 || var4 <= 0) {
						return null;
					} else {
						int var5 = var3;
						int var6 = var4;
						if(var1 > 0 && (var3 > var1 || var4 > var1)) {
							if(var3 >= var4) {
								var5 = var1;
								var6 = Math.max(1, var4 * var1 / var3);
							} else {
								var6 = var1;
								var5 = Math.max(1, var3 * var1 / var4);
							}

							BufferedImage var7 = new BufferedImage(var5, var6, BufferedImage.TYPE_INT_ARGB);
							Graphics2D var8 = var7.createGraphics();
							var8.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
							var8.drawImage(var2, 0, 0, var5, var6, null);
							var8.dispose();
							var2 = var7;
						}

						int[] var16 = new int[var5 * var6];
						var2.getRGB(0, 0, var5, var6, var16, 0, var5);
						ByteBuffer var17 = BufferUtils.createByteBuffer(var5 * var6 * 4);

						for(int var9 = 0; var9 < var16.length; ++var9) {
							int var10 = var16[var9];
							var17.put((byte)(var10 >> 16 & 255));
							var17.put((byte)(var10 >> 8 & 255));
							var17.put((byte)(var10 & 255));
							var17.put((byte)(var10 >>> 24 & 255));
						}

						var17.flip();
						IntBuffer var18 = BufferUtils.createIntBuffer(1);
						GL11.glGenTextures(var18);
						int var11 = var18.get(0);
						GL11.glBindTexture(GL11.GL_TEXTURE_2D, var11);
						GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
						GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
						GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_CLAMP);
						GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_CLAMP);
						GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, var5, var6, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, var17);
						return new InbedevTexture(var11, var5, var6, var0.lastModified());
					}
				}
			} catch (Throwable var12) {
				var12.printStackTrace();
				return null;
			}
		} else {
			return null;
		}
	}

	public final void drawCover(int var1, int var2) {
		float var3 = (float)var1 / (float)Math.max(1, var2);
		float var4 = (float)this.width / (float)Math.max(1, this.height);
		float var5 = 0.0F;
		float var6 = 1.0F;
		float var7 = 0.0F;
		float var8 = 1.0F;
		if(var4 > var3) {
			float var9 = var3 / var4;
			var5 = (1.0F - var9) * 0.5F;
			var6 = 1.0F - var5;
		} else {
			float var10 = var4 / var3;
			var7 = (1.0F - var10) * 0.5F;
			var8 = 1.0F - var7;
		}

		GL11.glDisable(GL11.GL_LIGHTING);
		GL11.glDisable(GL11.GL_FOG);
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, this.textureId);
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		Tessellator var11 = Tessellator.instance;
		var11.startDrawingQuads();
		var11.setColorOpaque_I(16777215);
		var11.addVertexWithUV(0.0F, (float)var2, 0.0F, var5, var8);
		var11.addVertexWithUV((float)var1, (float)var2, 0.0F, var6, var8);
		var11.addVertexWithUV((float)var1, 0.0F, 0.0F, var6, var7);
		var11.addVertexWithUV(0.0F, 0.0F, 0.0F, var5, var7);
		var11.draw();
	}

	public final void drawContain(int var1, int var2, int var3, int var4) {
		float var5 = (float)var3 / (float)Math.max(1, var4);
		float var6 = (float)this.width / (float)Math.max(1, this.height);
		int var7 = var3;
		int var8 = var4;
		if(var6 > var5) {
			var8 = Math.max(1, (int)((float)var3 / var6));
		} else {
			var7 = Math.max(1, (int)((float)var4 * var6));
		}

		int var9 = var1 + (var3 - var7) / 2;
		int var10 = var2 + (var4 - var8) / 2;
		GL11.glDisable(GL11.GL_LIGHTING);
		GL11.glDisable(GL11.GL_FOG);
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, this.textureId);
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		Tessellator var11 = Tessellator.instance;
		var11.startDrawingQuads();
		var11.setColorOpaque_I(16777215);
		var11.addVertexWithUV((float)var9, (float)(var10 + var8), 0.0F, 0.0F, 1.0F);
		var11.addVertexWithUV((float)(var9 + var7), (float)(var10 + var8), 0.0F, 1.0F, 1.0F);
		var11.addVertexWithUV((float)(var9 + var7), (float)var10, 0.0F, 1.0F, 0.0F);
		var11.addVertexWithUV((float)var9, (float)var10, 0.0F, 0.0F, 0.0F);
		var11.draw();
	}

	public final void dispose() {
		if(this.textureId > 0) {
			IntBuffer var1 = BufferUtils.createIntBuffer(1);
			var1.put(this.textureId);
			var1.flip();
			GL11.glDeleteTextures(var1);
		}

	}
}
