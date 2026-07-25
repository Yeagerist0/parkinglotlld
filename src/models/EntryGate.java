package models;

public class EntryGate {
    private final int gateId;
    private final String gateName;

    private EntryGate(int gateId, String gateName) {
        if (gateId <= 0 || gateName == null || gateName.isBlank()) {
            throw new IllegalArgumentException("gateId must be positive and gateName must not be blank");
        }
        this.gateId   = gateId;
        this.gateName = gateName.trim();
    }

    public static EntryGate create(int gateId, String gateName) {
        return new EntryGate(gateId, gateName);
    }

    public int    getGateId()   { return gateId; }
    public String getGateName() { return gateName; }

    @Override
    public String toString() { return "Gate[" + gateId + ":" + gateName + "]"; }
}
