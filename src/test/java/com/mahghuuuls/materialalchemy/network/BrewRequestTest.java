package com.mahghuuuls.materialalchemy.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BrewRequestTest {
    @Test void readsExactlyOneWindowSelection() {
        ByteBuf frame = Unpooled.buffer();
        new BrewChannel.Request(8, 23L, "party:fire_resistance", 0).toBytes(frame);
        BrewChannel.Request decoded = new BrewChannel.Request();
        decoded.fromBytes(frame);
        assertEquals(8, decoded.window);
        assertEquals(23L, decoded.ticket);
        assertEquals("party:fire_resistance", decoded.id);
        assertEquals(0, decoded.action);
        assertFalse(frame.isReadable());
    }

    @Test void rejectsIncompleteOrOverlongFrames() {
        ByteBuf frame = Unpooled.buffer();
        new BrewChannel.Request(8, 23L, "party:test", 1).toBytes(frame);
        assertThrows(IllegalArgumentException.class, () -> new BrewChannel.Request().fromBytes(frame.slice(0, 12)));
        assertThrows(IllegalArgumentException.class, () -> new BrewChannel.Request().fromBytes(frame.slice(0, 15)));
        frame.writeByte(0);
        assertThrows(IllegalArgumentException.class, () -> new BrewChannel.Request().fromBytes(frame.duplicate()));
        assertThrows(IllegalArgumentException.class, () -> new BrewChannel.Request().fromBytes(Unpooled.wrappedBuffer(new byte[521])));
    }
}
