<%@ tag description="Follow / Following toggle button" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="vp" tagdir="/WEB-INF/tags" %>
<%@ attribute name="userId" required="true" type="java.lang.Long" %>
<%@ attribute name="following" required="true" type="java.lang.Boolean" %>
<%@ attribute name="returnTo" required="false" %>
<%@ attribute name="small" required="false" type="java.lang.Boolean" %>
<form action="${pageContext.request.contextPath}/u/${userId}/follow" method="post" class="d-inline" data-follow="${userId}">
    <vp:csrf/>
    <input type="hidden" name="returnTo" value="<c:out value='${returnTo}'/>">
    <button type="submit" class="btn ${small ? 'btn-sm' : ''} ${following ? 'btn-outline-secondary' : 'btn-primary'}">
        <c:choose>
            <c:when test="${following}"><i class="bi bi-check2"></i> Following</c:when>
            <c:otherwise><i class="bi bi-person-plus"></i> Follow</c:otherwise>
        </c:choose>
    </button>
</form>
