<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/includes/taglibs.jspf" %>
<c:set var="pageTitle" value="All users"/>
<c:set var="activeNav" value="stack"/>
<%@ include file="/WEB-INF/views/includes/head.jspf" %>
<body>
<%@ include file="/WEB-INF/views/includes/nav.jspf" %>
<main class="container py-4" style="max-width:980px">
    <div class="vp-demo-head mb-3">
        <h1 class="h4 fw-bold mb-1"><i class="bi bi-lightning-charge me-1"></i>All users: Memcached demo</h1>
        <p class="mb-0 opacity-75">Click a user ID. The first visit reads the user from <strong>MySQL</strong> (db01) and stores it in
            <strong>Memcached</strong> (mc01) for 15 minutes. Click it again and it comes straight from the cache.</p>
    </div>
    <div class="vp-card p-2">
        <div class="table-responsive">
            <table class="table table-hover align-middle mb-0">
                <thead><tr><th class="ps-3">ID</th><th>User</th><th>Username</th><th class="d-none d-md-table-cell">Email</th></tr></thead>
                <tbody>
                <c:forEach items="${users}" var="u" varStatus="st">
                    <tr>
                        <td class="ps-3"><a class="btn btn-sm btn-primary" href="${contextPath}/users/${u.id}">${u.id}</a></td>
                        <td><div class="d-flex align-items-center gap-2"><vp:avatar user="${u}" size="34"/><a class="vp-name" href="${contextPath}/u/${u.id}"><c:out value="${u.name}"/></a></div></td>
                        <td class="vp-muted"><c:out value="${u.username}"/></td>
                        <td class="vp-muted d-none d-md-table-cell"><c:out value="${emails[st.index]}"/></td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
    </div>
</main>
<%@ include file="/WEB-INF/views/includes/footer.jspf" %>
