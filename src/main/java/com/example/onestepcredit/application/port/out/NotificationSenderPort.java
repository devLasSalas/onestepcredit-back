package com.example.onestepcredit.application.port.out;

import com.example.onestepcredit.domain.model.Credit;

public interface NotificationSenderPort {
    void send(Credit credit, String recipient);
}
