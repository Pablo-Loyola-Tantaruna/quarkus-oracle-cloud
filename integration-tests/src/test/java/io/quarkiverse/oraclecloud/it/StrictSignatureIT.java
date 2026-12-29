package io.quarkiverse.oraclecloud.it;

import io.quarkus.test.junit.QuarkusIntegrationTest;
import io.quarkus.test.junit.TestProfile;

@QuarkusIntegrationTest
@TestProfile(StrictEmulator.Profile.class)
class StrictSignatureIT extends ObjectStorageTest {
}
