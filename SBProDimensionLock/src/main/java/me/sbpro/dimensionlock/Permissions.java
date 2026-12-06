package me.sbpro.dimensionlock;

/** Permission nodes (declared in plugin.yml). */
public final class Permissions {

    private Permissions() {}

    /** /dimensions admin (menu), lock, unlock, bossbars. */
    public static final String ADMIN = "dimensionlock.admin";
    /** Enter locked dimensions. Not given to ops by default, so admins see the lock too. */
    public static final String BYPASS = "dimensionlock.bypass";
}
