<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <meta name="color-scheme" content="light dark">
  <title>Student list - Campus</title>
  <c:url value="/assets/css/campus.css" var="css"/>
  <c:url value="/assets/favicon.svg" var="icon"/>
  <link rel="icon" href="${icon}" type="image/svg+xml">
  <link rel="stylesheet" href="${css}">
</head>
<body>
  <c:choose>
    <c:when test="${pageContext.request.isUserInRole('HEADMASTER')}"><c:url value="/headmaster/" var="dashboard"/></c:when>
    <c:otherwise><c:url value="/teacher/" var="dashboard"/></c:otherwise>
  </c:choose>
  <header class="topbar">
    <a class="brand" href="${dashboard}"><span class="logo">C</span> Campus</a>
    <span class="spacer"></span>
    <a class="btn ghost small" href="${dashboard}">Back to my page</a>
  </header>
  <main class="container">
    <div class="section-title"><div><h1>Student list</h1>
      <p class="muted">Server-rendered page: Servlet &rarr; CDI service &rarr; JPA repository &rarr; JSP.</p></div></div>
    <c:url value="/pages/students" var="searchUrl"/>
    <form class="card filters" action="${searchUrl}" method="get">
      <div class="field"><label for="major">Major (blank = all)</label><input id="major" name="major" value="<c:out value='${param.major}'/>"></div>
      <div class="field"><label for="page">Page</label><input id="page" name="page" inputmode="numeric" value="<c:out value='${pageNumber}'/>"></div>
      <div class="field"><label for="size">Page size (max 20)</label><input id="size" name="size" inputmode="numeric" value="<c:out value='${pageSize}'/>"></div>
      <button class="btn" type="submit">Search</button>
    </form>
    <p class="muted">Page <c:out value="${pageNumber}"/> &middot; total matches <c:out value="${total}"/> &middot; page size <c:out value="${pageSize}"/></p>
    <div class="table-wrap">
      <table class="responsive">
        <thead><tr><th>Student ID</th><th>Name</th><th>Major</th></tr></thead>
        <tbody>
          <c:forEach items="${items}" var="student">
            <tr><td data-label="Student ID"><c:out value="${student.id}"/></td>
                <td data-label="Name"><b><c:out value="${student.name}"/></b></td>
                <td data-label="Major"><c:out value="${student.major}"/></td></tr>
          </c:forEach>
        </tbody>
      </table>
      <c:if test="${empty items}"><div class="empty">No matching students on this page.</div></c:if>
    </div>
  </main>
</body>
</html>
