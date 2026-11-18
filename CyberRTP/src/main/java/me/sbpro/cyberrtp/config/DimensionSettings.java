package me.sbpro.cyberrtp.config;

public final class DimensionSettings {
    private boolean enabled;
    private final String worldName;
    private int minX;
    private int maxX;
    private int minZ;
    private int maxZ;
    private int minY;
    private int maxY;

    public DimensionSettings(boolean enabled, String worldName, int minX, int maxX, int minZ, int maxZ, int minY, int maxY) {
        this.enabled = enabled;
        this.worldName = worldName;
        this.minX = minX;
        this.maxX = maxX;
        this.minZ = minZ;
        this.maxZ = maxZ;
        this.minY = minY;
        this.maxY = maxY;
    }

    public boolean enabled() {
        return enabled;
    }

    public void enabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String worldName() {
        return worldName;
    }

    public int minX() {
        return minX;
    }

    public int maxX() {
        return maxX;
    }

    public int minZ() {
        return minZ;
    }

    public int maxZ() {
        return maxZ;
    }

    public int minY() {
        return minY;
    }

    public int maxY() {
        return maxY;
    }

    public int value(AdminSetting setting) {
        return switch (setting) {
            case MIN_X -> minX;
            case MAX_X -> maxX;
            case MIN_Z -> minZ;
            case MAX_Z -> maxZ;
            case MIN_Y -> minY;
            case MAX_Y -> maxY;
        };
    }

    public void value(AdminSetting setting, int value) {
        switch (setting) {
            case MIN_X -> minX = value;
            case MAX_X -> maxX = value;
            case MIN_Z -> minZ = value;
            case MAX_Z -> maxZ = value;
            case MIN_Y -> minY = value;
            case MAX_Y -> maxY = value;
        }
    }
}
