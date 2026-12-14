<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/includes/taglibs.jspf" %>
<c:set var="pageTitle" value="Notifications"/>
<c:set var="activeNav" value="notifications"/>
<%@ include file="/WEB-INF/views/includes/head.jspf" %>
<body>
<%@ include file="/WEB-INF/views/includes/nav.jspf" %>
<main class="container py-4" style="max-width:720px">
    <div class="vp-card p-3">
        <div class="d-flex justify-content-between align-items-center px-2 mb-2">
            <h1 class="h4 fw-bold mb-0">Notifications</h1>
            <span class="vp-muted vp-small"><i class="bi bi-envelope-paper me-1"></i>delivered through RabbitMQ</span>
        </div>
        <c:if test="${empty notifications}">
            <div class="p-5 text-center vp-muted"><i class="bi bi-bell-slash fs-1"></i><p class="mt-2 mb-0">No notifications yet. Post something!</p></div>
        </c:if>
        <c:forEach items="${notifications}" var="n">
            <c:choose>
                <c:when test="${empty n.postId}"><c:set var="target" value="${contextPath}/u/${n.actor.id}"/></c:when>
                <c:otherwise><c:set var="target" value="${contextPath}/posts/${n.postId}"/></c:otherwise>
            </c:choose>
            <a class="vp-notif ${n.read ? '' : 'unread'}" href="${target}">
                <span class="position-relative">
                    <vp:avatar user="${n.actor}" size="48" link="false"/>
                    <span class="vp-notif-icon ${n.type}">
                        <i class="bi ${n.type == 'LIKE' ? 'bi-heart-fill' : (n.type == 'COMMENT' ? 'bi-chat-fill' : 'bi-person-plus-fill')}"></i>
                    </span>
                </span>
                <span class="flex-grow-1"><strong><c:out value="${n.actor.name}"/></strong> ${n.text}</span>
                <span class="vp-muted vp-small text-nowrap">${n.timeAgo}</span>
                <c:if test="${!n.read}"><span class="rounded-circle" style="width:10px;height:10px;background:var(--vp-primary)"></span></c:if>
            </a>
        </c:forEach>
    </div>
</main>
<%@ include file="/WEB-INF/views/includes/footer.jspf" %>
