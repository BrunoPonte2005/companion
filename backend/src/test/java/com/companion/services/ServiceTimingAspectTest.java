package com.companion.services;

import com.companion.aspects.ServiceTimingAspect;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * O aspecto mede os métodos dos services sem mudar o que eles devolvem.
 * (Esta classe fica no pacote services porque o pointcut é por pacote.)
 */
@ExtendWith(OutputCaptureExtension.class)
class ServiceTimingAspectTest {

    static class SampleService {
        public String quick() { return "ok"; }

        public String slow() throws InterruptedException {
            Thread.sleep(30);
            return "devagar";
        }

        public void broken() { throw new IllegalStateException("falhou"); }
    }

    private SampleService proxyWithThreshold(long thresholdMs) {
        AspectJProxyFactory factory = new AspectJProxyFactory(new SampleService());
        factory.setProxyTargetClass(true);
        factory.addAspect(new ServiceTimingAspect(thresholdMs));
        return factory.getProxy();
    }

    @Test
    void warnsAboutSlowCallsAndKeepsTheResult(CapturedOutput output) throws Exception {
        SampleService service = proxyWithThreshold(10);

        assertEquals("devagar", service.slow());
        assertTrue(output.getOut().contains("Operação lenta: SampleService.slow"), output.getOut());
    }

    @Test
    void fastCallsDoNotWarn(CapturedOutput output) {
        SampleService service = proxyWithThreshold(10_000);

        assertEquals("ok", service.quick());
        assertFalse(output.getOut().contains("Operação lenta"), output.getOut());
    }

    @Test
    void exceptionsPassThroughUnchanged() {
        SampleService service = proxyWithThreshold(10_000);

        assertThrows(IllegalStateException.class, service::broken);
    }
}
