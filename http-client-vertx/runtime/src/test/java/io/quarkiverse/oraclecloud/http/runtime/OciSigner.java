package io.quarkiverse.oraclecloud.http.runtime;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.Signature;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.oracle.bmc.auth.SimpleAuthenticationDetailsProvider;

/**
 * A throwaway API key and the check that a server does with its public half.
 */
class OciSigner {

    private static final Pattern PARAMETER = Pattern.compile("(\\w+)=\"([^\"]*)\"");

    private final KeyPair keys;

    OciSigner() throws GeneralSecurityException {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        keys = generator.generateKeyPair();
    }

    SimpleAuthenticationDetailsProvider authentication() {
        String pem = "-----BEGIN PRIVATE KEY-----\n" + Base64.getMimeEncoder().encodeToString(keys.getPrivate().getEncoded())
                + "\n-----END PRIVATE KEY-----\n";
        return SimpleAuthenticationDetailsProvider.builder()
                .tenantId("ocid1.tenancy.oc1..test")
                .userId("ocid1.user.oc1..test")
                .fingerprint("00:00:00:00:00:00:00:00:00:00:00:00:00:00:00:00")
                .privateKeySupplier(() -> new ByteArrayInputStream(pem.getBytes(StandardCharsets.US_ASCII)))
                .build();
    }

    /**
     * @return the names of the signed headers when the signature matches the request as it was received
     */
    List<String> verify(ReceivedRequest request) throws GeneralSecurityException {
        String authorization = request.headers().get("authorization");
        List<String> signedHeaders = List.of(parameter(authorization, "headers").split(" "));
        List<String> lines = new ArrayList<>();
        for (String name : signedHeaders) {
            lines.add(name + ": " + ("(request-target)".equals(name)
                    ? request.method().toLowerCase() + " " + request.uri()
                    : request.headers().get(name)));
        }
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initVerify(keys.getPublic());
        signature.update(String.join("\n", lines).getBytes(StandardCharsets.UTF_8));
        if (!signature.verify(Base64.getDecoder().decode(parameter(authorization, "signature")))) {
            throw new GeneralSecurityException("The signature does not match the received request: " + lines);
        }
        return signedHeaders;
    }

    static String sha256(byte[] content) throws GeneralSecurityException {
        return Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(content));
    }

    private static String parameter(String authorization, String name) {
        Matcher matcher = PARAMETER.matcher(authorization);
        while (matcher.find()) {
            if (matcher.group(1).equals(name)) {
                return matcher.group(2);
            }
        }
        throw new AssertionError("No " + name + " in " + authorization);
    }
}
