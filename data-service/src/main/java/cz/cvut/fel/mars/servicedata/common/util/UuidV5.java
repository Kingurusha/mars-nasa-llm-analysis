package cz.cvut.fel.mars.servicedata.common.util;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;

public final class UuidV5 {
    private UuidV5() {}

    public static final UUID NAMESPACE_ATLAS = UUID.fromString("3f6b0d5a-5b0a-4c89-9d58-4b4f6a4b1f2d");

    public static UUID fromName(UUID namespace, String name) {
        try {
            MessageDigest sha1 = MessageDigest.getInstance("SHA-1");

            sha1.update(toBytes(namespace));
            sha1.update(name.getBytes(StandardCharsets.UTF_8));
            byte[] hash = sha1.digest(); // 20 bytes

            // take first 16 bytes
            byte[] bytes = new byte[16];
            System.arraycopy(hash, 0, bytes, 0, 16);

            // Set version to 5
            bytes[6] &= 0x0f;
            bytes[6] |= 0x50;

            // Set variant to IETF
            bytes[8] &= 0x3f;
            bytes[8] |= (byte) 0x80;

            ByteBuffer bb = ByteBuffer.wrap(bytes);
            long msb = bb.getLong();
            long lsb = bb.getLong();
            return new UUID(msb, lsb);
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate UUIDv5", e);
        }
    }

    private static byte[] toBytes(UUID uuid) {
        ByteBuffer bb = ByteBuffer.allocate(16);
        bb.putLong(uuid.getMostSignificantBits());
        bb.putLong(uuid.getLeastSignificantBits());
        return bb.array();
    }
}

