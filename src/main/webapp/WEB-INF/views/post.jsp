<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/includes/taglibs.jspf" %>
<c:set var="pageTitle" value="${post.author.name}'s post"/>
<%@ include file="/WEB-INF/views/includes/head.jspf" %>
<body>
<%@ include file="/WEB-INF/views/includes/nav.jspf" %>
<main class="container py-4" style="max-width:720px">
    <a class="btn btn-light btn-sm mb-3" href="${contextPath}/welcome"><i class="bi bi-arrow-left"></i> Back to feed</a>
    <%@ include file="/WEB-INF/views/includes/flash.jspf" %>
    <vp:post post="${post}" returnTo="${returnTo}"/>
</main>
<%@ include file="/WEB-INF/views/includes/footer.jspf" %>
