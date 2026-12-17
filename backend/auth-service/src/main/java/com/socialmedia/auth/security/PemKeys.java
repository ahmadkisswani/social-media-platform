package com.socialmedia.auth.security;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * Loads the RSA keys used for JWT (RS256). Generate them with:
 * <pre>
 * openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out keys/jwt-private.key
 * openssl pkey -in keys/jwt-private.key -pubout -out keys/jwt-public.key
 * </pre>
 */
public final class PemKeys {

    private PemKeys() {
    }

    /** Reads an X.509 "BEGIN PUBLIC KEY" file. */
    public static PublicKey readPublicKey(String path) {
        try {
            return KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(decodePem(path)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Invalid RSA public key in " + path, e);
        }
    }

    /** Reads a PKCS#8 "BEGIN PRIVATE KEY" file. */
    public static PrivateKey readPrivateKey(String path) {
        try {
            return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(decodePem(path)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Invalid RSA private key (expected PKCS#8) in " + path, e);
        }
    }

    private static byte[] decodePem(String path) {
        try {
            String pem = Files.readString(Path.of(path))
                    .replaceAll("-----BEGIN [A-Z ]+-----", "")
                    .replaceAll("-----END [A-Z ]+-----", "")
                    .replaceAll("\\s", "");
            return Base64.getDecoder().decode(pem);
        } catch (IOException | IllegalArgumentException e) {
            throw new IllegalStateException("Cannot read key file " + path, e);
        }
    }
}
