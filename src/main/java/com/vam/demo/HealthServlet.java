package com.vam.demo;

import java.io.IOException;
import java.io.PrintWriter;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * Health endpoint for the Agentic Assistant verify-after-deploy step.
 * GET /health -> {"status":"UP","database":"UP|DOWN"}
 */
@WebServlet("/health")
public class HealthServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        boolean dbUp = Db.ping();
        resp.setContentType("application/json; charset=UTF-8");
        resp.setStatus(dbUp ? HttpServletResponse.SC_OK : HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        PrintWriter out = resp.getWriter();
        if (dbUp) {
            out.print("{\"status\":\"UP\",\"database\":\"UP\"}");
        } else {
            out.print("{\"status\":\"UP\",\"database\":\"DOWN\",\"error\":" + jsonStr(Db.lastError) + "}");
        }
    }

    private static String jsonStr(String s) {
        if (s == null) {
            return "null";
        }
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ") + "\"";
    }
}
