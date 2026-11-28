package com.example.offgrid;

import static org.junit.Assert.*;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.graphics.Bitmap;

import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RunWith(AndroidJUnit4.class)
public class TrustSecurityTest {
    private Context context;
    private String name;
    private MessageDatabase database;
    private MessageStore store;
    private CryptoManager alice;
    private CryptoManager bob;
    private final List<String> preferences = new ArrayList<>();

    @Before
    public void open() throws Exception {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        name = "trust-test-" + UUID.randomUUID();
        reopen();
        alice = peer("alice");
        bob = peer("bob");
    }

    private void reopen() throws Exception {
        if (database != null) database.close();
        database = Room.databaseBuilder(context, MessageDatabase.class, name).build();
        store = new MessageStore(database, new StorageCipher());
    }

    private CryptoManager peer(String label) {
        return new CryptoManager(
                new ContextWrapper(context) {
                    @Override
                    public SharedPreferences getSharedPreferences(String key, int mode) {
                        String isolated = name + label + key;
                        preferences.add(isolated);
                        return context.getSharedPreferences(isolated, mode);
                    }
                });
    }

    @After
    public void close() {
        database.close();
        context.deleteDatabase(name);
        for (String key : preferences) context.deleteSharedPreferences(key);
    }

    @Test
    public void signedNamedQrImportsDisplayNameWithoutOverwritingLocalAlias() throws Exception {
        alice.setDisplayName("Sukhansh 🌲");
        String bundle = alice.getContactString();
        Bitmap qr = ContactQr.bitmap(bundle, 512);
        int[] pixels = new int[512 * 512];
        qr.getPixels(pixels, 0, 512, 0, 0, 512, 512);
        String decoded =
                new QRCodeReader()
                        .decode(
                                new BinaryBitmap(
                                        new HybridBinarizer(
                                                new RGBLuminanceSource(512, 512, pixels))))
                        .getText();
        assertEquals(bundle, decoded);
        String id = bob.importContact(decoded);
        assertEquals(alice.getLocalId(), id);
        assertEquals("Sukhansh 🌲", bob.contactLabel(id));
        assertEquals("", bob.nickname(id));
        assertFalse(bob.isVerified(id));
        assertTrue(bob.setNickname(id, "My hiking friend"));
        alice.setDisplayName("New shared name");
        assertEquals(id, bob.importContact(alice.getContactString()));
        assertEquals("My hiking friend", bob.nickname(id));
        assertEquals("New shared name", peer("alice").displayName());
    }

    @Test
    public void signedProfilePreservesAliasAndFullIdRequiresDiscoveredKeys() throws Exception {
        String id = alice.getLocalId();
        assertEquals(id, CryptoManager.parseEnteredId(CryptoManager.formatId(id, 32)));
        assertNull(CryptoManager.parseEnteredId(CryptoManager.formatId(id, 8)));
        assertFalse(bob.addDiscoveredContact(id));
        MeshMessage announcement =
                alice.signPacket(MeshMessage.create(alice.getLocalId(), "Discovery"));
        assertTrue(bob.registerPacketKeys(announcement));
        assertTrue(bob.addDiscoveredContact(id));
        assertFalse(bob.isVerified(id));
        alice.setDisplayName("Alice");
        alice.setProfileAvatar(6);
        assertEquals(id, bob.importContact(ContactLink.encode(alice.getContactString())));
        assertEquals("Alice", bob.contactLabel(id));
        assertEquals(6, bob.contactAvatar(id));
        String[] tampered = alice.getContactString().split("\\.", -1);
        tampered[3] = "2";
        assertNull(bob.importContact(String.join(".", tampered)));
        assertEquals(4, alice.compatibleContactString().split("\\.", -1).length);
        bob.setNickname(id, "Trail friend");
        alice.setDisplayName("Alice Updated");
        assertEquals(id, bob.importContact(alice.getContactString()));
        assertEquals("Trail friend", peer("bob").contactLabel(id));
        assertEquals(6, peer("bob").contactAvatar(id));
    }

