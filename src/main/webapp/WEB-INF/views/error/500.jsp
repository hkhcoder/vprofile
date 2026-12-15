<%@ page contentType="text/html;charset=UTF-8" isErrorPage="true" %>
<%@ include file="/WEB-INF/views/includes/taglibs.jspf" %>
<c:set var="pageTitle" value="Something went wrong"/>
<%@ include file="/WEB-INF/views/includes/head.jspf" %>
<body class="d-flex align-items-center justify-content-center" style="min-height:100vh">
<div class="vp-card p-5 text-center" style="max-width:480px">
    <img src="${contextPath}/resources/img/logo.svg" width="56" height="56" alt="" class="mb-3">
    <div class="display-6 fw-bold">500</div>
    <h1 class="h4 fw-bold"><i class="bi bi-bug me-1"></i>Something went wrong</h1>
    <p class="vp-muted">An unexpected error happened on our side. Please try again in a moment.</p>
    <a class="btn btn-primary px-4" href="${contextPath}/welcome">Go to the home page</a>
</div>
</body>
</html>
