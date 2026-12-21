package com.red_escuela.backend.identity.passkey;

import com.upokecenter.cbor.CBORObject;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.Signature;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SoftwareAuthenticator {
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();

    private final byte[] credentialId;
    private final KeyPair keyPair;

    public SoftwareAuthenticator(byte[] credentialId) {
        this.credentialId = credentialId;
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
            generator.initialize(new ECGenParameterSpec("secp256r1"));
            this.keyPair = generator.generateKeyPair();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public static SoftwareAuthenticator withRandomCredentialId() {
        byte[] id = new byte[32];
        new java.security.SecureRandom().nextBytes(id);
        return new SoftwareAuthenticator(id);
    }

    public byte[] credentialId() {
        return credentialId;
    }

    public byte[] publicKeyCose() {
        return coseKey().EncodeToBytes();
    }

    public Map<String, Object> register(Map<String, Object> publicKeyOptions, String origin, String rpIdForHash, boolean userVerified,
                                        List<String> transports) {
        String challenge = (String) publicKeyOptions.get("challenge");
        byte[] clientData = ("{\"type\":\"webauthn.create\",\"challenge\":\"" + challenge + "\",\"origin\":\"" + origin
                + "\",\"crossOrigin\":false}").getBytes(StandardCharsets.UTF_8);
        byte[] authenticatorData = authenticatorData(rpIdForHash, userVerified);
        CBORObject attestation = CBORObject.NewMap()
                .Add("fmt", "none")
                .Add("attStmt", CBORObject.NewMap())
                .Add("authData", authenticatorData);
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("clientDataJSON", ENCODER.encodeToString(clientData));
        response.put("attestationObject", ENCODER.encodeToString(attestation.EncodeToBytes()));
        response.put("transports", transports);
        Map<String, Object> credential = new LinkedHashMap<>();
        credential.put("id", ENCODER.encodeToString(credentialId));
        credential.put("rawId", ENCODER.encodeToString(credentialId));
        credential.put("type", "public-key");
        credential.put("response", response);
        credential.put("clientExtensionResults", Map.of());
        return credential;
    }

    public Map<String, Object> authenticate(Map<String, Object> publicKeyOptions, String origin, String rpIdForHash, boolean userVerified,
                                            long signCount, byte[] userHandle) {
        String challenge = (String) publicKeyOptions.get("challenge");
        byte[] clientData = ("{\"type\":\"webauthn.get\",\"challenge\":\"" + challenge + "\",\"origin\":\"" + origin
                + "\",\"crossOrigin\":false}").getBytes(StandardCharsets.UTF_8);
        try {
            ByteArrayOutputStream authenticatorData = new ByteArrayOutputStream();
            authenticatorData.write(MessageDigest.getInstance("SHA-256").digest(rpIdForHash.getBytes(StandardCharsets.UTF_8)));
            authenticatorData.write(0x01 | (userVerified ? 0x04 : 0));
            authenticatorData.write(ByteBuffer.allocate(4).putInt((int) signCount).array());
            ByteArrayOutputStream signed = new ByteArrayOutputStream();
            signed.write(authenticatorData.toByteArray());
            signed.write(MessageDigest.getInstance("SHA-256").digest(clientData));
            Signature signature = Signature.getInstance("SHA256withECDSA");
            signature.initSign(keyPair.getPrivate());
            signature.update(signed.toByteArray());
            Map<String, Object> response = new LinkedHashMap<>();
            response.put("clientDataJSON", ENCODER.encodeToString(clientData));
            response.put("authenticatorData", ENCODER.encodeToString(authenticatorData.toByteArray()));
            response.put("signature", ENCODER.encodeToString(signature.sign()));
            if (userHandle != null) {
                response.put("userHandle", ENCODER.encodeToString(userHandle));
            }
            Map<String, Object> credential = new LinkedHashMap<>();
            credential.put("id", ENCODER.encodeToString(credentialId));
            credential.put("rawId", ENCODER.encodeToString(credentialId));
            credential.put("type", "public-key");
            credential.put("response", response);
            credential.put("clientExtensionResults", Map.of());
            return credential;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private byte[] authenticatorData(String rpId, boolean userVerified) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            out.write(MessageDigest.getInstance("SHA-256").digest(rpId.getBytes(StandardCharsets.UTF_8)));
            int flags = 0x01 | 0x40 | (userVerified ? 0x04 : 0);
            out.write(flags);
            out.write(ByteBuffer.allocate(4).putInt(0).array());
            out.write(new byte[16]);
            out.write(ByteBuffer.allocate(2).putShort((short) credentialId.length).array());
            out.write(credentialId);
            out.write(coseKey().EncodeToBytes());
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private CBORObject coseKey() {
        ECPublicKey publicKey = (ECPublicKey) keyPair.getPublic();
        return CBORObject.NewMap()
                .Add(1, 2)
                .Add(3, -7)
                .Add(-1, 1)
                .Add(-2, unsigned32(publicKey.getW().getAffineX().toByteArray()))
                .Add(-3, unsigned32(publicKey.getW().getAffineY().toByteArray()));
    }

    private static byte[] unsigned32(byte[] value) {
        byte[] result = new byte[32];
        int length = Math.min(value.length, 32);
        System.arraycopy(value, value.length - length, result, 32 - length, length);
        return result;
    }
}
