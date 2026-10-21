//package com.tola.rupp.kh.store.SkinCareStore.util;
//
//import javax.crypto.Cipher;
//import javax.crypto.KeyGenerator;
//import javax.crypto.SecretKey;
//import javax.crypto.spec.IvParameterSpec;
//import java.nio.charset.StandardCharsets;
//import java.security.SecureRandom;
//import java.util.Base64;
//
//public class AesEncryptionUtil {
//
//    private static final String ALGORITHM = "AES/CBC/PKCS5Padding";
//
//    public static EncryptionResult encrypt(String plainText) throws Exception {
//        // Generate a random AES-256 key
//        KeyGenerator keyGen = KeyGenerator.getInstance("AES");
//        keyGen.init(256);
//        SecretKey secretKey = keyGen.generateKey();
//
//        // Generate a random IV (16 bytes)
//        byte[] iv = new byte[16];
//        SecureRandom random = new SecureRandom();
//        random.nextBytes(iv);
//        IvParameterSpec ivSpec = new IvParameterSpec(iv);
//
//        Cipher cipher = Cipher.getInstance(ALGORITHM);
//        cipher.init(Cipher.ENCRYPT_MODE, secretKey, ivSpec);
//
//        byte[] encryptedBytes = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
//
//        return new EncryptionResult(
//            Base64.getEncoder().encodeToString(iv),
//            Base64.getEncoder().encodeToString(encryptedBytes),
//            secretKey.getEncoded()
//        );
//    }
//
//    public static class EncryptionResult {
//        public String iv;
//        public String data;
//        public byte[] aesKey;
//
//        public EncryptionResult(String iv, String data, byte[] aesKey) {
//            this.iv = iv;
//            this.data = data;
//            this.aesKey = aesKey;
//        }
//    }
//}