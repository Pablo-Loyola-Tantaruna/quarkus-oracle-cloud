package io.quarkiverse.oraclecloud.objectstorage.deployment;

import java.nio.file.Files;
import java.nio.file.Path;

import io.smallrye.certs.CertificateGenerator;
import io.smallrye.certs.CertificateRequest;
import io.smallrye.certs.Format;

/**
 * A certificate for localhost that no certificate authority of the JVM signed. This class is loaded by the test and by the
 * application, so files that exist are kept.
 */
class Certificates {

    static final String AUTHORITY;
    static final String CERTIFICATE;
    static final String KEY;

    static {
        Path directory = Path.of("target", "certificates");
        try {
            Files.createDirectories(directory);
            new CertificateGenerator(directory, false)
                    .generate(new CertificateRequest().withName("service").withCN("localhost").withFormat(Format.PEM));
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
        AUTHORITY = directory.resolve("service-ca.crt").toString();
        CERTIFICATE = directory.resolve("service.crt").toString();
        KEY = directory.resolve("service.key").toString();
    }

    private Certificates() {
    }
}
