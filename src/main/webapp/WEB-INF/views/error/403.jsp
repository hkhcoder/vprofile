<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/includes/taglibs.jspf" %>
<c:set var="pageTitle" value="Not allowed"/>
<%@ include file="/WEB-INF/views/includes/head.jspf" %>
<body class="d-flex align-items-center justify-content-center" style="min-height:100vh">
<div class="vp-card p-5 text-center" style="max-width:480px">
    <img src="${contextPath}/resources/img/logo.svg" width="56" height="56" alt="" class="mb-3">
    <div class="display-6 fw-bold">403</div>
    <h1 class="h4 fw-bold"><i class="bi bi-shield-lock me-1"></i>Not allowed</h1>
    <p class="vp-muted">You don't have permission to do that. If you left a page open for a long time, your session may have expired: reload the page and try again.</p>
    <a class="btn btn-primary px-4" href="${contextPath}/welcome">Go to the home page</a>
</div>
</body>
</html>
