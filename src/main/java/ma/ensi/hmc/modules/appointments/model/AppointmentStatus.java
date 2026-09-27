package ma.ensi.hmc.modules.appointments.model;

public enum AppointmentStatus {
    PENDING,
    TRIAGE_PENDING,
    WAITING_RECEPTION,
    CONFIRMED,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED,
    NO_SHOW,
    REJECTED,
    TRANSFER_REQUIRED,
    WAITLIST
}
