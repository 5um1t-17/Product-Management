package com.stockroom.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** A plain Jakarta Servlet registered by Spring Boot's embedded servlet container. */
@WebServlet(name = "statusServlet", urlPatterns = "/servlet/status")
public class StatusServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"ok\":true,\"servlet\":\"Jakarta HttpServlet\",\"application\":\"Stockroom\"}");
    }
}