    @Test
    public void nameTamperingCannotImportAContactAndLegacyQrStillWorks() throws Exception {
        String legacy = alice.getContactString();
        assertEquals(alice.getLocalId(), bob.importContact(legacy));
        alice.setDisplayName("Alice");
        String[] parts = alice.getContactString().split("\\.", -1);
        parts[2] =
                android.util.Base64.encodeToString(
                        "Impersonated".getBytes(java.nio.charset.StandardCharsets.UTF_8),
                        android.util.Base64.URL_SAFE
                                | android.util.Base64.NO_PADDING
                                | android.util.Base64.NO_WRAP);
        assertNull(bob.importContact(String.join(".", parts)));
        try {
            alice.setDisplayName("\u202Ehidden");
            fail("Hidden formatting accepted");
        } catch (IllegalArgumentException expected) {
        }
        char[] password = "public test passphrase".toCharArray();
        byte[] backup = alice.exportIdentity(password);
        bob.restoreIdentity(backup, password);
        assertEquals("Alice", bob.displayName());
    }

    @Test
    public void signedBroadcastAuthenticatesIdentityAndAllowsHopChanges() throws Exception {
        MeshMessage signed =
                alice.signPacket(MeshMessage.create(alice.getLocalId(), "Authentic broadcast"));
        assertTrue(bob.verifyPacket(signed));
        assertTrue(bob.verifyPacket(MeshMessage.fromBytes(signed.toBytes()).withDecrementedTtl()));
        assertFalse(
                bob.verifyPacket(MeshMessage.create(alice.getLocalId(), "Unsigned impersonation")));
        assertFalse(
                bob.verifyPacket(
                        MeshMessage.fromJson(signed.toJson().put("txt", "Altered content"))));
        assertFalse(
                bob.verifyPacket(
                        MeshMessage.fromJson(signed.toJson().put("sid", bob.getLocalId()))));
        assertFalse(
                bob.verifyPacket(
                        MeshMessage.fromJson(
                                signed.toJson().put("ts", signed.getTimestamp() + 1))));
        assertFalse(bob.verifyPacket(MeshMessage.fromJson(signed.toJson().put("v", 2))));
        assertFalse(
                bob.verifyPacket(
                        signed.withAuthentication(
                                bob.getPublicKeyBase64(), signed.getSignature())));
    }

    @Test
    public void discoveryImportAndQrDoNotAutomaticallyVerifyAPerson() throws Exception {
        assertTrue(bob.registerAnnouncedKey(alice.getLocalId(), alice.getPublicKeyBase64()));
        assertFalse(bob.isVerified(alice.getLocalId()));
        assertEquals(alice.getLocalId(), bob.importContact(alice.getContactString()));
        assertFalse(bob.isVerified(alice.getLocalId()));
        String fingerprint = bob.contactFingerprint(alice.getLocalId());
        assertEquals(alice.getOwnFingerprint(), fingerprint);
        assertFalse(bob.setVerified(alice.getLocalId(), "wrong fingerprint", true));
        assertTrue(bob.setVerified(alice.getLocalId(), fingerprint, true));
        assertTrue(peer("bob").isVerified(alice.getLocalId()));
        assertTrue(bob.setVerified(alice.getLocalId(), fingerprint, false));
        assertFalse(peer("bob").isVerified(alice.getLocalId()));
    }

    @Test
    public void qrRoundTripProducesTheExactContactAndNoTrustFlag() throws Exception {
        Bitmap bitmap = ContactQr.bitmap(alice.getContactString(), 512);
        int[] pixels = new int[512 * 512];
        bitmap.getPixels(pixels, 0, 512, 0, 0, 512, 512);
        String decoded =
                new QRCodeReader()
                        .decode(
                                new BinaryBitmap(
                                        new HybridBinarizer(
                                                new RGBLuminanceSource(512, 512, pixels))))
                        .getText();
        assertEquals(alice.getContactString(), decoded);
        assertEquals(alice.getLocalId(), bob.importContact(decoded));
        assertFalse(bob.isVerified(alice.getLocalId()));
    }

    @Test
    public void persistentReplayLedgerSurvivesQueueExpiryAndDatabaseReopen() throws Exception {
        MeshMessage packet =
                alice.signPacket(
                        MeshMessage.createKeyAnnounce(
                                alice.getLocalId(), alice.getPublicKeyBase64(), 0));
        long now = System.currentTimeMillis();
        store.save(packet, null, false, now, null, now, now + 600_000, true);
        reopen();
        assertTrue(store.dao().pending().isEmpty());
        assertTrue(store.dao().history().isEmpty());
        assertEquals(1, store.dao().replayed(packet.getMessageId()));
        try {
            store.save(packet, packet, false, now, packet, now, now + 600_000, true);
            fail("Replay must roll back history and queue insertion");
        } catch (IllegalStateException expected) {
        }
        assertTrue(store.dao().history().isEmpty());
        assertTrue(store.dao().pending().isEmpty());
    }

