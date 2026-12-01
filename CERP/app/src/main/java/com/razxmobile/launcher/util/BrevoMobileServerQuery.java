package com.razxmobile.launcher.util;

import android.os.Handler;
import android.os.Looper;

import java.io.ByteArrayOutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/**
 * BrevoMobile RP - live server status with the standard SA-MP "i" query (UDP, same port as the game).
 * Gives online players, max players, server name and ping. Runs off the main thread, answers on it.
 */
public final class BrevoMobileServerQuery {

    public static final class Info {
        public boolean online;
        public int players, maxPlayers, pingMs;
        public String hostname = "";
    }

    public interface Callback { void onResult(Info info); }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public static void query(final String host, final int port, final Callback cb) {
        new Thread(() -> {
            final Info info = new Info();
            DatagramSocket s = null;
            try {
                InetAddress addr = InetAddress.getByName(host);
                byte[] ip = addr.getAddress();
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                out.write(new byte[]{'S', 'A', 'M', 'P'});
                out.write(ip, 0, 4);
                out.write(port & 0xFF);
                out.write((port >> 8) & 0xFF);
                out.write('i');
                byte[] req = out.toByteArray();

                s = new DatagramSocket();
                s.setSoTimeout(2500);
                long t0 = System.nanoTime();
                s.send(new DatagramPacket(req, req.length, addr, port));
                byte[] buf = new byte[2048];
                DatagramPacket resp = new DatagramPacket(buf, buf.length);
                s.receive(resp);
                info.pingMs = (int) ((System.nanoTime() - t0) / 1_000_000L);

                ByteBuffer b = ByteBuffer.wrap(buf, 0, resp.getLength()).order(ByteOrder.LITTLE_ENDIAN);
                b.position(11);              // "SAMP" + ip + port + opcode
                b.get();                     // password flag
                info.players = b.getShort() & 0xFFFF;
                info.maxPlayers = b.getShort() & 0xFFFF;
                int len = b.getInt();
                if (len > 0 && len <= b.remaining()) {
                    byte[] name = new byte[len];
                    b.get(name);
                    info.hostname = new String(name, StandardCharsets.ISO_8859_1).trim();
                }
                info.online = true;
            } catch (Exception ignored) {
                info.online = false;
            } finally {
                if (s != null) s.close();
            }
            MAIN.post(() -> cb.onResult(info));
        }, "brevomobile-query").start();
    }
}
