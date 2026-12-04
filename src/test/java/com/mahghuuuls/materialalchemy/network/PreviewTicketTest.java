package com.mahghuuuls.materialalchemy.network;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PreviewTicketTest {
    @Test void staleAndRepeatedConfirmationsCannotConsumeTheCurrentTicket() {
        PreviewTicket ticket = new PreviewTicket();
        long stale = ticket.renew();
        long current = ticket.renew();
        assertFalse(ticket.consume(stale));
        assertTrue(ticket.consume(current));
        assertFalse(ticket.consume(current));
        assertTrue(ticket.consume(ticket.renew()));
    }
}
