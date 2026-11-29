package dev.pupsvisuals.util.discord;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Lightweight zero-dependency Windows Discord IPC Rich Presence client over \\.\pipe\discord-ipc-N.
 */
public class DiscordIPC {
	private static final int OP_HANDSHAKE = 0;
	private static final int OP_FRAME = 1;
	private static final int OP_CLOSE = 2;

	private RandomAccessFile pipe;
	private boolean connected = false;
	private String connectedAppId = "";
	private final long sessionStartEpoch = System.currentTimeMillis() / 1000L;

	public synchronized boolean connect(String clientId) {
		if (clientId == null || clientId.isBlank()) return false;
		if (connected && clientId.equals(connectedAppId)) return true;
		close();

		for (int i = 0; i < 10; i++) {
			String path = "\\\\.\\pipe\\discord-ipc-" + i;
			try {
				RandomAccessFile raf = new RandomAccessFile(path, "rw");
				JsonObject handshake = new JsonObject();
				handshake.addProperty("v", 1);
				handshake.addProperty("client_id", clientId.trim());
				writeFrame(raf, OP_HANDSHAKE, handshake.toString());

				// Wait briefly and drain handshake response if available
				try {
					if (raf.length() > 8) {
						readFrameDiscard(raf);
					}
				} catch (IOException ignored) {}

				this.pipe = raf;
				this.connected = true;
				this.connectedAppId = clientId.trim();
				return true;
			} catch (IOException ignored) {
				// Pipe slot not open; try next index
			}
		}
		return false;
	}

	public synchronized boolean isConnected() {
		return connected && pipe != null;
	}

	public synchronized void updatePresence(String details, String state, String largeImageKey, String largeImageText, String smallImageText) {
		if (!connected || pipe == null) return;
		try {
			JsonObject activity = new JsonObject();
			if (details != null && !details.isBlank()) activity.addProperty("details", details);
			if (state != null && !state.isBlank()) activity.addProperty("state", state);

			JsonObject timestamps = new JsonObject();
			timestamps.addProperty("start", sessionStartEpoch);
			activity.add("timestamps", timestamps);

			if ((largeImageKey != null && !largeImageKey.isBlank()) || (largeImageText != null && !largeImageText.isBlank())) {
				JsonObject assets = new JsonObject();
				if (largeImageKey != null && !largeImageKey.isBlank()) assets.addProperty("large_image", largeImageKey);
				if (largeImageText != null && !largeImageText.isBlank()) assets.addProperty("large_text", largeImageText);
				if (smallImageText != null && !smallImageText.isBlank()) assets.addProperty("small_text", smallImageText);
				activity.add("assets", assets);
			}

			JsonObject args = new JsonObject();
			args.addProperty("pid", ProcessHandle.current().pid());
			args.add("activity", activity);

			JsonObject payload = new JsonObject();
			payload.addProperty("cmd", "SET_ACTIVITY");
			payload.add("args", args);
			payload.addProperty("nonce", UUID.randomUUID().toString());

			writeFrame(pipe, OP_FRAME, payload.toString());
			drainAvailable(pipe);
		} catch (IOException e) {
			close();
		}
	}

	public synchronized void clearPresence() {
		if (!connected || pipe == null) return;
		try {
			JsonObject args = new JsonObject();
			args.addProperty("pid", ProcessHandle.current().pid());
			args.add("activity", null);
			JsonObject payload = new JsonObject();
			payload.addProperty("cmd", "SET_ACTIVITY");
			payload.add("args", args);
			payload.addProperty("nonce", UUID.randomUUID().toString());
			writeFrame(pipe, OP_FRAME, payload.toString());
		} catch (IOException e) {
			close();
		}
	}

	public synchronized void close() {
		if (pipe != null) {
			try {
				writeFrame(pipe, OP_CLOSE, "{}");
			} catch (IOException ignored) {}
			try {
				pipe.close();
			} catch (IOException ignored) {}
			pipe = null;
		}
		connected = false;
		connectedAppId = "";
	}

	private static void writeFrame(RandomAccessFile raf, int op, String json) throws IOException {
		byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
		byte[] header = new byte[8];
		writeIntLE(header, 0, op);
		writeIntLE(header, 4, bytes.length);
		raf.write(header);
		raf.write(bytes);
	}

	private static void readFrameDiscard(RandomAccessFile raf) throws IOException {
		byte[] hdr = new byte[8];
		int read = raf.read(hdr);
		if (read < 8) return;
		int len = (hdr[4] & 0xFF) | ((hdr[5] & 0xFF) << 8) | ((hdr[6] & 0xFF) << 16) | ((hdr[7] & 0xFF) << 24);
		if (len > 0 && len < 65536) {
			byte[] skip = new byte[len];
			raf.readFully(skip);
		}
	}

	private static void drainAvailable(RandomAccessFile raf) {
		try {
			while (raf.length() >= 8) {
				readFrameDiscard(raf);
			}
		} catch (IOException ignored) {}
	}

	private static void writeIntLE(byte[] buf, int off, int v) {
		buf[off] = (byte) (v & 0xFF);
		buf[off + 1] = (byte) ((v >>> 8) & 0xFF);
		buf[off + 2] = (byte) ((v >>> 16) & 0xFF);
		buf[off + 3] = (byte) ((v >>> 24) & 0xFF);
	}
}
