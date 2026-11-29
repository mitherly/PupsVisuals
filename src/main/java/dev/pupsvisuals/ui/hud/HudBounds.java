package dev.pupsvisuals.ui.hud;

public class HudBounds {
	private float x;
	private float y;
	private float width;
	private float height;
	private float scale = 1.0f;

	public HudBounds(float x, float y, float width, float height) {
		this.x = x;
		this.y = y;
		this.width = width;
		this.height = height;
	}

	public float getX() {
		return x;
	}

	public void setX(float x) {
		this.x = x;
	}

	public float getY() {
		return y;
	}

	public void setY(float y) {
		this.y = y;
	}

	public float getWidth() {
		return width;
	}

	public void setWidth(float width) {
		this.width = width;
	}

	public float getHeight() {
		return height;
	}

	public void setHeight(float height) {
		this.height = height;
	}

	public float getScale() {
		return scale;
	}

	public void setScale(float scale) {
		this.scale = Math.max(0.10f, Math.min(2.50f, scale));
	}

	public float getScaledWidth() {
		return width * scale;
	}

	public float getScaledHeight() {
		return height * scale;
	}

	public void clampToScreen(int screenWidth, int screenHeight) {
		if (screenWidth <= 0 || screenHeight <= 0) return;
		float sw = getScaledWidth();
		float sh = getScaledHeight();
		x = Math.max(4.0f, Math.min(screenWidth - sw - 4.0f, x));
		y = Math.max(4.0f, Math.min(screenHeight - sh - 4.0f, y));
	}

	public boolean contains(double mouseX, double mouseY) {
		float w = Math.max(12.0f, getScaledWidth());
		float h = Math.max(10.0f, getScaledHeight());
		return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
	}

	public boolean containsResizeHandle(double mouseX, double mouseY) {
		float hx = x + Math.max(12.0f, getScaledWidth());
		float hy = y + Math.max(10.0f, getScaledHeight());
		return Math.abs(mouseX - hx) <= 6.5f && Math.abs(mouseY - hy) <= 6.5f;
	}
}
