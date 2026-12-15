package com.tolltrack.dao;

import com.tolltrack.config.ConnectionFactory;
import com.tolltrack.model.*;
import com.tolltrack.storage.CsvStore;
import com.tolltrack.storage.StorageException;
import java.util.*;

public final class UserAdminDao {
    private static final String FILE = "users.csv";
    private static final String[] HEADER = {"user_id","username","password_hash","full_name","role","active"};
    private static final String AUDIT_FILE = "audit_logs.csv";
    private static final String[] AUDIT_HEADER = {"audit_id","actor_id","action","target_entity","details","occurred_at"};
    private final CsvStore store; public UserAdminDao(ConnectionFactory c){this.store=c.store();}

    public List<UserAccount> list() {
        synchronized (store.lock()) {
            List<UserAccount> out = new ArrayList<>();
            for (String[] r : store.read(FILE, HEADER)) out.add(map(r));
            out.sort(Comparator.comparing(UserAccount::fullName, String.CASE_INSENSITIVE_ORDER).thenComparing(UserAccount::username, String.CASE_INSENSITIVE_ORDER));
            return List.copyOf(out);
        }
    }
    public boolean usernameExists(String username) {
        String needle = norm(username);
        synchronized (store.lock()) { for (String[] r : store.read(FILE, HEADER)) if (norm(r[1]).equalsIgnoreCase(needle)) return true; }
        return false;
    }
    public boolean usernameExistsForOther(long id, String username) {
        String needle = norm(username);
        synchronized (store.lock()) { for (String[] r : store.read(FILE, HEADER)) if (CsvStore.parseLong(r[0],-1)!=id && norm(r[1]).equalsIgnoreCase(needle)) return true; }
        return false;
    }
    public long create(String username,String name,Role role,String hash,long actor) {
        synchronized (store.lock()) {
            if (usernameExists(username)) throw new StorageException("Username already exists.");
            List<String[]> rows = store.read(FILE, HEADER);
            long id = store.nextId("user_id");
            rows.add(new String[]{String.valueOf(id), username, hash, name, role.name(), "true"});
            store.write(FILE, HEADER, rows);
            audit(actor, "USER_CREATED", id, "username="+username+"; role="+role);
            return id;
        }
    }
    public void update(long id,String username,String name,Role role,boolean active,long actor) {
        synchronized (store.lock()) {
            List<String[]> rows = store.read(FILE, HEADER);
            String[] target = null;
            long activeAdmins = 0;
            for (String[] r : rows) {
                if ("ADMIN".equals(r[4]) && CsvStore.parseBool(r[5])) activeAdmins++;
                if (CsvStore.parseLong(r[0],-1)==id) target = r;
            }
            if (target == null) throw new StorageException("User not found.");
            Role oldRole = Role.valueOf(target[4]); boolean oldActive = CsvStore.parseBool(target[5]); String oldUsername = target[1];
            if (oldRole==Role.ADMIN && oldActive && (!active || role!=Role.ADMIN) && activeAdmins <= 1)
                throw new StorageException("The last active administrator cannot be deactivated or changed to Operator.");
            if (usernameExistsForOther(id, username)) throw new StorageException("Username already exists.");
            target[1]=username; target[3]=name; target[4]=role.name(); target[5]=String.valueOf(active);
            store.write(FILE, HEADER, rows);
            audit(actor, oldActive!=active?(active?"USER_ACTIVATED":"USER_DEACTIVATED"):"USER_EDITED", id,
                    "username="+oldUsername+" -> "+username+"; role="+oldRole+" -> "+role+"; active="+oldActive+" -> "+active);
        }
    }
    public Optional<String> passwordHash(long id) {
        synchronized (store.lock()) {
            for (String[] r : store.read(FILE, HEADER)) if (CsvStore.parseLong(r[0],-1)==id && CsvStore.parseBool(r[5])) return Optional.of(r[2]);
        }
        return Optional.empty();
    }
    public void replacePassword(long id,String oldHash,String newHash) {
        synchronized (store.lock()) {
            List<String[]> rows = store.read(FILE, HEADER);
            for (String[] r : rows) {
                if (CsvStore.parseLong(r[0],-1)==id && CsvStore.parseBool(r[5]) && Objects.equals(r[2], oldHash)) {
                    r[2] = newHash;
                    store.write(FILE, HEADER, rows);
                    audit(id, "PASSWORD_CHANGED", id, "User changed their password.");
                    return;
                }
            }
            throw new StorageException("Current password could not be verified. Try again.");
        }
    }
    private void audit(long actor,String action,long target,String details) {
        List<String[]> rows = store.read(AUDIT_FILE, AUDIT_HEADER);
        long id = store.nextId("audit_id");
        rows.add(new String[]{String.valueOf(id), String.valueOf(actor), action, "users", "user_id="+target+"; "+details, java.time.LocalDateTime.now().toString()});
        store.write(AUDIT_FILE, AUDIT_HEADER, rows);
    }
    private static UserAccount map(String[] r){ return new UserAccount(CsvStore.parseLong(r[0],0), r[1], r[3], Role.valueOf(r[4]), CsvStore.parseBool(r[5])); }
    private static String norm(String s){ return s==null?"":s.trim(); }
}
