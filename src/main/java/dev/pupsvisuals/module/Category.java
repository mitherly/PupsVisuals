package dev.pupsvisuals.module;

public enum Category {
	HUD("HUD", "Интерфейс и виджеты"),
	COMBAT("Combat", "Боевые визуалы"),
	WORLD("World", "Мир, небо и эффекты"),
	PLAYER("Player", "Камера и модель игрока"),
	THEME("Theme", "Палитра и оформление");

	public final String title;
	public final String subtitle;

	Category(String title, String subtitle) {
		this.title = title;
		this.subtitle = subtitle;
	}
}
