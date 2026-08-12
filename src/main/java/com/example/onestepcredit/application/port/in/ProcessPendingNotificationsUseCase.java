package com.example.onestepcredit.application.port.in;

public interface ProcessPendingNotificationsUseCase {
    DispatchResult processPending();

    record DispatchResult(int processed, int sent, int failed) {
        public static DispatchResult empty() {
            return new DispatchResult(0, 0, 0);
        }

        public boolean isEmpty() {
            return processed == 0;
        }
    }
}
