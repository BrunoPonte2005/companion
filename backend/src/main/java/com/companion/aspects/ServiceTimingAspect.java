package com.companion.aspects;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * POA: mede o tempo de execução de todo método público dos services, sem
 * nenhuma linha de medição dentro deles (interesse transversal).
 *
 * - DEBUG: cada chamada com o tempo ("PostService.create: 35 ms").
 * - WARN: chamadas acima do limite (companion.performance.slow-threshold-ms,
 *   1000 ms por padrão), para achar o que ameaça a meta de respostas em menos de 2 s.
 */
@Aspect
@Component
public class ServiceTimingAspect {

    private static final Logger log = LoggerFactory.getLogger(ServiceTimingAspect.class);

    private final long slowThresholdMs;

    public ServiceTimingAspect(@Value("${companion.performance.slow-threshold-ms:1000}") long slowThresholdMs) {
        this.slowThresholdMs = slowThresholdMs;
    }

    @Pointcut("within(com.companion.services..*) && execution(public * *(..))")
    void serviceMethods() { }

    @Around("serviceMethods()")
    public Object measure(ProceedingJoinPoint joinPoint) throws Throwable {
        long start = System.nanoTime();
        try {
            return joinPoint.proceed();
        } finally {
            long elapsedMs = (System.nanoTime() - start) / 1_000_000;
            String method = joinPoint.getSignature().getDeclaringType().getSimpleName()
                    + "." + joinPoint.getSignature().getName();
            if (elapsedMs >= slowThresholdMs) {
                log.warn("Operação lenta: {} levou {} ms (limite {} ms)", method, elapsedMs, slowThresholdMs);
            } else if (log.isDebugEnabled()) {
                log.debug("{}: {} ms", method, elapsedMs);
            }
        }
    }
}
