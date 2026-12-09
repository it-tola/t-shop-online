package com.it_tola.tola_store.util;

import nl.martijndwars.webpush.Utils;
import org.bouncycastle.jce.ECNamedCurveTable;
import org.bouncycastle.jce.interfaces.ECPrivateKey;
import org.bouncycastle.jce.interfaces.ECPublicKey;
import org.bouncycastle.jce.provider.BouncyCastleProvider;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Security;
import java.util.Base64;

/**
 * Run this once to generate a VAPID key pair, then paste the output into
 * application.properties (or set as VAPID_PUBLIC_KEY / VAPID_PRIVATE_KEY env vars).
 */
public class VapidKeyGenerator {

    static void main(String[] args) throws Exception {
        Security.addProvider(new BouncyCastleProvider());

        KeyPairGenerator generator = KeyPairGenerator.getInstance("ECDH", "BC");
        generator.initialize(ECNamedCurveTable.getParameterSpec("secp256r1"));
        KeyPair keyPair = generator.generateKeyPair();

        byte[] publicKeyBytes = Utils.encode((ECPublicKey) keyPair.getPublic());
        byte[] privateKeyBytes = Utils.encode((ECPrivateKey) keyPair.getPrivate());

        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        String publicKey = encoder.encodeToString(publicKeyBytes);
        String privateKey = encoder.encodeToString(privateKeyBytes);

        System.out.print("Public Key:  " + publicKey);

        System.out.print("private key"+ privateKey);
    }
}