package edu.example.campus.web;

import edu.example.campus.dto.StudentDto;
import edu.example.campus.service.StudentService;
import edu.example.campus.rules.InputProblem;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/pages/students")
public class StudentPageServlet extends HttpServlet {
    @Inject private StudentService service;
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        try {
            StudentService.StudentPage data = service.search(
                req.getParameter("major"), req.getParameter("page"), req.getParameter("size"));
            req.setAttribute("items", data.items().stream().map(StudentDto::from).toList());
            req.setAttribute("total", data.total());
            req.setAttribute("pageNumber", data.page());
            req.setAttribute("pageSize", data.size());
            req.getRequestDispatcher("/WEB-INF/views/students.jsp").forward(req, resp);
        } catch (InputProblem ex) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, ex.getMessage());
        }
    }
}
