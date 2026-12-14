<%@ tag description="Round profile picture, or coloured initials when there is no picture" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ attribute name="user" required="true" type="java.lang.Object" %>
<%@ attribute name="size" required="false" type="java.lang.Integer" %>
<%@ attribute name="link" required="false" type="java.lang.Boolean" %>
<%@ attribute name="cssClass" required="false" %>
<c:set var="px" value="${empty size ? 40 : size}"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="inner">
    <c:choose>
        <c:when test="${not empty user.avatarImageId}">
            <span class="vp-avatar ${cssClass}" style="width:${px}px;height:${px}px"><img src="${ctx}/img/${user.avatarImageId}" alt="" loading="lazy" width="${px}" height="${px}"></span>
        </c:when>
        <c:otherwise>
            <span class="vp-avatar vp-c${user.colorIndex} ${cssClass}" style="width:${px}px;height:${px}px;font-size:${px * 0.4}px" aria-hidden="true"><c:out value="${user.initials}"/></span>
        </c:otherwise>
    </c:choose>
</c:set>
<c:choose>
    <c:when test="${link == false}">${inner}</c:when>
    <c:otherwise><a href="${ctx}/u/${user.id}" title="<c:out value='${user.name}'/>">${inner}</a></c:otherwise>
</c:choose>
