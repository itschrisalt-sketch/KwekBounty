package xyz.kweknation.bounty;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class Bounty {
    private final UUID target;
    private final Map<UUID, Long> contributions = new LinkedHashMap<>();

    public Bounty(UUID target) {
        this.target = target;
    }

    public UUID target() {
        return target;
    }

    public void add(UUID placer, long amount) {
        contributions.merge(placer, amount, Long::sum);
    }

    public long total() {
        long sum = 0;
        for (long v : contributions.values()) sum += v;
        return sum;
    }

    public int contributors() {
        return contributions.size();
    }

    public Map.Entry<UUID, Long> top() {
        Map.Entry<UUID, Long> best = null;
        for (Map.Entry<UUID, Long> e : contributions.entrySet()) {
            if (best == null || e.getValue() > best.getValue()) best = e;
        }
        return best;
    }

    public Map<UUID, Long> contributions() {
        return Collections.unmodifiableMap(contributions);
    }
}
