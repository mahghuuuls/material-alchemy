package com.mahghuuuls.materialalchemy.network;

import java.util.concurrent.ThreadLocalRandom;

/** A ticket belongs to one window and expires when its quote changes or is used. */
public final class PreviewTicket {
    private long value = ThreadLocalRandom.current().nextLong();
    public long renew() { return ++value; }
    public boolean consume(long received) {
        if (value != received) return false;
        renew();
        return true;
    }
}
