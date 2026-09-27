package ma.ensi.hmc.modules.infrastructure.model;

public enum UrgencyRoomName {
    SALLE_D_URGENCE("Salle d'urgence"),
    BLOC_OPERATOIRE("Bloc Operatoire"),
    REANIMATION("Reanimation"),
    SALLE_DE_SURVEILLANCE("Salle de Surveillance");

    private final String label;

    UrgencyRoomName(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static UrgencyRoomName fromLabel(String label) {
        if (label == null) {
            throw new IllegalArgumentException("Urgency room name is required");
        }
        String trimmed = label.trim();
        for (UrgencyRoomName value : values()) {
            if (value.label.equalsIgnoreCase(trimmed)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Invalid urgency room name: " + label);
    }
}
