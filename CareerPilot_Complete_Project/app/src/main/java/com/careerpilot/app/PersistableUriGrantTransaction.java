package com.careerpilot.app;

import java.util.ArrayList;
import java.util.List;

/** Acquires persisted screenshot URI grants atomically from the importer's perspective. */
final class PersistableUriGrantTransaction {
    interface GrantOps<T> {
        void take(T item) throws Exception;
        void release(T item) throws Exception;
    }

    private PersistableUriGrantTransaction() { }

    static <T> void acquireAll(Iterable<T> items, GrantOps<T> ops) throws Exception {
        List<T> acquired = new ArrayList<>();
        try {
            for (T item : items) {
                ops.take(item);
                acquired.add(item);
            }
        } catch (Exception failure) {
            for (int i = acquired.size() - 1; i >= 0; i--) {
                try {
                    ops.release(acquired.get(i));
                } catch (Exception ignored) {
                    // Preserve the original acquisition failure; cleanup is best effort.
                }
            }
            throw failure;
        }
    }
}
