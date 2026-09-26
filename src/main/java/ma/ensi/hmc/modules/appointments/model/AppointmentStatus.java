package ma.ensi.hmc.modules.appointments.model;

public enum AppointmentStatus {
    PENDING,
    TRIAGE_PENDING,
    WAITING_RECEPTION,
    CONFIRMED,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED,
    REJECTED,
    NO_SHOW,
    TRANSFER_REQUIRED,
    WAITLIST
}