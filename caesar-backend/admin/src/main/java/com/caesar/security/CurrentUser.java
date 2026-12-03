package com.caesar.security;

public final class CurrentUser {
    private static final ThreadLocal<Identity> HOLDER = new ThreadLocal<>();

    private CurrentUser() { }

    public static void set(Identity identity) { HOLDER.set(identity); }
    public static Identity get() { return HOLDER.get(); }
    public static void clear() { HOLDER.remove(); }

    public static final class Identity {
        private final int id;
        private final String username;
        private final boolean superAdmin;

        public Identity(int id, String username, boolean superAdmin) {
            this.id = id;
            this.username = username;
            this.superAdmin = superAdmin;
        }
        public int getId() { return id; }
        public String getUsername() { return username; }
        public boolean isSuperAdmin() { return superAdmin; }
    }
}
