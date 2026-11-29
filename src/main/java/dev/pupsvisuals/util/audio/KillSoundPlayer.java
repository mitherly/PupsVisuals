package dev.pupsvisuals.util.audio;

import dev.pupsvisuals.PupsVisuals;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundCategory;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Проигрыватель голосовой озвучки серий убийств (OpenGameArt CC-BY 3.0).
 */
public final class KillSoundPlayer {
	private static final ExecutorService AUDIO_EXEC = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "PupsVisuals-KillAudio");
		t.setDaemon(true);
		return t;
	});

	private static final Map<String, byte[]> SOUND_CACHE = new ConcurrentHashMap<>();

	private KillSoundPlayer() {}

	public static void playForStreak(int streak, float moduleVolume, boolean includeFirstKill) {
		if (streak < 1) return;
		if (streak == 1 && !includeFirstKill) return;

		String clipName = switch (streak) {
			case 1 -> "firstblood";
			case 2 -> "doublekill";
			case 3 -> "triplekill";
			case 4 -> "megakill";
			case 5 -> "rampage";
			case 6 -> "dominating";
			default -> "godlike";
		};
		playAsync(clipName, moduleVolume);
	}

	public static void playAsync(String clipName, float volumeSetting) {
		if (clipName == null || clipName.isEmpty()) return;
		AUDIO_EXEC.execute(() -> {
			try {
				byte[] wavBytes = SOUND_CACHE.computeIfAbsent(clipName, KillSoundPlayer::loadBytes);
				if (wavBytes == null || wavBytes.length == 0) return;

				MinecraftClient mc = MinecraftClient.getInstance();
				float masterVol = mc.options != null ? mc.options.getSoundVolume(SoundCategory.MASTER) : 1.0f;
				float finalGain = Math.max(0.0f, Math.min(1.5f, volumeSetting * Math.max(0.15f, masterVol)));
				if (finalGain <= 0.01f) return;

				AudioInputStream ais = AudioSystem.getAudioInputStream(new BufferedInputStream(new ByteArrayInputStream(wavBytes)));
				Clip clip = AudioSystem.getClip();
				clip.open(ais);

				if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
					FloatControl ctrl = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
					float dB = (float) (20.0 * Math.log10(Math.max(0.001f, finalGain)));
					ctrl.setValue(Math.max(ctrl.getMinimum(), Math.min(ctrl.getMaximum(), dB)));
				}

				clip.addLineListener(ev -> {
					if (ev.getType() == LineEvent.Type.STOP) {
						clip.close();
						try {
							ais.close();
						} catch (Exception ignored) {
						}
					}
				});
				clip.start();
			} catch (Exception e) {
				PupsVisuals.LOGGER.debug("KillSoundPlayer error for {}: {}", clipName, e.getMessage());
			}
		});
	}

	private static byte[] loadBytes(String clipName) {
		String res = "/assets/pupsvisuals/sounds/announcer/" + clipName + ".wav";
		try (InputStream in = KillSoundPlayer.class.getResourceAsStream(res)) {
			if (in == null) return new byte[0];
			return in.readAllBytes();
		} catch (Exception e) {
			return new byte[0];
		}
	}
}
