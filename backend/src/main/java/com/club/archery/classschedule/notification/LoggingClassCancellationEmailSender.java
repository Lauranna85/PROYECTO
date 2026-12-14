package com.club.archery.classschedule.notification;

import com.club.archery.common.application.UserVisibleEnumFormatter;
import java.time.format.DateTimeFormatter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LoggingClassCancellationEmailSender implements ClassCancellationEmailSender {

    private static final Logger LOGGER = LoggerFactory.getLogger(LoggingClassCancellationEmailSender.class);
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Override
    public void sendCancellationNotice(ClassCancellationEmailCommand command) {
        LOGGER.info(
                "Class cancellation notice recorded in logs only; real email delivery is not configured yet. to={} subject={} body={}",
                command.recipientEmail(),
                buildSubject(command),
                buildBody(command)
        );
    }

    private String buildSubject(ClassCancellationEmailCommand command) {
        return "Clase cancelada: " + command.classDate().format(DATE_FORMATTER)
                + " · turno de " + UserVisibleEnumFormatter.formatTimeSlot(command.timeSlot());
    }

    private String buildBody(ClassCancellationEmailCommand command) {
        return "Hola " + command.recipientName() + ",\n\n"
                + "La clase confirmada del " + command.classDate().format(DATE_FORMATTER)
                + " en turno de " + UserVisibleEnumFormatter.formatTimeSlot(command.timeSlot())
                + " ha sido cancelada por " + command.cancelledByName() + ".\n\n"
                + "Configuración: " + formatBowType(command.bowType()) + " / " + formatBowCategory(command.bowCategory()) + "\n"
                + "Motivo: " + command.cancellationReason() + "\n"
                + (command.notes() == null || command.notes().isBlank() ? "" : "Notas originales: " + command.notes() + "\n")
                + "\nSentimos las molestias.";
    }

    private String formatBowType(String bowType) {
        return switch (bowType) {
            case "RECURVE" -> "Recurvo";
            case "TRADITIONAL" -> "Tradicional";
            case "COMPOUND" -> "Compuesto";
            default -> bowType;
        };
    }

    private String formatBowCategory(String bowCategory) {
        return switch (bowCategory) {
            case "OLYMPIC" -> "Olímpico";
            case "BAREBOW" -> "Arco desnudo";
            case "COMPOUND" -> "Compuesto";
            default -> bowCategory;
        };
    }
}
