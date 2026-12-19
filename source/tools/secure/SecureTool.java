import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.File;
import java.nio.file.Files;
import java.security.SecureRandom;
import java.util.Arrays;

/**
 * GPBX secure resource tool.
 *   encrypt <key-hex> <in> <out>
 *   decrypt <key-hex> <in> <out>
 *   keygen
 * File format: "GPBXSEC1" (8 bytes) + nonce (12 bytes) + AES-256-GCM ciphertext+tag.
 * The key is NOT part of the open-source repository; it lives with the release signing material.
 */
public class SecureTool {
    static final byte[] MAGIC = "GPBXSEC1".getBytes();
    static final int NONCE = 12;

    public static void main(String[] args) throws Exception {
        if (args.length == 1 && args[0].equals("keygen")) {
            byte[] k = new byte[32];
            new SecureRandom().nextBytes(k);
            StringBuilder sb = new StringBuilder();
            for (byte b : k) sb.append(String.format("%02x", b));
            System.out.println(sb.toString());
            return;
        }
        if (args.length != 4) { System.err.println("usage: encrypt|decrypt <key-hex> <in> <out> | keygen"); System.exit(2); }
        String mode = args[0];
        byte[] key = hex(args[1]);
        byte[] in = Files.readAllBytes(new File(args[2]).toPath());
        byte[] out;
        if (mode.equals("encrypt")) {
            byte[] nonce = new byte[NONCE];
            new SecureRandom().nextBytes(nonce);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
            byte[] ct = c.doFinal(in);
            out = new byte[MAGIC.length + NONCE + ct.length];
            System.arraycopy(MAGIC, 0, out, 0, MAGIC.length);
            System.arraycopy(nonce, 0, out, MAGIC.length, NONCE);
            System.arraycopy(ct, 0, out, MAGIC.length + NONCE, ct.length);
        } else if (mode.equals("decrypt")) {
            if (in.length < MAGIC.length + NONCE + 16 || !Arrays.equals(Arrays.copyOf(in, MAGIC.length), MAGIC))
                throw new IllegalArgumentException("bad file format");
            byte[] nonce = Arrays.copyOfRange(in, MAGIC.length, MAGIC.length + NONCE);
            byte[] ct = Arrays.copyOfRange(in, MAGIC.length + NONCE, in.length);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
            out = c.doFinal(ct);
        } else {
            throw new IllegalArgumentException("unknown mode " + mode);
        }
        File f = new File(args[3]);
        if (f.getParentFile() != null) f.getParentFile().mkdirs();
        Files.write(f.toPath(), out);
        System.out.println(mode + " " + args[2] + " -> " + args[3] + " (" + out.length + " bytes)");
    }

    static byte[] hex(String s) {
        byte[] b = new byte[s.length() / 2];
        for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16);
        return b;
    }
}
