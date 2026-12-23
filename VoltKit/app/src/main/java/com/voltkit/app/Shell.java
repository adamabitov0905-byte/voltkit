package com.voltkit.app;

import android.content.Context;
import android.content.pm.PackageManager;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.security.KeyPair;

import rikka.shizuku.Shizuku;

public final class Shell {

    public static final String ADB_HOST = "127.0.0.1";
    public static final int ADB_PORT = 5555;
    public static final String TRANSPORT_ADB = "adb";
    public static final String TRANSPORT_ADB_UNAUTHORIZED = "adb_unauthorized";
    public static final String TRANSPORT_SHIZUKU = "shizuku";
    public static final String TRANSPORT_SHIZUKU_NO_PERMISSION = "shizuku_no_permission";
    public static final String TRANSPORT_NONE = "none";
    private static final String DONE = "__OK__";
    private static final int TIMEOUT_MS = 30000;
    private static final int AUTH_PROBE_TIMEOUT_MS = 2500;

    public static final class Result {
        public final boolean ok;
        public final String output;
        public final String transport;

        Result(boolean ok, String output, String transport) {
            this.ok = ok;
            this.output = output == null ? "" : output;
            this.transport = transport;
        }
    }

    private Shell() {
    }

    public static boolean isLocalAdbOpen() {
        try {
            return AdbLocalClient.isPortOpen(ADB_HOST, ADB_PORT);
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean isShizukuRunning() {
        try {
            return Shizuku.pingBinder();
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean isShizukuInstalled(Context context) {
        try {
            context.getPackageManager().getPackageInfo("moe.shizuku.privileged.api", 0);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean isShizukuReady() {
        try {
            return Shizuku.pingBinder()
                    && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean requestShizukuPermission(int requestCode) {
        try {
            if (Shizuku.pingBinder()
                    && Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(requestCode);
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    public static boolean isLocalAdbAuthorized(Context context) {
        try {
            if (!isLocalAdbOpen()) {
                return false;
            }
            KeyPair keyPair = AdbKeyStore.getKeyPair(context);
            String out = AdbLocalClient.shell(ADB_HOST, ADB_PORT,
                    keyPair.getPrivate(), keyPair.getPublic(),
                    "echo " + DONE, AUTH_PROBE_TIMEOUT_MS);
            return out != null && out.contains(DONE);
        } catch (Throwable t) {
            return false;
        }
    }

    public static Result exec(Context context, String command) {
        boolean adbOpen = isLocalAdbOpen();
        if (adbOpen && isLocalAdbAuthorized(context)) {
            try {
                KeyPair keyPair = AdbKeyStore.getKeyPair(context);
                String out = AdbLocalClient.shell(ADB_HOST, ADB_PORT,
                        keyPair.getPrivate(), keyPair.getPublic(),
                        command + " && echo " + DONE, TIMEOUT_MS);
                if (out != null && out.contains(DONE)) {
                    return new Result(true, clean(out), TRANSPORT_ADB);
                }
                return new Result(false, out == null ? "" : clean(out), TRANSPORT_ADB);
            } catch (Throwable t) {
                // fall through to Shizuku
            }
        }
        if (isShizukuReady()) {
            return execShizuku(command);
        }
        if (adbOpen) {
            return new Result(false, "", TRANSPORT_ADB_UNAUTHORIZED);
        }
        if (isShizukuRunning()) {
            return new Result(false, "", TRANSPORT_SHIZUKU_NO_PERMISSION);
        }
        return new Result(false, "", TRANSPORT_NONE);
    }

    private static Result execShizuku(String command) {
        try {
            Method newProcess = Shizuku.class.getDeclaredMethod(
                    "newProcess", String[].class, String[].class, String.class);
            newProcess.setAccessible(true);
            String[] cmd = {"/system/bin/sh", "-c", command};
            Process process = (Process) newProcess.invoke(null, new Object[]{cmd, null, null});
            StringBuilder out = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    out.append(line).append('\n');
                }
            }
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getErrorStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    out.append(line).append('\n');
                }
            }
            int exit = process.waitFor();
            return new Result(exit == 0, out.toString().trim(), TRANSPORT_SHIZUKU);
        } catch (Throwable t) {
            Throwable cause = t.getCause() != null ? t.getCause() : t;
            return new Result(false, String.valueOf(cause.getMessage()), TRANSPORT_SHIZUKU);
        }
    }

    private static String clean(String value) {
        return value.replace(DONE, "").trim();
    }
}
