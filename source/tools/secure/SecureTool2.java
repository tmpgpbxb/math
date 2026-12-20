import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.File;
import java.nio.file.Files;
import java.security.SecureRandom;
import java.util.Arrays;

/**
 * GPBX secure resource tool v2 (envelope encryption).
 *   encrypt <master-key-hex> <in> <out> <name>
 *   decrypt <master-key-hex> <in> <out> <name>
 *   keygen
 * v2 file: "GPBXSEC2" + payloadNonce(12) + wrapNonce(12) + wrappedDEK(32+16) + payloadCT+tag
 *   - DEK is random per file; payload AES-256-GCM(DEK, payloadNonce, AAD="gpbxb:v2:data:"+name)
 *   - DEK wrapped with master key: AES-256-GCM(master, wrapNonce, AAD="gpbxb:v2:key:"+name)
 * AAD binds each file to its name; rotating the master key only requires re-wrapping/re-encrypting.
 */
public class SecureTool2 {
    static final byte[] MAGIC = "GPBXSEC2".getBytes();
    static final int NONCE = 12, KEYLEN = 32, TAG = 16;

    public static void main(String[] args) throws Exception {
        if (args.length == 1 && args[0].equals("keygen")) {
            byte[] k = new byte[32]; new SecureRandom().nextBytes(k);
            StringBuilder sb = new StringBuilder();
            for (byte b : k) sb.append(String.format("%02x", b));
            System.out.println(sb.toString()); return;
        }
        if (args.length != 5) { System.err.println("usage: encrypt|decrypt <key-hex> <in> <out> <name> | keygen"); System.exit(2); }
        String mode = args[0];
        byte[] master = hex(args[1]);
        byte[] in = Files.readAllBytes(new File(args[2]).toPath());
        String name = args[4];
        byte[] out;
        if (mode.equals("encrypt")) {
            byte[] dek = new byte[32]; new SecureRandom().nextBytes(dek);
            byte[] pn = new byte[NONCE], wn = new byte[NONCE];
            new SecureRandom().nextBytes(pn); new SecureRandom().nextBytes(wn);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(dek, "AES"), new GCMParameterSpec(128, pn));
            c.updateAAD(("gpbxb:v2:data:" + name).getBytes("UTF-8"));
            byte[] ct = c.doFinal(in);
            c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(master, "AES"), new GCMParameterSpec(128, wn));
            c.updateAAD(("gpbxb:v2:key:" + name).getBytes("UTF-8"));
            byte[] wrapped = c.doFinal(dek);
            out = new byte[MAGIC.length + NONCE * 2 + wrapped.length + ct.length];
            int o = 0;
            System.arraycopy(MAGIC, 0, out, o, MAGIC.length); o += MAGIC.length;
            System.arraycopy(pn, 0, out, o, NONCE); o += NONCE;
            System.arraycopy(wn, 0, out, o, NONCE); o += NONCE;
            System.arraycopy(wrapped, 0, out, o, wrapped.length); o += wrapped.length;
            System.arraycopy(ct, 0, out, o, ct.length);
            Arrays.fill(dek, (byte) 0);
        } else if (mode.equals("decrypt")) {
            if (in.length < MAGIC.length + NONCE * 2 + KEYLEN + TAG + TAG || !Arrays.equals(Arrays.copyOf(in, MAGIC.length), MAGIC))
                throw new IllegalArgumentException("bad v2 file format");
            int o = MAGIC.length;
            byte[] pn = Arrays.copyOfRange(in, o, o + NONCE); o += NONCE;
            byte[] wn = Arrays.copyOfRange(in, o, o + NONCE); o += NONCE;
            byte[] wrapped = Arrays.copyOfRange(in, o, o + KEYLEN + TAG); o += KEYLEN + TAG;
            byte[] ct = Arrays.copyOfRange(in, o, in.length);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(master, "AES"), new GCMParameterSpec(128, wn));
            c.updateAAD(("gpbxb:v2:key:" + name).getBytes("UTF-8"));
            byte[] dek = c.doFinal(wrapped);
            c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(dek, "AES"), new GCMParameterSpec(128, pn));
            c.updateAAD(("gpbxb:v2:data:" + name).getBytes("UTF-8"));
            out = c.doFinal(ct);
            Arrays.fill(dek, (byte) 0);
        } else throw new IllegalArgumentException("unknown mode " + mode);
        File f = new File(args[3]);
        if (f.getParentFile() != null) f.getParentFile().mkdirs();
        Files.write(f.toPath(), out);
        System.out.println(mode + " " + name + " -> " + args[3] + " (" + out.length + " bytes)");
    }

    static byte[] hex(String s) {
        byte[] b = new byte[s.length() / 2];
        for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16);
        return b;
    }
}