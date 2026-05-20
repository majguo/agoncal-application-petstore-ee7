package org.agoncal.application.petstore.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class LoggingAspect {

    @Around("@within(org.agoncal.application.petstore.aop.Loggable) "
            + "|| @annotation(org.agoncal.application.petstore.aop.Loggable)")
    public Object logAround(ProceedingJoinPoint pjp) throws Throwable {
        Class<?> targetClass = pjp.getTarget() != null
                ? pjp.getTarget().getClass()
                : pjp.getSignature().getDeclaringType();
        Logger log = LoggerFactory.getLogger(targetClass);
        String methodName = ((MethodSignature) pjp.getSignature()).getName();
        long start = System.currentTimeMillis();
        if (log.isDebugEnabled()) {
            log.debug("Entering: {}.{}", targetClass.getSimpleName(), methodName);
        }
        try {
            return pjp.proceed();
        } finally {
            if (log.isDebugEnabled()) {
                long took = System.currentTimeMillis() - start;
                log.debug("Exiting: {}.{}, took {}ms", targetClass.getSimpleName(), methodName, took);
            }
        }
    }
}
