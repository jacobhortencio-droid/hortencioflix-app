import java.io.File;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.Signature;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;

/** Signs manifest bytes using the original APK key after checking its certificate. */
final class SignRelease {
    private static final String ALIAS = "hortencioflix";

    public static void main(String[] args) throws Exception {
        char[] password = System.getenv("HF_KS_PASS").toCharArray();
        try {
            var store = KeyStore.getInstance(new File(args[0]), password);
            var certificate = store.getCertificate(ALIAS);
            if (certificate == null) {
                throw new IllegalArgumentException("Certificado de produção em falta.");
            }
            byte[] fingerprint = MessageDigest.getInstance("SHA-256").digest(certificate.getEncoded());
            if (!MessageDigest.isEqual(fingerprint, HexFormat.of().parseHex(args[1]))) {
                throw new IllegalArgumentException("O keystore não corresponde ao certificado original.");
            }
            if (!(store.getKey(ALIAS, password) instanceof PrivateKey key) || !"RSA".equals(key.getAlgorithm())) {
                throw new IllegalArgumentException("Chave RSA de produção em falta.");
            }
            byte[] payload = System.in.readNBytes(65537);
            if (payload.length == 0 || payload.length > 65536) {
                throw new IllegalArgumentException("Tamanho inválido do manifesto.");
            }
            var signature = Signature.getInstance("SHA256withRSA");
            signature.initSign(key);
            signature.update(payload);
            byte[] signed = signature.sign();
            signature.initVerify(certificate.getPublicKey());
            signature.update(payload);
            if (!signature.verify(signed)) {
                throw new IllegalArgumentException("A chave não corresponde ao certificado.");
            }
            System.out.print(Base64.getEncoder().encodeToString(signed));
        } finally {
            Arrays.fill(password, '\0');
        }
    }
}
