package com.it_tola.tola_store.audit.aspect;

import com.it_tola.tola_store.audit.annotation.Auditable;
import com.it_tola.tola_store.common.enums.AuditActions;
import com.it_tola.tola_store.service.serviceImpl.AuditServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class AuditAspect {
    private final AuditServiceImpl auditService;

    @AfterReturning(value = "@annotation(auditable)", returning = "result")
    public void afterReturning(JoinPoint joinPoint, Auditable auditable, Object result) {
        try {
            Object[] args = joinPoint.getArgs();
            Object oldData = null;
            Object newData = null;

            AuditActions action = auditable.actions();
            if (action == AuditActions.CREATE || action == AuditActions.REGISTER) {
                newData = result != null ? result : (args.length > 0 ? args[0] : null);
            } else if (action == AuditActions.DELETE) {
                oldData = result != null ? result : (args.length > 0 ? args[0] : null);
            } else if (action == AuditActions.UPDATE) {
                newData = result != null ? result : (args.length > 1 ? args[1] : (args.length > 0 ? args[0] : null));
            } else {
                // LOGIN, LOGOUT, etc.
                newData = result != null ? result : (args.length > 0 ? args[0] : null);
            }

            auditService.saveWithArgs(
                    auditable.actions(),
                    auditable.module(),
                    auditable.description(),
                    oldData,
                    newData,
                    result,
                    args
            );
        } catch (Exception e) {
            log.error("Failed to process audit log in aspect", e);
        }
    }
}
