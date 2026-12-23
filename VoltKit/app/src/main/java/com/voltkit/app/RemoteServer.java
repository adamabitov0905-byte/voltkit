package com.voltkit.app;

import android.content.Context;
import android.os.Build;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;

public final class RemoteServer {

    public static final int TCP_PORT = 47890;
    public static final int UDP_PORT = 47891;
    private static final String DISCOVER = "VOLTKIT_DISCOVER";

    private static volatile boolean started = false;
    private static Context appContext;

    private RemoteServer() {
    }

    public static synchronized void start(Context context) {
        if (started) {
            return;
        }
        started = true;
        appContext = context.getApplicationContext();

        Thread tcp = new Thread(RemoteServer::runTcp, "voltkit-tcp");
        tcp.setDaemon(true);
        tcp.start();

        Thread udp = new Thread(RemoteServer::runUdp, "voltkit-udp");
        udp.setDaemon(true);
        udp.start();
    }

    private static void runTcp() {
        try (ServerSocket server = new ServerSocket()) {
            server.setReuseAddress(true);
            server.bind(new InetSocketAddress(TCP_PORT));
            while (true) {
                final Socket socket = server.accept();
                Thread handler = new Thread(() -> handleClient(socket), "voltkit-client");
                handler.setDaemon(true);
                handler.start();
            }
        } catch (Throwable ignored) {
        }
    }

    private static void handleClient(Socket socket) {
        try (Socket s = socket) {
            s.setSoTimeout(0);
            s.setKeepAlive(true);
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            OutputStream out = s.getOutputStream();
            boolean authed = false;
            String line;
            while ((line = in.readLine()) != null) {
                JSONObject request;
                try {
                    request = new JSONObject(line);
                } catch (Throwable t) {
                    break;
                }
                String cmd = request.optString("cmd");
                JSONObject response = new JSONObject();

                if ("hello".equals(cmd)) {
                    String token = request.optString("token");
                    if (!Prefs.getRemoteToken(appContext).equals(token)) {
                        response.put("ok", false);
                        response.put("error", "bad token");
                        send(out, response);
                        break;
                    }
                    authed = true;
                    response.put("ok", true);
                    response.put("name", "VoltKit");
                    response.put("model", Build.MANUFACTURER + " " + Build.MODEL);
                    response.put("version", BuildConfig.VERSION_NAME);
                    send(out, response);
                    continue;
                }

                if (!authed) {
                    response.put("ok", false);
                    response.put("error", "not authorized");
                    send(out, response);
                    continue;
                }

                if ("exec".equals(cmd)) {
                    Shell.Result result = Shell.exec(appContext, request.optString("command"));
                    response.put("ok", result.ok);
                    response.put("output", result.output);
                    if (!result.ok) {
                        response.put("error", result.transport);
                    }
                    send(out, response);
                } else {
                    response.put("ok", false);
                    response.put("error", "unknown command");
                    send(out, response);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void send(OutputStream out, JSONObject json) throws Exception {
        out.write((json.toString() + "\n").getBytes(StandardCharsets.UTF_8));
        out.flush();
    }

    private static void runUdp() {
        try (DatagramSocket socket = new DatagramSocket(null)) {
            socket.setReuseAddress(true);
            socket.setBroadcast(true);
            socket.bind(new InetSocketAddress(UDP_PORT));
            byte[] buffer = new byte[512];
            while (true) {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);
                String text = new String(packet.getData(), 0, packet.getLength(),
                        StandardCharsets.UTF_8).trim();
                if (!DISCOVER.equals(text)) {
                    continue;
                }
                JSONObject info = new JSONObject();
                info.put("name", "VoltKit");
                info.put("model", Build.MANUFACTURER + " " + Build.MODEL);
                info.put("port", TCP_PORT);
                info.put("version", BuildConfig.VERSION_NAME);
                byte[] data = info.toString().getBytes(StandardCharsets.UTF_8);
                socket.send(new DatagramPacket(data, data.length,
                        packet.getAddress(), packet.getPort()));
            }
        } catch (Throwable ignored) {
        }
    }

    public static String localIp() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                if (!ni.isUp() || ni.isLoopback()) {
                    continue;
                }
                Enumeration<InetAddress> addresses = ni.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress address = addresses.nextElement();
                    if (!address.isLoopbackAddress() && address.getAddress().length == 4) {
                        return address.getHostAddress();
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return "0.0.0.0";
    }
}
