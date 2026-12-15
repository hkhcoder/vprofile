<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/includes/taglibs.jspf" %>
<c:set var="pageTitle" value="${profile.name}"/>
<c:set var="activeNav" value="${isMe ? 'me' : ''}"/>
<%@ include file="/WEB-INF/views/includes/head.jspf" %>
<body>
<%@ include file="/WEB-INF/views/includes/nav.jspf" %>
<main class="container-xl py-4" style="max-width:1100px">
    <%@ include file="/WEB-INF/views/includes/flash.jspf" %>

    <div class="vp-card overflow-hidden">
        <div class="vp-cover" style="<c:if test="${not empty profile.coverImageId}">background-image:url(${contextPath}/img/${profile.coverImageId})</c:if>"></div>
        <div class="vp-profile-head">
            <div class="d-flex flex-wrap align-items-end gap-3">
                <div class="vp-profile-avatar"><vp:avatar user="${profile.summary}" size="132" link="false" cssClass="vp-ring"/></div>
                <div class="flex-grow-1 pt-2">
                    <h1 class="h3 fw-bold mb-0"><c:out value="${profile.name}"/><c:if test="${profile.username == 'vbot'}"> <span class="vp-bot-badge fs-6" title="AI assistant"><i class="bi bi-stars"></i>AI</span></c:if></h1>
                    <div class="vp-muted">@<c:out value="${profile.username}"/></div>
                </div>
                <div class="pb-1">
                    <c:choose>
                        <c:when test="${isMe}"><a class="btn btn-outline-primary" href="${contextPath}/settings/profile"><i class="bi bi-pencil"></i> Edit profile</a></c:when>
                        <c:otherwise><vp:follow userId="${profile.id}" following="${following}" returnTo="${returnTo}"/></c:otherwise>
                    </c:choose>
                </div>
            </div>

            <c:if test="${not empty profile.bio}"><p class="mt-3 mb-2 fs-6"><c:out value="${profile.bio}"/></p></c:if>
            <div class="vp-muted d-flex flex-wrap gap-3 mt-2 vp-small">
                <c:if test="${not empty profile.jobTitle}"><span><i class="bi bi-briefcase me-1"></i><c:out value="${profile.jobTitle}"/></span></c:if>
                <c:if test="${not empty profile.location}"><span><i class="bi bi-geo-alt me-1"></i><c:out value="${profile.location}"/></span></c:if>
                <c:if test="${not empty profile.joined}"><span><i class="bi bi-calendar3 me-1"></i>Joined <c:out value="${profile.joined}"/></span></c:if>
            </div>

            <div class="d-flex flex-wrap align-items-center gap-4 mt-3">
                <a class="vp-stat" href="${contextPath}/u/${profile.id}"><strong>${profile.postCount}</strong><span>Posts</span></a>
                <a class="vp-stat" href="${contextPath}/u/${profile.id}/followers"><strong data-followers="${profile.id}">${profile.followerCount}</strong><span>Followers</span></a>
                <a class="vp-stat" href="${contextPath}/u/${profile.id}/following"><strong>${profile.followingCount}</strong><span>Following</span></a>
                <span class="ms-auto" title="Where this profile header was read from">
                    <c:choose>
                        <c:when test="${lookup.fromCache}"><span class="vp-source cache"><i class="bi bi-lightning-charge-fill"></i>Served from Memcached</span></c:when>
                        <c:when test="${lookup.source == 'Memcached Connection Failure !!'}"><span class="vp-source down"><i class="bi bi-x-circle"></i>From MySQL (Memcached down)</span></c:when>
                        <c:otherwise><span class="vp-source db"><i class="bi bi-database"></i>From MySQL, now cached</span></c:otherwise>
                    </c:choose>
                </span>
            </div>
        </div>
    </div>

    <div class="row g-4 mt-1">
        <aside class="col-lg-4">
            <c:if test="${not empty profile.skillList}">
                <div class="vp-card p-3">
                    <div class="vp-card-title">Skills</div>
                    <c:forEach items="${profile.skillList}" var="skill"><span class="vp-skill"><c:out value="${skill}"/></span></c:forEach>
                </div>
            </c:if>
            <div class="vp-card p-3">
                <div class="vp-card-title">Photos</div>
                <c:choose>
                    <c:when test="${empty photos}"><p class="vp-muted vp-small mb-0">No photos yet.</p></c:when>
                    <c:otherwise>
                        <div class="vp-photos">
                            <c:forEach items="${photos}" var="photoId"><img src="${contextPath}/img/${photoId}" alt="" loading="lazy"></c:forEach>
                        </div>
                    </c:otherwise>
                </c:choose>
            </div>
        </aside>
        <section class="col-lg-8">
            <c:forEach items="${posts}" var="p">
                <vp:post post="${p}" returnTo="${returnTo}"/>
            </c:forEach>
            <c:if test="${empty posts}">
                <div class="vp-card p-5 text-center vp-muted">
                    <i class="bi bi-journal-text fs-1"></i>
                    <p class="mt-2 mb-0">${isMe ? 'You have not posted anything yet.' : 'No posts yet.'}</p>
                </div>
            </c:if>
            <c:if test="${not empty nextBefore}">
                <div class="text-center my-4"><a class="btn btn-outline-primary px-4" href="${contextPath}/u/${profile.id}?before=${nextBefore}">Older posts</a></div>
            </c:if>
        </section>
    </div>
</main>
<%@ include file="/WEB-INF/views/includes/footer.jspf" %>
