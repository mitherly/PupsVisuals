package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.NumberSetting;

public class ChatAnimationsModule extends Module {
	public final NumberSetting speed = addSetting(new NumberSetting("Скорость", "Скорость плавного выезда сообщений", 12.0, 4.0, 24.0, 1.0));
	public final NumberSetting offset = addSetting(new NumberSetting("Сдвиг", "Начальное смещение нового сообщения", 14.0, 4.0, 32.0, 1.0));

	private long lastMessageNanos = 0L;

	public ChatAnimationsModule() {
		super("ChatAnimations", "Плавное выезжание новых сообщений в чате", Category.HUD, true);
	}

	public void onNewMessage() {
		lastMessageNanos = System.nanoTime();
	}

	public float getCurrentYOffset() {
		if (!isEnabled() || lastMessageNanos == 0L) return 0.0f;
		double sec = (System.nanoTime() - lastMessageNanos) / 1_000_000_000.0;
		double factor = Math.exp(-speed.getValue() * sec);
		if (factor < 0.01) return 0.0f;
		return (float) (offset.getValue() * factor);
	}
}