    @Test
    public void clockRollbackDoesNotStallSequenceAcceptance() throws Exception {
        long now = System.currentTimeMillis();
        MeshMessage packet =
                alice.signPacket(MeshMessage.create(alice.getLocalId(), "Before rollback"));
        store.save(packet, packet, false, now, null, now, now + 600000, true);
        long rollback = now - 86400000;
        store.expire(rollback);
        MeshMessage another =
                alice.signPacket(MeshMessage.create(alice.getLocalId(), "After rollback"));
        store.save(another, another, false, rollback, null, rollback, rollback + 600000, true);
        assertFalse(store.canAcceptSequence(packet));
        assertFalse(store.canAcceptSequence(another));
        assertEquals(2, store.dao().history().size());
    }

    @Test
    public void sequenceEvidenceNeverExpiresWithTheIdHint() throws Exception {
        long now = System.currentTimeMillis();
        MeshMessage packet = alice.signPacket(MeshMessage.create(alice.getLocalId(), "Original"));
        store.save(packet, packet, false, now, null, now, now + 600000, true);
        store.expire(now + 100 * PacketSecurity.REPLAY_RETENTION_MS);
        reopen();
        assertFalse(store.canAcceptSequence(packet));
        assertEquals(1, store.dao().sequenceCount());
    }

    @Test
    public void fullProtectedTierRejectsNewEpochsWithoutEvictingEvidence() throws Exception {
        store.replayTrust(id -> id.equals(alice.getLocalId()) ? 2 : 0);
        database.runInTransaction(() -> {
            for (int i = 0; i < MessageStore.VERIFIED_REPLAY_CAP; i++) {
                SequenceRecord row = new SequenceRecord();
                row.senderId = String.format(java.util.Locale.ROOT, "%032x", i + 100);
                row.id = row.senderId + ":" + "11111111111111111111111111111111";
                row.priority = 2;
                store.dao().saveSequence(row);
            }
        });
        MeshMessage packet =
                alice.signPacket(MeshMessage.create(alice.getLocalId(), "Protected capacity"));
        assertFalse(store.canAcceptSequence(packet));
        try {
            accept(packet);
            fail("Protected evidence must not be evicted");
        } catch (IllegalStateException expected) {
        }
        assertEquals(MessageStore.VERIFIED_REPLAY_CAP, store.dao().sequenceCount());
        assertTrue(store.dao().history().isEmpty());
    }

    private void accept(MeshMessage packet) throws Exception {
        long now = System.currentTimeMillis();
        store.save(packet, packet, false, now, packet, now, now + 600000, true);
    }

    private String fillUnknown(int count, long start) {
        String first =
                String.format(java.util.Locale.ROOT, "%032x", 100)
                        + ":"
                        + "22222222222222222222222222222222";
        database.runInTransaction(() -> {
            for (int i = 0; i < count; i++) {
                SequenceRecord row = new SequenceRecord();
                row.senderId = String.format(java.util.Locale.ROOT, "%032x", 100 + i);
                row.id = row.senderId + ":" + "22222222222222222222222222222222";
                row.lastUsed = start + i;
                store.dao().saveSequence(row);
            }
        });
        return first;
    }

    @Test
    public void unknownFloodCannotConsumeImportedAndVerifiedReservations() throws Exception {
        store.replayTrust(
                id -> id.equals(alice.getLocalId()) ? 2 : id.equals(bob.getLocalId()) ? 1 : 0);
        String oldest = fillUnknown(MessageStore.UNKNOWN_REPLAY_CAP, 1);
        MeshMessage verified =
                alice.signPacket(MeshMessage.create(alice.getLocalId(), "Verified contact"));
        MeshMessage imported =
                bob.signPacket(MeshMessage.create(bob.getLocalId(), "Imported contact"));
        accept(verified);
        accept(imported);
        assertEquals(1, store.dao().sequenceTierCount(2));
        assertEquals(1, store.dao().sequenceTierCount(1));
        CryptoManager attacker = peer("attacker");
        accept(attacker.signPacket(MeshMessage.create(attacker.getLocalId(), "Unknown")));
        assertNull(store.dao().sequence(oldest));
        assertEquals(MessageStore.UNKNOWN_REPLAY_CAP, store.dao().sequenceTierCount(0));
        assertFalse(store.canAcceptSequence(verified));
        assertFalse(store.canAcceptSequence(imported));
    }

