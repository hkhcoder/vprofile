<%@ tag description="Hidden CSRF token field for POST forms" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:if test="${not empty requestScope._csrf}"><input type="hidden" name="${requestScope._csrf.parameterName}" value="${requestScope._csrf.token}"></c:if>
