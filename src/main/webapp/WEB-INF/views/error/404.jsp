<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/includes/taglibs.jspf" %>
<c:set var="pageTitle" value="Page not found"/>
<%@ include file="/WEB-INF/views/includes/head.jspf" %>
<body class="d-flex align-items-center justify-content-center" style="min-height:100vh">
<div class="vp-card p-5 text-center" style="max-width:480px">
    <img src="${contextPath}/resources/img/logo.svg" width="56" height="56" alt="" class="mb-3">
    <div class="display-6 fw-bold">404</div>
    <h1 class="h4 fw-bold"><i class="bi bi-signpost-split me-1"></i>Page not found</h1>
    <p class="vp-muted">We couldn't find that page or user. It may have been deleted.</p>
    <a class="btn btn-primary px-4" href="${contextPath}/welcome">Go to the home page</a>
</div>
</body>
</html>