    @Test
    public void newlyVerifiedContactIsPromotedBeforeUnknownEviction() throws Exception {
        store.replayTrust(bob::replayPriority, bob);
        MeshMessage known =
                alice.signPacket(MeshMessage.create(alice.getLocalId(), "Initially discovered"));
        accept(known);
        fillUnknown(MessageStore.UNKNOWN_REPLAY_CAP - 1, 2);
        bob.importContact(alice.getContactString());
        assertTrue(
                bob.setVerified(
                        alice.getLocalId(), bob.contactFingerprint(alice.getLocalId()), true));
        CryptoManager attacker = peer("attacker");
        accept(attacker.signPacket(MeshMessage.create(attacker.getLocalId(), "Unknown churn")));
        SequenceRecord protectedRow =
                store.dao().sequence(known.getSenderId() + ":" + known.getEpoch());
        assertNotNull(protectedRow);
        assertEquals(2, protectedRow.priority);
        assertFalse(store.canAcceptSequence(known));
    }

    @Test
    public void failedAcceptanceRollsBackUnknownEviction() throws Exception {
        String oldest = fillUnknown(MessageStore.UNKNOWN_REPLAY_CAP, 1);
        database.getOpenHelper()
                .getWritableDatabase()
                .execSQL(
                        "CREATE TRIGGER reject_reserved_pending BEFORE INSERT ON pending_messages"
                                + " BEGIN SELECT RAISE(ABORT,'storage failure'); END");
        MeshMessage packet =
                alice.signPacket(MeshMessage.create(alice.getLocalId(), "Rollback eviction"));
        try {
            accept(packet);
            fail();
        } catch (android.database.sqlite.SQLiteException expected) {
        }
        assertNotNull(store.dao().sequence(oldest));
        assertNull(store.dao().sequence(packet.getSenderId() + ":" + packet.getEpoch()));
        assertEquals(MessageStore.UNKNOWN_REPLAY_CAP, store.dao().sequenceCount());
    }

    @Test
    public void trustedEpochLimitDoesNotForgetEarlierWindows() throws Exception {
        store.replayTrust(id -> 2);
        database.runInTransaction(() -> {
            for (int i = 0; i < 8; i++) {
                SequenceRecord row = new SequenceRecord();
                row.senderId = alice.getLocalId();
                row.priority = 2;
                row.id = row.senderId + ":" + String.format(java.util.Locale.ROOT, "%032x", i + 1);
                store.dao().saveSequence(row);
            }
        });
        MeshMessage packet =
                alice.signPacket(MeshMessage.create(alice.getLocalId(), "Ninth epoch"));
        assertFalse(store.canAcceptSequence(packet));
        try {
            accept(packet);
            fail();
        } catch (IllegalStateException expected) {
        }
        assertEquals(8, store.dao().sequenceCount());
    }

    @Test
    public void separateAgreementKeysAndEphemeralEncryptionBindSignedMetadata() throws Exception {
        alice.importContact(bob.getContactString());
        bob.importContact(alice.getContactString());
        String id = MeshMessage.newId(alice.getLocalId());
        long now = System.currentTimeMillis();
        String first = alice.encrypt(id, bob.getLocalId(), now, "Ephemeral test");
        String second = alice.encrypt(id, bob.getLocalId(), now, "Ephemeral test");
        assertNotEquals(first.substring(0, 86), second.substring(0, 86));
        MeshMessage packet =
                alice.signPacket(
                        MeshMessage.createPrivate(
                                id,
                                alice.getLocalId(),
                                bob.getLocalId(),
                                first,
                                alice.getPublicKeyBase64(),
                                7,
                                now));
        assertNotEquals(packet.getSenderKey(), packet.getAgreementKey());
        assertEquals("Ephemeral test", bob.decrypt(packet));
        assertFalse(
                bob.verifyPacket(
                        MeshMessage.fromJson(
                                packet.toJson().put("seq", packet.getSequence() + 1))));
        assertFalse(
                bob.verifyPacket(
                        MeshMessage.fromJson(
                                packet.toJson().put("apk", bob.getPublicKeyBase64()))));
        MeshMessage afterRestart =
                peer("alice").signPacket(MeshMessage.create(alice.getLocalId(), "Restarted"));
        assertTrue(afterRestart.getSequence() > packet.getSequence());
        assertEquals(afterRestart.getEpoch(), packet.getEpoch());
    }

