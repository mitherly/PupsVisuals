package dev.pupsvisuals.ui.notify;

import dev.pupsvisuals.util.anim.Animation;

import java.util.ArrayList;
import java.util.List;

public class NotificationManager {
	public enum Type {
		ENABLE(0xFF22C55E),
		DISABLE(0xFFEF4444),
		INFO(0xFF38BDF8),
		SUCCESS(0xFF8B5CF6);

		public final int accentColor;

		Type(int accentColor) {
			this.accentColor = accentColor;
		}
	}

	public static class Notification {
		public final String title;
		public final String message;
		public final Type type;
		public final long createdAtMs;
		public final long durationMs;
		public final Animation slideAnim = new Animation(0.0, 12.0);
		public final Animation yAnim = new Animation(0.0, 14.0);
		public boolean initializedY = false;

		public Notification(String title, String message, Type type, long durationMs) {
			this.title = title;
			this.message = message;
			this.type = type;
			this.createdAtMs = System.currentTimeMillis();
			this.durationMs = durationMs;
			this.slideAnim.setTarget(1.0);
		}

		public boolean isExpired() {
			return System.currentTimeMillis() - createdAtMs > durationMs;
		}

		public float getRemainingFraction() {
			long elapsed = System.currentTimeMillis() - createdAtMs;
			return Math.max(0.0f, Math.min(1.0f, 1.0f - (elapsed / (float) durationMs)));
		}
	}

	private final List<Notification> notifications = new ArrayList<>();
	private static final int MAX_VISIBLE = 5;

	public void push(String title, String message, Type type) {
		push(title, message, type, 2400L);
	}

	public void push(String title, String message, Type type, long durationMs) {
		if (notifications.size() >= MAX_VISIBLE) {
			notifications.remove(0);
		}
		notifications.add(new Notification(title, message, type, durationMs));
	}

	public List<Notification> getActiveAndPrune() {
		for (int i = notifications.size() - 1; i >= 0; i--) {
			Notification n = notifications.get(i);
			if (n.isExpired()) {
				n.slideAnim.setTarget(0.0);
				if (n.slideAnim.update() <= 0.02) {
					notifications.remove(i);
				}
			} else {
				n.slideAnim.setTarget(1.0);
				n.slideAnim.update();
			}
		}
		return notifications;
	}
}
