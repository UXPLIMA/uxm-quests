package com.uxplima.quests.adapter.outbound.store;

import java.util.Objects;
import java.util.function.Consumer;

import com.uxplima.uxmlib.common.Log;
import com.uxplima.uxmlib.storage.sync.DataSynchronizer;

final class Notices {

    private final DataSynchronizer sync;
    private final String channel;
    private final Log log;

    Notices(DataSynchronizer sync, String channel, Log log, Consumer<String> heard) {
        this.sync = Objects.requireNonNull(sync, "sync");
        this.channel = Objects.requireNonNull(channel, "channel");
        this.log = Objects.requireNonNull(log, "log");
        sync.subscribe(channel, Objects.requireNonNull(heard, "heard"));
    }

    void tell(String message) {
        try {
            sync.publish(channel, message);
        } catch (RuntimeException notTold) {
            log.warn("Cannot tell the network that {} changed on {}: {}", message, channel, notTold.toString());
        }
    }
}
