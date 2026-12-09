package com.it_tola.tola_store.service;

import java.security.PrivateKey;

public interface SecurityKeyService {

    /** Base64-encoded SPKI/X.509 public key — matches what the frontend's
     *  crypto.subtle.importKey("spki", ...) expects. */
    String getPublicKeyBase64();

    PrivateKey getPrivateKey();
}
