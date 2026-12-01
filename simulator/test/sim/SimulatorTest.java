package sim;

import static org.junit.Assert.*;

import org.junit.Test;

public class SimulatorTest {
    /** A, B and C in a line: A and C are too far apart to talk directly. */
    private static SimNetwork line(int phones, SimSettings settings) {
        SimNetwork network = new SimNetwork(settings, 1);
        for (int i = 0; i < phones; i++) network.addNode(i * 150, 0);
        network.run(10_000);
        return network;
    }

    private static void assertNoViolations(SimNetwork network) {
        assertEquals(
                network.invariants.violations().toString(),
                0,
                network.invariants.totalViolations());
    }

    @Test
    public void relayCarriesMessageAndReceipt() {
        SimNetwork network = line(3, new SimSettings());
        TrackedMessage message =
                network.sendPrivate(network.nodes().get(0), network.nodes().get(2), 7);
        network.run(60_000);
        assertTrue(message.delivered());
        assertEquals(2, message.maxHops);
        assertTrue(message.receiptAt >= message.deliveredAt.get(2));
        assertNoViolations(network);
    }

    @Test
    public void messageWaitsUntilRelayReturns() {
        SimNetwork network = line(3, new SimSettings());
        SimNode relay = network.nodes().get(1);
        network.setOnline(relay, false);
        TrackedMessage message =
                network.sendPrivate(network.nodes().get(0), network.nodes().get(2), 7);
        network.run(60_000);
        assertFalse(message.delivered());
        network.setOnline(relay, true);
        network.run(60_000);
        assertTrue(message.delivered());
        assertNoViolations(network);
    }

    @Test
    public void messageExpiresIfRelayReturnsTooLate() {
        SimNetwork network = line(3, new SimSettings());
        SimNode relay = network.nodes().get(1);
        network.setOnline(relay, false);
        TrackedMessage message =
                network.sendPrivate(network.nodes().get(0), network.nodes().get(2), 7);
        network.run(11 * 60_000);
        network.setOnline(relay, true);
        network.run(60_000);
        assertFalse(message.delivered());
        assertNoViolations(network);
    }

    @Test
    public void hopLimitStopsBroadcast() {
        SimNetwork network = line(6, new SimSettings());
        TrackedMessage message = network.broadcast(network.nodes().get(0), 3);
        network.run(120_000);
        assertEquals(java.util.Set.of(1, 2, 3), message.deliveredAt.keySet());
        assertEquals(3, message.maxHops);
        assertNoViolations(network);
    }

    @Test
    public void totalPacketLossDeliversNothingAndKeepsLimits() {
        SimSettings settings = new SimSettings();
        settings.loss = 1.0;
        SimNetwork network = line(3, settings);
        TrackedMessage message =
                network.sendPrivate(network.nodes().get(0), network.nodes().get(2), 7);
        network.run(5 * 60_000);
        assertFalse(message.delivered());
        assertEquals(0, network.packetTransfers);
        assertTrue(network.failedSessions > 0);
        assertNoViolations(network);
    }

    @Test
    public void movingIntoRangeDelivers() {
        SimNetwork network = new SimNetwork(new SimSettings(), 3);
        SimNode a = network.addNode(0, 0);
        SimNode b = network.addNode(1000, 0);
        network.run(10_000);
        TrackedMessage message = network.sendPrivate(a, b, 7);
        network.run(30_000);
        assertFalse(message.delivered());
        network.move(b, 100, 0);
        network.run(30_000);
        assertTrue(message.delivered());
        assertNoViolations(network);
    }

    @Test
    public void resendDeliversAfterTheFirstCopyExpired() {
        SimSettings settings = new SimSettings();
        settings.resend = true;
        SimNetwork network = line(3, settings);
        SimNode relay = network.nodes().get(1);
        network.setOnline(relay, false);
        TrackedMessage message =
                network.sendPrivate(network.nodes().get(0), network.nodes().get(2), 7);
        network.run(11 * 60_000);
        network.setOnline(relay, true);
        network.run(6 * 60_000);
        assertTrue(message.delivered());
        assertTrue(message.receiptAt >= 0);
        assertTrue(message.attempts.size() > 1);
        int sent = message.attempts.size();
        network.run(20 * 60_000);
        assertEquals("No more resends after the receipt", sent, message.attempts.size());
        assertEquals(java.util.Set.of(2), message.deliveredAt.keySet());
        assertNoViolations(network);
    }

    @Test
    public void resendCannotCrossAGapAndEventuallyGivesUp() {
        SimSettings settings = new SimSettings();
        settings.resend = true;
        settings.relay = SimSettings.Relay.FLOODING;
        SimNetwork network = line(3, settings);
        network.setOnline(network.nodes().get(1), false);
        TrackedMessage message =
                network.sendPrivate(network.nodes().get(0), network.nodes().get(2), 7);
        network.run(60 * 60_000);
        assertFalse(message.delivered());
        int sent = message.attempts.size();
        network.run(30 * 60_000);
        assertEquals(sent, message.attempts.size());
        assertNoViolations(network);
    }

    @Test
    public void floodingDeliversThroughLossWithinRadioLimits() {
        SimSettings settings = new SimSettings();
        settings.relay = SimSettings.Relay.FLOODING;
        settings.resend = true;
        settings.loss = 0.4;
        SimNetwork network = line(5, settings);
        TrackedMessage message =
                network.sendPrivate(network.nodes().get(0), network.nodes().get(4), 7);
        network.run(10 * 60_000);
        assertTrue(message.delivered());
        assertEquals(4, message.maxHops);
        assertTrue(message.receiptAt >= 0);
        assertNoViolations(network);
    }

    @Test
    public void longerHopLimitAlsoAppliesToReceiptsWhenResending() {
        SimSettings settings = new SimSettings();
        settings.resend = true;
        SimNetwork network = line(11, settings);
        TrackedMessage message =
                network.sendPrivate(network.nodes().get(0), network.nodes().get(10), 12);
        network.run(5 * 60_000);
        assertEquals(10, message.maxHops);
        assertTrue(message.receiptAt >= 0);
        assertNoViolations(network);
    }

    @Test
    public void sameSeedGivesSameResult() {
        LoadTest.Scenario scenario = new LoadTest.Scenario("repeat", "check", 60);
        scenario.loss = 0.2;
        scenario.churn = 0.2;
        LoadTest.Result first = LoadTest.run(scenario, 42);
        LoadTest.Result second = LoadTest.run(scenario, 42);
        assertEquals(first.transfers, second.transfers);
        assertEquals(first.broadcastReachable, second.broadcastReachable, 0);
        assertEquals(first.privateDelivered, second.privateDelivered, 0);
        assertEquals(first.medianDelaySeconds, second.medianDelaySeconds, 0);
    }
}
