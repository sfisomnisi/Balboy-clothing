package com.balboy.servlet;

import com.balboy.dao.DBConnection;
import com.balboy.model.User;
import com.balboy.dao.UserDAO;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Creates / upgrades the database on start-up and seeds the admin account and footer pages. */
public class AppInit implements ServletContextListener {

    private interface Step { void run() throws Exception; }

    /** Each start-up step runs on its own, so one failing step can never stop the others (e.g. the new columns). */
    private void step(String name, Step st) {
        try { st.run(); }
        catch (Exception e) { System.err.println("[Balboy] START-UP STEP FAILED (" + name + "): " + e); e.printStackTrace(); }
    }

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        try (Connection c = DBConnection.getConnection()) {
            step("upgrade old schema", () -> upgradeOldSchema(c));
            step("add new columns", () -> addMissingColumns(c));
            step("create tables", () -> createMissingTables(c));
            step("built-in tables", () -> ensureCoreTables(c));      // creates any table that is still missing (login log, invoices, order events, messages ...)
            step("add new columns (2)", () -> addMissingColumns(c));
            step("close old sessions", () -> closeStaleSessions(c));
            step("seed admin", () -> seedAdmin(c));
            step("seed footer pages", () -> seedFooterPages(c));
            step("refresh footer pages", () -> refreshFooterPagesV2(c));
            step("contact page v3", () -> refreshContactV3(c));
            System.out.println("[Balboy] Database ready.");
        } catch (Exception e) {
            System.err.println("[Balboy] DATABASE INIT FAILED - is Derby running and Balboy_DB created? " + e);
            e.printStackTrace();
        }
    }

    private boolean tableExists(Connection c, String t) throws SQLException {
        try (ResultSet r = c.getMetaData().getTables(null, "BALBOY", t, null)) { return r.next(); }
    }

    /** The first version of the shop had no DEPARTMENT column and used PRODUCT_VARIANTS / CARTS. Drop those (users are kept). */
    private void upgradeOldSchema(Connection c) throws SQLException {
        if (!tableExists(c, "PRODUCTS")) return;
        try (ResultSet r = c.getMetaData().getColumns(null, "BALBOY", "PRODUCTS", "DEPARTMENT")) { if (r.next()) return; }
        System.out.println("[Balboy] Old product schema found - upgrading (products/orders/carts are recreated, users kept).");
        String[] drop = {"ORDER_ITEMS", "ORDERS", "CART_ITEMS", "CARTS", "PRODUCT_VARIANTS", "PRODUCT_IMAGES", "PRODUCTS"};
        try (Statement st = c.createStatement()) {
            for (String t : drop) if (tableExists(c, t)) st.executeUpdate("DROP TABLE BALBOY." + t);
        }
        // old users table stored short passwords; widen the column for hashes
        try (Statement st = c.createStatement()) {
            st.executeUpdate("ALTER TABLE BALBOY.USERS ALTER COLUMN PASSWORD SET DATA TYPE VARCHAR(200)");
        } catch (SQLException ignore) { }
    }

    private void createMissingTables(Connection c) throws Exception {
        StringBuilder sb = new StringBuilder();
        java.io.InputStream schema = AppInit.class.getResourceAsStream("/schema.sql");
        if (schema == null) { System.err.println("[Balboy] schema.sql not found on the classpath - using the built-in table definitions only."); return; }
        try (BufferedReader br = new BufferedReader(new InputStreamReader(schema, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) if (!line.trim().startsWith("--")) sb.append(line).append('\n');
        }
        Pattern p = Pattern.compile("CREATE TABLE BALBOY\\.(\\w+)", Pattern.CASE_INSENSITIVE);
        for (String stmt : sb.toString().split(";")) {
            if (stmt.trim().isEmpty()) continue;
            Matcher m = p.matcher(stmt);
            if (m.find() && !tableExists(c, m.group(1).toUpperCase())) {
                try (Statement st = c.createStatement()) { st.executeUpdate(stmt); }
                System.out.println("[Balboy] Created table " + m.group(1));
            }
        }
    }

    private boolean columnExists(Connection c, String table, String col) throws SQLException {
        try (ResultSet r = c.getMetaData().getColumns(null, "BALBOY", table, col)) { return r.next(); }
    }

    private void addColumn(Connection c, String table, String col, String ddl) throws SQLException {
        if (!tableExists(c, table) || columnExists(c, table, col)) return;
        try (Statement st = c.createStatement()) { st.executeUpdate("ALTER TABLE BALBOY." + table + " ADD COLUMN " + col + " " + ddl); }
        System.out.println("[Balboy] Added column " + table + "." + col);
    }

    /** Existing databases get the new columns without losing data. */
    private void addMissingColumns(Connection c) throws SQLException {
        addColumn(c, "USERS", "ADDRESS", "VARCHAR(300)");
        addColumn(c, "USERS", "CITY", "VARCHAR(80)");
        addColumn(c, "USERS", "POSTAL_CODE", "VARCHAR(12)");
        addColumn(c, "PRODUCTS", "AUDIENCE", "VARCHAR(10)");
        addColumn(c, "PRODUCTS", "IS_NEW", "SMALLINT DEFAULT 0");
        // login / logout monitoring
        addColumn(c, "LOGIN_LOG", "FULL_NAME", "VARCHAR(150)");
        addColumn(c, "LOGIN_LOG", "RESULT", "VARCHAR(10) DEFAULT 'SUCCESS'");
        addColumn(c, "LOGIN_LOG", "END_REASON", "VARCHAR(20)");
        // order + payment details (older databases)
        addColumn(c, "ORDERS", "PAYMENT_METHOD", "VARCHAR(30)");
        addColumn(c, "ORDERS", "CARD_LAST4", "VARCHAR(4)");
        addColumn(c, "ORDERS", "FULL_NAME", "VARCHAR(150)");
        addColumn(c, "ORDERS", "MOBILE", "VARCHAR(30)");
        addColumn(c, "ORDERS", "ADDRESS", "VARCHAR(300)");
        addColumn(c, "ORDERS", "CITY", "VARCHAR(80)");
        addColumn(c, "ORDERS", "POSTAL_CODE", "VARCHAR(12)");
        addColumn(c, "ORDER_ITEMS", "PRODUCT_NAME", "VARCHAR(200)");
        addColumn(c, "ORDER_ITEMS", "SIZE_LABEL", "VARCHAR(20)");
        addColumn(c, "ORDER_ITEMS", "COLOR_NAME", "VARCHAR(40)");
        widen(c, "ORDERS", "STATUS", 30);
    }

    /** Makes a VARCHAR column longer when an older database made it too short (e.g. PENDING_APPROVAL). */
    private void widen(Connection c, String table, String col, int len) {
        try (ResultSet r = c.getMetaData().getColumns(null, "BALBOY", table, col)) {
            if (r.next() && r.getInt("COLUMN_SIZE") < len) {
                try (Statement st = c.createStatement()) {
                    st.executeUpdate("ALTER TABLE BALBOY." + table + " ALTER COLUMN " + col + " SET DATA TYPE VARCHAR(" + len + ")");
                }
                System.out.println("[Balboy] Widened " + table + "." + col + " to " + len);
            }
        } catch (SQLException e) { System.err.println("[Balboy] could not widen " + table + "." + col + ": " + e); }
    }

    private void createIfMissing(Connection c, String table, String ddl) {
        try {
            if (tableExists(c, table)) return;
            try (Statement st = c.createStatement()) { st.executeUpdate(ddl); }
            System.out.println("[Balboy] Created table " + table);
        } catch (SQLException e) { System.err.println("[Balboy] could not create table " + table + ": " + e); }
    }

    /** Built-in definitions: guarantees these tables exist even when schema.sql on the server is old or missing. */
    private void ensureCoreTables(Connection c) {
        createIfMissing(c, "LOGIN_LOG",
            "CREATE TABLE BALBOY.LOGIN_LOG (LOG_ID INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, USER_ID INT, EMAIL VARCHAR(150), FULL_NAME VARCHAR(150), "
          + "ROLE VARCHAR(20), SESSION_ID VARCHAR(100), IP VARCHAR(60), RESULT VARCHAR(10) DEFAULT 'SUCCESS', END_REASON VARCHAR(20), "
          + "LOGIN_AT TIMESTAMP DEFAULT CURRENT_TIMESTAMP, LOGOUT_AT TIMESTAMP)");
        createIfMissing(c, "NOTIFICATIONS",
            "CREATE TABLE BALBOY.NOTIFICATIONS (NOTIF_ID INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, KIND VARCHAR(30), TITLE VARCHAR(150), BODY VARCHAR(500), "
          + "LINK VARCHAR(200), IS_READ SMALLINT DEFAULT 0, CREATED_AT TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
        createIfMissing(c, "MESSAGES",
            "CREATE TABLE BALBOY.MESSAGES (MSG_ID INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, NAME VARCHAR(100), EMAIL VARCHAR(150), BODY VARCHAR(2000), "
          + "CREATED_AT TIMESTAMP DEFAULT CURRENT_TIMESTAMP, STATUS VARCHAR(10) DEFAULT 'NEW', REPLY VARCHAR(2000), REPLIED_AT TIMESTAMP, REPLIED_BY VARCHAR(150))");
        createIfMissing(c, "INVOICES",
            "CREATE TABLE BALBOY.INVOICES (INVOICE_NO VARCHAR(20) PRIMARY KEY, ORDER_ID INT NOT NULL, SUBTOTAL DECIMAL(12,2), VAT DECIMAL(12,2), TOTAL DECIMAL(12,2), "
          + "CREATED_AT TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
        createIfMissing(c, "ORDER_EVENTS",
            "CREATE TABLE BALBOY.ORDER_EVENTS (EVENT_ID INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, ORDER_ID INT NOT NULL, STATUS VARCHAR(30), NOTE VARCHAR(500), "
          + "BY_WHO VARCHAR(150), CREATED_AT TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
        createIfMissing(c, "EMAIL_OUTBOX",
            "CREATE TABLE BALBOY.EMAIL_OUTBOX (MAIL_ID INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, TO_EMAIL VARCHAR(150), SUBJECT VARCHAR(200), BODY VARCHAR(4000), "
          + "SENT SMALLINT DEFAULT 0, CREATED_AT TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
        createIfMissing(c, "APP_META", "CREATE TABLE BALBOY.APP_META (K VARCHAR(50) PRIMARY KEY, V VARCHAR(200))");
    }

    /** Sessions that were open when the server stopped can never send a logout - close them so the Activity page stays truthful. */
    private void closeStaleSessions(Connection c) throws SQLException {
        if (!tableExists(c, "LOGIN_LOG")) return;
        try (Statement st = c.createStatement()) {
            int n = st.executeUpdate("UPDATE BALBOY.LOGIN_LOG SET LOGOUT_AT=CURRENT_TIMESTAMP, END_REASON='SERVER_RESTART' "
                + "WHERE LOGOUT_AT IS NULL AND COALESCE(RESULT,'SUCCESS')='SUCCESS'");
            if (n > 0) System.out.println("[Balboy] Closed " + n + " session(s) left open by the last shutdown.");
        }
    }

    private static final String CONTACT_HTML =
        "<div class='contact-head'><h2>SMART. AFRICAN. AMBITIOUS.</h2></div>"
      + "<div class='contact-cards'>"
      + "<div class='contact-card'><h3>Customer Service</h3><dl>"
      + "<dt>For Order Support</dt><dd><a href='mailto:support@galxboy.co.za'>support@galxboy.co.za</a></dd>"
      + "<dt>For Deliveries &amp; Tracking</dt><dd><a href='mailto:delivery@galxboy.co.za'>delivery@galxboy.co.za</a></dd></dl></div>"
      + "<div class='contact-card'><h3>General Enquiries</h3><dl>"
      + "<dt>Call</dt><dd><a href='tel:+27129457496'>012 945 7496</a></dd>"
      + "<dt>Email</dt><dd><a href='mailto:info@galxboy.co.za'>info@galxboy.co.za</a></dd></dl></div>"
      + "</div>"
      + "<h3>Send us a message</h3><p>Fill in the form below. Our team reads every message and replies to the e-mail address you give us.</p>";

    /** One-time (per database): new Contact us details. The form itself is added by page.jsp. */
    private void refreshContactV3(Connection c) throws SQLException {
        if ("1".equals(meta(c, "contact_v3"))) return;
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM BALBOY.FOOTER_PAGES WHERE SLUG='contact-us'")) { ps.executeUpdate(); }
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO BALBOY.FOOTER_PAGES (SLUG,TITLE,GROUP_NAME,GROUP_NO,SORT_NO,CONTENT) VALUES (?,?,?,?,?,?)")) {
            ps.setString(1, "contact-us"); ps.setString(2, "Contact us"); ps.setString(3, "Company");
            ps.setInt(4, 3); ps.setInt(5, 1); ps.setString(6, CONTACT_HTML);
            ps.executeUpdate();
        }
        setMeta(c, "contact_v3", "1");
        System.out.println("[Balboy] Contact us page updated.");
    }

    private String meta(Connection c, String key) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT V FROM BALBOY.APP_META WHERE K=?")) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getString(1) : null; }
        }
    }

    private void setMeta(Connection c, String key, String val) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM BALBOY.APP_META WHERE K=?")) { ps.setString(1, key); ps.executeUpdate(); }
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO BALBOY.APP_META (K,V) VALUES (?,?)")) { ps.setString(1, key); ps.setString(2, val); ps.executeUpdate(); }
    }

    private String seedFile(String name) {
        try (java.io.InputStream in = AppInit.class.getResourceAsStream("/seed/" + name + ".html")) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) { return null; }
    }

    /** One-time (per database) refresh of the FAQ, Find a Store, Contact us, Careers and Blog pages. */
    private void refreshFooterPagesV2(Connection c) throws SQLException {
        if ("1".equals(meta(c, "footer_v2"))) return;
        Object[][] d = {
            {"faqs", "FAQ's", "Quicklinks", 1, 5},
            {"find-a-store", "Find a Store", "Quicklinks", 1, 1},
            {"contact-us", "Contact us", "Company", 3, 1},
            {"careers", "Careers", "Company", 3, 2},
            {"blog", "Blog", "Company", 3, 3}
        };
        for (Object[] r : d) {
            String html = seedFile((String) r[0]);
            if (html == null) continue;
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM BALBOY.FOOTER_PAGES WHERE SLUG=?")) { ps.setString(1, (String) r[0]); ps.executeUpdate(); }
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO BALBOY.FOOTER_PAGES (SLUG,TITLE,GROUP_NAME,GROUP_NO,SORT_NO,CONTENT) VALUES (?,?,?,?,?,?)")) {
                ps.setString(1, (String) r[0]); ps.setString(2, (String) r[1]); ps.setString(3, (String) r[2]);
                ps.setInt(4, (Integer) r[3]); ps.setInt(5, (Integer) r[4]); ps.setString(6, html);
                ps.executeUpdate();
            }
        }
        setMeta(c, "footer_v2", "1");
        System.out.println("[Balboy] Footer pages (FAQ, stores, contact, careers, blog) refreshed.");
    }

    private void seedAdmin(Connection c) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM BALBOY.USERS WHERE ROLE='ADMIN'")) {
            rs.next();
            if (rs.getInt(1) > 0) return;
        }
        User u = new User();
        u.setEmail("support@balboy.co.za"); u.setPassword("123456"); u.setFirstName("Admin"); u.setSurname("Support");
        new UserDAO().addAdmin(u);
        System.out.println("[Balboy] Default admin created: support@balboy.co.za / 123456  (change it!)");
    }

    private void seedFooterPages(Connection c) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM BALBOY.FOOTER_PAGES")) {
            rs.next();
            if (rs.getInt(1) > 0) return;
        }
        String[][] d = {
            // slug, title, group, groupNo, sort, content
            {"find-a-store", "Find a Store", "Quicklinks", "1", "1", "<p>Visit us in Johannesburg. Store details coming soon.</p>"},
            {"inside-balboy", "Inside Balboy", "Quicklinks", "1", "2", "<p>Balboy is Smart. African. Ambitious. Streetwear made for people on the move.</p>"},
            {"track-my-order", "Track my Order", "Quicklinks", "1", "3", "<p>Sign in and open <a href=\"my_orders.jsp\">My Orders</a> to see the status of every order you have placed.</p>"},
            {"log-a-return", "Log a Return", "Quicklinks", "1", "4", "<p>To log a return, e-mail support@balboy.co.za with your order number.</p>"},
            {"faqs", "FAQ's", "Quicklinks", "1", "5", "<h3>How do I pay?</h3><p>We accept Visa.</p><h3>How long does delivery take?</h3><p>See our Shipping Policy.</p>"},
            {"refund-policy", "Refund Policy", "Policies", "2", "1", "<p>Edit this page from Admin &rarr; Footer Pages and type your refund policy here.</p>"},
            {"shipping-policy", "Shipping Policy", "Policies", "2", "2", "<p>Edit this page from Admin &rarr; Footer Pages and type your shipping policy here.</p>"},
            {"terms-of-service", "Terms of Service", "Policies", "2", "3", "<p>Edit this page from Admin &rarr; Footer Pages and type your terms of service here.</p>"},
            {"privacy-policy", "Privacy Policy", "Policies", "2", "4", "<p>Edit this page from Admin &rarr; Footer Pages and type your privacy policy here.</p>"},
            {"contact-us", "Contact us", "Company", "3", "1", "<p>Email: support@balboy.co.za<br>Phone: 012 666 6564</p>"},
            {"careers", "Careers", "Company", "3", "2", "<p>No vacancies right now. Check back soon.</p>"},
            {"blog", "Blog", "Company", "3", "3", "<p>Stories from the Balboy fam are coming soon.</p>"}
        };
        try (PreparedStatement ps = c.prepareStatement(
            "INSERT INTO BALBOY.FOOTER_PAGES (SLUG,TITLE,GROUP_NAME,GROUP_NO,SORT_NO,CONTENT) VALUES (?,?,?,?,?,?)")) {
            for (String[] r : d) {
                ps.setString(1, r[0]); ps.setString(2, r[1]); ps.setString(3, r[2]);
                ps.setInt(4, Integer.parseInt(r[3])); ps.setInt(5, Integer.parseInt(r[4])); ps.setString(6, r[5]);
                ps.executeUpdate();
            }
        }
    }
}
