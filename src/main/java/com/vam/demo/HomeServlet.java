package com.vam.demo;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * Main page: shows app + database status and a small notes list backed by the DB.
 * GET  /        -> status page + notes
 * POST /        -> add a note (field "text")
 */
@WebServlet(urlPatterns = {"/", "/index.html"})
public class HomeServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("text/html; charset=UTF-8");
        PrintWriter out = resp.getWriter();

        boolean dbUp = Db.ping();
        List<String[]> notes = dbUp ? loadNotes() : new ArrayList<>();

        out.println("<!DOCTYPE html><html><head><meta charset=\"UTF-8\">");
        out.println("<title>V/AM Demo App</title>");
        out.println("<style>body{font-family:sans-serif;max-width:640px;margin:40px auto;color:#222}");
        out.println("table{border-collapse:collapse;width:100%}td,th{border:1px solid #ccc;padding:6px 10px;text-align:left}");
        out.println(".ok{color:#15803D;font-weight:bold}.bad{color:#C92E47;font-weight:bold}</style></head><body>");
        out.println("<h1>V/AM Demo App</h1>");
        out.println("<p>Build: WAR on Maven &rarr; Tomcat &rarr; " + esc(Db.URL) + "</p>");

        out.println("<h2>Health</h2><table>");
        row(out, "Application", "<span class=\"ok\">UP</span>");
        row(out, "Database", dbUp
                ? "<span class=\"ok\">UP</span> (" + esc(Db.USER) + "@" + esc(Db.URL) + ")"
                : "<span class=\"bad\">DOWN</span> &mdash; set DB_URL / DB_USER / DB_PASSWORD");
        out.println("</table>");

        out.println("<h2>Notes</h2>");
        if (!dbUp) {
            out.println("<p class=\"bad\">Database unreachable &mdash; notes are unavailable.</p>");
        } else {
            out.println("<form method=\"post\"><input name=\"text\" maxlength=\"255\" placeholder=\"New note\" required> "
                    + "<button type=\"submit\">Add</button></form>");
            if (notes.isEmpty()) {
                out.println("<p>No notes yet.</p>");
            } else {
                out.println("<table><tr><th>#</th><th>Note</th><th>Created</th></tr>");
                for (String[] n : notes) {
                    out.println("<tr><td>" + esc(n[0]) + "</td><td>" + esc(n[1]) + "</td><td>" + esc(n[2]) + "</td></tr>");
                }
                out.println("</table>");
            }
        }
        out.println("</body></html>");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String text = req.getParameter("text");
        if (text != null && !text.trim().isEmpty() && Db.ping()) {
            try {
                Db.ensureSchema();
                try (Connection c = Db.open();
                     PreparedStatement ps = c.prepareStatement("INSERT INTO notes(text) VALUES (?)")) {
                    ps.setString(1, text.trim().substring(0, Math.min(text.trim().length(), 255)));
                    ps.executeUpdate();
                }
            } catch (SQLException ignored) {
                // status page will show the DB state
            }
        }
        resp.sendRedirect(req.getContextPath() + "/");
    }

    private List<String[]> loadNotes() {
        List<String[]> notes = new ArrayList<>();
        try {
            Db.ensureSchema();
            try (Connection c = Db.open();
                 Statement s = c.createStatement();
                 ResultSet rs = s.executeQuery("SELECT id, text, created_at FROM notes ORDER BY id DESC LIMIT 50")) {
                while (rs.next()) {
                    notes.add(new String[]{rs.getString(1), rs.getString(2), rs.getString(3)});
                }
            }
        } catch (SQLException ignored) {
            // shown as DB down / empty list
        }
        return notes;
    }

    private static void row(PrintWriter out, String k, String v) {
        out.println("<tr><th>" + k + "</th><td>" + v + "</td></tr>");
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
