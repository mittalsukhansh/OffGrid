# OffGrid work and decision log

Canonical file: **DECISIONS.md** (the filename requested by the repository owner).
Created 16 November 2026. This is both a work history and a decision record.
No existing decision log was found when this file was created.

## How this log is maintained

Append an entry after each completed logical set of work, before committing/pushing
that work. Keep one canonical log. Use the next D-number and UTC dates. Include
what changed, why, actual validation, source commit/PR/release references when
available, and open/blocked/deferred items. For the commit being created, write
“this change” rather than inventing its future SHA. See docs/AGENTS.md for the durable
repository instruction and the template at the end of this file.

The backfill below is based on retained Git commits, verified release/CI records
and the owner's session instructions. Commit dates are distinguished from release
publication dates; they are not exact work-session start/end times. Operational
substeps without retained timestamps are identified as such. **Implemented,
published, tested on an emulator and physically tested are separate claims.**
Historical decisions can be superseded: append the correction/resolution and cite
the earlier entry. Do not erase the old decision or upgrade old test claims.
Never log private keys, passwords, secret values or private correspondence.

## D001 — 2026-10-12 to 2026-11-05 (upstream commit dates) — Inherited project bootstrap and history

- **Status:** Inherited source; backfilled
- **Work:** Initial repository/application commits, upstream main merge and README update. Original authorship is retained in Git.
- **Decision / reason:** Continue the upstream Android project rather than rewrite commit authorship or claim sole ownership.
- **Validation / evidence:** These commits establish provenance; their titles are not evidence that the early app was device-tested.
- **Open items:** Upstream licensing permission remains unconfirmed; see D017.
- **Sources:** [`de57231`](https://github.com/mittalsukhansh/OffGrid/commit/de57231415eaf3d1d7bd821b1282e89c61dd1a53), [`df6c690`](https://github.com/mittalsukhansh/OffGrid/commit/df6c690ba3127ca1c1a78eb8dca4bf44c45f35f8), [`f0513b7`](https://github.com/mittalsukhansh/OffGrid/commit/f0513b768a4a6542405228196d36bb5fad14ad26), [`c1e4804`](https://github.com/mittalsukhansh/OffGrid/commit/c1e4804f563befb5b31a61f95d5a7f0ef23e2efd), [`79b0e29`](https://github.com/mittalsukhansh/OffGrid/commit/79b0e297b4af605da08e47a10fa48a8ba4679cfb)

## D002 — 2026-11-05 02:38 UTC — Upstream private messaging and encryption baseline

- **Status:** Inherited implementation; backfilled
- **Work:** Inherited target-addressed private messaging, ECDH encryption and the earlier mesh-service structure.
- **Decision / reason:** Contacts use public-key identities and private traffic uses message-layer encryption.
- **Validation / evidence:** Historical source baseline identified in NOTICE.md. Later security tests concern subsequent code, not an audit of this original snapshot.
- **Open items:** Static ECDH does not provide forward secrecy; see D006 and D016.
- **Sources:** [`ea860f6`](https://github.com/mittalsukhansh/OffGrid/commit/ea860f670d9be1a74c6d77756797e1caefd858be)

## D003 — 2026-11-15 17:46 UTC — Startup registration and repeatable Android build

- **Status:** Implemented
- **Work:** Corrected service registration and added Android build/check automation; established JDK/SDK build prerequisites.
- **Decision / reason:** Make startup/build failures reproducible before extending the messaging protocol.
- **Validation / evidence:** Build/lint/JVM and instrumentation-compilation checks were established; current tooling is documented in README and build files.
- **Open items:** Physical-device startup/background behavior still needs device evidence.
- **Sources:** [`fe975a5`](https://github.com/mittalsukhansh/OffGrid/commit/fe975a51747421b989b475bf32b12d9a84a32160)

## D004 — 2026-11-15 18:17 UTC — Durable encrypted messages and relay queues

- **Status:** Implemented
- **Work:** Added Room-backed chat history and pending delivery queues, encrypted sensitive fields, reload/recovery and database tests.
- **Decision / reason:** Process death must not discard the displayed history or queued outgoing work. Keep queryable metadata separate from encrypted bodies.
- **Validation / evidence:** SQLite/Android Keystore persistence tests and later restart/migration regressions; not whole-database encryption.
- **Open items:** User-facing encrypted backup/restore and retention controls remain unimplemented.
- **Sources:** [`9770a53`](https://github.com/mittalsukhansh/OffGrid/commit/9770a535db8a0a8f21ea29bb0765959946128fc7)

## D005 — 2026-11-15 18:27 UTC — Authenticated delivery receipts

- **Status:** Implemented
- **Work:** Added authenticated recipient receipts and persisted Queued, Forwarded, Delivered and timeout/failure outcomes.
- **Decision / reason:** Local acceptance or a successful transport write cannot prove recipient delivery. Delivered requires an acknowledgement bound to the original outgoing message.
- **Validation / evidence:** Automated receipt-binding, restart and stale-callback regressions. Delivered does not mean read by a human.
- **Open items:** Physical delivery reliability remains unverified.
- **Sources:** [`e0f1df8`](https://github.com/mittalsukhansh/OffGrid/commit/e0f1df861b5076d57a8837c044f5b72007eb1345)

## D006 — 2026-11-15 18:51 UTC — Sender authentication, contact verification and replay protection

- **Status:** Implemented, with explicit security limits
- **Work:** Added signed packet identity binding, QR contacts, fingerprint comparison/verified indicators, durable replay evidence, clock checks and flood budgets.
- **Decision / reason:** Authenticate the sender key, pin trust to that identity and reject replay/unsigned live traffic. Importing/scanning a QR alone does not verify a person.
- **Validation / evidence:** JVM admission tests and Android crypto, trust/QR, replay, clock and transaction tests. No independent audit or physical camera/radio validation is implied.
- **Open items:** Forward secrecy, post-compromise recovery and stronger anti-abuse product controls remain open.
- **Sources:** [`9f0c3d1`](https://github.com/mittalsukhansh/OffGrid/commit/9f0c3d1cd677b628d9006ecdbb4cf3b912095a55); [SECURITY.md](SECURITY.md)

## D007 — 2026-11-15 19:04 UTC — Prepare the v0.1 test milestone

- **Status:** Implemented release preparation
- **Work:** Set the v0.1 test version and wrote a physical three-phone test checklist.
- **Decision / reason:** Separate a test build from any claim of field-tested mesh reliability.
- **Validation / evidence:** Checklist recorded; actual A–B–C range/screen-off/movement results were not produced.
- **Open items:** Run and retain the physical checklist before making reliability claims.
- **Sources:** [`02e6cc9`](https://github.com/mittalsukhansh/OffGrid/commit/02e6cc9d866fdfb6ec3bb41aed7698db015d7895); [TESTING.md](TESTING.md)

## D008 — 2026-11-15 19:08 UTC — Verified test-release automation

- **Status:** Implemented
- **Work:** Added manual GitHub Actions publishing tied to an exact tested main commit, APK version checks and checksum/signature assets.
- **Decision / reason:** Build/upload from GitHub Actions because the connected integration could not upload release binaries directly.
- **Validation / evidence:** Workflow publication succeeded for historical releases. This initial workflow used debug signing and was superseded by the persistent release-signing setup in D017.
- **Open items:** Persistent-key publication still requires owner-provisioned GitHub secrets.
- **Sources:** [`f0bc32c`](https://github.com/mittalsukhansh/OffGrid/commit/f0bc32c3e90c31353e524ba2de657876b01eb94f); [.github/workflows/test-release.yml](.github/workflows/test-release.yml)

## D009 — 2026-11-15 19:12 UTC (publication record) — Publish v0.1 test APK

- **Status:** Published historical prerelease
- **Work:** Published the v0.1 APK and supporting verification/testing assets.
- **Decision / reason:** Keep this artifact as an immutable historical test snapshot.
- **Validation / evidence:** GitHub prerelease publication record; source tag points to the tested release-automation milestone.
- **Open items:** Debug-signing continuity was not established for these early builds; old package data has no automatic migration to the later app ID.
- **Sources:** [v0.1 release](https://github.com/mittalsukhansh/OffGrid/releases/tag/v0.1); [`f0bc32c`](https://github.com/mittalsukhansh/OffGrid/commit/f0bc32c3e90c31353e524ba2de657876b01eb94f)

## D010 — 2026-11-15 19:44 UTC — Split mesh responsibilities

- **Status:** Implemented
- **Work:** Separated Android service lifecycle, BLE transport, relay scheduling, protocol admission and Room storage adaptation; documented the packet format and validation boundaries.
- **Decision / reason:** Keep transport/routing/protocol/storage responsibilities independently reviewable and testable.
- **Validation / evidence:** Added component tests for framing, scheduling and logical-node protocol behavior. Corrected characteristic frame caps and native-session cleanup.
- **Open items:** Further focused cleanup of large UI/crypto/media classes remains useful; physical radio behavior is not proven by component tests.
- **Sources:** [`6d3a2e3`](https://github.com/mittalsukhansh/OffGrid/commit/6d3a2e351596ad38ffbcc11f0b59d9b3476f71d7); [ARCHITECTURE.md](ARCHITECTURE.md); [PACKET_FORMAT.md](PACKET_FORMAT.md)

## D011 — 2026-11-15 20:46 UTC — Offline nicknames, private unsend and resumable media

- **Status:** Implemented; v0.2 source milestone
- **Work:** Added local nicknames with duplicate warnings, authenticated best-effort private unsend, author/target-bound tombstones/retries, compressed JPEGs and short MP4 transfers. Added encrypted partial storage, bitmaps and whole-file validation. Packet version became 4; Room schema became 3.
- **Decision / reason:** No hosted VM, SMS login, phone-number registration or central username directory is required. Nicknames do not replace cryptographic identities. Unsend cannot recall screenshots, exports or guarantee deletion on offline phones.
- **Validation / evidence:** Build/lint/JVM and Android sharing tests for authorization, delayed originals, restarts, integrity and JPEG/MP4 limits. Initial media pumping was two 640-byte chunks per five seconds; see D018 for the later change.
- **Open items:** Photos remain limited to 48 KiB; MP4s to 256 KiB and 10 seconds. No built-in video transcoder, guaranteed recall or secure forensic erasure.
- **Sources:** [`2ec43f6`](https://github.com/mittalsukhansh/OffGrid/commit/2ec43f6f1fabbecda0360ce267c4d099cc514f21)

## D012 — 2026-11-15 to 2026-11-16 (session operations; exact substep times not retained) — Repository access and main consolidation

- **Status:** Completed repository operations
- **Work:** Validated access to mittalsukhansh/OffGrid, established main as the combined development baseline/default branch and removed fully merged short-lived branches after their work landed.
- **Decision / reason:** New pushes must authenticate as mittalsukhansh, never braflix. Preserve original upstream commit authors. Main holds the combined codebase.
- **Validation / evidence:** Authenticated GitHub identity and remote refs were checked during pushes. The owner completed the default-branch setting in GitHub after the integration was denied that setting change. No separate retained main commit is inferred for temporary access/test-push checks.
- **Open items:** Continue checking account identity before future pushes. Do not rewrite original authorship.
- **Sources:** Session instructions/verified repository state; [repository](https://github.com/mittalsukhansh/OffGrid)

## D013 — 2026-11-16 07:16 UTC (publication record) — Publish and verify v0.2 APK

- **Status:** Published historical prerelease
- **Work:** Published v0.2 from the combined main snapshot, with APK, checksums, public signature metadata and testing checklist.
- **Decision / reason:** Verify the downloaded artifact and keep the release distinct from later source changes.
- **Validation / evidence:** Publishing workflow succeeded; downloaded checksum, signature and version 0.2/code 3 were verified. The signing certificate differed from v0.1.
- **Open items:** Old APK upgrades can require uninstall/data loss. v0.2 does not contain conversations, Wi-Fi, later signing identity or L2CAP throughput changes.
- **Sources:** [v0.2 release](https://github.com/mittalsukhansh/OffGrid/releases/tag/v0.2); [publish run](https://github.com/mittalsukhansh/OffGrid/actions/runs/43822340758); [`2ec43f6`](https://github.com/mittalsukhansh/OffGrid/commit/2ec43f6f1fabbecda0360ce267c4d099cc514f21)

## D014 — 2026-11-16 08:09–08:13 UTC (commit dates) — Separate conversations, local Wi-Fi and diagnostics

- **Status:** Implemented and merged
- **Work:** Added per-contact/public conversation views, durable unread flags/counts, per-chat drafts across switching/rotation, generic notifications, chat back navigation, opt-in local IPv4 Wi-Fi TCP/NSD transport and live diagnostics. Added Wi-Fi-only permission/startup handling. Room schema became 4.
- **Decision / reason:** Keep messaging offline and notifications private. Shared Wi-Fi/hotspot clients are the first Wi-Fi transport; this is not Wi-Fi Direct. One phone may appear as multiple transport endpoints.
- **Validation / evidence:** Build/lint, 38 JVM tests and Android emulator conversation, migration, unread/race and UI checks passed. TCP framing was exercised on real host sockets; physical NSD/access-point behavior was not.
- **Open items:** Physical Wi-Fi, mixed-radio recovery, notifications/OEM behavior and throughput still need phones. Draft text is not a durable backup.
- **Sources:** [`ada8561`](https://github.com/mittalsukhansh/OffGrid/commit/ada856162e91e36de79f49dd4f538563de75d94d), [`968000c`](https://github.com/mittalsukhansh/OffGrid/commit/968000ca9d82b82b768ba6a30854cc624d238fa2); [main CI](https://github.com/mittalsukhansh/OffGrid/actions/runs/43829937343)

## D015 — 2026-11-16 09:37 UTC — Repository report for independent review

- **Status:** Documented and pushed
- **Work:** Created REVIEW_REPORT.md with project overview, stack, architecture, implemented features, evidence, limitations, proposals and a copy-ready Claude review prompt; linked it from README.
- **Decision / reason:** Pin the reviewed application snapshot and distinguish subsequent updates from historical findings. Ask reviewers to verify claims against source rather than treat the report as an audit.
- **Validation / evidence:** Checked referenced repository paths and report links. This documentation change did not require rerunning application tests.
- **Open items:** An independent Claude/human/security review is not established merely by creating the report.
- **Sources:** [`0395eea`](https://github.com/mittalsukhansh/OffGrid/commit/0395eea01263d452481021011bb6edc75d1f8df0); [REVIEW_REPORT.md](docs/REVIEW_REPORT.md)

## D016 — 2026-11-16 (owner-directed scope decisions) — Deferred features and offline identity policy

- **Status:** Recorded decisions; not implemented work
- **Work:** Confirmed that battery modes, private groups and SOS/location are deferred. Discussed a separate iOS app, hosting, usernames and phone login.
- **Decision / reason:** Current app uses key identities/local nicknames without hosting or SMS. iOS needs separate platform implementation/build/signing work; do not imply the Android APK supplies iOS support.
- **Validation / evidence:** Owner instructions and the explicit status/roadmap in REVIEW_REPORT.md. No code for those deferred features was added.
- **Open items:** Groups need reviewed membership/key management; SOS needs explicit consent and honest uncertainty; forward-secret sessions and encrypted backups are separate future projects.
- **Sources:** Owner instructions; [review roadmap](docs/REVIEW_REPORT.md#8-what-is-left-and-recommended-proposal)

## D017 — 2026-11-16 09:55 UTC — Application ID, persistent release signing and upstream attribution

- **Status:** Implemented code/docs; owner actions and licensing remain blocked
- **Work:** Changed release ID to io.github.mittalsukhansh.offgrid; debug gets .debug, a separate label and version suffix. Generated a private PKCS12 release key outside Git, pinned only its public certificate, added a fail-closed signed release workflow/verifier and signing ignores. Added LICENSE status notice, NOTICE.md and a permission-request draft.
- **Decision / reason:** Stable application ID plus signing identity are required for upgrades. The internal Java/Room namespace stays com.example.offgrid. The owner confirmed no upstream relicensing permission; do not label the inherited code MIT-licensed.
- **Validation / evidence:** Local signed release/lint and repeat-key verification passed. Missing signing inputs, debug APKs and wrong-key APKs were rejected. Build/unit and Android emulator package/service/FileProvider tests passed. GitHub returned HTTP 403 for signing-secret access; the integration could not provision secrets.
- **Open items:** Owner must securely retain the private key and provision the three GitHub signing secrets. Obtain upstream permission before adopting a real open-source license. New package IDs do not import old app identity/history automatically; a real future signed upgrade retaining data still needs device testing.
- **Sources:** [`a21defa`](https://github.com/mittalsukhansh/OffGrid/commit/a21defa3fe324467bd3c63d8b1566a72f739e460); [SIGNING.md](SIGNING.md); [NOTICE.md](NOTICE.md); [LICENSE](LICENSE); [UPSTREAM_PERMISSION.md](UPSTREAM_PERMISSION.md); [CI](https://github.com/mittalsukhansh/OffGrid/actions/runs/43844134563)

## D018 — 2026-11-16 10:33 UTC — Transport-specific bulk throughput and L2CAP CoC

- **Status:** Implemented and merged; physical performance unverified
- **Work:** Added negotiated encrypted media ranges, independent pacing, bounded API 29+ BLE L2CAP CoC with dynamic-PSM discovery/deadlines/GATT fallback, path-size filtering, separate bounded stream quotas, packet/session measurements and a baseline/reset toggle. Recorded host framing microbenchmarks and a phone-test protocol. Version code advanced to 6.
- **Decision / reason:** Retain 640-byte canonical resume blocks. Initial maxima/pacing: GATT 640 B/2500 ms, CoC 2560 B/500 ms, Wi-Fi 7680 B/200 ms. Larger chunks require recipient capability; unknown/legacy routes stay conservative. These are policy settings, not measured radio speeds.
- **Validation / evidence:** Build/lint, 43 JVM tests and Android emulator regressions passed, including range integrity/authorization, atomic rollback, legacy behavior and restart-to-GATT resumption. Host loopback before/after results exclude Android/radio/crypto and do not prove app speed improvement.
- **Open items:** Real CoC negotiation, vendor lifecycle, mixed-version paths and phone throughput/CPU/energy must be measured before further tuning. Persistent channel reuse remains a proposal, not implemented.
- **Sources:** [`6534451`](https://github.com/mittalsukhansh/OffGrid/commit/65344518b42d60e99f7b7bc5f3a9390a421438a3); [THROUGHPUT.md](THROUGHPUT.md); [feature CI](https://github.com/mittalsukhansh/OffGrid/actions/runs/43849930373); [main CI](https://github.com/mittalsukhansh/OffGrid/actions/runs/43850536689)

## D019 — 2026-11-16 (this change) — Create the canonical work and decision log

- **Status:** Documented
- **Work:** Checked for an existing decision/work log; none was found. Created decissions.md, backfilled every retained main-history commit into the milestone entries above, linked the log from README and added future-maintenance instructions in AGENTS.md.
- **Decision / reason:** Use the owner-requested filename as the canonical append-only log; avoid a second competing decisions/decision file. Add one entry after each completed logical set of work, including docs, fixes, releases, operations and blocked outcomes.
- **Validation / evidence:** Checked commit coverage, IDs/order, local document links and Git diff formatting. Application behavior is unchanged; application tests were not rerun for this documentation-only work.
- **Open items:** Future work must append its decisions, evidence and remaining actions. Resolve prior pending items by a new linked entry rather than silently rewriting historical status.
- **Sources:** This change; [AGENTS.md](AGENTS.md); [README.md](README.md)

## D020 — 2026-11-16 11:25 UTC — AP-free Wi-Fi Direct transport

- **Status:** Implemented and locally checked; Android runtime CI pending at this commit
- **Work:** Added optional WifiP2pManager DNS-SD discovery and explicit group pairing, P2P-interface-bound TCP with bidirectional hello discovery, a Direct pairing screen and Android discovery/local-network permission flow. Added independent Direct availability, stream admission, media profile and metrics. Version code advanced to 7. Documented router-free setup and hardware tests in WIFI_DIRECT.md; updated the README/review report.
- **Decision / reason:** Supersedes D014's same-access-point-only Wi-Fi scope. Prefer Wi-Fi Direct for broad AP-free Android pairing; Wi-Fi Aware is not added. Keep same-LAN Wi-Fi as an optional path. Do not hardcode group IPs or require Bluetooth/internet. Device names/transport pairing do not verify contact identities. Do not automatically remove unknown startup groups, passively joined groups or process-restored groups; guard accepted-connect cleanup with matching fingerprints and generation/lease checks.
- **Validation / evidence:** Local APK build, lint, 52 JVM tests and instrumentation compilation passed. Added ownership/hello/multiplexer tests, Android real-loopback endpoint discovery/full-stream/cancellation tests, Direct-prefixed encrypted-media regression and pairing-screen UI checks. Runtime CI results will be appended after completion; no physical Wi-Fi Direct negotiation or throughput has been measured.
- **Open items:** Run the two-phone no-router/Bluetooth-off checklist, permission/OEM/role-reversal/process-restart tests and three-phone group tests. Direct is an owner/client group, not unrestricted multi-group Wi-Fi mesh; private group messaging remains deferred. Existing licensing permission and signing-secret owner actions from D017 are still outstanding.
- **Sources:** This change; [WIFI_DIRECT.md](WIFI_DIRECT.md); [THROUGHPUT.md](THROUGHPUT.md); [TESTING.md](TESTING.md)

## D021 — 2026-11-16 11:31 UTC — Direct discovery permissions and pairing-screen resume

- **Status:** Initial Direct runtime CI passed; final compatibility changes locally validated
- **Work:** Separated the SDK-specific permission matrix from the Android Location-services discovery gate, required the discovery mode on newer Android too, added a Location settings shortcut, and kept dialog polling resumable while the activity is paused for system prompts. Added permission-contract tests for API 26–32, 33–36 and 37+.
- **Decision / reason:** Nearby Wi-Fi permission does not remove Android's separate discovery Location-mode requirement. Avoid asking modern Android for fine/coarse coordinate permission, and do not leave the pairing view frozen after Activity Result callbacks delivered before onResume. No GPS coordinates are read.
- **Validation / evidence:** The D020 source commit passed both GitHub build and Android emulator jobs, including actual loopback TCP hello/full-size transfer/cancellation, Direct-prefixed encrypted-media and pairing-screen tests. This compatibility update passed local build/lint, 54 JVM tests and instrumentation compilation; its final runtime CI result will be appended separately.
- **Open items:** Physical Wi-Fi Direct discovery/pairing, permission/OEM behavior and off-grid throughput remain unverified; the emulator socket tests are not a radio test.
- **Sources:** This change; [`89fcec2`](https://github.com/mittalsukhansh/OffGrid/commit/89fcec2f223c9c8751020a7a01d44d53f7d3e4c7); [initial Direct CI](https://github.com/mittalsukhansh/OffGrid/actions/runs/43857686933); [WIFI_DIRECT.md](WIFI_DIRECT.md)

## D022 — 2026-11-16 11:35 UTC — Wi-Fi Direct runtime validation and integration

- **Status:** Final source checks passed; integration record
- **Work:** Recorded final validation for D020/D021 and prepared the tested Wi-Fi Direct source plus this evidence for consolidation into main. The implementation, compatibility fix and their log entries were pushed using mittalsukhansh.
- **Decision / reason:** Integrate only after both the build and Android emulator jobs pass. Preserve the earlier pending-validation entries; record the successful outcome here rather than rewriting them. This final evidence-only update needs document checks, not another local application-test run.
- **Validation / evidence:** Final application commit 2d6205d passed GitHub build/lint/54 JVM tests and the Android runtime suite, including ownership/hello/permission contracts, real loopback framed transfer/cancellation, Direct-prefixed encrypted media, migration and UI regressions. Checked document links, sequential decision IDs and Git diff formatting for this record.
- **Open items:** Physical AP-free pairing, group formation, permission/OEM interactions, radio throughput and rapid process/connection recovery still need phones under WIFI_DIRECT.md. Loopback and emulator tests do not establish those outcomes. Wi-Fi Aware and private group chats remain unimplemented.
- **Sources:** This change; [`2d6205d`](https://github.com/mittalsukhansh/OffGrid/commit/2d6205d3484c8eeb601700ce82a0059b4c07c462); [final Direct CI](https://github.com/mittalsukhansh/OffGrid/actions/runs/43858481086); [WIFI_DIRECT.md](WIFI_DIRECT.md)

## D023 — 2026-11-16 11:48 UTC — 1.0 hygiene, provenance audit and blocked external setup

- **Status:** Repository cleanup implemented; external permission operations blocked
- **Work:** Removed tracked .idea files while preserving local IDE settings; ignored the directory. Renamed the canonical log to DECISIONS.md and moved the full agent guide/review report to docs. Kept a minimal root AGENTS.md discovery pointer. Added a signing/history audit, requested metadata values and an owner-operated metadata script; updated README positioning.
- **Decision / reason:** Supersedes D019's filename and D015's report location while preserving historical entries. Retain automatic agent discovery so future work keeps logging. Only public certificate/identity metadata belongs in signing/. Do not apply MIT without upstream consent or claim blocked messages were delivered.
- **Validation / evidence:** Audited 302 reachable Git blobs, current signing files and known local private signing values: no findings in that scope. The upstream issue request, repo description/topics and signing-secret access each returned GitHub HTTP 403. No email connector is available, so the prepared licensing request was not delivered. No physical-device results were generated.
- **Open items:** Owner must send/obtain the upstream written permission and apply admin-only metadata/secrets or grant suitable integration permissions. Continue the authorized 1.0 technical changes, automated signing/upgrade evidence and truthful release preparation. A later release version is not proof of physical reliability or licensing resolution.
- **Sources:** This change; [audit](docs/audits/signing-history.json); [permission request](UPSTREAM_PERMISSION.md); [agent guide](docs/AGENTS.md)

## D024 — 2026-11-16 11:49 UTC — Validate relocated documentation links

- **Status:** Corrected and validated
- **Work:** Fixed the historical roadmap link containing a fragment after the review report moved to docs, and checked root/moved Markdown references.
- **Decision / reason:** Preserve historical prose while keeping document destinations usable after the owner-requested renames.
- **Validation / evidence:** Relative document paths and script syntax checked; no application behavior changed. The initial path check caught this fragment reference before the follow-up correction.
- **Open items:** Continue 1.0 implementation and automated release evidence; external and physical blockers from D023 remain.
- **Sources:** This change; [review report](docs/REVIEW_REPORT.md)

## D025 — 2026-11-16 — Aggregate diagnostics export and physical session harness

- **Status:** Implemented; physical runs pending
- **Work:** Added Network measurement export through Android's document picker and a named three-phone metadata/APK-hash capture script. Added controlled radio runs and an explicit NOT RUN results table.
- **Decision / reason:** Export only aggregate metrics plus device/app metadata; exclude messages, contacts, addresses and error text. Capture setup separately from test outcomes and distinguish wire throughput from unique-media goodput.
- **Validation / evidence:** Debug build, lint, JVM suite and Android-test compilation passed locally. Script help/syntax and diff formatting checked. No physical phone results generated.
- **Open items:** Run A–B–C and three repetitions per radio on actual phones; attach exports and receiver completion measurements. Continue protocol/backup/release work.
- **Sources:** This change; [testing](TESTING.md)

## D026 — 2026-11-16 — Protocol 5 replay, key separation, identity backup and inventory

- **Status:** Implemented; local validation complete at commit; emulator validation pending
- **Work:** Added separate signing/agreement identities, ephemeral-static ECDH per encrypted packet, signed contact bundles, durable sender epochs/reserved sequences and atomic Room 5 replay windows. Added encrypted identity/contact export/restore with fixed scrypt/AES-GCM and empty/stopped restore gating. Added bounded signed nonce inventory, endpoint identity coalescing and duplicate-send suppression. Added parser nesting bounds, seeded parser/framing fuzz smoke tests, deterministic production-relay partition/loss/reordering/restart simulation and migration/crypto/backup regressions. Updated current specifications/review and preserved the old protocol reference.
- **Decision / reason:** Preserve signing IDs/history across upgrade; require new contact exchange and fingerprint comparison, and fail old pending wire versions closed. Replay evidence is independent of wall time and never silently evicted; cap/reordering tradeoffs are documented. Fresh restore epochs avoid sender sequence reuse from stale backups. Inventory hints are never delivery evidence. Ephemeral-static encryption does not provide full forward secrecy; reviewed session integration remains assessed/deferred.
- **Validation / evidence:** Local debug build/lint/64 passing JVM tests/instrumentation compilation, including seeded production parser/framing and relay tests. Android runtime/physical results are not yet claimed. Prepared an older signed code-7 baseline and opt-in upgrade fixture locally; this is not yet upgrade-success evidence.
- **Open items:** Run hosted Android runtime tests, signed in-place upgrade and release verification. Actual phones, upstream written consent and admin-only metadata/secrets remain open. Backup excludes history/media and inbound replay windows; concurrent identity clones unsupported. Audit custom protocol externally before security-critical use.
- **Sources:** This change; [protocol](PACKET_FORMAT.md); [security](SECURITY.md); [backup](IDENTITY_BACKUP.md); [review](docs/REVIEW_REPORT.md)

## D027 — 2026-11-16 — Runtime evidence, parser hardening and signed 1.0 release preparation

- **Status:** D026 source passed hosted checks; 1.0 publication and signed-upgrade execution pending
- **Work:** Extended shared JSON size/depth guards to decrypted controls, media manifests, inventory and identity backup imports. Restore now waits for all mesh worker threads to stop, including delayed Direct cleanup. Prepared version 1.0/code 100, signed source provenance, opt-in upgrade fixtures and a public pre-signed artifact verification/upgrade/publication workflow. Signing secrets stay local; only signed APKs/public certificate and evidence are staged. Added release notes and owner limitations.
- **Decision / reason:** Supersedes time-based live replay admission without claiming full forward secrecy. Provisioning GitHub signing secrets is still forbidden by integration permissions, so build with the persistent key locally and verify public artifacts in Actions. Publish as experimental until actual radio tests and upstream consent exist. Require exact source CI and signed in-place upgrade before release; do not overwrite earlier APKs or claim a successful upgrade from old package IDs/debug keys.
- **Validation / evidence:** D026 commit 2c4de86 passed both GitHub build and API-30 emulator jobs, including actual Room/Keystore key separation, backup round-trip, sequence rollback/restart, media/unsend, migration and UI suites. Local final 1.0 build/lint/JVM/instrumentation-compilation checks precede this commit. Prepared baseline release/test APKs signed with the pinned certificate; not yet an executed upgrade. Checked workflow/Python syntax and diff formatting.
- **Open items:** Execute final-source hosted checks, locally sign/verify exact-source APK, stage only public artifacts, run actual emulator upgrade, publish/verify v1.0 and integrate/delete merged branches. Physical runs and written licensing consent remain owner actions; repository metadata/signing secret admin access remains blocked.
- **Sources:** This change; [D026 CI](https://github.com/mittalsukhansh/OffGrid/actions/runs/43918236795); [release notes](RELEASE_NOTES_1.0.md); [signing](SIGNING.md)

## D028 — 2026-11-16 — Reject lenient-JSON depth bypass before publication

- **Status:** Implemented and locally validated; final hosted/source artifact checks pending
- **Work:** Rejected nonstandard single quotes/comments and unbalanced nesting in the shared bounded JSON pre-parser. Added a crafted regression where single-quoted brackets hide actual recursive nesting. Updated stale source comments and bundled Bouncy Castle's own license text in APK assets.
- **Decision / reason:** Android JSONTokener accepts syntax beyond standard JSON; the pre-parser must reject syntax that can disagree with its quote/depth accounting. Preserve the dependency's notice while upstream application licensing remains unresolved.
- **Validation / evidence:** Local build/lint/65 JVM tests/instrumentation compilation passed for the guard regression; comment/license-asset-only delta checked with the final signed build. Previous preparation commit a3fd223 passed both GitHub build and Android emulator jobs and its locally signed 1.0 APK matched the pinned certificate. Rebuild the final source before publishing rather than distributing the earlier parser version.
- **Open items:** Complete final exact-source CI, signed in-place emulator upgrade and experimental v1.0 publication. Physical devices, licensing consent and admin-only setup remain open.
- **Sources:** This change; [preparation CI](https://github.com/mittalsukhansh/OffGrid/actions/runs/43919119774)

## D029 — 2026-11-16 — Carry inventory knowledge into newly authenticated radio aliases

- **Status:** Implemented and locally validated
- **Work:** Unioned bounded known-packet sets when a second transport endpoint authenticates as an already known identity. Clear inherited endpoint hints if its authenticated identity changes. Strengthened the alias regression so Wi-Fi advertises an empty page while BLE already knows a queued ID.
- **Decision / reason:** An alias must inherit earlier inventory/forwarding knowledge even when its own rotating page differs; otherwise duplicate forwarding can consume relay budget despite logical identity coalescing.
- **Validation / evidence:** Local debug build/lint/65 JVM tests/instrumentation compilation passed, including the empty-page cross-radio regression and deterministic relay simulator. Final source will be signed and checked again before release.
- **Open items:** Final hosted checks, actual signed emulator upgrade and publication; physical devices and external permission/admin blockers remain.
- **Sources:** This change; [protocol inventory](PACKET_FORMAT.md)

## D030 — 2026-11-16 — Public signed artifact staging for 1.0

- **Status:** Prepared for verified publication; signed upgrade/publishing pending at staging
- **Work:** Staged only the public signed 1.0 APK and signed baseline/upgrade test APKs with SHA-256 manifest. Main APK version 1.0/code 100 embeds exact source 3668e621e59d43f14e1a8abdcaf9e7f675eb4fc6 and matches the pinned release certificate. No private keystore, passwords, credential JSON, identity backups or private handoff ZIPs are staged.
- **Decision / reason:** Use the authorized public-artifact Actions route from D027 because GitHub admin-secret provisioning is unavailable. Require exact-source CI and actual in-place emulator upgrade before publication. The staging commit is based on the exact application source and is not merged into main.
- **Validation / evidence:** Local signed release build, release lint, release-instrumentation build, app ID/version/non-debuggable/certificate and embedded-source checks passed. Public fixture hashes recorded in the manifest. Hosted source CI and upgrade outcome are recorded separately after completion; no physical result is claimed.
- **Open items:** Await exact-source checks, integrate tested source, execute publication workflow and verify release downloads, then remove temporary branches. External consent/admin/physical items remain open.
- **Sources:** This staging change; [source](https://github.com/mittalsukhansh/OffGrid/commit/3668e621e59d43f14e1a8abdcaf9e7f675eb4fc6); [release notes](RELEASE_NOTES_1.0.md)

## D031 — 2026-11-16 — Stop publication after signed-upgrade identity mismatch

- **Status:** Upgrade failure detected; diagnostic/durability changes implemented; root cause under investigation
- **Work:** The first real signed baseline→1.0 test installed both APKs but found a different loaded identity, so publication was automatically skipped. Made new identity preferences durable before use and preserved existing identity records on load errors instead of silently overwriting them. Added a corrupt-record preservation regression. The upgrade fixture now flushes seed preferences, verifies persisted public/wrapped records before loading and reopens the baseline in a separate instrumentation run before upgrading. Capture filtered crypto/runtime error logs for diagnosis. Allow fresh attempt branches rather than rewriting failed staging history.
- **Decision / reason:** Installer/signature success is insufficient evidence of data continuity. Keep v1.0 unpublished until identity/contact/history assertions actually pass. Distinguish fixture seed durability, baseline process-reopen behavior and true version-upgrade failures before assigning a cause.
- **Validation / evidence:** Earlier source 3668e62 passed build/lint/65 JVM tests and Android runtime checks, but the first signed upgrade run 43921168068 failed the identity assertion and skipped publish. Local checks run for this diagnostic/fail-closed change; new runtime/upgrade results will be recorded separately. The original failed APK is not a published release.
- **Open items:** Determine the key-loading failure from baseline-reopen/filtered logs, fix it and repeat exact-source CI and signed upgrade. No physical results or licensing permission exist; admin settings remain blocked.
- **Sources:** This change; [failed upgrade](https://github.com/mittalsukhansh/OffGrid/actions/runs/43921168068)

## D032 — 2026-11-16 — Stage durable baseline-reopen upgrade attempt

- **Status:** Candidate/test artifacts prepared; upgrade and publication pending
- **Work:** Staged fresh signed APKs for source 061e5fa and updated baseline fixture. Public manifest binds every APK hash. Upgrade now verifies saved identity records and a separate baseline reopening before installing the candidate, and retains filtered crypto-loading logs.
- **Decision / reason:** Keep the failed first attempt immutable and use a new temporary attempt branch. Do not publish until the stricter continuity assertions pass. No private key or password is staged.
- **Validation / evidence:** Local signed release/lint/release-instrumentation build and package/version/certificate/embedded-source verification passed. Exact-source hosted checks and signed upgrade are checked before publication; their outcomes are recorded separately.
- **Open items:** Resolve any reproduced key-loading failure, pass upgrade and verify publication; owner physical/legal/admin actions remain.
- **Sources:** This staging change; [source](https://github.com/mittalsukhansh/OffGrid/commit/061e5fa8cdf27f8dddd87d83c3313333894c1886)

## D033 — 2026-11-16 — Publish verified experimental 1.0 and consolidate main

- **Status:** Signed 1.0 published; automated/emulator evidence complete; physical/legal/admin items open
- **Work:** Integrated tested application source 061e5fa into main. Published v1.0/code 100 as an experimental prerelease with the pinned release certificate, immutable source provenance and upgrade evidence. Updated download/review/signing records and removed merged feature/temporary public artifact branches from GitHub after verifying the release download. Copied the staging record into the canonical main history; no APK fixtures are merged into main.
- **Decision / reason:** A successful installer is insufficient; require durable baseline identity before upgrade and verify identity/signing key/contact nickname/encrypted history after it. The first identity comparison failed and correctly blocked publication. The second fixture explicitly committed seed state and checked a separate baseline reopening; the candidate passed. Do not infer from the first comparison alone whether loss preceded the upgrade. Preserve failed-attempt evidence and retain the stronger fail-closed/durable production identity behavior.
- **Validation / evidence:** Exact source passed GitHub build/lint/65 JVM tests and the API-30 Android suite. Upgrade workflow 43923646455 passed three explicit tests (seed, baseline reopen, upgraded identity/contact/history), actual install -r and publication. Verified the downloaded public APK against its SHA-256, non-debuggable package/version, pinned certificate and embedded 061e5fa source; checked attached PASSED upgrade evidence. Re-audited reachable Git/public signing material and known local signing values in this completion record. Document links and diff formatting checked; no physical tests claimed.
- **Open items:** Owner must obtain written upstream consent (request was blocked/not delivered), perform actual three-phone/radio/upgrade testing, apply admin-only metadata/secrets as needed and preserve private signing-key custody. Full forward secrecy/ratchets remain unimplemented; the reviewed-library direction is documented. Identity backup excludes history/media and inbound replay evidence. Only main remains as a GitHub branch; local scratch worktrees retain intermediate build evidence.
- **Sources:** This change; [source CI](https://github.com/mittalsukhansh/OffGrid/actions/runs/43923057763); [upgrade/publication](https://github.com/mittalsukhansh/OffGrid/actions/runs/43923646455); [release](https://github.com/mittalsukhansh/OffGrid/releases/tag/v1.0); [first blocked attempt](https://github.com/mittalsukhansh/OffGrid/actions/runs/43921168068)

## D034 — 2026-11-16 UTC — Explicit experimental version and real process-death regression

- **Status:** Implemented/locally validated; hosted crash experiment and owner handoff pending
- **Work:** Set next source version to 1.0.1-experimental/code 101 while retaining the immutable v1.0 release. Added an emulator-only host-driven SIGKILL/new-PID identity/private-key persistence regression and an immutable protocol-4 reference experiment. Added minimum-passphrase API coverage and a host-only production KDF benchmark. Verified the private release key can sign a challenge matching the pin and that its local archive matches; prepared a recipient-encrypted Windows handoff without exposing secrets. Documented owner handset compatibility and open review findings.
- **Decision / reason:** Honour the owner's physical-test-first gate: do not change wire protocol, replay admission, inventory semantics or backup format before real radio evidence. Actual KDF cost is N=32768/r=8/p=1, not the RFC test vector; future explicit authenticated parameter fields remain planned. Use code 101 for later update ordering; versionName now states experimental. Distinguish a controlled legacy persistence reproduction from the unknown exact cause of the first upgrade incident.
- **Validation / evidence:** Local debug build/lint/JVM suite and instrumentation compilation; historical fixture compiled against untouched 6fc4ee1 production code. Private-key sign/verify, pinned certificate, matching backup/archive CRC checks passed without exposing key/password values. New hosted SIGKILL outcomes will be appended after execution. KDF probe calls the production backup API and explicitly reports host-only timings.
- **Open items:** Await hosted current/historical crash results and the owner's age1 public recipient, then transfer encrypted backup and confirm PC/offline custody. The S23 FE is eligible; the owner's Mi/Redmi 4A is Android 7.1.2/API25, below minSdk26, so a second compatible phone is needed. Actual radio tests, licensing permission and admin-only repo/signing setup remain open. No protocol-risk mitigation is claimed completed.
- **Sources:** This change; [follow-up](docs/REVIEW_FOLLOWUP.md); [investigation](docs/UPGRADE_IDENTITY_INVESTIGATION.md); [custody](KEY_CUSTODY.md); [host KDF probe](docs/audits/backup-kdf-host.json)

## D035 — 2026-11-16 UTC — Reproduced legacy identity loss and confirmed owner PC handoff

- **Status:** Hosted regression passed; private backup delivered/PC verified; offline-media restore confirmation pending
- **Work:** Consolidated the tested experimental-label/regression source into main with ten historical losses and ten current passes under real process death, public-only summaries, a sample failure and the updated investigation. The old persisted public key is absent before loading in every failed historical trial; no upgrade occurs between those trial phases. Encrypted a minimal verified signing archive to the owner's age public recipient; sent only recipient-encrypted ciphertext. The owner confirmed its decrypted Windows archive hash and created a locally passphrase-encrypted backup. Prepared offline-copy/restore instructions without requesting private keys/passwords.
- **Decision / reason:** This proves an abrupt-death persistence failure independent of migration; the first upgrade event's exact cause remains unproven because its pre-load state was not captured. Keep known replay/inventory/backup-format changes behind the owner's physical-test gate. Distinguish a passphrase-encrypted file on the PC from a verified disconnected-media backup.
- **Validation / evidence:** Source 3c8770e passed GitHub build/lint/66 JVM tests, the API-30 historical/current SIGKILL experiment and the ordinary Android suite. All ten old reopen traces report a missing saved public key before constructor loading; all ten current attempts use different PIDs and verify the recovered signing key. Private key/archive/certificate challenge checks passed locally; the owner reported the expected archive hash on Windows. No private key, password, transfer secret or handoff payload is committed to GitHub. No physical phone results claimed.
- **Open items:** Confirm restore from the separate offline drive and safe ejection. Obtain a second Android8+ handset (Android10+ for CoC comparison), then run the no-router photo test before further protocol changes. Upstream written permission, repo admin metadata and permanent signing-path choice remain owner actions; published v1.0 is unchanged.
- **Sources:** This change; [CI](https://github.com/mittalsukhansh/OffGrid/actions/runs/43932121974); [evidence](docs/audits/identity-process-death/README.md); [custody](KEY_CUSTODY.md)

## D036 — 2026-11-16 UTC — Owner deferred offline backup; maintenance consolidated

- **Status:** Owner PC custody confirmed; offline backup explicitly deferred; tested changes consolidated
- **Work:** Recorded the owner's decision to make/verify the offline-media copy later. Retained the confirmed Windows archive hash and locally passphrase-encrypted backup status without claiming a disconnected-media copy exists. Consolidated the tested source/evidence into main and removed the merged maintenance branch.
- **Decision / reason:** Do not confuse an encrypted second file on one PC with an offline backup or create a reminder from the owner's stated plan. Preserve the earlier physical-test-before-protocol gate while clarifying the next work set requested by the owner.
- **Validation / evidence:** D034 source passed hosted build/lint/66 JVM tests, the ten-old/ten-current real-process experiment and the ordinary Android suite. D035 contains those results. This custody/cleanup record is documentation-only; relative links, decision numbering and diff formatting checked. Feature head verified as an ancestor of main before deletion; pushes use mittalsukhansh.
- **Open items:** Owner offline restore/ejection, compatible second test phone, pending protocol mitigations behind the physical gate unless the owner changes priority, upstream licensing and admin-only setup. No new release has been published or existing APK overwritten.
- **Sources:** This change; [custody](KEY_CUSTODY.md); [review follow-up](docs/REVIEW_FOLLOWUP.md)

## D037 — 2026-11-16 UTC — Preserve verified-contact expectations in same-protocol upgrade tests

- **Status:** Implemented and locally validated; hosted runtime validation pending
- **Work:** Corrected the upgrade fixture's unconditional protocol-5 trust-clearing assertion. Seed now records the baseline contact binding/fingerprint and fixture version. Verify requires unchanged dual-key contact trust to remain verified while legacy single-key migration requires reverification. Added an emulator-only actual APK reinstall check after the normal suite, preserving identity, verified contact fingerprint/nickname and encrypted history.
- **Decision / reason:** Continue independent release-test hardening while maintaining the owner's physical-test gate for protocol changes. Same-protocol updates must not be mistaken for the earlier key-separation migration. This test is explicitly a same-build reinstall, not a signed N-to-N+1 version-upgrade or physical-radio claim. App protocol/storage behavior is unchanged.
- **Validation / evidence:** Local debug build/lint/66 JVM tests and instrumentation compilation passed; hosted runtime results recorded separately once complete. The updated fixture also compiled against the immutable protocol-4 baseline. Host script rejects non-emulator execution and requires actual installer success and continuity assertions.
- **Open items:** Run hosted reinstall and ordinary suites, then consolidate. Owner offline backup is deferred; second compatible phone and protocol/security follow-ups remain open. No new APK release is published.
- **Sources:** This change; [testing](TESTING.md); [signing](SIGNING.md)

## D038 — 2026-11-16 UTC — Make reinstall harness setup and failures explicit

- **Status:** Host harness corrected/locally checked; emulator rerun pending
- **Work:** The added reinstall stage could not launch its seed instrumentation after the Gradle-managed suite. Made initial matching app/test installation explicit before seeding and retained ADB stdout/stderr on failure. Added host orchestration regressions for install ordering and diagnostic/no-false-PASS behavior.
- **Decision / reason:** Do not depend on Gradle/UTP leaving instrumentation packages installed. The first wrapper raised before recording the diagnostic, so the precise original setup cause was not captured. Treat it as a harness startup failure, not an application continuity failure or pass. App/mesh protocol behavior is unchanged.
- **Validation / evidence:** D037 build/lint/JVM checks passed, while its hosted reinstall seed launch returned exit 1 before any new continuity assertions completed. New standard-library host tests validate initial installation, actual reinstallation and retained error output; workflow syntax checked. Runtime outcome follows after rerun.
- **Open items:** Pass the actual emulator reinstall stage before merging this release-test work. Existing owner-deferred offline backup, phone testing and security follow-ups remain.
- **Sources:** This change; [first harness run](https://github.com/mittalsukhansh/OffGrid/actions/runs/43939144742)

## D039 — 2026-11-16 UTC — Verify and consolidate same-protocol reinstall checks

- **Status:** Hosted checks passed; release-test maintenance consolidated
- **Work:** Recorded actual seed/install-r/verify output proving same-protocol contact-trust continuity. Consolidated the corrected fixture and self-contained host runner into main and cleaned the merged feature branch. The runner now installs both app/test APKs before seeding and preserves ADB diagnostics. App/wire protocol behavior and published release assets are unchanged.
- **Decision / reason:** Keep ordinary verified dual-key updates distinct from legacy single-key migration. A missing instrumentation setup is not an app data-loss result. Report this precisely as a same-build reinstall regression, with the earlier signed release version-transition proof kept separate.
- **Validation / evidence:** Source 0bef999 passed both GitHub jobs: build/lint/66 JVM tests, two host harness tests, ten current SIGKILL trials, ordinary Android suites and actual same-protocol APK reinstallation. The raw seed and verification each report OK (1 test); both install-r operations report Success. Immutable old-code trials reproduced ten persistence losses again. Public-only reports, document links and diff formatting checked before this evidence commit.
- **Open items:** Owner offline-media backup remains deferred; real two-phone/radio tests and replay/inventory/backup-format follow-ups remain behind the previously requested gate unless the owner changes priority. Repo licensing/admin actions remain open. No 1.0.1 APK release has been published.
- **Sources:** This change; [CI](https://github.com/mittalsukhansh/OffGrid/actions/runs/43940312162); [reinstall evidence](docs/audits/same-protocol-reinstall/README.md)

## D040 — 2026-11-17 UTC — Versioned backup costs and non-renewable inventory hints

- **Status:** Implemented/locally checked; final runtime integration pending
- **Work:** Owner explicitly requested proceeding with the remaining work, superseding the earlier physical-test-first ordering. Added OGB2 authenticated scrypt cost/KDF/version fields with pre-allocation bounds, retained OGB1 reading and the existing mobile default, and tested the stronger 2^17 profile. Replaced indefinite per-peer possession suppression with first-claim deadlines and bounded post-forward backoff shared across aliases; repeated claims cannot renew a known hint. Keep global queue lifetime/fan-out limits and authenticated delivery receipts.
- **Decision / reason:** Keep protocol-5 wire compatibility while improving local policy/storage formats. New backup files encode logN 15..17, r8/p1 and KDF id1 in authenticated header; default remains logN15 until phones provide memory/latency evidence. Known claims expire after five seconds; actual forwarding backs off 30/60/120 seconds and never means Delivered. Only queued IDs can populate inventory claims.
- **Validation / evidence:** KDF debug build/lint/JVM/instrumentation compilation passed; relay retry and alias tests passed in the JVM suite. Generated the legacy vector with the old production OGB1 writer; verified read compatibility, tampered/bad costs, minimum passphrase and logN17 round-trip. Combined runtime tests continue with later work. Physical radio results remain unverified.
- **Open items:** Protected replay capacity, reusable release tooling, final integrated checks and documentation. Owner tests the unchanged published v1.0 baseline on compatible phones; the Android7.1.2 device remains ineligible. No new release is claimed.
- **Sources:** This change; [backup](IDENTITY_BACKUP.md); [protocol](PACKET_FORMAT.md)

## D041 — 2026-11-17 UTC — Reserve replay capacity for owner contacts

- **Status:** Implemented; local checks completed, hosted Android runtime checks pending
- **Work:** Room schema 6 adds indexed sender/trust/order metadata while preserving receive windows. Reserved 4,096 verified, 2,048 manually imported and 2,048 unknown sender-epochs (8,192 total); per-identity epoch caps are 8/4/2. Only unknown windows are eligible for LRU eviction, with contact trust rechecked under the identity monitor and all acceptance/eviction changes in one Room transaction. Added saturation, promotion, protected-limit, rollback and migration Android regressions. Active inventory deadlines now also survive endpoint churn; initialized trust before publishing the storage singleton. Updated security/backup/protocol/review docs and host probe format label.
- **Decision / reason:** Unknown identities must not spend contact reservations. Protection is sticky; owner verification/import takes priority over eviction. Protected epoch limits intentionally fail closed rather than forget known evidence. Unknown replay guarantees weaken after eviction and duplicate-hint expiry. The owner explicitly lifted the previous work-order gate; physical testing remains required and unverified.
- **Validation / evidence:** Final debug assembly, lint, JVM tests and Android-test compilation passed, including the singleton publication adjustment. Hosted Android execution is recorded separately when available. D040 source 6ba8ee7 also passed both hosted jobs (run 44054814322). New schema exported. Prior KDF/relay tests pass; no physical-device result claimed.
- **Open items:** Hosted Android validation; reusable signed-upgrade candidate tooling; owner physical tests, offline-media restore check, licensing/admin actions. No new APK release published.
- **Sources:** This change; D040; SECURITY.md; PACKET_FORMAT.md; docs/REVIEW_FOLLOWUP.md.

## D042 — 2026-11-17 UTC — Reusable signed candidates without automatic publication

- **Status:** Implemented and locally checked; end-to-end candidate upgrade pending
- **Work:** Generalized pre-signed staging beyond hardcoded v1.0: explicit baseline/source/version codes, exact APK set/digests, pinned app and test certificates, signed provenance, advancing code checks and safe metadata. Candidate checks upload an installable artifact only after exact-source CI and a real emulator install-r continuity check. Publication defaults false; explicit new publications require experimental labels. Kept historical schema-1 manifests readable. Added manifest-admission host tests and corrected obsolete signing-route wording. Added owner-specific baseline phone steps to TESTING.md.
- **Decision / reason:** Make a future update concrete and reviewable without overwriting the existing baseline or treating untested radios as stable. Preserve local signing while Actions secret provisioning remains unavailable; never upload signing secrets or owner backup material. Source/artifact identity must be explicit.
- **Validation / evidence:** Six host orchestration/manifest tests pass; shell syntax, workflow job/output/publication-guard structure and diff formatting checked. End-to-end APK validation/emulator execution is not inferred from these host checks and remains pending.
- **Open items:** Signed v1.0→1.0.1-experimental candidate upgrade proof; physical phones; deferred offline-media check and licensing/admin actions. No new release published by this work set.
- **Sources:** This change; SIGNING.md; TESTING.md; scripts/verify-staged-release.py; .github/workflows/publish-pre-signed.yml.

## D043 — 2026-11-17 UTC — Stage public signed 1.0.1 upgrade candidate

- **Status:** Public signed candidate prepared; hosted install-r proof pending
- **Work:** Built locally signed code-101 1.0.1-experimental from exact source febba6b. Staged that APK, actual published signed v1.0/code-100 APK and separately built, matching fixture-2 test APKs on a one-commit artifact branch. Explicit publish=false; no release creation. No private key/credentials/owner backup material is staged.
- **Decision / reason:** Test the real published baseline rather than a rebuilt substitute. Reuse the pinned certificate and preserve the experimental baseline release. Artifact branches are temporary and never merged as binary commits into main.
- **Validation / evidence:** Source febba6b passed both hosted jobs (44058403649); 71 JVM tests and six host tests pass. Signed release assembly/lint/test-fixture compilation passed locally. Both app APKs passed certificate, application ID, version/code and embedded source checks. Preceding replay source 0bb1d55 passed Android migration/reservation/rollback tests (44057790344). Signed version-transition evidence remains pending until the candidate workflow actually passes.
- **Open items:** Candidate workflow result and archived evidence; real phone tests; owner offline-media verification and legal/admin actions. Nothing new published in Releases.
- **Sources:** This change; https://github.com/mittalsukhansh/OffGrid/actions/runs/44058403649; https://github.com/mittalsukhansh/OffGrid/actions/runs/44057790344.

## D044 — 2026-11-17 UTC — Archive verified signed candidate and consolidate main

- **Status:** Integrated, automated checks passed; candidate verified, not published as a release
- **Work:** Fast-forwarded the tested feature work into main. Archived actual signed upgrade seed/reopen/install-r/verify output, public hash and signature report. Downloaded the hosted installable artifact and independently rechecked APK hash, certificate, package, version/code and embedded source. Updated current README security claims and review/signing follow-up links while preserving the historical v1.0 report. Preserved D043 preparation log in main; binary staging commits are not merged. Cleaned temporary feature/artifact branches after evidence capture.
- **Decision / reason:** Separate implementation, emulator upgrade proof, an Actions candidate and a published release. Keep unchanged v1.0 for initial phone comparisons; a later candidate update must be installed without uninstalling. User handles deferred USB backup; do not treat it as verified.
- **Validation / evidence:** Source febba6b passed exact-source CI 44058403649 (71 JVM/six host tests and Android runtime checks). Signed candidate workflow 44059024185 passed API-30 code100→101 continuity with fixture2; publisher skipped as intended. Hosted APK SHA-256 be9fc87086d9b1bb138cce4fffa7b561878706e052dabfa748258d6098a602ef matches the manifest and pinned signer. Signing history scan: 496 blobs, two public current signing files, zero findings. Public evidence, local links and diff formatting checked; documentation-only evidence commit avoids redundant Android reruns.
- **Open items:** Physical BLE/CoC/Direct and three-phone relay results; owner offline-media restore verification, upstream written license consent, admin-only metadata/optional Actions secrets. Unknown replay protection weakens after eviction; protected epoch limits fail closed; full forward secrecy remains absent. No new release was published.
- **Sources:** This change; D040–D043; https://github.com/mittalsukhansh/OffGrid/actions/runs/44059024185; docs/audits/security-followups/README.md.

## D045 — 2026-11-17 UTC — Version 1.1 relay fairness and named QR contacts

- **Status:** Implemented and locally checked; hosted Android and signed release checks pending
- **Work:** Owner reports BLE bulk working on published v1.0 but a third phone not relaying; exact models/logs and text versus media were not supplied. Added a long-partition relay regression, limited retries to three per remembered logical neighbor and reserved the final global forwarding attempt for a neighbor not yet served. Diagnostics explain automatic relay/direct-neighbor counts. Added durable device display-name prompt/editor, signed named QR export/import, normalized bounded names, tamper rejection, legacy contact read support and local-alias preservation. Identity backup now includes the own name. Added QR decode/crypto/name persistence/backup and first-launch UI regressions. Version code 110/name 1.1-experimental, protocol 5 unchanged. Prepared release notes and explicit v1.1 tag support in the reusable verifier.
- **Decision / reason:** A new relay needs forwarding budget after a long partition; retries still cannot imply Delivered or become unbounded. This identifies a regression risk in newer retry logic, not a proven root cause of the user's v1.0 radio failure. Names are self-selected labels signed with the contact binding, not hosted/global usernames, and do not change identity/fingerprint or overwrite owner aliases. All phones must update before scanning new named QRs. Release 1.1 is explicitly authorized, but no publication is claimed before checks.
- **Validation / evidence:** Debug assembly, lint, all 72 JVM tests and Android-test compilation passed. Six host harness/manifest tests pass, including matching optional experimental tag and invalid-tag rejection. The new fake-transport fixture was corrected to advertise CoC capability for CoC endpoint tests; no real-phone behavior inferred. Hosted Android runtime and signed v1.0→1.1 install-r validation remain pending.
- **Open items:** Execute hosted checks, signed build/upgrade and v1.1 publication; consolidate temporary branches without merging historical binary artifact commits. User must retest the actual three-phone topology. Physical CoC/Direct benchmarks, owner offline-media backup and legal/admin items remain open.
- **Sources:** This change; user v1.0 BLE/relay report in this session; TESTING.md; RELEASE_NOTES_1.1.md; PACKET_FORMAT.md.

## D046 — 2026-11-17 UTC — Keep named QR dialog usable on small screens

- **Status:** Fixed locally; hosted rerun pending
- **Work:** Hosted source dafd83c passed build/lint/JVM/host checks and ordinary crypto/protocol tests, but the new first-launch name UI test found My contact's Close button clipped after name entry on the API-30 emulator. Put the full contact details, QR and profile actions inside a scroll container with dialog actions outside it. Explicitly dismiss the name-entry keyboard after saving.
- **Decision / reason:** Fix the actual small-screen/keyboard flow rather than weakening the UI assertion or publishing a failed source. Retain the test's real Close-button click.
- **Validation / evidence:** Final debug assembly/lint, all 72 JVM tests and Android-test compilation pass locally. Failed hosted run 44061318744 is retained; raw result shows one actual UI failure plus four intentionally opt-in assumption skips, not five application regressions. No release was published from that source. Hosted rerun and freshly signed exact-source APK remain pending.
- **Open items:** Passing runtime rerun and signed v1.0→1.1 upgrade/publication, branch consolidation, physical relay retest. Legal/admin and owner offline backup remain separate.
- **Sources:** This change; https://github.com/mittalsukhansh/OffGrid/actions/runs/44061318744; D045.

## D047 — 2026-11-17 UTC — Consolidate 1.1 and stage authorized signed release

- **Status:** Source integrated and checks passed; signed upgrade/publication pending
- **Work:** Merged tested source 16d8592 into main. Detached preserved historical v1.0 artifact worktrees and deleted their obsolete local branch names; their public snapshots/untracked generated reports remain intact. No unmerged production features existed on those branches, and APK commits were not merged into main. Prepared exact-source signed code-110 APK and pinned fixture2 APKs with the actual published v1.0/code-100 baseline on one temporary release-assets/v1.1 commit. Explicit publish=true/tag v1.1 follows the owner's release instruction; application label remains 1.1-experimental.
- **Decision / reason:** Keep one development baseline and preserve update identity while distinguishing experimental status from a stable version promise. Publication must depend on successful real emulator install-r continuity. Release notes document named-QR compatibility and the still-open physical relay report.
- **Validation / evidence:** Corrected source passed both hosted jobs in run 44062366988, including the retained small-screen Close-button regression, QR signature/tamper/legacy/name/backup tests, production three-logical-node protocol/receipt tests, 72 JVM and six host tests. Signed release build/lint/test-fixture assembly and local APK certificate/package/code/version/source verification passed. Signing scan: 521 reachable blobs, two current public signing files, zero findings. No field relay result is inferred.
- **Open items:** Actual signed v1.0→1.1 upgrade, release publication and independent download verification; final feature/artifact branch cleanup/evidence archive. Owner three-phone radio retest and previously documented backup/legal/admin work remain open.
- **Sources:** This change; https://github.com/mittalsukhansh/OffGrid/actions/runs/44062366988; RELEASE_NOTES_1.1.md; D045–D046.

## D048 — 2026-11-17 UTC — Publish verified 1.1 and finish branch consolidation

- **Status:** Published experimental v1.1; source consolidated on main; public download verified
- **Work:** Successful workflow 44063108150 installed the actual v1.0/code100 app, seeded/reopened fixture2, performed signed install-r to code110/1.1-experimental and verified identity, verified dual-key contact/fingerprint, nickname and encrypted history. Published tag v1.1 from exact source 16d8592 with APK, public certificate, checksum/signature and upgrade report. Updated release notes using explicitly targeted mittalsukhansh/OffGrid. Downloaded the release APK and independently checked it. Archived only public manifest/upgrade/hash/signature evidence and D047 preparation log in main. Updated README/current test/review/signing/backup docs. Deleted merged feature and temporary public artifact branches; only main remains on origin, with old local artifact snapshots preserved detached and no binary artifact commits merged.
- **Decision / reason:** Fulfill the owner's 1.1 request while retaining explicit experimental labeling and the existing signing identity. Named QRs are self-selected labels with signatures, not unique hosted usernames or automatic human verification. Explain direct-neighbor counts and retest automatic relay with mesh running on the middle phone. Do not claim the reported physical failure is fixed by logical simulations.
- **Validation / evidence:** Source 16d8592 passed CI 44062366988: 72 JVM/six host tests and Android runtime suites, including the unchanged failing UI click assertion after the scroll/keyboard fix. Signed upgrade/publication passed 44063108150. Downloaded APK SHA-256 87cf629ea29c73448756c2a136478e61501d73255cd9ed36f1397552f40226cb matches staged and published checksums; pinned signer, package, code/name and embedded source verified. Public evidence/local-document links and diff formatting checked. This final change is documentation/evidence only and skips redundant Android CI.
- **Open items:** Actual 1.1 A–B–C BLE bulk relay, photos, screen-off/restarts and Direct benchmarks need owner phone results. No quantitative phone benchmark or confirmed field fix is claimed. Offline-media restore, written upstream licensing consent and admin-only metadata/optional Actions secrets remain owner work; full forward secrecy and existing bounded replay/forwarding limits remain documented.
- **Sources:** This change; D045–D047; https://github.com/mittalsukhansh/OffGrid/releases/tag/v1.1; https://github.com/mittalsukhansh/OffGrid/actions/runs/44063108150; docs/audits/release-1.1/README.md.

## D049 — 2026-11-17 UTC — Remove recurring inventory stalls and prioritize chat

- **Status:** Implemented and locally checked; hosted/runtime/release checks pending
- **Work:** Owner reports both text and media slowing with distance, without timings and without confirmed third-phone routing. Identified periodic inventory refreshes reapplying a five-second data gate. Gate bulk only during the initial exchange; keep forwarding enabled after that initial deadline or a successful authentication, while retaining fresh nonce validation for identity/hint updates. Let text/receipt packets proceed during initial inventory; select receipts, then private/public chat, then bulk/control, then announcements, preserving FIFO within each class. Sort once per connect pass. Prepared code111/1.1.1-experimental patch and measurement notes.
- **Decision / reason:** Remove avoidable scheduling delay before speculative radio tuning. Inventory is an optimization, not packet authentication; signatures/replay/flood admission and authenticated delivery remain unchanged. Priority affects the next batch and cannot preempt an active transmission. Weak-link retries/range remain physical limits; no speed multiplier is claimed.
- **Validation / evidence:** Debug assembly/lint, all 74 JVM tests and Android-test compilation pass. Regressions cover chat/receipt bypass with bulk still gated, priority order, authenticated refresh without a pause, unanswered refresh after initial timeout, lifecycle reset and stale nonce rejection. No phone timing or measured radio speedup is inferred.
- **Open items:** Hosted Android checks, exact-source signed patch upgrade/publication and independent download verification; owner controlled nearby/far and CoC/Direct comparisons. Earlier physical relay, backup/legal/admin items remain open.
- **Sources:** This change; owner distance/latency report in this session; PACKET_FORMAT.md; THROUGHPUT.md; TESTING.md; RELEASE_NOTES_1.1.1.md.

## D050 — 2026-11-17 UTC — Stage signed latency patch after source checks

- **Status:** Source integrated, checks passed; signed update/publication pending
- **Work:** Fast-forwarded latency patch source 2ba6336 into main after hosted checks. Prepared exact-source pinned code111/1.1.1-experimental APK with the actual published v1.1/code110 baseline and matching fixture2 APKs on one temporary artifact commit. Publish=true/tag v1.1.1 follows the owner's request to improve the shipped app's text/media delays, preserving the existing experimental release/signing path. Radio profiles/pacing and protocol remain unchanged.
- **Decision / reason:** Deliver the latency corrections as an in-place patch, rather than imply the already published v1.1 APK contains new source changes. Actual release publication still depends on signed emulator continuity; no phone speedup is claimed.
- **Validation / evidence:** Exact source passed both jobs in run 44065006584: build/lint, 74 JVM, six host tests and Android runtime suites. Signed assembly/lint/instrumentation compilation and local release APK package/code/name/pinned-certificate/signed-source verification passed. Signing scan: 541 reachable blobs, two public signing files, zero findings. Matching baseline is the downloaded public release, not a rebuilt app.
- **Open items:** Real v1.1→1.1.1 signed install-r proof, publication, download verification and temporary-branch cleanup. Owner comparative phone timings/range/third-phone behavior remain unmeasured; prior legal/admin/offline-media actions remain open.
- **Sources:** This change; D049; https://github.com/mittalsukhansh/OffGrid/actions/runs/44065006584; RELEASE_NOTES_1.1.1.md.

## D051 — 2026-11-17 UTC — Publish verified 1.1.1 latency patch

- **Status:** Published experimental patch; source consolidated on main; public download verified
- **Work:** Workflow 44065763471 performed a real signed v1.1/code110→1.1.1-experimental/code111 install-r and preserved identity, verified dual-key contact/fingerprint, nickname and encrypted history, then published v1.1.1 from source 2ba6336. Applied release notes to explicitly targeted mittalsukhansh/OffGrid. Independently downloaded/verified the APK and archived public manifest/hash/signature/upgrade output. Preserved D050 preparation log, updated current README/signing/review docs and deleted merged feature/temporary artifact branches. No binary artifact commits were merged into main; origin again has only main. Preserved the concurrently added external testing commits 0b2378e/35e842e and empty test.text file when rebasing this unpublished documentation commit onto current origin/main. No application source differed from the tested/released 2ba6336 snapshot.
- **Decision / reason:** Make the app-delay corrections testable as a signed update. Chat/receipts receive next-batch priority and bypass initial inventory; periodic refreshes no longer restart the bulk forwarding wait. Radio rates/range are not changed or claimed faster. A fresh nonce is still mandatory for endpoint identity/hint updates and end-to-end authentication remains unchanged.
- **Validation / evidence:** Exact-source CI 44065006584 passed build/lint, 74 JVM/six host tests and Android runtime suites. Upgrade/publication 44065763471 passed. Downloaded APK SHA-256 3e19b6f1a7bc016fc56be28528891f955e966763378b9d69aa44460d28e39037 matches the staging/published checksum; pinned signer, package, version/code and signed source checked. Pre-stage audit: 541 blobs, two public signing files, zero findings. Public evidence/local links/diff checks performed; final documentation-only change skips redundant Android CI.
- **Open items:** Owner near/far text/media timings, confirmed CoC versus GATT fallback and Direct comparisons, real third-phone behavior. Priority cannot preempt an active batch and weak links still cause retries/reconnection delays. Earlier licensing/admin/offline-media and full-forward-secrecy limitations remain documented. No numerical speedup is claimed.
- **Sources:** This change; D049–D050; https://github.com/mittalsukhansh/OffGrid/releases/tag/v1.1.1; https://github.com/mittalsukhansh/OffGrid/actions/runs/44065763471; docs/audits/release-1.1.1/README.md.

## D052 — 2026-11-17 UTC — Three-second send opportunities and immediate unsend cancellation

- **Status:** Implemented and locally checked; hosted native/runtime and signed release checks pending
- **Work:** Owner requests a three-second window so an undelivered/unsent message does not hold later texts. Added worker-confined per-packet turn guards and native per-connection cancellation handles across GATT, CoC, LAN and Direct, forwarded through metrics/BLE fallback. A stalled attempt yields after three seconds when another chat/receipt is ready; original stays queued, untried packets rotate ahead, and no peer failure is recorded for an intentional yield. Same-packet fallback keeps its deadline; new packet progress starts a fresh window. Removal/reconciliation/unsend cancels an active original immediately; pause clears guards and stale callbacks cannot alter forwarding status. Composer now releases on top-level durable chat-save completion rather than history rendering/network delivery, with nested rollback/media coalescing guarded. Prepared code112/1.1.2-experimental and phone retest notes.
- **Decision / reason:** Three seconds is a fair scheduling opportunity, not a delivery/failure declaration. A sole slow packet may continue with its normal timeout. Only that connection is closed, preserving other links, cryptographic protocol, persistence and authenticated delivery semantics. Native cancellation/reconnection can still take time on phones. The main composer remains gated by durable persistence, not by reception on the other device.
- **Validation / evidence:** Final debug assembly/lint, 80 JVM tests and Android-test compilation pass. Six host harness tests pass. JVM regressions cover exact 2,999/3,000 ms boundary, retaining stalled originals, immediate unsend reconciliation, slow sole-message behavior, per-packet reset/pause cleanup, fallback handle/deadline continuity, metric wrapper cancellation and late callbacks. Added Android real-socket cancellation-without-link-stop and durable-save/outer-rollback event regressions; actual hosted execution remains pending.
- **Open items:** Hosted Android tests, signed in-place patch update/publication, public download verification and cleanup. Real phone three-second/unsend/range behavior and older physical/legal/admin/backup limits remain open.
- **Sources:** This change; owner queue/unsend instruction in this session; THROUGHPUT.md; TESTING.md; RELEASE_NOTES_1.1.2.md.

## D053 — 2026-11-17 UTC — Keep send-turn deferral shared across authenticated radios

- **Status:** Implemented and locally checked; final exact-source hosted rerun pending
- **Work:** Review found that yielding a high-priority old receipt on one endpoint could allow another authenticated radio alias to select it ahead of the waiting text. Share the short yield hint across authenticated aliases and the bounded identity hint cache, using the same helper as successful-forward hints. Added the failing-order scenario with a blocked CoC endpoint and a newly discovered Wi-Fi alias. Tightened the cancellation metric regression to inspect the COC counter specifically rather than matching another transport's zero failures.
- **Decision / reason:** Switching transports must preserve the three-second scheduling rule; endpoint aliases must not bypass a yielded packet's deferral. Identity association still requires the existing signed nonce exchange. Avoid a false-positive metrics assertion when verifying that intentional cancellation is not counted as radio failure.
- **Validation / evidence:** Debug assembly/lint, all 81 JVM tests and Android-test compilation pass locally. Prior source 511e6e8 passed both hosted jobs in run 44069653706, including the real socket cancel-without-link-stop and top-level-save/nested-rollback regressions. No release was published from that intermediate source. Final alias-aware source is retested/re-signed separately.
- **Open items:** Final source CI, exact-source signed update/publication and download verification. User phone timing/unsend/alias/radio retest remains required; no physical three-second guarantee is inferred.
- **Sources:** This change; D052; https://github.com/mittalsukhansh/OffGrid/actions/runs/44069653706.

## D054 — 2026-11-17 UTC — Preserve eventual delivery for two slow packets

- **Status:** Reliability fix implemented; local regression red/green verified; final hosted rerun pending
- **Work:** Added a deterministic case where each of two packets needs more than three seconds. The earlier rule repeatedly aborted the second packet when the first became retryable, preventing either from finishing. Yield for chat/receipts waiting for their first opportunity; after every queued chat has had a turn, allow ordinary native retry timeouts so weak-but-working links can complete. Newly queued untried chats still trigger a yield; unsend/removal remains immediate. Updated policy and phone/release notes.
- **Decision / reason:** A three-second first-opportunity policy must not become a perpetual reset loop or falsely fail slow transmissions. Later new text should get a turn while existing retries can eventually complete. A scheduling window cannot guarantee a physical delivery time.
- **Validation / evidence:** New slow-two-packet test failed against source 4256b74 (an undesired repeated abort), then passed after the guard correction. Final local debug build/lint, all 82 JVM tests and Android-test compilation passed. Prior alias-aware source 4256b74 passed both hosted jobs in run 44071132534, including real socket cancellation and durable-save/rollback checks. No intermediate 1.1.2 APK was released. Final source is checked and signed separately.
- **Open items:** Final exact-source CI, signed upgrade/publication, downloaded-APK verification and cleanup. Owner physical BLE/unsend/weak-link timing remains required; no radio reliability/speedup claim is made.
- **Sources:** This change; D052–D053; https://github.com/mittalsukhansh/OffGrid/actions/runs/44071132534; THROUGHPUT.md; TESTING.md.

## D055 — 2026-11-17 UTC — Consolidate and stage signed three-second queue patch

- **Status:** Source integrated and checks passed; signed upgrade/publication pending
- **Work:** Fast-forwarded tested queue-turn source 001e9a3 into main. Staged exact-source signed code112/1.1.2-experimental APK, matching fixture2 and the actual published v1.1.1/code111 baseline plus its matching fixture on one temporary release-assets/v1.1.2 commit. Publish=true/tag v1.1.2 delivers the owner's requested queue/unsend fix as an in-place experimental patch. No private material is staged.
- **Decision / reason:** Retain the original queue while giving new text its first send opportunity, cancel unsent active work promptly and protect eventual completion of slow retries. Require real signed install-r continuity before publication; the three-second rule is scheduling policy, not a radio-delivery claim.
- **Validation / evidence:** Final source 001e9a3 passed both hosted jobs in run 44072897339: build/lint, 82 JVM/six host tests and Android runtime suites, including native socket cancellation and durable-save/rollback. Signed assembly/lint/test-fixture compilation and standalone APK pin/package/code/version/source checks passed. Public signing/history scan: 579 blobs, two current public files, zero findings. Baseline is the downloaded public release, not a rebuilt replacement.
- **Open items:** Signed v1.1.1→1.1.2 upgrade/publication, independent download verification, evidence archive and branch cleanup. Owner actual phone unsend/queue/weak-link/alias tests and prior legal/admin/offline-media limits remain open.
- **Sources:** This change; D052–D054; https://github.com/mittalsukhansh/OffGrid/actions/runs/44072897339; RELEASE_NOTES_1.1.2.md.

## D056 — 2026-11-17 UTC — Publish verified 1.1.2 queue fairness patch

- **Status:** Published experimental v1.1.2; source consolidated on main; public APK verified
- **Work:** Successful workflow 44073685324 seeded/reopened the actual signed v1.1.1/code111 baseline, installed code112/1.1.2-experimental with install-r and verified identity, verified dual-key contact/fingerprint, nickname and encrypted history. Published tag v1.1.2 from 001e9a3 and applied notes to explicitly targeted mittalsukhansh/OffGrid. Independently downloaded/verified the APK and archived public manifest/hash/signature/upgrade evidence. Preserved D055 preparation log, updated current docs and removed merged feature/temporary artifact branches; origin has only main and no binary artifact commits were merged.
- **Decision / reason:** Deliver three-second first-opportunity scheduling without discarding originals or creating an endless retry-reset loop. Immediate unsend/removal cancellation and durable-save composer release address separate sources of blocking. Actual native/radio delivery is not guaranteed in three seconds; no phone speed/range claim is inferred.
- **Validation / evidence:** Exact-source CI 44072897339 passed build/lint, 82 JVM/six host tests and Android runtime suites, including real socket cancellation and transactional saved-event/rollback. Signed upgrade/publication 44073685324 passed. Downloaded APK SHA-256 ad384a4d27007ff2a867ba1aef7d9c06cdde975555ed9137647b74ab8ac86aee matches staged/published checksums; pin/package/code/version/source verified. Pre-stage signing audit: 579 blobs, two public files, zero findings. Final public evidence/local links/diff checks performed; documentation-only evidence commit skips redundant Android CI.
- **Open items:** Owner real BLE/GATT/CoC/Wi-Fi queue/unsend/alias/weak-link timing, actual third-phone relay and throughput results; prior security/licensing/admin/offline-media responsibilities remain documented. Three seconds is an opportunity for untried chat, not an authenticated Delivered/Failed deadline.
- **Sources:** This change; D052–D055; https://github.com/mittalsukhansh/OffGrid/releases/tag/v1.1.2; https://github.com/mittalsukhansh/OffGrid/actions/runs/44073685324; docs/audits/release-1.1.2/README.md.

## D057 — 2026-11-17 UTC — Preserve concurrent external UI branch

- **Status:** Documented; external branch preserved unchanged
- **Work:** Final remote-head verification after the release/evidence push discovered a newly added ui branch at 6f73602 (external author, added ui). It contains separate MainActivity/ChatAdapter/layout/preview changes and was not one of this task's temporary feature/artifact branches. Kept it untouched. The queue patch and public 1.1.2 release remain from tested source 001e9a3.
- **Decision / reason:** Correct D056's main-only branch statement: this task's branches were removed, but origin also has concurrent ui work. Do not overwrite or silently fold a separate contributor's active UI work into an already verified queue patch.
- **Validation / evidence:** Fetched ui read-only; inspected its latest commit and seven-file diff. No application or released APK change; no extra app tests required for this logging-only correction.
- **Open items:** Separate UI integration/review is outside this queue patch; prior physical/release limitations remain unchanged.
- **Sources:** This change; D056; ui commit 6f736021f68372e870651cb128bb9f97c8a099df.

## D058 — 2026-11-17 UTC — Integrate all unmerged origin branches and repair UI source

- **Status:** Integration implemented/locally checked; final hosted Android validation pending
- **Work:** Owner explicitly requests inspecting/merging all branches. Inspected origin/main and origin/ui plus the upstream tracking branch; upstream has no unique commits and ui is the sole unmerged feature. Merged ui 6f73602 into current main on a temporary integration branch, preserving the UI author's commit and queue/unsend/composer changes. Resolved README conflict by retaining illustrative previews alongside current release/evidence links. Added missing palette, theme/background/icon/conversation-row resources required by ui, fixed API26 theme compatibility and AppCompat tinting, kept custom control backgrounds and accessible touch sizes. Limited quick-contact views while retaining selected contact/full recipient picker. Pause/resume guards stop hidden status animations. Render mutable TTL as TTL rather than claiming authenticated direct/hop count. Adapted existing conversation UI regression to styled CharSequence rows and checked TTL/send accessibility labels.
- **Decision / reason:** Consolidate implemented work into one baseline without dropping either contributor's changes or merging historical binary artifact branches. UI labels must not imply a route/proximity proof from mutable TTL. Published v1.1.2 APK/source remain immutable; merging source is not a new APK publication.
- **Validation / evidence:** Debug assembly/lint, all 82 JVM tests and Android-test compilation passed after resource/theme/tint repairs. Six host checks are run with this commit; final hosted source checks include the added pause guard and Android conversation/name/diagnostics/storage/runtime regressions. Confirmed outgoingSaved observer/outgoingCommitted handler survived automatic Java merge and mesh queue/crypto code is unchanged. Physical radios/UI presentation across phones remain unverified.
- **Open items:** Exact-source hosted tests, consolidation into main and deleting merged origin/ui/integration branches; record actual final evidence after success. Existing physical/legal/admin/offline-media limits remain open. No new release requested/published here.
- **Sources:** This merge; ui commit 6f736021f68372e870651cb128bb9f97c8a099df; main 86d4c66; D057; README.md.

## D059 — 2026-11-17 UTC — Align QR round-trip tests with production scan formats

- **Status:** Test fixture corrected; hosted rerun pending
- **Work:** Integrated source 0f9b445 passed build/lint/82 JVM/host checks and Android UI navigation/name/diagnostics assertions. One QR round-trip test failed because its unrestricted MultiFormatReader classified a random QR pattern as a different barcode (05113491). Production ScanOptions already requests QR_CODE only. Use the explicit QRCodeReader in both signed named/legacy QR round-trip tests, retaining exact payload equality and import/crypto assertions.
- **Decision / reason:** Test the same permitted format as the real scanner rather than accept a 1D false positive or relax signed-contact equality. This changes test decoding only; production contact exchange and crypto are unchanged.
- **Validation / evidence:** Inspected the failed run's XML: one actual payload-mismatch failure plus four intentional opt-in assumption entries; UI tests were not the failure. Original exact bundle comparison remains in place. Compile and hosted rerun cover the corrected reader.
- **Open items:** Passing final exact-source rerun, main consolidation/branch cleanup/evidence recording. No new APK release is implied.
- **Sources:** This change; https://github.com/mittalsukhansh/OffGrid/actions/runs/44075748030; D058; MainActivity.scanContact ScanOptions.QR_CODE.

## D060 — 2026-11-17 UTC — Complete tested branch consolidation into main

- **Status:** All current origin branches consolidated into main; merged branches removed
- **Work:** Confirmed current main/ui tips are ancestors of the tested integration; fast-forwarded main to a9a6a6f, pushed as mittalsukhansh and deleted merged origin/ui plus integration/all-branches. Preserved UI commit 6f73602 through the actual two-parent merge. Added the missing UI resources/theme, resolved README and API/tint issues, retained durable-save composer and queue/unsend behavior, bounded quick-contact rendering, paused hidden animations and kept mutable TTL labels honest. QR test reader now matches the production QR-only scanner. Existing published APKs were not changed.
- **Decision / reason:** Deliver one tested development baseline with both contributors' work and avoid deleting any unmerged commits. Distinguish source integration from an APK release: published 1.1.2 predates this UI merge, as stated beside the illustrative README previews.
- **Validation / evidence:** Exact integrated source a9a6a6f passed both hosted jobs in run 44076699952: build/lint, 82 JVM/six host tests and Android runtime suites, including conversation navigation, name/contact dialogs, diagnostics, QR round trips, Room/Keystore, queue/cancellation and continuity harnesses. Earlier unrestricted QR-decoder false positive was diagnosed and fixed without relaxing payload equality. Final ancestry, origin-head, document-link and diff checks performed. This final record is documentation only and avoids redundant Android CI.
- **Open items:** UI is merged source, not a newly published release. Physical phone/UI/radio behavior and existing security/licensing/admin/offline-media responsibilities remain as documented.
- **Sources:** This change; D058–D059; ui 6f736021f68372e870651cb128bb9f97c8a099df; integrated a9a6a6f856fd7c783219ac51030dc06382d5b9b9; https://github.com/mittalsukhansh/OffGrid/actions/runs/44076699952.

## D061 — 2026-11-17 UTC — Prepare merged-UI APK update 1.1.3

- **Status:** Version/notes prepared and locally checked; hosted/release checks pending
- **Work:** Owner explicitly requests updating the APK after branch consolidation. Set code113/versionName1.1.3-experimental on main and prepared release notes for the merged UI/resources, compatibility fixes and retained queue/unsend/name features. No additional protocol/database/identity change. Use the existing persistent signing key and actual published 1.1.2/code112 APK as the signed upgrade baseline with matching fixture2.
- **Decision / reason:** Publish a distinct in-place update instead of overwriting immutable 1.1.2 assets. Retain experimental labeling and existing signing identity, and require exact-source tests plus real signed emulator continuity before release.
- **Validation / evidence:** Local debug assembly/lint, all 82 JVM tests and Android-test compilation passed. Six host harness checks pass. The preceding merged source a9a6a6f passed hosted Android/runtime/UI checks (44076699952); this versioned source is checked separately before publishing. No new APK publication is claimed yet.
- **Open items:** Exact-source hosted CI, signed assembly/upgrade/publication, independent public-download verification and artifact cleanup. Existing physical/UI/radio/security/licensing/admin/offline-backup limitations remain documented.
- **Sources:** This change; D058–D060; RELEASE_NOTES_1.1.3.md; https://github.com/mittalsukhansh/OffGrid/actions/runs/44076699952.

## D062 — 2026-11-17 UTC — Stage public signed merged-UI update

- **Status:** Signed artifacts prepared/locally verified; source CI and signed upgrade/publication gate apply before release
- **Work:** Staged exact-source code113/1.1.3-experimental APK plus matching fixture2 and actual published v1.1.2/code112 APK with its matching fixture on a one-commit temporary release-assets/v1.1.3 branch. Explicit publish=true/tag v1.1.3 follows the owner's APK update request. No private signing material is staged.
- **Decision / reason:** Release the tested merged UI using the persistent pinned certificate and a real published baseline; retain prior releases unchanged. Push the artifact branch only after exact-source hosted checks pass; require successful emulator install-r continuity before publishing.
- **Validation / evidence:** Local debug assembly/lint, 82 JVM/six host tests and Android-test compilation passed; signed release assembly/lint/test-fixture build and standalone APK pin/package/version/code/source verification passed. Signing/history audit: 635 reachable blobs, two current public files, zero findings. Exact source CI run 44102943274 is the release gate; final results and signed publication evidence are recorded in the following entry when actually complete.
- **Open items:** Successful exact-source hosted run, actual signed v1.1.2→1.1.3 update, publication/download verification and artifact cleanup. Real phones and existing legal/security/admin/offline-media limits remain as documented.
- **Sources:** This staging change; source 26ea58b221298d80a7a0b2fb431c8a26eeadf830; D061; https://github.com/mittalsukhansh/OffGrid/actions/runs/44102943274; RELEASE_NOTES_1.1.3.md.

## D063 — 2026-11-17 UTC — Publish verified merged-UI 1.1.3 APK

- **Status:** Published experimental v1.1.3, signed update verified, artifact branch cleaned
- **Work:** Exact source 26ea58b passed CI 44102943274, then workflow 44103792519 seeded/reopened the actual published v1.1.2/code112 baseline, performed signed install-r to code113/1.1.3-experimental and verified identity, verified dual-key contact/fingerprint, nickname and encrypted history. Published v1.1.3 with APK/public certificate/hash/signature/upgrade output and applied release notes to explicitly targeted mittalsukhansh/OffGrid. Downloaded the public APK for independent verification, archived public evidence/D062 and updated current release links. Removed temporary release-assets/v1.1.3; development remains on main.
- **Decision / reason:** Fulfill the explicit APK update request with the merged UI and existing queue fixes while preserving the pinned signing identity and prior releases. Separate immutable artifact/source verification from physical-phone behavior and retain experimental labeling.
- **Validation / evidence:** CI passed build/lint, 82 JVM/six host tests and Android runtime/UI suites. Actual API30 signed v1.1.2→1.1.3 upgrade/publication passed. Public downloaded APK SHA-256 6a2f6c0456d0f002068a59275b39a84241f82317d025725c5c0ec8fd80016f54 matches staged/published sums; certificate pin, package, code/version and signed source verified. Pre-stage audit: 635 blobs, two public files, zero findings. Final evidence/manifest/local links/diff formatting checked; this documentation-only record skips redundant Android CI.
- **Open items:** Real phone UI/BLE/GATT/CoC/Direct/three-phone/weak-link timing and previous licensing/security/admin/offline-media responsibilities remain documented; no new physical reliability/speedup claim is made.
- **Sources:** This change; D061–D062; https://github.com/mittalsukhansh/OffGrid/releases/tag/v1.1.3; https://github.com/mittalsukhansh/OffGrid/actions/runs/44103792519; docs/audits/release-1.1.3/README.md.

## D064 — 2026-11-19 UTC — Reserve relay budgets and keep live measurements across reset

- **Status:** Implemented and locally validated; exact-source hosted and signed release checks pending
- **Work:** Reserve global forwarding capacity before native attempts, release unused reservations on completion/pause, preserve allocated slots across reversed acknowledgements/inventory changes and reject duplicate callbacks. Keep known successful progress in memory if its persistence fails. Fix measurement reset during active transfers, carry active sessions into the new window and rebase duration. Add aggregate-only relay state/event counters to measurement export v2 and reset only event counters. Avoid a CoC executor-rejection penalty for intentionally cancelled work. Document the transport callback contract, regressions and phone checks. Prepare code114/1.1.4-experimental without a packet/database format change. Add a pinned Noise/libsignal assessment without integrating a new crypto dependency.
- **Decision / reason:** Fix demonstrated concurrency/accounting bugs before tuning unmeasured radios. Live reservations prevent parallel attempts from overspending the six-forward policy; reservations are not persisted or an all-time guarantee across crashes. Aggregate diagnostics help the owner distinguish queue policy from radio behavior without exporting identifiers/content. Session protocol adoption requires explicit offline-prekey/state/restore design and external review; no custom ratchet is introduced.
- **Validation / evidence:** Both initial regression tests failed against the previous implementation, then passed after correction. Local debug assembly/lint, 88 JVM tests and Android-test compilation pass; six host harness checks pass. Pinned candidate README/build/license metadata inspected on 19 November. No physical phone, JNI compatibility or crypto audit result is claimed. Exact-source hosted and signed upgrade evidence follows when complete.
- **Open items:** Physical A–B–C/CoC/Direct/weak-link measurements; live forward-secrecy design/review; inherited-code permission; owner USB restore verification. Retried prepared repository metadata script as mittalsukhansh: GitHub returned HTTP403 “Resource not accessible by integration”; description/topics remain owner-admin work. No signing secrets were printed or uploaded.
- **Sources:** This change; D063; RELEASE_NOTES_1.1.4.md; docs/SESSION_PROTOCOL_REVIEW.md; TESTING.md; THROUGHPUT.md.

## D065 — 2026-11-19 UTC — Stage signed 1.1.4 maintenance update

- **Status:** Source checks passed; signed artifacts prepared; emulator upgrade/publication pending
- **Work:** Fast-forwarded tested source into main. Staged four public signed app/test APK artifacts and schema2 manifest on one temporary artifact commit, using the actual published v1.1.3/code113 APK and its matching fixture as baseline. Explicit publish=true/tag v1.1.4 retains experimental labeling and the existing pinned signing identity. No signing keys/passwords are staged.
- **Decision / reason:** Ship the relay reservation/reset corrections as a distinct in-place maintenance update, preserving immutable earlier releases. Require exact-source CI and signed emulator continuity before publication.
- **Validation / evidence:** Exact source 7e92162 passed hosted run44529729343, including build/lint, 88 JVM/six host checks and Android runtime/identity/UI suites. Local signed release assembly/lint/fixture build and APK certificate/package/version/code/source verification passed. Signing audit:659 reachable blobs, two public signing files, zero findings. Local staged verifier checks the four artifacts before pushing; signed emulator results follow when actually complete.
- **Open items:** Signed v1.1.3→1.1.4 emulator upgrade, publication and independent public download verification, artifact branch cleanup. Physical radio/security-review/licensing/admin/offline-media limitations remain open.
- **Sources:** This staging change; source7e92162b024658eec65778fdb8cb4d6ea6d689c7; D064; https://github.com/mittalsukhansh/OffGrid/actions/runs/44529729343; RELEASE_NOTES_1.1.4.md.

## D066 — 2026-11-19 UTC — Publish verified 1.1.4 maintenance APK

- **Status:** Published experimental v1.1.4; signed upgrade and independent public artifact verification passed
- **Work:** Source7e92162 passed hosted checks, merged into main, and signed staging workflow44530564163 verified actual published v1.1.3/code113→1.1.4/code114 install-r continuity before publication. Applied release notes to explicitly targeted mittalsukhansh/OffGrid. Downloaded public APK/checksum/signature/upgrade output, verified independently and archived public evidence plus staging D065. Updated current download/review/signing guidance. Remove this work's merged feature and temporary artifact branches after publishing this record; no app/test binary is added to main.
- **Decision / reason:** Ship demonstrated relay/accounting corrections with the persistent signing identity and experimental label; preserve source/provenance and actual baseline evidence separately from physical-radio claims. Continue development on main.
- **Validation / evidence:** Exact-source run44529729343 passed build/lint,88 JVM/six host checks and Android runtime/identity/UI suites. Signed API30 update preserved identity, verified dual-key contact/fingerprint, nickname and encrypted history. Public APK SHA-256 ca8e19fcc3a5e8ad10f84863409e69cf3ff93dbb8014f0e8005dcce668a61af6 matches staged/published sums; signer pin, package, code/version and signed source verified. Pre-stage audit659 blobs/two public signing files/zero findings. Final evidence/manifest/local links and diff formatting checked; documentation-only record skips redundant app CI.
- **Open items:** Owner physical A–B–C/CoC/Direct/weak-link measurements, upstream consent, offline-media restore verification and integration-blocked repository description/topics. Session protocol design/prototype/external review remains future work; pinned library assessment is not implementation or a crypto audit. Previously deferred private groups/SOS/battery modes remain deferred.
- **Sources:** This change; D064–D065; source7e92162b024658eec65778fdb8cb4d6ea6d689c7; https://github.com/mittalsukhansh/OffGrid/releases/tag/v1.1.4; https://github.com/mittalsukhansh/OffGrid/actions/runs/44529729343; https://github.com/mittalsukhansh/OffGrid/actions/runs/44530564163; docs/audits/release-1.1.4/README.md.

## D067 — 2026-11-19 UTC — Durable attachment controls and honest delivery details

- **Status:** Implemented and locally validated; hosted Android runtime and signed release checks pending
- **Work:** Added attachment progress bars and visible transfer/delivery-details buttons. Outgoing transfers support persistent pause/resume, local cancellation and a confirmed Send again action creating a new signed attachment. Added Room migration6→7 with a pause flag and durable pending-packet association; backfill keeps legacy offers/chunks and forwarding counts. Paused packets are excluded from all relay outbox reads; commands reconcile the active scheduler and use existing targeted cancellation. Preserve confirmed blocks/deadlines across pause, never unpause from late status, and let authenticated completion override a local pause/cancel. Retry/cancel is atomic and unsent/completed/incoming transfers reject inappropriate controls. Retained encrypted retry files count against quota. Added per-message relay explanations from live scheduler policy and documented snapshot/route uncertainty and legacy queued-control limits. Prepare code115/1.1.5-experimental; protocol5 unchanged.
- **Decision / reason:** Fulfill the owner's selected transfer-controls/relay-explanations work before adaptive transport tuning. Pause is local, durable and does not extend expiry or reset forwarding budgets. Cancel cannot recall relayed bytes and remains separate from unsend. Terminal retry requires a fresh signed message so expired/failed receiver state is not resurrected. Details report local evidence, never a proven route or delivery ETA.
- **Validation / evidence:** Local debug assembly/lint,90 JVM tests, six host harness checks and Android-test compilation passed. Added seven Android cases covering real Room migration/crypto, pause/restart/late status, completion-after-pause, cancellation/fresh retry, rollback/ownership/unsend guards, expiry and actual control dialogs across rotation; hosted runtime results follow when run. New JVM explanation tests cover stopped/no-peer/active/cooldown/budget/inventory and identifier privacy. No physical radio timing or adaptive-policy measurement is claimed.
- **Open items:** Exact-source hosted Android/UI/migration checks and signed v1.1.4→1.1.5 verification/publication. Pre-upgrade queued query/offer wrappers cannot be linked by SQL and may still leave the phone; already relayed packets may arrive after a local stop. Physical phone results and existing licensing/security-review/admin/offline-backup items remain open. Adaptive tuning, private groups/SOS/battery modes remain deferred.
- **Sources:** This change; D066; docs/TRANSFER_CONTROLS.md; RELEASE_NOTES_1.1.5.md; TESTING.md; ARCHITECTURE.md.

## D068 — 2026-11-19 UTC — Keep terminal delivery details free of waiting-state explanations

- **Status:** Implemented and locally checked; initial feature Android suite passed; final-source hosted/release checks pending
- **Work:** Show live relay-wait details only for active outgoing queued/forwarded/transferring/unsend-request work. Delivered, paused, cancelled and other terminal rows retain their stored explanation without an unrelated generic waiting-for-receipt snapshot. Stopped-mesh details now state that the mesh is stopped without instructing a completed message to attempt delivery. Added durable-state assertions for queued/resumed versus paused/delivered snapshots.
- **Decision / reason:** Stored authenticated completion must not conflict with a generic no-packet explanation. This refines the owner's requested honest delivery detail UI without changing queue policy or protocol.
- **Validation / evidence:** Full feature source df2fd54 passed hosted run44536359627, including real Room6→7 migration, pause/restart/late-status/completion/cancellation/retry/rollback/expiry cases and control dialogs across rotation, plus existing runtime suites. This follow-up passed local debug build/lint,90 JVM tests and Android-test compilation. Six host checks passed for the feature. Final exact-source hosted and signed update results are recorded separately when complete.
- **Open items:** Final exact-source CI, signed 1.1.4→1.1.5 upgrade and public artifact verification. Physical radio timing, legacy-control limits and prior owner/security/licensing/admin/offline-backup work remain open.
- **Sources:** This change; D067; df2fd543b41dba1468bd58ffc77ba3820ed4010e; https://github.com/mittalsukhansh/OffGrid/actions/runs/44536359627.

## D069 — 2026-11-19 UTC — Stage signed attachment-control update

- **Status:** Exact-source hosted checks passed; signed artifacts prepared; signed emulator upgrade/publication pending
- **Work:** Fast-forwarded the transfer-control commits into main and staged code115/1.1.5-experimental plus matching fixture on a single temporary artifact commit. Baseline is the actual published v1.1.4/code114 APK and its matching fixture. Manifest requires exact-source CI and explicit experimental publication. No private key/password material is staged.
- **Decision / reason:** Ship durable attachment controls and relay explanations with a verified Room6→7 update and the persistent signing identity. Preserve existing release assets and require signed in-place continuity before publication.
- **Validation / evidence:** Final source cbbfab3 passed run44537059460: build/lint,90 JVM/six host checks and Android runtime/migration/crypto/UI/identity suites. Local signed release assembly/lint/fixture build and APK certificate/package/version/code/source verification passed. Signing audit:698 reachable blobs, two public signing files, zero findings. Local staged verification runs before pushing; actual signed upgrade/public download results follow separately.
- **Open items:** Signed 1.1.4→1.1.5 emulator update/publication, independent public-download verification and branch cleanup. Physical radio and previous owner/security/licensing/admin/offline-backup limits remain open.
- **Sources:** This staging change; source cbbfab3e50eae095607c83a14ddfc1d3cef9475e; D067–D068; https://github.com/mittalsukhansh/OffGrid/actions/runs/44537059460; RELEASE_NOTES_1.1.5.md.

## D070 — 2026-11-19 UTC — Publish verified attachment-control APK1.1.5

- **Status:** Experimental v1.1.5 published; signed update and independent public artifact verification passed
- **Work:** Published code115/1.1.5-experimental from tested source cbbfab3 after actual signed v1.1.4 baseline install-r continuity. Applied versioned release notes to explicitly targeted mittalsukhansh/OffGrid. Independently downloaded/verified public APK and archived public manifest/checksum/signature/upgrade evidence plus staging D069. Updated README/signing/review links and control/Room7 guidance. Remove this work's merged feature and temporary artifact branches after publishing this record; app/test binaries remain outside main.
- **Decision / reason:** Complete the selected transfer-control/relay-explanation work with an installable persistent-key update and explicit experimental/physical-test limits. Preserve earlier releases; continue development on main. Adaptive policy remains measurement-dependent.
- **Validation / evidence:** Final-source CI44537059460 passed build/lint,90 JVM/six host checks and Android runtime/migration/crypto/UI/identity suites; initial feature run44536359627 also passed. Signed API30 update/publication44537878353 preserved identity/signing key, verified dual-key contact/fingerprint, nickname and encrypted history. Downloaded APK SHA-256 f76a64d491e5d8e77032875f4b711251b0336b2ddf6941c8b59c4307a038db50 matches staged/published sums; signer pin, package, version/code and signed source verified, and public signature report matches local verification. Pre-stage audit698 blobs/two public signing files/zero findings. Final evidence/local links/manifest/diff checked; documentation-only publication record skips redundant Android CI.
- **Open items:** Physical control/pause/cancel timing on BLE/CoC/Direct, A–B–C/weak-link measurements and existing licensing/security-review/admin/offline-backup work. Legacy unassociated query/wrapper packets and already relayed bytes may arrive after a local stop, as documented. Private groups/SOS/battery modes remain deferred.
- **Sources:** This change; D067–D069; source cbbfab3e50eae095607c83a14ddfc1d3cef9475e; https://github.com/mittalsukhansh/OffGrid/releases/tag/v1.1.5; https://github.com/mittalsukhansh/OffGrid/actions/runs/44537059460; https://github.com/mittalsukhansh/OffGrid/actions/runs/44537878353; docs/audits/release-1.1.5/README.md.

## D071 — 2026-11-28 UTC — Contact links, local privacy, chat archives and recovery

- **Status:** Implemented and checked locally. Hosted emulator and signed release verification pending.
- **Work:** Share signed contact bundles as HTTPS links in WhatsApp and Android share targets. Import by pasting or sharing text into OffGrid. Use Android Photo Picker with per-item URI access and retain the selected conversation across recreation. Persist blocked identities and added-contacts-only admission, including controls addressed to this device. Add passphrase-encrypted chat/media export and transactional same-identity restore with fresh device encryption. Recheck Bluetooth adapter health during maintenance, retry GATT service registration and reject stale transport callbacks. Add an isolated TLS 1.3 mutual authentication prototype for connected sessions.
- **Decision / reason:** Keep link sharing compatible with messaging apps through HTTPS and use the existing signed bundle validator. Archive history and available media separately from identity and live delivery state. Use standard TLS in a separate host harness while the offline session design remains under review.
- **Validation / evidence:** Debug build, lint, 91 JVM tests, Android-test compilation and six host release checks passed locally. TLS prototype passed two-way traffic and unexpected peer rejection on both sides. Added Android archive and privacy integration tests for hosted execution.
- **Open items:** Signed build and live emulator checks. WhatsApp share behavior, picker behavior and radio recovery on physical phones. Archive limit is 24 MiB. Restore needs a matching identity and empty destination. Tapping the contact URL opens the project page. Offline session encryption work remains separate.
- **Sources:** This change. README.md, RELEASE_NOTES_1.1.6.md, docs/SESSION_PROTOCOL_REVIEW.md and scripts/session-prototype.py.

## D072 — 2026-11-28 UTC — Stage signed 1.1.6 experimental update

- **Status:** Signed artifacts prepared. Hosted source and upgrade checks gate publication.
- **Work:** Stage signed code 116 APK and test fixture with the published code 115 baseline and matching fixture. Keep the APKs on the temporary release branch. The public manifest names the source and checksums.
- **Decision / reason:** Keep the persistent signing identity and verify an update over the actual previous release.
- **Validation / evidence:** Signed build, lint and fixture compilation passed. APK signature, application ID, version and embedded source verified locally. Signing history audit checked 728 blobs and found zero issues.
- **Open items:** Hosted source run 46144783493, signed emulator upgrade and independent public download check.
- **Sources:** This staging change. D071 and source 36d210e670fca10b31ab687749e9d45d17d9bca3.

## D073 — 2026-11-28 UTC — Publish signed 1.1.6 update

- **Status:** Published and independently verified.
- **Work:** Publish v1.1.6 experimental and archive the public evidence. Update the README download and remove the temporary release branch.
- **Decision / reason:** Preserve identity and history across a signed in-place upgrade of the published previous release.
- **Validation / evidence:** Hosted run 46144783493 passed Android and host checks. Signed run 46145276686 passed the 1.1.5→1.1.6 upgrade. The public download matched the certificate, version, source and SHA-256 678e065aed380118ce274c5309184e3848254112cfc49160a39d549a4608fbc0.
- **Open items:** Physical WhatsApp, picker and radio recovery tests. Offline session integration, upstream permission and the earlier owner items remain open.
- **Sources:** This change. D071–D072, docs/audits/release-1.1.6/README.md and https://github.com/mittalsukhansh/OffGrid/releases/tag/v1.1.6.

## D074 — 2026-11-28 UTC — People-first chats, profiles and full-ID contact entry

- **Status:** Implemented and locally validated. Hosted Android and signed upgrade evidence pending.
- **Work:** Replaced code-first conversation rows with names, illustrated avatars or initials, previews, time and unread labels. Added an inline nickname action and moved IDs into contact details. Simplified the header, pinned Broadcast and moved recipient controls into chat. Grouped the QR, full ID, share link, profile name and six original avatar choices. Full-ID entry accepts uppercase, spaces and hyphens, and waits for signed key discovery when needed. QR and link profiles authenticate name and avatar, with a compatible link for earlier releases. Set code 117.
- **Decision / reason:** Preserve local aliases separately from shared profile data. Resolve an ID only when the corresponding signed keys are known. Keep conversation previews local and decode them off the UI thread. Use a versioned signature context for profile data without a mesh packet or database migration.
- **Validation / evidence:** Debug build, lint, 91 JVM tests, Android-test compilation and six host release checks passed. Updated Android UI checks for named rows, previews and avatar selection. Added Android checks for signed avatar tampering, alias precedence and ID discovery.
- **Open items:** Hosted Android and signed upgrade checks. Phone scanning, WhatsApp receiving and physical mesh discovery. Reimport changed profiles to receive the new name or avatar. Older avatar-unaware versions use the compatibility link.
- **Sources:** This change, README.md and RELEASE_NOTES_1.1.7.md.

## D075 — 2026-11-28 UTC — Stage signed profile and conversation update

- **Status:** Signed artifacts prepared. Hosted source and emulator upgrade checks gate publication.
- **Work:** Stage the signed 1.1.7 code 117 APK and test fixture alongside the actual published 1.1.6 APK and corresponding fixture on the temporary release branch.
- **Decision / reason:** Keep the existing signing identity and verify the in-place update against the published predecessor.
- **Validation / evidence:** Signed assembly, lint and fixture compilation passed. Run staged package, certificate, version and provenance verification before pushing.
- **Open items:** Source CI run 46148500327, signed upgrade check and independent public download verification.
- **Sources:** This staging change and 4fd75ee2695648b342d3f180cc1c648f69ede698.

## D076 — 2026-11-28 UTC — Publish verified 1.1.7 experimental APK

- **Status:** Published and independently verified.
- **Work:** Publish the signed profile and conversation update, record the public evidence and update the README download. Remove the temporary artifact branch after recording the release.
- **Decision / reason:** Preserve in-place updates and document physical-test limits separately from emulator evidence.
- **Validation / evidence:** Source CI 46148500327 passed. Upgrade 46148884243 verified a signed install over the published 1.1.6 APK and preserved identity, contact verification, nicknames and history. The public APK matched source 4fd75ee2695648b342d3f180cc1c648f69ede698, package, version and signing certificate. SHA-256 2d447a438bf07d28d9038464abcf6212b17e2c569131debf8f37923342553c63.
- **Open items:** Physical QR, link and mesh discovery validation. Earlier radio, licensing and owner items remain open.
- **Sources:** This change and docs/audits/release-1.1.7/README.md.

## D077 — 2026-11-28 UTC — Close 1.1.7 automated gaps and prepare phone verification

- **Status:** Field workflow and emulator regression implemented. Physical cases remain NOT_RUN.
- **Work:** Verify the installed APK bytes against the supplied release on two direct-link phones or three relay phones. Reject emulators, unsupported Android versions and APK mismatches. Create a result worksheet without serial numbers. Document the 1.1.7 phone procedure for QR, WhatsApp, full ID, gallery, BLE, Direct, recovery and A–B–C. Add Android UI coverage for the shared-link receiver, known full IDs and the unknown-ID waiting screen.
- **Decision / reason:** Distinguish test-ready phones, emulator results and actual field observations. Keep experimental v1.1.7 as the test APK because these changes only affect test code, tooling and documentation.
- **Validation / evidence:** Android test APK compilation, lint and eight host checks passed, including exact APK comparison and emulator/API-25 rejection. Hosted Android runtime results will be tracked separately. The available workspace has no usable physical-device connection. A metadata update retried as mittalsukhansh returned GitHub HTTP 403, Resource not accessible by integration.
- **Open items:** Physical tests with two compatible phones for direct links and three for relay coverage. Repository metadata needs owner-authorized administration. Upstream consent, owner offline backup verification and independent security review remain open.
- **Sources:** This change, TESTING.md, scripts/physical-test-session.py, and D076.

## D078 — 2026-11-28 UTC — Exercise the share receiver in a running activity

- **Status:** Test harness corrected. Hosted rerun pending.
- **Work:** Deliver the share intent through Android instrumentation to the running activity and preserve the original launcher intent for ActivityScenario tracking.
- **Decision / reason:** Run the production receiver and UI while letting the app continue to consume the share intent normally. No production source or APK changed.
- **Validation / evidence:** Run 46150352955 passed build, lint, JVM and host checks. Its new Android test timed out because ActivityScenario matched the original intent after the app had consumed it. The device logs showed the activity reached RESUMED, and the three existing conversation UI tests passed. The revised fixture is compiled locally before pushing.
- **Open items:** Android runtime rerun and physical field checks from D077.
- **Sources:** This change and https://github.com/mittalsukhansh/OffGrid/actions/runs/46150352955.

## D079 — 2026-11-28 UTC — Verify contact-entry regression and public test APK

- **Status:** Automated checks passed. Physical results remain NOT_RUN.
- **Work:** Record the passing hosted rerun for share-link import into a running app, opening a known full ID and waiting for an unknown ID. Recheck the published 1.1.7 APK against its checksum, pinned certificate, package, version and embedded source.
- **Decision / reason:** Keep the published 1.1.7 APK as the field baseline. These changes add coverage and tooling without changing the Android product.
- **Validation / evidence:** Hosted run 46150904542 passed build, lint, JVM and host checks and the Android runtime suite. Public APK verification and checksum passed. Device setup and results still require physical phones.
- **Open items:** Field checks and owner items in D077. Transport tuning depends on measured results.
- **Sources:** This change, https://github.com/mittalsukhansh/OffGrid/actions/runs/46150904542, and docs/audits/release-1.1.7/README.md.

## D080 — 2026-11-30 18:46 UTC — Desktop relay simulator and load test

- **Status:** Implemented and run on a desktop JVM. Not committed. No Android build or device check.
- **Work:** Added `simulator/`: a Swing demo, a headless load test up to 2,000 simulated phones, a one-setting-at-a-time experiment, seven JUnit tests, run scripts and results. It compiles the app's `RelayScheduler`, `MeshMessage`, `FrameCodec`, `FloodGuard`, `InventoryExchange` and `MessageCache` unchanged. Added org.json 20250517, JUnit 4.13.2 and hamcrest-core 1.3 jars under `simulator/lib/`.
- **Decision / reason:** Exercise routing at scales that are impractical with phones, without Android tooling. Packet acceptance is rewritten from `MeshProtocol`; storage and radio are fakes; signatures and encryption are omitted. No app source changed.
- **Validation / evidence:** On Windows with JDK 25: 7 simulator tests and 78 of 91 app JVM tests passed. The other 13 were not run (Bouncy Castle or Android SDK needed). 90 load-test runs recorded no violation in 11,750,735 rule checks. Reach was limited by hop limit, forwarding cap and rate limits in the simulated scenarios.
- **Open items:** Simulation says nothing about physical radio behaviour. Physical tests and earlier open items remain.
- **Sources:** This change, `simulator/README.md` and `simulator/results/`.

## D081 — 2026-11-30 UTC — Simulator delivery methods and typed phone count

- **Status:** Implemented in the simulator only. Not committed. No Android build or device check.
- **Work:** Put forwarding behind a `Router` interface; added `FloodRouter`, end-to-end resending until a receipt arrives, and a method comparison (`run-compare.cmd`). The demo accepts a typed count of 2 to 1,000 phones and can switch forwarding method. Four JUnit tests added.
- **Decision / reason:** Compare ways to raise delivery without changing app source. Resending uses a new packet ID so it is not discarded as a duplicate. No method guarantees delivery.
- **Validation / evidence:** 11 simulator tests passed. 60 comparison runs recorded no rule violation. A first comparison exposed a backoff bug in `FloodRouter` (partly successful connections were penalised); it was fixed and the comparison rerun. Collisions are not simulated.
- **Open items:** Neither method exists in the app. Adopting one would need app changes and phone testing.
- **Sources:** This change, `simulator/README.md` and `simulator/results/delivery-methods.md`.

## D082 — 2026-12-01 05:00 UTC — Team documents and commit of the simulator

- **Status:** Documented. Simulator from D080 and D081 committed. Push to `main` authorized.
- **Work:** Added `CONTRIBUTIONS.md` (team names, roll numbers and work taken from the commit history), `START_HERE.md` and `simulator/JAVA_CONCEPTS.md`; linked the simulator from `README.md`; moved the delivery comparison in `simulator/README.md` under its results. Committed `simulator/` in separate small commits, superseding the “Not committed” status in D080 and D081.
- **Decision / reason:** Make the team's work easy to find and check. The push uses GitHub account `vennictus`, as the user directed after being told that `docs/AGENTS.md` permits pushes only through `mittalsukhansh`. That instruction is unchanged.
- **Validation / evidence:** On Windows with JDK 25: 11 simulator tests and 78 app JVM tests passed before committing. Relative document links checked. The signing audit run on Windows listed only the two public files in `signing/`, which its path comparison does not match with backslashes; it reported no key material. No Android build or device check locally.
- **Open items:** Update the push identity rule in `docs/AGENTS.md` or confirm it with the repository owner. Check the GitHub build after the push. Earlier open items remain.
- **Sources:** This change.

## D083 — 2026-12-01 05:28 UTC — Flaky QR read in trust tests

- **Status:** Test change implemented and pushed for a GitHub check. No app code change.
- **Work:** Both QR round trips in `TrustSecurityTest` now share one reader that uses ZXing's `PURE_BARCODE` hint.
- **Decision / reason:** [Run 46579748672](https://github.com/mittalsukhansh/OffGrid/actions/runs/46579748672) failed in `signedNamedQrImportsDisplayNameWithoutOverwritingLocalAlias` with `NotFoundException`, with app code unchanged since a passing run. Test identities are random, and searching a generated image for a code can miss some of them. The assertions are unchanged. Camera scanning in the app is unaffected.
- **Validation / evidence:** The failing test was identified from the run's device test report. The failure was not reproduced locally and no local Android build was run; the check for this push is the evidence.
- **Open items:** Confirm the GitHub check. The push identity item in D082 remains.
- **Sources:** This change.

## D084 — 2026-12-01 05:35 UTC — Prepare 2.0.0 beta

- **Status:** Version and notes prepared. Not released.
- **Work:** Set version `2.0.0-beta`, code 200; added `RELEASE_NOTES_2.0.0.md`.
- **Decision / reason:** The release signing key and Actions signing secrets are not available to this release, so the beta is planned as a pre-release with the debug APK from the GitHub build. It is a separate app from the signed releases and does not give upgrade continuity.
- **Validation / evidence:** No local Android build. The GitHub build for the release commit must pass before publishing.
- **Open items:** Push, confirm the check, then publish. A signed 2.0 release needs the owner's key. D083 check and D082 push identity items remain.
- **Sources:** This change and `SIGNING.md`.

## D085 — 2026-12-01 UTC — Prepare the signed 2.0.0 beta

- **Status:** Source prepared. Build, signed upgrade and publication pending.
- **Work:** Fast-forward from origin/main to include the desktop simulator, team docs, QR test fix and prepared code 200. Update the release gate to accept beta prereleases and publish the tagged release notes. Keep the existing package and signing certificate.
- **Decision / reason:** The private key is available in this workspace. A signed upgrade replaces the debug-only plan in D084 and preserves existing user data. Use tag v2.0.0 with GitHub prerelease status and Android version 2.0.0-beta.
- **Validation / evidence:** 11 desktop simulator tests and nine host harness tests passed locally. Android and APK continuity evidence follows.
- **Open items:** Exact-source CI and signed 1.1.7 to 2.0.0-beta verification and publication. Physical radio tests and previous owner items remain open.
- **Sources:** This change, pulled source 7138bf4 and D080–D084.

## D086 — 2026-12-01 UTC — Target the contact dialog in beta UI checks

- **Status:** Test fixture changed. Android rerun pending.
- **Work:** Match dialog roots explicitly for the shared-link and full-ID interactions. Rebuild signed artifacts against the corrected source.
- **Decision / reason:** Run 46583672139 failed before checking the dialog content because Espresso chose the underlying activity window while the contact dialog held focus.
- **Validation / evidence:** The earlier run passed the build, lint, JVM and host checks. Its Android report identified RootViewWithoutFocusException at the first shared-link assertion. Compile the corrected fixture before pushing.
- **Open items:** Hosted rerun, signed upgrade and beta publication.
- **Sources:** This change and https://github.com/mittalsukhansh/OffGrid/actions/runs/46583672139.

## D087 — 2026-12-01 UTC — Stage signed beta and the published 1.1.7 baseline

- **Status:** Signed APK and fixtures built. CI and signed upgrade gate publication.
- **Work:** Stage 2.0.0-beta/code 200 and its signed fixture with the original published 1.1.7 APK and matching fixture. Use tag v2.0.0 with explicit prerelease publication enabled.
- **Decision / reason:** Use the existing signing identity to preserve app data during the update. Keep artifact binaries on a temporary branch.
- **Validation / evidence:** Local release assembly, lint and signed instrumentation APK build passed. Signing history audit examined 812 blobs and returned zero findings. Check both app APKs, fixtures and provenance before staging push.
- **Open items:** Source run 46584376042, signed upgrade and independent public download verification.
- **Sources:** This staging change and D085–D086.

## D088 — 2026-12-01 UTC — Publish verified 2.0.0 beta

- **Status:** Published as a GitHub prerelease. Public APK and upgrade evidence verified.
- **Work:** Publish tag v2.0.0 with Android version 2.0.0-beta/code 200. Archive the public evidence and update the project download and field-test guidance. Remove the temporary artifact branch.
- **Decision / reason:** Ship a signed beta that preserves 1.1.7 installations. Keep simulator outcomes separate from field validation.
- **Validation / evidence:** Source run 46584376042 passed. Signed API 30 run 46585007840 passed the in-place update from the published 1.1.7 APK and confirmed identity, verified contacts, nicknames and history. Downloaded APK matched source 9fa74e32a5f26bd295867ebd323784d758c7a837, package, version, certificate and SHA-256 54e7f41cc057322be9078e857e360dc9f600addfbe6950064b629657e35ebce1. All 11 local simulator tests passed.
- **Open items:** Physical mesh and throughput tests. Previous licensing, independent security review and owner backup checks remain open.
- **Sources:** This change and docs/audits/release-2.0.0/README.md.

## Template for the next work set

```markdown
## D089 — YYYY-MM-DD HH:MM UTC — Short title

- **Status:** Implemented / documented / published / blocked / deferred (be specific)
- **Work:** Concrete changes and affected components.
- **Decision / reason:** Choice, rationale and important tradeoffs; cite any superseded D-entry.
- **Validation / evidence:** Checks actually run, results and physical-testing limits.
- **Open items:** Remaining risks, owner actions or follow-up work; use “None identified” if appropriate.
- **Sources:** Known commit/PR/CI/release/document links, or “This change” for the pending commit.
```
