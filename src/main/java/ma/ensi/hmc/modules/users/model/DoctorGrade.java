package ma.ensi.hmc.modules.users.model;

public enum DoctorGrade {
    INTERNE,
    RESIDENT,
    PROF_ASSISTANT,
    PROF_AGREGE,
    CHEF_DE_SERVICE;

    public String getLabel() {
        return name().replace('_', ' ');
    }

    public static DoctorGrade fromLabel(String label) {
        return valueOf(label.trim().toUpperCase().replace(' ', '_'));
    }
}
