package com.balboy.util;

import com.balboy.dao.DBConnection;
import com.balboy.dao.NotifyDAO;
import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/**
 * Every e-mail is saved in the EMAIL_OUTBOX table (admin can read them under Admin > Emails).
 * If the environment variables SMTP_HOST, SMTP_USER, SMTP_PASS (and optionally SMTP_PORT=587|465, SMTP_FROM)
 * are set, the mail is also really sent (plain SMTP with STARTTLS / SSL, no extra jar needed).
 */
public final class Mailer {
    public static class Mail { public String to, subject, body; public boolean sent; public Timestamp at; }
    private Mailer() {}

    private static final ExecutorService EX = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "balboy-mailer"); t.setDaemon(true); return t;
    });

    private static String env(String k, String d) { String v = System.getenv(k); return (v == null || v.isEmpty()) ? d : v; }

    public static void send(String to, String subject, String body) {
        if (Util.isEmpty(to)) return;
        int id = store(to, subject, body);
        NotifyDAO.add("EMAIL", "E-mail to " + to, subject, "emails.jsp");
        final String host = env("SMTP_HOST", null);
        if (host == null || id == 0) return;
        final int mailId = id;
        EX.submit(() -> {
            try { smtp(host, to, subject, body); markSent(mailId); }
            catch (Exception e) {
                System.err.println("[Mailer] could not send to " + to + ": " + e);
                NotifyDAO.add("EMAIL", "E-mail could NOT be delivered to " + to, subject + " - " + e.getMessage(), "emails.jsp");
            }
        });
    }

    private static int store(String to, String subject, String body) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("INSERT INTO BALBOY.EMAIL_OUTBOX (TO_EMAIL,SUBJECT,BODY) VALUES (?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, to); ps.setString(2, subject.length() > 200 ? subject.substring(0, 200) : subject);
            ps.setString(3, body.length() > 4000 ? body.substring(0, 4000) : body);
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) { return k.next() ? k.getInt(1) : 0; }
        } catch (Exception e) { e.printStackTrace(); return 0; }
    }

    private static void markSent(int id) {
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement("UPDATE BALBOY.EMAIL_OUTBOX SET SENT=1 WHERE MAIL_ID=?")) {
            ps.setInt(1, id); ps.executeUpdate();
        } catch (Exception e) { e.printStackTrace(); }
    }

    public static List<Mail> recent() {
        List<Mail> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT TO_EMAIL,SUBJECT,BODY,SENT,CREATED_AT FROM BALBOY.EMAIL_OUTBOX ORDER BY MAIL_ID DESC FETCH FIRST 300 ROWS ONLY")) {
            while (rs.next()) {
                Mail m = new Mail();
                m.to = rs.getString(1); m.subject = rs.getString(2); m.body = rs.getString(3); m.sent = rs.getInt(4) == 1; m.at = rs.getTimestamp(5);
                list.add(m);
            }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    // ---- minimal SMTP client ------------------------------------------------
    private static String readReply(BufferedReader in) throws IOException {
        String l, last;
        do {
            l = in.readLine();
            if (l == null) throw new IOException("connection closed");
            last = l;
        } while (l.length() > 3 && l.charAt(3) == '-');
        return last;
    }

    private static void cmd(BufferedWriter out, BufferedReader in, String c, String ok) throws IOException {
        if (c != null) { out.write(c + "\r\n"); out.flush(); }
        String r = readReply(in);
        if (!r.startsWith(ok)) throw new IOException("SMTP '" + (c == null ? "connect" : c.split(" ")[0]) + "' -> " + r);
    }

    private static String b64(String s) { return Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8)); }

    private static void smtp(String host, String to, String subject, String body) throws Exception {
        int port = Integer.parseInt(env("SMTP_PORT", "587"));
        String user = env("SMTP_USER", null), pass = env("SMTP_PASS", null);
        String from = env("SMTP_FROM", user != null ? user : "support@balboy.co.za");
        SSLSocketFactory ssl = (SSLSocketFactory) SSLSocketFactory.getDefault();
        Socket s = port == 465 ? ssl.createSocket(host, port) : new Socket(host, port);
        s.setSoTimeout(20000);
        BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
        BufferedWriter out = new BufferedWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8));
        try {
            cmd(out, in, null, "220");
            cmd(out, in, "EHLO balboy.local", "250");
            if (port != 465) {
                cmd(out, in, "STARTTLS", "220");
                SSLSocket ss = (SSLSocket) ssl.createSocket(s, host, port, true);
                ss.setSoTimeout(20000);
                s = ss;
                in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                out = new BufferedWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8));
                cmd(out, in, "EHLO balboy.local", "250");
            }
            if (user != null && pass != null) {
                cmd(out, in, "AUTH LOGIN", "334");
                cmd(out, in, b64(user), "334");
                cmd(out, in, b64(pass), "235");
            }
            cmd(out, in, "MAIL FROM:<" + from + ">", "250");
            cmd(out, in, "RCPT TO:<" + to + ">", "25");
            cmd(out, in, "DATA", "354");
            StringBuilder m = new StringBuilder();
            m.append("From: Balboy <").append(from).append(">\r\n");
            m.append("To: <").append(to).append(">\r\n");
            m.append("Subject: =?UTF-8?B?").append(b64(subject)).append("?=\r\n");
            m.append("MIME-Version: 1.0\r\nContent-Type: text/plain; charset=UTF-8\r\nContent-Transfer-Encoding: base64\r\n\r\n");
            m.append(Base64.getMimeEncoder().encodeToString(body.getBytes(StandardCharsets.UTF_8))).append("\r\n.\r\n");
            out.write(m.toString());
            out.flush();
            String r = readReply(in);
            if (!r.startsWith("250")) throw new IOException("SMTP DATA -> " + r);
            out.write("QUIT\r\n"); out.flush();
        } finally { try { s.close(); } catch (IOException ignore) { } }
    }
}
