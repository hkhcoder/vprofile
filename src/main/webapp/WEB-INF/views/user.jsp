<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/includes/taglibs.jspf" %>
<c:set var="pageTitle" value="User ${user.id}"/>
<c:set var="activeNav" value="stack"/>
<%@ include file="/WEB-INF/views/includes/head.jspf" %>
<body>
<%@ include file="/WEB-INF/views/includes/nav.jspf" %>
<main class="container py-4" style="max-width:820px">
    <a class="btn btn-light btn-sm mb-3" href="${contextPath}/users"><i class="bi bi-arrow-left"></i> Back</a>

    <div class="alert ${fromCache ? 'alert-success' : (Result == 'Memcached Connection Failure !!' ? 'alert-danger' : 'alert-info')} border-0 shadow-sm d-flex align-items-center gap-3">
        <i class="bi ${fromCache ? 'bi-lightning-charge-fill' : 'bi-database-fill'} fs-2"></i>
        <div>
            <div class="fs-5 fw-bold"><c:out value="${Result}"/></div>
            <div class="vp-small">
                <c:choose>
                    <c:when test="${fromCache}">Read from Memcached in about a millisecond. MySQL was not asked.</c:when>
                    <c:when test="${Result == 'Memcached Connection Failure !!'}">Memcached could not be reached, so this came from MySQL only.</c:when>
                    <c:otherwise>Read from MySQL and saved in Memcached for 15 minutes. Reload the page to see the cache answer.</c:otherwise>
                </c:choose>
            </div>
        </div>
    </div>

    <div class="vp-card p-4">
        <div class="d-flex align-items-center gap-3 mb-4">
            <vp:avatar user="${user.summary}" size="72"/>
            <div>
                <h1 class="h4 fw-bold mb-0"><c:out value="${user.name}"/></h1>
                <div class="vp-muted">@<c:out value="${user.username}"/></div>
            </div>
        </div>
        <dl class="vp-kv mb-0">
            <dt>Id</dt><dd>${user.id}</dd>
            <dt>Username</dt><dd><c:out value="${user.username}"/></dd>
            <dt>Email</dt><dd><c:out value="${user.email}"/></dd>
            <dt>Job title</dt><dd><c:out value="${user.jobTitle}"/></dd>
            <dt>Location</dt><dd><c:out value="${user.location}"/></dd>
            <dt>Skills</dt><dd><c:out value="${user.skills}"/></dd>
            <dt>Posts</dt><dd>${user.postCount}</dd>
            <dt>Followers</dt><dd>${user.followerCount}</dd>
            <dt>Following</dt><dd>${user.followingCount}</dd>
            <dt>Cache key</dt><dd><code>vprofile:user:${user.id}</code></dd>
        </dl>
    </div>
</main>
<%@ include file="/WEB-INF/views/includes/footer.jspf" %>