    @Test
    public void encryptedBackupRestoresKeysContactsAndStartsAFreshSequenceEpoch() throws Exception {
        alice.importContact(bob.getContactString());
        String fp = alice.contactFingerprint(bob.getLocalId());
        alice.setNickname(bob.getLocalId(), "Bob");
        alice.setVerified(bob.getLocalId(), fp, true);
        MeshMessage before =
                alice.signPacket(MeshMessage.create(alice.getLocalId(), "Before backup"));
        char[] password = "A long test backup phrase".toCharArray();
        byte[] encrypted = alice.exportIdentity(password);
        CryptoManager restored = peer("restored");
        restored.restoreIdentity(encrypted, password);
        assertEquals(alice.getLocalId(), restored.getLocalId());
        assertEquals(alice.getOwnFingerprint(), restored.getOwnFingerprint());
        assertEquals("Bob", restored.nickname(bob.getLocalId()));
        assertTrue(restored.isVerified(bob.getLocalId()));
        MeshMessage after =
                restored.signPacket(MeshMessage.create(restored.getLocalId(), "Restored"));
        assertNotEquals(before.getEpoch(), after.getEpoch());
        assertTrue(bob.verifyPacket(after));
        bob.importContact(restored.getContactString());
        String id = MeshMessage.newId(bob.getLocalId());
        long now = System.currentTimeMillis();
        MeshMessage privatePacket =
                bob.signPacket(
                        MeshMessage.createPrivate(
                                id,
                                bob.getLocalId(),
                                restored.getLocalId(),
                                bob.encrypt(id, restored.getLocalId(), now, "Restored reply"),
                                bob.getPublicKeyBase64(),
                                7,
                                now));
        assertEquals("Restored reply", restored.decrypt(privatePacket));
        byte[] tampered = encrypted.clone();
        tampered[tampered.length - 1] ^= 1;
        try {
            restored.restoreIdentity(tampered, password);
            fail();
        } catch (java.security.GeneralSecurityException expected) {
        }
        assertEquals(alice.getLocalId(), restored.getLocalId());
    }

    @Test
    public void failedOutboxWriteRollsBackReplayEvidenceAndAcceptance() throws Exception {
        database.getOpenHelper()
                .getWritableDatabase()
                .execSQL(
                        "CREATE TRIGGER reject_secure_pending BEFORE INSERT ON pending_messages "
                                + "BEGIN SELECT RAISE(ABORT, 'simulated storage failure'); END");
        MeshMessage packet =
                alice.signPacket(MeshMessage.create(alice.getLocalId(), "Must roll back"));
        long now = System.currentTimeMillis();
        try {
            store.save(packet, packet, false, now, packet, now, now + 600_000, true);
            fail("Failed storage must not burn the replay ID of an unaccepted message");
        } catch (android.database.sqlite.SQLiteException expected) {
        }
        assertEquals(0, store.dao().replayed(packet.getMessageId()));
        assertNull(store.dao().clock());
        assertTrue(store.dao().history().isEmpty());
        assertTrue(store.dao().pending().isEmpty());
    }

    @Test
    public void unreadableStoredIdentityNeverSilentlyReplacesItsPublicIdentity() throws Exception {
        SharedPreferences saved = context.getSharedPreferences(name + "aliceoffgrid_identity", 0);
        String original = saved.getString("private_key_wrapped", null);
        assertNotNull(original);
        assertTrue(saved.edit().putString("private_key_wrapped", "AA").commit());
        try {
            peer("alice");
            fail("Corrupt identity was silently replaced");
        } catch (IllegalStateException expected) {
        }
        assertEquals(alice.getPublicKeyBase64(), saved.getString("public_key", null));
        assertEquals("AA", saved.getString("private_key_wrapped", null));
        assertTrue(saved.edit().putString("private_key_wrapped", original).commit());
        assertEquals(alice.getLocalId(), peer("alice").getLocalId());
    }
}
