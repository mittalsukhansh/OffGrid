package com.example.offgrid;

import static androidx.test.espresso.Espresso.*;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.assertion.ViewAssertions.*;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.ViewMatchers.*;

import static org.hamcrest.Matchers.*;
import static org.junit.Assert.*;

import android.content.Context;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.*;

/** UI regression: opening one conversation must not render or mark another contact's messages. */
@RunWith(AndroidJUnit4.class)
public class ConversationsUiTest {
    @Test
    public void asksForDeviceNameAndShowsItInMyContact() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        CryptoManager crypto = CryptoManager.getInstance(context);
        String previous = crypto.displayName();
        int previousAvatar = crypto.profileAvatar();
        context.getSharedPreferences("offgrid_identity", 0).edit().remove("display_name").commit();
        try (ActivityScenario<MainActivity> scenario =
                ActivityScenario.launch(MainActivity.class)) {
            onView(withHint("Your name")).perform(replaceText("Trail teammate"));
            onView(withText("Save name")).perform(click());
            assertEquals("Trail teammate", crypto.displayName());
            onView(withId(R.id.contactButton)).perform(click());
            onView(withText("Trail teammate")).check(matches(isDisplayed()));
            onView(withText("Choose avatar")).perform(scrollTo(), click());
            onView(withContentDescription("Fox")).perform(click());
            onView(withText("Save avatar")).perform(click());
            assertEquals(1, crypto.profileAvatar());
            onView(withText("Close")).perform(click());
        } finally {
            crypto.setProfileAvatar(previousAvatar);
            if (!previous.isEmpty()) crypto.setDisplayName(previous);
        }
    }

    @Test
    public void importsSharedLinkThenOpensKnownFullIdAndWaitsForUnknownId() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        CryptoManager.getInstance(context).setDisplayName("Link test phone");
        String prefsPrefix = "shared-link-test-" + UUID.randomUUID();
        List<String> files = new ArrayList<>();
        CryptoManager sender =
                new CryptoManager(
                        new android.content.ContextWrapper(context) {
                            @Override
                            public android.content.SharedPreferences getSharedPreferences(
                                    String name, int mode) {
                                String file = prefsPrefix + name;
                                if (!files.contains(file)) files.add(file);
                                return context.getSharedPreferences(file, mode);
                            }
                        });
        sender.setDisplayName("Shared link sender");
        sender.setProfileAvatar(3);
        String id = sender.getLocalId();
        android.content.Intent incoming =
                new android.content.Intent(context, MainActivity.class)
                        .setAction(android.content.Intent.ACTION_SEND)
                        .setType("text/plain")
                        .putExtra(
                                android.content.Intent.EXTRA_TEXT,
                                ContactLink.encode(sender.getContactString()));

        try (ActivityScenario<MainActivity> scenario =
                ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                android.content.Intent launch = activity.getIntent();
                InstrumentationRegistry.getInstrumentation()
                        .callActivityOnNewIntent(activity, incoming);
                // ActivityScenario tracks the launcher intent. The app consumes the share intent.
                activity.setIntent(launch);
            });
            onView(withText("Add contact")).inRoot(isDialog()).check(matches(isDisplayed()));
            onView(withText("Add")).inRoot(isDialog()).perform(click());
            onView(withId(R.id.conversationHeading)).check(matches(withText("Shared link sender")));
            assertEquals(3, CryptoManager.getInstance(context).contactAvatar(id));

            openAddContactFromChats();
            enterId(CryptoManager.formatId(id, 32));
            onView(withId(R.id.conversationHeading)).check(matches(withText("Shared link sender")));

            openAddContactFromChats();
            enterId(UUID.randomUUID().toString().replace("-", ""));
            onView(withText("Waiting to discover this contact"))
                    .inRoot(isDialog())
                    .check(matches(isDisplayed()));
            onView(withText("Scan QR")).inRoot(isDialog()).check(matches(isDisplayed()));
            onView(withText("Cancel")).inRoot(isDialog()).perform(click());
            onView(withId(R.id.conversationList)).check(matches(isDisplayed()));
        } finally {
            for (String file : files) context.deleteSharedPreferences(file);
        }
    }

    private void openAddContactFromChats() {
        onView(withId(R.id.conversationsButton)).perform(click());
        onView(withText("New chat")).perform(click());
        onView(withText("+ Add contact…")).inRoot(isDialog()).perform(click());
    }

    private void enterId(String id) {
        onView(withHint("Paste a link or enter a full ID"))
                .inRoot(isDialog())
                .perform(
                        replaceText(id),
                        androidx.test.espresso.action.ViewActions.closeSoftKeyboard());
        onView(withText("Add")).inRoot(isDialog()).perform(click());
    }

    @Test
    public void opensSeparateChatsAndNetworkDiagnosticsWithoutStartingRadios() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        CryptoManager.getInstance(context).setDisplayName("UI test device");
        MessageStore store = MessageStore.get(context);
        String alice = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa", bob = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";
        String me = CryptoManager.getInstance(context).getLocalId();
        String token = UUID.randomUUID().toString().substring(0, 8);
        MeshMessage first = save(store, alice, me, "Alice only " + token);
        MeshMessage second = save(store, bob, me, "Bob only " + token);
        CryptoManager.getInstance(context).setNickname(alice, "Alice");
        CryptoManager.getInstance(context).setNickname(bob, "Bob");
        try (ActivityScenario<MainActivity> scenario =
                ActivityScenario.launch(MainActivity.class)) {
            eventually(() ->
                    onView(allOf(withId(R.id.conversationLabel), withText("Alice")))
                            .check(matches(isDisplayed())));
            eventually(() ->
                    onView(allOf(withId(R.id.conversationPreview), withText("Alice only " + token)))
                            .check(matches(isDisplayed())));
            onView(withId(R.id.targetBar)).check(matches(withEffectiveVisibility(Visibility.GONE)));
            eventually(() ->
                    onData(conversation(alice))
                            .inAdapterView(withId(R.id.conversationList))
                            .perform(click()));
            eventually(() ->
                    onView(allOf(withId(R.id.messageText), withText("Alice only " + token)))
                            .check(matches(isDisplayed())));
            onView(allOf(withId(R.id.messageText), withText("Bob only " + token)))
                    .check(doesNotExist());
            onView(withId(R.id.hopText)).check(matches(withText(startsWith("TTL "))));
            onView(withId(R.id.sendButton)).check(matches(withContentDescription("Send message")));
            eventually(() -> assertTrue(store.dao().chat(first.getMessageId()).read));
            assertFalse(store.dao().chat(second.getMessageId()).read);
            scenario.recreate();
            eventually(() ->
                    onView(allOf(withId(R.id.messageText), withText("Alice only " + token)))
                            .check(matches(isDisplayed())));
            androidx.test.espresso.Espresso.pressBack();
            eventually(() -> onView(withId(R.id.conversationList)).check(matches(isDisplayed())));
            eventually(() ->
                    onData(conversation(bob))
                            .inAdapterView(withId(R.id.conversationList))
                            .perform(click()));
            eventually(() ->
                    onView(allOf(withId(R.id.messageText), withText("Bob only " + token)))
                            .check(matches(isDisplayed())));
            onView(allOf(withId(R.id.messageText), withText("Alice only " + token)))
                    .check(doesNotExist());
            onView(withId(R.id.diagnosticsButton)).perform(click());
            eventually(() ->
                    onView(withText(containsString("Mesh stopped. Start the mesh to inspect")))
                            .check(matches(isDisplayed())));
            onView(withText("Wi-Fi Direct · no access point")).perform(click());
            eventually(() -> onView(withText("Enable Wi-Fi Direct")).check(matches(isDisplayed())));
            onView(withText("Find nearby OffGrid phones")).check(matches(isDisplayed()));
            onView(withText("Close")).perform(click());
        } finally {
            CryptoManager.getInstance(context).setNickname(alice, "");
            CryptoManager.getInstance(context).setNickname(bob, "");
            store.database
                    .getOpenHelper()
                    .getWritableDatabase()
                    .execSQL(
                            "DELETE FROM messages WHERE id IN (?,?)",
                            new Object[] {first.getMessageId(), second.getMessageId()});
        }
    }

    @Test
    public void attachmentControlsPauseAcrossRotationResumeAndCancelWithoutStartingRadios()
            throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        CryptoManager crypto = CryptoManager.getInstance(context);
        crypto.setDisplayName("Transfer UI test");
        MessageStore store = MessageStore.get(context);
        String target = UUID.randomUUID().toString().replace("-", "");
        long now = System.currentTimeMillis();
        MeshMessage wire =
                MeshMessage.createPrivate(
                        MeshMessage.newId(crypto.getLocalId()),
                        crypto.getLocalId(),
                        target,
                        "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA",
                        crypto.getPublicKeyBase64(),
                        7,
                        now);
        store.save(wire, wire.withPlaintext("Photo test"), true, now, wire, now, now + 600_000);
        MediaRecord record = new MediaRecord();
        record.id = wire.getMessageId();
        record.senderId = crypto.getLocalId();
        record.targetId = target;
        record.mime = "image/jpeg";
        record.outgoing = true;
        record.byteCount = 1000;
        record.chunkCount = 2;
        record.createdAt = now;
        store.dao().putMedia(record);
        store.dao().linkTransfer(record.id, record.id);
        store.dao().mediaStatus(record.id, "image", 0, "QUEUED");
        try (ActivityScenario<MainActivity> scenario =
                ActivityScenario.launch(MainActivity.class)) {
            eventually(() ->
                    onData(conversation(target))
                            .inAdapterView(withId(R.id.conversationList))
                            .perform(click()));
            eventually(() -> onView(withId(R.id.transferProgress)).check(matches(isDisplayed())));
            onView(withId(R.id.messageDetails)).perform(click());
            eventually(() ->
                    onView(withText(containsString("Mesh stopped.")))
                            .check(matches(isDisplayed())));
            onView(withText("Controls")).perform(click());
            onView(withText("Pause sending")).perform(click());
            eventually(() -> assertEquals("PAUSED", store.dao().chat(record.id).status));
            scenario.recreate();
            eventually(() -> onView(withId(R.id.messageDetails)).perform(click()));
            eventually(() -> onView(withText("Controls")).perform(click()));
            onView(withText("Resume sending")).perform(click());
            eventually(() -> assertEquals("QUEUED", store.dao().chat(record.id).status));
            onView(withId(R.id.messageDetails)).perform(click());
            eventually(() -> onView(withText("Controls")).perform(click()));
            onView(withText("Cancel local sending")).perform(click());
            onView(withText("Cancel local sending?")).check(matches(isDisplayed()));
            onView(withText("Continue")).perform(click());
            eventually(() -> assertEquals("CANCELLED", store.dao().chat(record.id).status));
            assertTrue(store.dao().transferPacketIds(record.id).isEmpty());
        } finally {
            store.database.runInTransaction(() -> {
                store.dao().deleteTransferPackets(record.id);
                store.database
                        .getOpenHelper()
                        .getWritableDatabase()
                        .execSQL("DELETE FROM media WHERE id = ?", new Object[] {record.id});
                store.database
                        .getOpenHelper()
                        .getWritableDatabase()
                        .execSQL("DELETE FROM messages WHERE id = ?", new Object[] {record.id});
            });
        }
    }

    private static org.hamcrest.Matcher<Object> conversation(String id) {
        return new org.hamcrest.TypeSafeMatcher<Object>() {
            @Override
            public boolean matchesSafely(Object row) {
                return row instanceof ConversationSummary
                        && id.equals(((ConversationSummary) row).conversationId);
            }

            @Override
            public void describeTo(org.hamcrest.Description description) {
                description.appendText("matching conversation");
            }
        };
    }

    private MeshMessage save(MessageStore store, String sender, String me, String text)
            throws Exception {
        long now = System.currentTimeMillis();
        MeshMessage wire =
                MeshMessage.createPrivate(
                        MeshMessage.newId(sender),
                        sender,
                        me,
                        "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA",
                        "BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB",
                        7,
                        now);
        store.save(wire, wire.withPlaintext(text), false, now, null, now, now + 600000);
        return wire;
    }

    private void eventually(Runnable assertion) throws Exception {
        long until = android.os.SystemClock.elapsedRealtime() + 10000;
        while (true) {
            try {
                assertion.run();
                return;
            } catch (AssertionError | RuntimeException error) {
                if (android.os.SystemClock.elapsedRealtime() >= until) throw error;
                Thread.sleep(100);
            }
        }
    }
}
