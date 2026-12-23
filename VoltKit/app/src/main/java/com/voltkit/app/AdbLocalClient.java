package com.voltkit.app;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;
import java.util.zip.CRC32;

public final class AdbLocalClient {

    private static final int A_CNXN = 0x4e584e43;
    private static final int A_AUTH = 0x48545541;
    private static final int A_OPEN = 0x4e45504f;
    private static final int A_OKAY = 0x59414b4f;
    private static final int A_CLSE = 0x45534c43;
    private static final int A_WRTE = 0x45545257;

    private static final int AUTH_TOKEN = 1;
    private static final int AUTH_SIGNATURE = 2;
    private static final int AUTH_RSAPUBLICKEY = 3;

    private static final int A_VERSION = 0x01000000;
    private static final int MAX_PAYLOAD = 256 * 1024;
    private static final int RSA_MODULUS_BYTES = 256;
    private static final int ADB_PUBKEY_SIZE = 4 + 4 + RSA_MODULUS_BYTES + RSA_MODULUS_BYTES + 4;

    private AdbLocalClient() {
    }

    public static KeyPair generateKeyPair() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return generator.generateKeyPair();
    }

    public static boolean isPortOpen(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 700);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public static String shell(String host, int port, PrivateKey privateKey, PublicKey publicKey,
                               String command, int timeoutMs) throws Exception {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 4000);
            socket.setSoTimeout(timeoutMs);
            InputStream in = socket.getInputStream();
            OutputStream out = socket.getOutputStream();

            writePacket(out, A_CNXN, A_VERSION, MAX_PAYLOAD,
                    "host::\0".getBytes(StandardCharsets.US_ASCII));

            int tokens = 0;
            while (true) {
                Packet packet = readPacket(in);
                if (packet.command == A_CNXN) {
                    break;
                }
                if (packet.command == A_AUTH && packet.arg0 == AUTH_TOKEN) {
                    tokens++;
                    if (tokens > 8) {
                        throw new IOException("ADB authorization failed");
                    }
                    if (tokens == 2) {
                        sendPublicKey(out, publicKey);
                    } else {
                        sendSignature(out, privateKey, packet.data);
                    }
                }
            }

            int localId = 1;
            writePacket(out, A_OPEN, localId, 0,
                    ("shell:" + command + "\0").getBytes(StandardCharsets.UTF_8));

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            while (true) {
                Packet packet = readPacket(in);
                if (packet.command == A_WRTE) {
                    output.write(packet.data);
                    writePacket(out, A_OKAY, localId, packet.arg0, null);
                } else if (packet.command == A_CLSE) {
                    writePacket(out, A_CLSE, localId, packet.arg0, null);
                    break;
                }
            }
            return new String(output.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private static void sendSignature(OutputStream out, PrivateKey privateKey, byte[] token)
            throws Exception {
        Signature signature = Signature.getInstance("SHA1withRSA");
        signature.initSign(privateKey);
        signature.update(token);
        writePacket(out, A_AUTH, AUTH_SIGNATURE, 0, signature.sign());
    }

    private static void sendPublicKey(OutputStream out, PublicKey publicKey) throws Exception {
        byte[] encoded = encodeAdbPublicKey((RSAPublicKey) publicKey);
        String base64 = Base64.getEncoder().encodeToString(encoded);
        String payload = base64 + " batterylevel@android\0";
        writePacket(out, A_AUTH, AUTH_RSAPUBLICKEY, 0,
                payload.getBytes(StandardCharsets.US_ASCII));
    }

    private static byte[] encodeAdbPublicKey(RSAPublicKey publicKey) {
        BigInteger modulus = publicKey.getModulus();
        BigInteger exponent = publicKey.getPublicExponent();

        BigInteger mod32 = BigInteger.ONE.shiftLeft(32);
        BigInteger n0inv = mod32.subtract(modulus.mod(mod32).modInverse(mod32)).mod(mod32);
        BigInteger r = BigInteger.ONE.shiftLeft(RSA_MODULUS_BYTES * 8);
        BigInteger rr = r.multiply(r).mod(modulus);

        ByteBuffer buffer = ByteBuffer.allocate(ADB_PUBKEY_SIZE).order(ByteOrder.LITTLE_ENDIAN);
        buffer.putInt(RSA_MODULUS_BYTES / 4);
        buffer.putInt((int) n0inv.longValue());
        buffer.put(toLittleEndian(modulus, RSA_MODULUS_BYTES));
        buffer.put(toLittleEndian(rr, RSA_MODULUS_BYTES));
        buffer.putInt((int) exponent.longValue());
        return buffer.array();
    }

    private static byte[] toLittleEndian(BigInteger value, int size) {
        byte[] bigEndian = value.toByteArray();
        byte[] result = new byte[size];
        int copy = Math.min(bigEndian.length, size);
        for (int i = 0; i < copy; i++) {
            result[i] = bigEndian[bigEndian.length - 1 - i];
        }
        return result;
    }

    private static void writePacket(OutputStream out, int command, int arg0, int arg1,
                                    byte[] data) throws IOException {
        byte[] payload = data == null ? new byte[0] : data;
        ByteBuffer header = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN);
        header.putInt(command);
        header.putInt(arg0);
        header.putInt(arg1);
        header.putInt(payload.length);
        header.putInt(crc32(payload));
        header.putInt(command ^ 0xffffffff);
        out.write(header.array());
        if (payload.length > 0) {
            out.write(payload);
        }
        out.flush();
    }

    private static Packet readPacket(InputStream in) throws IOException {
        byte[] header = new byte[24];
        readFully(in, header);
        ByteBuffer buffer = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN);
        int command = buffer.getInt();
        int arg0 = buffer.getInt();
        int arg1 = buffer.getInt();
        int length = buffer.getInt();
        buffer.getInt();
        int magic = buffer.getInt();
        if (magic != (command ^ 0xffffffff) || length < 0 || length > 4 * 1024 * 1024) {
            throw new IOException("Bad ADB packet");
        }
        byte[] data = new byte[length];
        readFully(in, data);
        return new Packet(command, arg0, arg1, data);
    }

    private static void readFully(InputStream in, byte[] buffer) throws IOException {
        int offset = 0;
        while (offset < buffer.length) {
            int read = in.read(buffer, offset, buffer.length - offset);
            if (read < 0) {
                throw new IOException("ADB connection closed");
            }
            offset += read;
        }
    }

    private static int crc32(byte[] data) {
        if (data.length == 0) {
            return 0;
        }
        CRC32 crc = new CRC32();
        crc.update(data);
        return (int) crc.getValue();
    }

    private static final class Packet {
        final int command;
        final int arg0;
        final int arg1;
        final byte[] data;

        Packet(int command, int arg0, int arg1, byte[] data) {
            this.command = command;
            this.arg0 = arg0;
            this.arg1 = arg1;
            this.data = data;
        }
    }
}
