<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/includes/taglibs.jspf" %>
<c:set var="pageTitle" value="${title}"/>
<c:set var="activeNav" value="people"/>
<%@ include file="/WEB-INF/views/includes/head.jspf" %>
<body>
<%@ include file="/WEB-INF/views/includes/nav.jspf" %>
<main class="container-xl py-4" style="max-width:1100px">
    <%@ include file="/WEB-INF/views/includes/flash.jspf" %>
    <div class="d-flex flex-wrap align-items-center justify-content-between gap-3 mb-3">
        <h1 class="h4 fw-bold mb-0"><c:out value="${title}"/></h1>
        <c:if test="${showSearch}">
            <form class="vp-search position-relative" action="${contextPath}/people" method="get" role="search" style="min-width:280px">
                <i class="bi bi-search"></i>
                <input class="form-control" type="search" name="q" placeholder="Search people, skills, cities" value="${fn:escapeXml(q)}" aria-label="Search people">
            </form>
        </c:if>
    </div>
    <c:if test="${empty people}">
        <div class="vp-card p-5 text-center vp-muted"><i class="bi bi-people fs-1"></i><p class="mt-2 mb-0"><c:out value="${emptyText}"/></p></div>
    </c:if>
    <div class="row g-3">
        <c:forEach items="${people}" var="person">
            <div class="col-6 col-md-4 col-lg-3">
                <div class="vp-card vp-person-card">
                    <vp:avatar user="${person}" size="84"/>
                    <a class="vp-name d-block mt-2 text-truncate" href="${contextPath}/u/${person.id}"><c:out value="${person.name}"/></a>
                    <div class="vp-muted vp-small text-truncate"><c:out value="${empty person.jobTitle ? ' ' : person.jobTitle}"/></div>
                    <div class="vp-muted vp-small text-truncate mb-3"><c:if test="${not empty person.location}"><i class="bi bi-geo-alt"></i> <c:out value="${person.location}"/></c:if>&nbsp;</div>
                    <c:choose>
                        <c:when test="${person.id == me.id}"><a class="btn btn-sm btn-light" href="${contextPath}/u/${me.id}">That's you</a></c:when>
                        <c:otherwise><vp:follow userId="${person.id}" following="${person.followedByMe}" returnTo="${returnTo}" small="true"/></c:otherwise>
                    </c:choose>
                </div>
            </div>
        </c:forEach>
    </div>
</main>
<%@ include file="/WEB-INF/views/includes/footer.jspf" %>
