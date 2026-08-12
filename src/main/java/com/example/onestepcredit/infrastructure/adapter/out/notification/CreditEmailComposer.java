package com.example.onestepcredit.infrastructure.adapter.out.notification;

import com.example.onestepcredit.domain.model.Credit;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Component
public class CreditEmailComposer {
    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");
    private static final Locale ES_CO = Locale.forLanguageTag("es-CO");

    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'a las' hh:mm a", ES_CO).withZone(BOGOTA);

    public String subject(Credit credit) {
        return "Nuevo credito registrado - %s - %s".formatted(
                credit.clientName(), money(credit.amount()));
    }

    public String textBody(Credit credit) {
        return """
                NUEVO CREDITO REGISTRADO

                Cliente:            %s
                Valor del credito:  %s
                Comercial:          %s
                Fecha de registro:  %s

                ---------------------------------------------
                Detalle adicional

                Cedula / ID:        %s
                Tasa de interes:    %s %% mensual
                Plazo:              %d meses
                Cuota mensual:      %s
                Total a pagar:      %s
                Identificador:      %s

                ---------------------------------------------
                Mensaje automatico de OneStep Credit.
                No responda a este correo.
                """.formatted(
                credit.clientName(),
                money(credit.amount()),
                credit.commercialName(),
                DATE_TIME.format(credit.createdAt()),
                credit.clientDocument(),
                credit.interestRate().toPlainString(),
                credit.termMonths(),
                money(credit.monthlyPayment()),
                money(credit.totalPayment()),
                credit.id()
        );
    }

    public String htmlBody(Credit credit) {
        return """
                <!DOCTYPE html>
                <html lang="es">
                <head><meta charset="UTF-8"></head>
                <body style="margin:0;padding:24px;background:#f9fafb;
                             font-family:Arial,Helvetica,sans-serif;color:#101828;">
                  <table role="presentation" width="100%%" cellpadding="0" cellspacing="0"
                         style="max-width:560px;margin:0 auto;background:#ffffff;
                                border:1px solid #e4e7ec;border-radius:12px;overflow:hidden;">
                    <tr>
                      <td style="background:#0B7A4B;padding:24px;">
                        <div style="color:#ffffff;font-size:12px;letter-spacing:1px;">
                          ONESTEP CREDIT
                        </div>
                        <div style="color:#ffffff;font-size:22px;font-weight:bold;padding-top:4px;">
                          Nuevo credito registrado
                        </div>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:24px;">
                        <div style="font-size:13px;color:#475467;">Valor del credito</div>
                        <div style="font-size:30px;font-weight:bold;color:#0B7A4B;padding:4px 0 20px;">
                          %s
                        </div>
                        <table role="presentation" width="100%%" cellpadding="0" cellspacing="0"
                               style="font-size:14px;border-collapse:collapse;">
                          %s
                          %s
                          %s
                          %s
                          %s
                          %s
                          %s
                        </table>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:16px 24px;background:#f2f4f7;font-size:12px;color:#667085;">
                        Mensaje automatico de OneStep Credit. No responda a este correo.<br>
                        Identificador del credito: %s
                      </td>
                    </tr>
                  </table>
                </body>
                </html>
                """.formatted(
                escape(money(credit.amount())),
                row("Cliente", credit.clientName()),
                row("Cedula / ID", credit.clientDocument()),
                row("Comercial", credit.commercialName()),
                row("Fecha de registro", DATE_TIME.format(credit.createdAt())),
                row("Tasa de interes", credit.interestRate().toPlainString() + " % mensual"),
                row("Plazo", credit.termMonths() + " meses"),
                row("Cuota mensual", money(credit.monthlyPayment())),
                escape(credit.id().toString())
        );
    }

    private String row(String label, String value) {
        return """
                <tr>
                  <td style="padding:8px 0;color:#475467;border-bottom:1px solid #f2f4f7;">%s</td>
                  <td style="padding:8px 0;text-align:right;font-weight:bold;
                             border-bottom:1px solid #f2f4f7;">%s</td>
                </tr>
                """.formatted(escape(label), escape(value));
    }

    private String money(BigDecimal value) {
        return "$ " + String.format(ES_CO, "%,.2f", value);
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
