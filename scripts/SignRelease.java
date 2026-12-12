import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;

/** Signs and verifies manifest bytes against the original APK certificate. */
final class SignRelease {
    private static final String ALIAS = "hortencioflix";

    public static void main(String[] args) throws Exception {
        byte[] payload = System.in.readNBytes(65537);
        if (payload.length == 0 || payload.length > 65536) {
            throw new IllegalArgumentException("Tamanho inválido do manifesto.");
        }
        if (args[0].equals("verify")) {
            try (var stream = Files.newInputStream(Path.of(args[1]))) {
                var certificate = CertificateFactory.getInstance("X.509").generateCertificate(stream);
                checkCertificate(certificate, args[2]);
                verify(certificate, payload, Base64.getDecoder().decode(args[3]));
            }
        } else if (args[0].equals("sign")) {
            sign(payload, args[1], args[2]);
        } else {
            throw new IllegalArgumentException("Operação de manifesto desconhecida.");
        }
    }

    private static void sign(byte[] payload, String keystore, String fingerprint) throws Exception {
        char[] password = System.getenv("HF_KS_PASS").toCharArray();
        try {
            var store = KeyStore.getInstance(new File(keystore), password);
            var certificate = store.getCertificate(ALIAS);
            checkCertificate(certificate, fingerprint);
            if (!(store.getKey(ALIAS, password) instanceof PrivateKey key) || !"RSA".equals(key.getAlgorithm())) {
                throw new IllegalArgumentException("Chave RSA de produção em falta.");
            }
            var signature = Signature.getInstance("SHA256withRSA");
            signature.initSign(key);
            signature.update(payload);
            byte[] signed = signature.sign();
            verify(certificate, payload, signed);
            System.out.print(Base64.getEncoder().encodeToString(signed));
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private static void checkCertificate(Certificate certificate, String expectedFingerprint) throws Exception {
        if (certificate == null) {
            throw new IllegalArgumentException("Certificado de produção em falta.");
        }
        byte[] fingerprint = MessageDigest.getInstance("SHA-256").digest(certificate.getEncoded());
        if (!MessageDigest.isEqual(fingerprint, HexFormat.of().parseHex(expectedFingerprint))) {
            throw new IllegalArgumentException("O certificado difere do certificado original.");
        }
    }

    private static void verify(Certificate certificate, byte[] payload, byte[] signed) throws Exception {
        var signature = Signature.getInstance("SHA256withRSA");
        signature.initVerify(certificate.getPublicKey());
        signature.update(payload);
        if (!signature.verify(signed)) {
            throw new IllegalArgumentException("Assinatura do manifesto inválida.");
        }
    }
}
