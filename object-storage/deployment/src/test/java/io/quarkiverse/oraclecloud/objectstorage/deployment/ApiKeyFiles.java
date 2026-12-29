package io.quarkiverse.oraclecloud.objectstorage.deployment;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

/**
 * Writes a throwaway API key and a config file that uses it.
 */
class ApiKeyFiles {

    static final Path PRIVATE_KEY = write("key.pem", privateKey());
    static final Path CONFIG_FILE = write("config", """
            [EXAMPLE]
            user=ocid1.user.oc1..test
            fingerprint=00:00:00:00:00:00:00:00:00:00:00:00:00:00:00:00
            tenancy=ocid1.tenancy.oc1..test
            region=eu-frankfurt-1
            key_file=%s
            """.formatted(PRIVATE_KEY));

    private ApiKeyFiles() {
    }

    private static Path write(String name, String content) {
        try {
            return Files.writeString(Files.createTempDirectory("oracle-cloud-test").resolve(name), content);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String privateKey() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return "-----BEGIN PRIVATE KEY-----\n"
                    + Base64.getMimeEncoder().encodeToString(generator.generateKeyPair().getPrivate().getEncoded())
                    + "\n-----END PRIVATE KEY-----\n";
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
