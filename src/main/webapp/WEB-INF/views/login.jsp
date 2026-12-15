<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/includes/taglibs.jspf" %>
<c:set var="pageTitle" value="Log in"/>
<%@ include file="/WEB-INF/views/includes/head.jspf" %>
<body>
<div class="vp-auth">
    <section class="vp-auth-hero">
        <div class="vp-blob" style="width:420px;height:420px;right:-120px;top:-140px"></div>
        <div class="vp-blob" style="width:260px;height:260px;left:-80px;bottom:-60px"></div>
        <div class="position-relative">
            <div class="d-flex align-items-center gap-2 mb-5">
                <img src="${contextPath}/resources/img/logo.svg" width="44" height="44" alt="" style="filter:drop-shadow(0 4px 10px rgba(0,0,0,.2))">
                <span class="fs-3 fw-bold">vProfile</span>
            </div>
            <h1 class="mb-3">Where DevOps people<br>share what they build.</h1>
            <p class="mb-5">Post your wins, follow engineers you admire, and see what the community is shipping today.</p>
            <div class="vp-float"><i class="bi bi-heart-fill text-danger fs-4"></i><div><strong>Priya</strong> liked your post<br><span class="vp-muted">"Pipeline down to 4 minutes 🚀"</span></div></div>
            <div class="vp-float ms-5"><i class="bi bi-person-plus-fill text-primary fs-4"></i><div><strong>Marcus</strong> started following you</div></div>
            <div class="vp-float ms-3"><i class="bi bi-chat-dots-fill text-info fs-4"></i><div><strong>Aisha</strong>: "Which Helm chart did you use?"</div></div>
        </div>
    </section>

    <section class="vp-auth-form">
        <div class="inner">
            <div class="d-lg-none text-center mb-4"><img src="${contextPath}/resources/img/logo.svg" width="56" height="56" alt=""></div>
            <h2 class="fw-bold mb-1">Welcome back</h2>
            <p class="vp-muted mb-4">Log in to see what your network is up to.</p>

            <c:if test="${not empty error}">
                <div class="alert alert-danger border-0" role="alert"><i class="bi bi-exclamation-circle me-1"></i><c:out value="${error}"/></div>
            </c:if>
            <c:if test="${not empty message}">
                <div class="alert alert-success border-0" role="status"><i class="bi bi-check-circle me-1"></i><c:out value="${message}"/></div>
            </c:if>

            <form method="post" action="${contextPath}/login">
                <vp:csrf/>
                <div class="mb-3">
                    <label class="form-label fw-semibold" for="username">Username</label>
                    <input class="form-control" id="username" name="username" type="text" autocomplete="username" required autofocus>
                </div>
                <div class="mb-4">
                    <label class="form-label fw-semibold" for="password">Password</label>
                    <input class="form-control" id="password" name="password" type="password" autocomplete="current-password" required>
                </div>
                <button class="btn btn-gradient w-100 py-2 fs-5" type="submit">Log in</button>
            </form>

            <p class="text-center mt-4 mb-0">New here? <a class="fw-semibold" href="${contextPath}/registration">Create an account</a></p>
        </div>
    </section>
</div>
</body>
</html>
