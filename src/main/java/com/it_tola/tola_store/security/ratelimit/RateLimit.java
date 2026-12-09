package com.it_tola.tola_store.security.ratelimit;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {
    int capacity();        // max requests
    int refillTokens();    // tokens added
    int refillSeconds();   // per this many seconds
    KeyType keyType() default KeyType.IP;

    enum KeyType { IP, USER, IP_AND_USER }
}