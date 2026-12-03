package com.automodsync.common.security;

import com.automodsync.common.manifest.ManifestParser;
import com.automodsync.common.manifest.ModManifest;

import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ManifestSigner {

    public static final String ALGORITHM = "Ed25519";
    public static final String SIGNATURE_KEY = "ed25519";

    private ManifestSigner() {}

    public static KeyPair generateKeyPair() throws GeneralSecurityException {
        KeyPairGenerator gen = KeyPairGenerator.getInstance(ALGORITHM);
        return gen.generateKeyPair();
    }

    public static String encodePublicKey(PublicKey key) {
        return Base64.getEncoder().encodeToString(key.getEncoded());
    }

    public static String encodePrivateKey(PrivateKey key) {
        return Base64.getEncoder().encodeToString(key.getEncoded());
    }

    public static PublicKey decodePublicKey(String base64) throws GeneralSecurityException {
        byte[] bytes = Base64.getDecoder().decode(base64.trim());
        return KeyFactory.getInstance(ALGORITHM).generatePublic(new X509EncodedKeySpec(bytes));
    }

    public static PrivateKey decodePrivateKey(String base64) throws GeneralSecurityException {
        byte[] bytes = Base64.getDecoder().decode(base64.trim());
        return KeyFactory.getInstance(ALGORITHM).generatePrivate(new PKCS8EncodedKeySpec(bytes));
    }

    public static void sign(ModManifest manifest, PrivateKey privateKey) throws GeneralSecurityException {
        byte[] payload = ManifestParser.canonicalSigningPayload(manifest);
        Signature sig = Signature.getInstance(ALGORITHM);
        sig.initSign(privateKey);
        sig.update(payload);
        String encoded = Base64.getEncoder().encodeToString(sig.sign());

        Map<String, String> sigs = new LinkedHashMap<>();
        sigs.put(SIGNATURE_KEY, encoded);
        sigs.put("publicKey", encodePublicKeyFromManifestOrNull(manifest));
        manifest.setSignatures(sigs);
    }

    public static void signWithPublicKey(ModManifest manifest, KeyPair keyPair) throws GeneralSecurityException {
        byte[] payload = ManifestParser.canonicalSigningPayload(manifest);
        Signature sig = Signature.getInstance(ALGORITHM);
        sig.initSign(keyPair.getPrivate());
        sig.update(payload);
        String encoded = Base64.getEncoder().encodeToString(sig.sign());

        Map<String, String> sigs = new LinkedHashMap<>();
        sigs.put(SIGNATURE_KEY, encoded);
        sigs.put("publicKey", encodePublicKey(keyPair.getPublic()));
        manifest.setSignatures(sigs);
    }

    public static boolean verify(ModManifest manifest, PublicKey trustedPublicKey) throws GeneralSecurityException {
        if (manifest == null || trustedPublicKey == null || manifest.getSignatures() == null) {
            return false;
        }
        String sigB64 = manifest.getSignatures().get(SIGNATURE_KEY);
        if (sigB64 == null || sigB64.isBlank()) {
            return false;
        }
        byte[] sigBytes;
        try {
            sigBytes = Base64.getDecoder().decode(sigB64.trim());
        } catch (IllegalArgumentException e) {
            return false;
        }
        byte[] payload = ManifestParser.canonicalSigningPayload(manifest);
        Signature sig = Signature.getInstance(ALGORITHM);
        sig.initVerify(trustedPublicKey);
        sig.update(payload);
        return sig.verify(sigBytes);
    }

    private static String encodePublicKeyFromManifestOrNull(ModManifest manifest) {
        if (manifest.getSignatures() != null && manifest.getSignatures().containsKey("publicKey")) {
            return manifest.getSignatures().get("publicKey");
        }
        return "";
    }
}
