package com.it_tola.tola_store.audit.annotation;

import com.it_tola.tola_store.common.enums.AuditActions;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Auditable {

    AuditActions actions();

    String module();

    String description();

}
