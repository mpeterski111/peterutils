package com.peter.peterutils.general.partykick;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class PartyKickChecks {
    private static final String DIVIDER = "-----------------------------------------------------";
    private static final String ROSTER = DIVIDER + "\nParty Members (3)\nParty Leader: [MVP+] Leader ●"
        + "\nParty Members: Me ● [VIP] Target ●\n" + DIVIDER;
    private static final String JOIN = "[VIP] Target joined the party.";
    private static final String RATE_LIMIT = "Woah slow down, you're doing that too fast!";

    public static void main(String[] args) {
        directJoins();
        entryScan();
        explicitScan();
        timeoutAndRateLimit();
        cancelledCommands();
        disabledModule();
        System.out.println("Party Kick regression checks passed.");
    }

    private static void directJoins() {
        var fixture = new Fixture();
        fixture.advance(2_000);
        fixture.chat("Target joined the lobby!");
        fixture.chat("Visitor joined the party.");
        fixture.list = Map.of("visitor", "Edited", "target", "Reason");
        fixture.chat("Visitor joined the party.");
        fixture.advance(2_000);
        fixture.expect();

        fixture.chat(JOIN);
        fixture.chat("target has joined the party!");
        fixture.advance(1);
        fixture.expect("pc Kicking Target for Reason");
        fixture.advance(29);
        fixture.expect("pc Kicking Target for Reason");
        fixture.advance(1);
        fixture.chat(JOIN);
        fixture.advance(2_000);
        fixture.expect("pc Kicking Target for Reason", "pc !k Target");

        fixture.chat("Target has been removed from the party.");
        fixture.chat(JOIN);
        fixture.advance(60);
        fixture.expect("pc Kicking Target for Reason", "pc !k Target", "pc Kicking Target for Reason", "pc !k Target");
    }

    private static void entryScan() {
        var fixture = new Fixture();
        fixture.chat("You have joined [MVP+] Leader's party!");
        fixture.advance(29);
        fixture.expect();
        fixture.advance(1);
        fixture.expect("party list");
        require(!fixture.chat(ROSTER), "entry roster should be hidden");
        fixture.chat("You have joined Leader's party!");
        fixture.chat(JOIN);
        fixture.advance(2_000);
        fixture.expect("party list", "pc Kicking Target for Reason", "pc !k Target");

        var noEntries = new Fixture();
        noEntries.list = Map.of();
        noEntries.chat("You have joined the party.");
        noEntries.advance(30);
        noEntries.list = Map.of("target", "Reason");
        noEntries.advance(2_000);
        noEntries.expect();
    }

    private static void explicitScan() {
        var fixture = new Fixture();
        require(fixture.chat(ROSTER), "unsolicited roster should remain visible");
        fixture.advance(1);
        fixture.expect();
        fixture.session.requestScan();
        fixture.advance(1);
        require(fixture.chat(ROSTER), "manual roster should remain visible");
        fixture.advance(100);
        fixture.expect("party list", "pc Kicking Target for Reason", "pc !k Target");
    }

    private static void timeoutAndRateLimit() {
        var fixture = new Fixture();
        fixture.chat("You have joined Leader's party!");
        fixture.advance(30);
        fixture.chat(RATE_LIMIT);
        fixture.advance(2_000);
        require(fixture.chat(ROSTER), "late roster should remain visible");
        fixture.expect("party list");

        fixture.chat(JOIN);
        fixture.advance(1);
        fixture.chat(RATE_LIMIT);
        fixture.advance(59);
        fixture.expect("party list", "pc Kicking Target for Reason");
        fixture.advance(1);
        fixture.chat(RATE_LIMIT);
        fixture.advance(2_000);
        fixture.expect("party list", "pc Kicking Target for Reason", "pc !k Target");
    }

    private static void cancelledCommands() {
        var fixture = new Fixture();
        fixture.chat("You have joined Leader's party!");
        fixture.advance(30);
        fixture.chat("Target left the party.");
        fixture.chat(ROSTER);
        fixture.advance(100);
        fixture.expect("party list");

        fixture.chat(JOIN);
        fixture.advance(1);
        fixture.chat("Target left the party.");
        fixture.advance(100);
        fixture.expect("party list", "pc Kicking Target for Reason");

        fixture.chat(JOIN);
        fixture.chat("The party was disbanded because all invites expired and the party was empty.");
        fixture.advance(100);
        fixture.expect("party list", "pc Kicking Target for Reason");
    }

    private static void disabledModule() {
        var fixture = new Fixture();
        fixture.chat(JOIN);
        fixture.advance(1);
        fixture.session.setEnabled(false);
        fixture.session.requestScan();
        fixture.chat("You have joined Leader's party!");
        fixture.chat(JOIN);
        fixture.advance(100);
        fixture.session.setEnabled(true);
        fixture.advance(100);
        fixture.expect("pc Kicking Target for Reason");

        fixture.chat("Target left the party.");
        fixture.chat(JOIN);
        fixture.advance(100);
        fixture.expect("pc Kicking Target for Reason", "pc Kicking Target for Reason", "pc !k Target");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class Fixture {
        final PartyKickSession session = new PartyKickSession();
        final List<String> commands = new ArrayList<>();
        Map<String, String> list = Map.of("target", "Reason", "me", "Self");

        boolean chat(String message) {
            return session.allowMessage(message, "Me", list);
        }

        void advance(int ticks) {
            for (int i = 0; i < ticks; i++) session.tick(list, commands::add);
        }

        void expect(String... expected) {
            require(commands.equals(List.of(expected)), "Expected " + List.of(expected) + " but got " + commands);
        }
    }
}
