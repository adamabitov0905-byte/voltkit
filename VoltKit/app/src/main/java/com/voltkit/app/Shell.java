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
    private static final String DONE = "__OK__";
    private static final int TIMEOUT_MS = 30000;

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

    public static boolean isShizukuReady() {
        try {
            return Shizuku.pingBinder()
                    && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    public static Result exec(Context context, String command) {
        if (isLocalAdbOpen()) {
            try {
                KeyPair keyPair = AdbKeyStore.getKeyPair(context);
                String out = AdbLocalClient.shell(ADB_HOST, ADB_PORT,
                        keyPair.getPrivate(), keyPair.getPublic(),
                        command + " && echo " + DONE, TIMEOUT_MS);
                if (out != null && out.contains(DONE)) {
                    return new Result(true, clean(out), "adb");
                }
                return new Result(false, out == null ? "" : clean(out), "adb");
            } catch (Throwable t) {
                // fall through to Shizuku
            }
        }
        if (isShizukuReady()) {
            return execShizuku(command);
        }
        return new Result(false, "", "none");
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
            return new Result(exit == 0, out.toString().trim(), "shizuku");
        } catch (Throwable t) {
            Throwable cause = t.getCause() != null ? t.getCause() : t;
            return new Result(false, String.valueOf(cause.getMessage()), "shizuku");
        }
    }

    private static String clean(String value) {
        return value.replace(DONE, "").trim();
    }
}
