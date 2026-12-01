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
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Проигрыватель голосовой озвучки и синтезированных 3D-эффектов убийств.
 */
public final class KillSoundPlayer {
	private static final ExecutorService AUDIO_EXEC = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "PupsVisuals-KillAudio");
		t.setDaemon(true);
		return t;
	});

	private static final Map<String, byte[]> SOUND_CACHE = new ConcurrentHashMap<>();
	private static final int SAMPLE_RATE = 44100;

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

	public static void playFx(String fxKey, float volume) {
		if (fxKey == null || fxKey.isEmpty()) return;
		AUDIO_EXEC.execute(() -> {
			byte[] wav = SOUND_CACHE.computeIfAbsent("fx:" + fxKey, k -> buildFxWav(fxKey));
			playWavBytes(wav, volume, fxKey);
		});
	}

	public static void playAsync(String clipName, float volumeSetting) {
		if (clipName == null || clipName.isEmpty()) return;
		AUDIO_EXEC.execute(() -> {
			byte[] wavBytes = SOUND_CACHE.computeIfAbsent(clipName, KillSoundPlayer::loadBytes);
			playWavBytes(wavBytes, volumeSetting, clipName);
		});
	}

	private static void playWavBytes(byte[] wavBytes, float volumeSetting, String label) {
		try {
			if (wavBytes == null || wavBytes.length == 0) return;
			MinecraftClient mc = MinecraftClient.getInstance();
			float masterVol = mc.options != null ? mc.options.getSoundVolume(SoundCategory.MASTER) : 1.0f;
			float finalGain = Math.max(0.0f, Math.min(1.5f, volumeSetting * Math.max(0.18f, masterVol)));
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
					try { ais.close(); } catch (Exception ignored) {}
				}
			});
			clip.start();
		} catch (Exception e) {
			PupsVisuals.LOGGER.debug("KillSoundPlayer error for {}: {}", label, e.getMessage());
		}
	}

	private static byte[] buildFxWav(String fxKey) {
		return switch (fxKey) {
			case "drone_approach" -> synthDroneApproach();
			case "drone_explosion" -> synthDroneExplosion();
			case "ingot_drop" -> synthIngotDrop();
			case "ingot_impact" -> synthIngotImpact();
			default -> new byte[0];
		};
	}

	private static byte[] synthDroneApproach() {
		int n = (int) (SAMPLE_RATE * 0.72);
		double[] pcm = new double[n];
		Random rng = new Random(1337L);
		double p1 = 0, p2 = 0, p3 = 0, lpNoise = 0;
		for (int i = 0; i < n; i++) {
			double t = i / (double) n;
			double pitch = 1.0 + 0.55 * t * t;
			p1 += 2.0 * Math.PI * (145.0 * pitch) / SAMPLE_RATE;
			p2 += 2.0 * Math.PI * (294.0 * pitch) / SAMPLE_RATE;
			p3 += 2.0 * Math.PI * (592.0 * pitch) / SAMPLE_RATE;
			double buzz = 0.42 * Math.sin(p1) + 0.34 * Math.sin(p2) + 0.24 * Math.sin(p3);
			double rotorChop = 0.68 + 0.32 * Math.sin(2.0 * Math.PI * (36.0 + 18.0 * t) * (i / (double) SAMPLE_RATE));
			double rawN = rng.nextDouble() * 2.0 - 1.0;
			lpNoise = lpNoise * 0.88 + rawN * 0.12;
			double env = Math.min(1.0, t * 7.0) * (0.28 + 0.72 * t);
			pcm[i] = (buzz * rotorChop * 0.52 + lpNoise * 0.48) * env * 0.78;
		}
		return wrapPcm16Wav(pcm);
	}

	private static byte[] synthDroneExplosion() {
		int n = (int) (SAMPLE_RATE * 1.05);
		double[] pcm = new double[n];
		Random rng = new Random(4242L);
		double phase = 0, lp = 0;
		for (int i = 0; i < n; i++) {
			double t = i / (double) n;
			double sec = i / (double) SAMPLE_RATE;
			double subFreq = 115.0 * Math.exp(-sec * 8.5) + 28.0;
			phase += 2.0 * Math.PI * subFreq / SAMPLE_RATE;
			double sub = Math.sin(phase) * Math.exp(-sec * 3.8);

			double noise = rng.nextDouble() * 2.0 - 1.0;
			double lpCut = 0.28 * Math.exp(-sec * 3.5) + 0.03;
			lp = lp + (noise - lp) * lpCut;
			double snap = (sec < 0.03 ? (1.0 - sec / 0.03) * noise * 0.9 : 0.0);
			double roar = lp * Math.exp(-sec * 2.9) * 1.65;
			double tailFade = t > 0.82 ? (1.0 - (t - 0.82) / 0.18) : 1.0;
			pcm[i] = Math.tanh((sub * 0.85 + roar + snap) * 1.35) * 0.86 * tailFade;
		}
		return wrapPcm16Wav(pcm);
	}

	private static byte[] synthIngotDrop() {
		int n = (int) (SAMPLE_RATE * 0.60);
		double[] pcm = new double[n];
		Random rng = new Random(9001L);
		double lp = 0, whPhase = 0;
		for (int i = 0; i < n; i++) {
			double t = i / (double) n;
			double sec = i / (double) SAMPLE_RATE;
			double noise = rng.nextDouble() * 2.0 - 1.0;
			double cut = 0.06 + 0.16 * t;
			lp = lp + (noise - lp) * cut;
			whPhase += 2.0 * Math.PI * (760.0 - 440.0 * t * t) / SAMPLE_RATE;
			double whistle = Math.sin(whPhase) * 0.18;
			double env = Math.sin(Math.min(1.0, t * 1.1) * Math.PI * 0.72) * (0.25 + 0.75 * t);
			pcm[i] = (lp * 1.35 + whistle) * env * 0.65;
		}
		return wrapPcm16Wav(pcm);
	}

	private static byte[] synthIngotImpact() {
		int n = (int) (SAMPLE_RATE * 0.95);
		double[] pcm = new double[n];
		double subPhase = 0;
		double[] bellFreqs = {216.0, 349.0, 587.0, 918.0, 1340.0};
		double[] coinTimes = {0.16, 0.25, 0.34};
		double[] coinFreqs = {2093.0, 2637.0, 3136.0};
		for (int i = 0; i < n; i++) {
			double sec = i / (double) SAMPLE_RATE;
			subPhase += 2.0 * Math.PI * (96.0 * Math.exp(-sec * 12.0) + 38.0) / SAMPLE_RATE;
			double punch = Math.sin(subPhase) * Math.exp(-sec * 6.5) * 0.75;

			double clang = 0.0;
			for (int k = 0; k < bellFreqs.length; k++) {
				double amp = 0.32 / (1.0 + k * 0.55);
				clang += Math.sin(2.0 * Math.PI * bellFreqs[k] * sec) * amp * Math.exp(-sec * (3.2 + k * 1.1));
			}

			double coins = 0.0;
			for (int c = 0; c < coinTimes.length; c++) {
				if (sec >= coinTimes[c]) {
					double dt = sec - coinTimes[c];
					coins += Math.sin(2.0 * Math.PI * coinFreqs[c] * dt) * 0.16 * Math.exp(-dt * 9.5);
				}
			}

			double fade = sec > 0.78 ? Math.max(0.0, 1.0 - (sec - 0.78) / 0.17) : 1.0;
			pcm[i] = Math.tanh((punch + clang + coins) * 1.15) * 0.85 * fade;
		}
		return wrapPcm16Wav(pcm);
	}

	private static byte[] wrapPcm16Wav(double[] samples) {
		int dataSize = samples.length * 2;
		ByteBuffer buf = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN);
		buf.put("RIFF".getBytes());
		buf.putInt(36 + dataSize);
		buf.put("WAVE".getBytes());
		buf.put("fmt ".getBytes());
		buf.putInt(16);
		buf.putShort((short) 1);
		buf.putShort((short) 1);
		buf.putInt(SAMPLE_RATE);
		buf.putInt(SAMPLE_RATE * 2);
		buf.putShort((short) 2);
		buf.putShort((short) 16);
		buf.put("data".getBytes());
		buf.putInt(dataSize);
		for (double s : samples) {
			double clamped = Math.max(-1.0, Math.min(1.0, s));
			buf.putShort((short) Math.round(clamped * 32767.0));
		}
		return buf.array();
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
