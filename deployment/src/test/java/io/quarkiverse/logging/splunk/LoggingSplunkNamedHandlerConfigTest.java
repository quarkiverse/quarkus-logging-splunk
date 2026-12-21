/*
Copyright (c) 2023 Amadeus s.a.s.
Contributor(s): Kevin Viet, Romain Quinio, Yohann Puyhaubert (Amadeus s.a.s.)
 */
package io.quarkiverse.logging.splunk;

import static org.mockserver.model.JsonBody.json;
import static org.mockserver.model.RegexBody.regex;

import org.jboss.logging.Logger;
import org.jboss.shrinkwrap.api.ShrinkWrap;
import org.jboss.shrinkwrap.api.spec.JavaArchive;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.mockserver.verify.VerificationTimes;

import io.quarkus.test.QuarkusExtensionTest;

class LoggingSplunkNamedHandlerConfigTest extends AbstractMockServerTest {

    @RegisterExtension
    static final QuarkusExtensionTest unitTest = withMockServerConfig()
            .withConfigurationResource("application-splunk-logging-named-handler.properties")
            .setArchiveProducer(() -> ShrinkWrap.create(JavaArchive.class));

    static final Logger logger = Logger.getLogger(LoggingSplunkNamedHandlerConfigTest.class);

    static final Logger monitoringLogger = Logger.getLogger("monitoring");

    @Test
    void indexWithDefaultLoggerAndNamedLogger() {
        logger.warn("hello splunk");
        monitoringLogger.info("{\"key\":\"value\"}");
        awaitMockServer();
        httpServer.verify(requestToJsonEndpoint()
                .withBody(json("{\"index\": \"mylogindex\", \"event\": {\"message\": \"hello splunk\"}}"))
                .withHeader("Authorization", "Splunk 12345678-1234-1234-1234-1234567890AB"));
        httpServer.verify(requestToJsonEndpoint()
                .withBody(regex(".*\"index\"\\s*:\\s*\"mystatsindex\".*\"message\"\\s*:.*key.*value.*"))
                .withHeader("Authorization", "Splunk 12345678-0000-0000-0000-1234567890AB"));
        // The monitoring message must not be sent to the default handler's index
        httpServer.verify(requestToJsonEndpoint()
                .withBody(regex(".*\"index\"\\s*:\\s*\"mylogindex\".*key.*value.*")),
                VerificationTimes.never());
        httpServer.verify(requestToJsonEndpoint()
                .withBody(regex(".*key.*value.*"))
                .withHeader("Authorization", "Splunk 12345678-1234-1234-1234-1234567890AB"),
                VerificationTimes.never());
    }

}
